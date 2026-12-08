#!/usr/bin/env bash
set -euo pipefail

if [[ "$(id -u)" -ne 0 ]]; then
  echo "请使用 root 或 sudo 执行此脚本" >&2
  exit 1
fi

if ! command -v java >/dev/null 2>&1; then
  if command -v apt-get >/dev/null 2>&1; then
    apt-get update
    apt-get install -y openjdk-17-jre-headless nginx
  elif command -v dnf >/dev/null 2>&1; then
    dnf install -y java-17-openjdk-headless nginx
  else
    echo "无法识别包管理器，请先安装 JDK 17 和 Nginx" >&2
    exit 1
  fi
fi

id classbuddy >/dev/null 2>&1 || useradd --system --home /opt/class-buddy --shell /usr/sbin/nologin classbuddy
mkdir -p /opt/class-buddy
install -o classbuddy -g classbuddy -m 0644 class-buddy-server.jar /opt/class-buddy/class-buddy-server.jar
install -m 0644 class-buddy-server.service /etc/systemd/system/class-buddy-server.service

# 前端静态文件（存在 web/ 才安装），由 Nginx 直接托管
if [[ -d web ]]; then
  rm -rf /opt/class-buddy/web
  mkdir -p /opt/class-buddy/web
  cp -r web/. /opt/class-buddy/web/
  chown -R classbuddy:classbuddy /opt/class-buddy/web
  chmod -R a+r /opt/class-buddy/web
fi

if [[ ! -f /etc/class-buddy.env ]]; then
  install -m 0600 class-buddy.env.example /etc/class-buddy.env
  echo "已生成 /etc/class-buddy.env，请填写数据库连接和 JWT 密钥后重新执行脚本"
  exit 2
fi

install -m 0644 nginx.conf.example /etc/nginx/conf.d/class-buddy.conf
nginx -t
systemctl daemon-reload
systemctl enable --now class-buddy-server
systemctl reload nginx

echo "部署完成。检查状态：systemctl status class-buddy-server"
echo "接口地址：http://服务器IP/api/auth/me"
