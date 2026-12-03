# 外网部署说明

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
