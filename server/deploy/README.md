# 外网部署说明

两种方式，任选其一：

- **一键部署（推荐）**：`bootstrap.sh`，自动装 JDK/Nginx/MySQL、建库、装程序、配开机自启，适合单机全栈
- **手工部署**：`install.sh`，适合数据库用阿里云 RDS、或已有 Nginx/JDK 的环境

---

# 方式一：一键部署（单机装 MySQL）

目标：一台 ECS 上同时跑 MySQL + Java + Nginx，`http://IP` 直接访问。

## 1. 买机器

| 项目 | 建议值 |
| --- | --- |
| 规格 | 2 核 2G 起（轻量应用服务器够用） |
| 镜像 | Ubuntu 24.04 LTS（或 22.04） |
| 带宽 | 3M 起 |
| 防火墙/安全组 | 放行 TCP 22（限你的 IP）、TCP 80（0.0.0.0/0） |

> 轻量应用服务器的防火墙在「轻量控制台 → 防火墙」，不在 ECS 安全组里。

## 2. 上传并执行

```bash
# 本地
scp class-buddy-deploy.tar.gz root@服务器IP:/root/

# 服务器
cd /root && tar xzf class-buddy-deploy.tar.gz -C /root/deploy
cd /root/deploy && sudo bash bootstrap.sh
```

脚本会自动生成数据库密码和 JWT 密钥写入 `/etc/class-buddy.env`（权限 600），可重复执行。

## 3. 结果

```text
http://服务器IP          前端登录页
admin / admin            管理员
teacher / 111111         老师
student / 111111         学生
```

建好真实账号并改密后，把 `/etc/class-buddy.env` 里的 `SEED_DEMO_DATA` 和
`ALLOW_DEFAULT_PASSWORD` 改为 `false`，`systemctl restart class-buddy-server`。

---

# 方式二：手工部署（外部 RDS + 已有环境）

目标架构：阿里云 RDS MySQL + 阿里云服务器（systemd 运行 Java）+ Nginx 反向代理。

## 1. 前置条件

- 阿里云服务器：Ubuntu 22.04/24.04 或 Rocky/AlmaLinux 9，建议 2C4G 以上
- 安全组放行：TCP 80；SSH 端口仅放行你的公网 IP
- RDS 白名单加入服务器公网 IP；数据库和账号已创建
- 不要在安全组开放 RDS 3306 到 `0.0.0.0/0`

## 2. 本地打包

```bash
cd /Users/ken/IdeaProjects/code/class-system/server
mvn clean package -DskipTests
mkdir -p /tmp/class-buddy-deploy
cp target/class-buddy-server-0.1.0.jar deploy/*.sh deploy/*.service deploy/*.example deploy/nginx.conf.example /tmp/class-buddy-deploy/
```

## 3. 上传到服务器

将 `/tmp/class-buddy-deploy/` 中的文件上传到服务器用户目录，例如 `/home/your-user/class-buddy-deploy/`。

```bash
scp -r /tmp/class-buddy-deploy your-user@服务器IP:/home/your-user/
```

## 4. 服务器安装

```bash
cd /home/your-user/class-buddy-deploy
cp class-buddy.env.example class-buddy.env
# 编辑 class-buddy.env，填写 RDS 地址、账号、密码、JWT_SECRET
chmod 600 class-buddy.env
sudo bash install.sh
```

首次脚本检测到环境变量文件不存在时会生成模板并退出；按上面手动准备 `class-buddy.env` 后再执行即可。

## 5. 验证

```bash
systemctl status class-buddy-server
journalctl -u class-buddy-server -f
curl -i http://127.0.0.1/api/auth/me
```

本机请求未带 token 返回 401 属于正常鉴权结果，代表服务已启动。

外网访问：

```text
http://服务器IP/api/auth/me
```

## 6. 当前限制

- 使用 HTTP + IP 仅适合接口联调和短期测试，正式给用户使用应配置域名、HTTPS 证书和 ICP 备案。
- 当前线上 React 页面仍调用原平台云服务；切换到本 Java 后端还需要修改前端 API 基地址和数据访问层。
- 生产环境务必替换默认 JWT 密钥、数据库密码，并限制 RDS 白名单和安全组。
