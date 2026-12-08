#!/usr/bin/env bash
# 班级小管家 · 一键部署（Ubuntu 22.04/24.04、Rocky/AlmaLinux 9）
#
# 前置：本脚本与 class-buddy-server.jar、web/、nginx.conf.example 在同一目录
# 用法：sudo bash bootstrap.sh
#
# 做的事：装 JDK17 + Nginx + MySQL8 → 建库建账号 → 生成配置 → 装 jar 与前端
#         → 配 systemd 与 Nginx → 启动并自检。可重复执行，已存在的资源会跳过。
set -euo pipefail

APP_USER=classbuddy
APP_DIR=/opt/class-buddy
ENV_FILE=/etc/class-buddy.env
DB_NAME=class_buddy
DB_USER=classbuddy
SRC_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

log() { printf '\n\033[1;32m==> %s\033[0m\n' "$*"; }
die() { printf '\033[1;31m!! %s\033[0m\n' "$*" >&2; exit 1; }

[[ "$(id -u)" -eq 0 ]] || die "请用 root 或 sudo 执行"
[[ -f "$SRC_DIR/class-buddy-server.jar" ]] || die "缺少 class-buddy-server.jar"
[[ -f "$SRC_DIR/nginx.conf.example" ]] || die "缺少 nginx.conf.example"

# ---------- 1. 依赖安装 ----------
log "安装 JDK 17 / Nginx / MySQL"
if command -v apt-get >/dev/null 2>&1; then
  export DEBIAN_FRONTEND=noninteractive
  apt-get update -qq
  apt-get install -y -qq openjdk-17-jre-headless nginx mysql-server openssl >/dev/null
  systemctl enable --now mysql
elif command -v dnf >/dev/null 2>&1; then
  dnf install -y -q java-17-openjdk-headless nginx mysql-server openssl >/dev/null
  systemctl enable --now mysqld
else
  die "无法识别包管理器，请先手工安装 JDK17、Nginx、MySQL8"
fi

# ---------- 2. 数据库 ----------
log "初始化数据库 $DB_NAME"
DB_PASS="$(openssl rand -hex 16)"
if [[ ! -f "$ENV_FILE" ]]; then
  # Ubuntu 的 root@localhost 走 auth_socket，直接 mysql 即可
  mysql <<SQL
CREATE DATABASE IF NOT EXISTS \`${DB_NAME}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS '${DB_USER}'@'localhost' IDENTIFIED BY '${DB_PASS}';
ALTER USER '${DB_USER}'@'localhost' IDENTIFIED BY '${DB_PASS}';
GRANT ALL PRIVILEGES ON \`${DB_NAME}\`.* TO '${DB_USER}'@'localhost';
FLUSH PRIVILEGES;
SQL
else
  DB_PASS="$(grep -oP "(?<=DB_PASSWORD=')[^']+" "$ENV_FILE" || true)"
fi

# ---------- 3. 运行用户与目录 ----------
log "准备运行用户与目录"
id "$APP_USER" >/dev/null 2>&1 || useradd --system --home "$APP_DIR" --shell /usr/sbin/nologin "$APP_USER"
mkdir -p "$APP_DIR/data/uploads"

# ---------- 4. 配置文件（只在首次生成） ----------
if [[ ! -f "$ENV_FILE" ]]; then
  log "生成 $ENV_FILE"
  JWT_SECRET="$(openssl rand -base64 48 | tr -d '\n')"
  cat > "$ENV_FILE" <<ENV
DB_URL='jdbc:mysql://127.0.0.1:3306/${DB_NAME}?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true'
DB_USERNAME='${DB_USER}'
DB_PASSWORD='${DB_PASS}'
JWT_SECRET='${JWT_SECRET}'
CORS_ALLOWED_ORIGINS='http://127.0.0.1'
SEED_DEMO_DATA='true'
ALLOW_DEFAULT_PASSWORD='true'
DEFAULT_PASSWORD='111111'
STORAGE_LOCAL_PATH='${APP_DIR}/data/uploads'
ENV
fi
chmod 600 "$ENV_FILE"

# ---------- 5. 安装程序文件 ----------
log "安装后端与前端"
install -o "$APP_USER" -g "$APP_USER" -m 0644 "$SRC_DIR/class-buddy-server.jar" "$APP_DIR/class-buddy-server.jar"
if [[ -d "$SRC_DIR/web" ]]; then
  rm -rf "$APP_DIR/web"
  cp -r "$SRC_DIR/web" "$APP_DIR/web"
  chown -R "$APP_USER:$APP_USER" "$APP_DIR/web"
  chmod -R a+r "$APP_DIR/web"
fi
chown -R "$APP_USER:$APP_USER" "$APP_DIR/data"

# ---------- 6. systemd ----------
log "配置 systemd"
cat > /etc/systemd/system/class-buddy-server.service <<'UNIT'
[Unit]
Description=Class Buddy Server
After=network.target mysql.service mysqld.service

[Service]
Type=simple
User=classbuddy
Group=classbuddy
WorkingDirectory=/opt/class-buddy
EnvironmentFile=-/etc/class-buddy.env
ExecStart=/usr/bin/java -jar -Duser.timezone=Asia/Shanghai /opt/class-buddy/class-buddy-server.jar --spring.profiles.active=cloud
Restart=always
RestartSec=5
SuccessExitStatus=143
TimeoutStopSec=30
NoNewPrivileges=true
PrivateTmp=true
ProtectSystem=strict
ProtectHome=true
ReadWritePaths=/opt/class-buddy

[Install]
WantedBy=multi-user.target
UNIT

# ---------- 7. Nginx ----------
log "配置 Nginx"
if [[ -d /etc/nginx/sites-available ]]; then
  install -m 0644 "$SRC_DIR/nginx.conf.example" /etc/nginx/sites-available/class-buddy.conf
  ln -sf /etc/nginx/sites-available/class-buddy.conf /etc/nginx/sites-enabled/class-buddy.conf
  rm -f /etc/nginx/sites-enabled/default
else
  install -m 0644 "$SRC_DIR/nginx.conf.example" /etc/nginx/conf.d/class-buddy.conf
fi
nginx -t

systemctl daemon-reload
systemctl enable --now class-buddy-server
systemctl restart nginx

# ---------- 8. 自检 ----------
log "等待后端就绪"
ok=""
for _ in $(seq 1 40); do
  code="$(curl -s -o /dev/null -w '%{http_code}' -m 3 http://127.0.0.1:8080/api/auth/me || true)"
  if [[ "$code" == "401" ]]; then ok=1; break; fi
  sleep 2
done

if [[ -z "$ok" ]]; then
  echo "后端未就绪，最近日志："
  journalctl -u class-buddy-server -n 40 --no-pager || true
  die "启动失败，请把上面的日志发我"
fi

PUBLIC_IP="$(curl -s -m 5 http://100.100.100.200/latest/meta-data/eipv4 2>/dev/null || true)"
[[ -z "$PUBLIC_IP" ]] && PUBLIC_IP="服务器公网IP"

log "部署完成"
cat <<DONE

  访问地址：http://${PUBLIC_IP}
  管理员：admin / admin
  老师：  teacher / 111111
  学生：  student / 111111

  数据库：${DB_NAME}（账号 ${DB_USER}，密码见 ${ENV_FILE}）
  日志：  journalctl -u class-buddy-server -f
  重启：  systemctl restart class-buddy-server

  建好真实账号并改密后，把 ${ENV_FILE} 里的
  SEED_DEMO_DATA / ALLOW_DEFAULT_PASSWORD 改为 false 并重启。
DONE
