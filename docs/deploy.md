# 部署与运维（Ubuntu 22.04）

本文档以 Ubuntu 22.04 命令行环境为例，使用 Docker Compose 一键部署 MySQL、后端与 Nginx；Redis 作为可选缓存通过 `cache` profile 启用。四个服务均由各自的 Dockerfile 构建，MySQL 数据与 Nginx 日志使用 Compose 命名卷自动持久化。

## 1. 环境要求

| 项目 | 建议 |
| --- | --- |
| 操作系统 | Ubuntu 22.04 LTS（x86_64） |
| 内存 | ≥ 2 GB（建议 4 GB） |
| 磁盘 | ≥ 10 GB 可用空间 |
| 软件 | Docker 24+、Docker Compose v2 |
| 端口 | 80（Web，唯一对外端口；后端、MySQL、Redis 仅容器内通信） |

## 2. 安装 Docker

```bash
sudo apt update
sudo apt install -y ca-certificates curl gnupg

sudo install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | \
  sudo gpg --dearmor -o /etc/apt/keyrings/docker.gpg
sudo chmod a+r /etc/apt/keyrings/docker.gpg

echo \
  "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] \
  https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo $VERSION_CODENAME) stable" | \
  sudo tee /etc/apt/sources.list.d/docker.list > /dev/null

sudo apt update
sudo apt install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin

# 免 sudo 使用 docker（重新登录后生效）
sudo usermod -aG docker "$USER"

docker --version
docker compose version
```

> 国内服务器下载镜像较慢时，可为 Docker 配置镜像加速器，或在 `.env` 中调整端口后重试。

## 3. 上传并配置项目

将项目上传到服务器，例如 `/opt/smart-library-system`：

```bash
sudo mkdir -p /opt/smart-library-system
sudo chown -R "$USER":"$USER" /opt/smart-library-system
# 使用 scp / rsync / git 将项目文件放入该目录
cd /opt/smart-library-system
```

复制并修改环境变量：

```bash
cp .env.example .env
vi .env
```

**上线前必须修改**：

- `MYSQL_ROOT_PASSWORD`、`DB_PASSWORD`
- `JWT_SECRET`（建议 32 位以上随机字符串）
- `WEB_PORT`（若 80 端口被占用）

生成随机密钥示例：

```bash
openssl rand -base64 36
```

## 4. 构建并启动

```bash
cd /opt/smart-library-system
docker compose up -d --build
```

首次启动会构建 mysql、app、nginx 三个镜像。MySQL 首次启动且数据卷为空时，自动执行镜像内的 `init.sql`（位于 `/docker-entrypoint-initdb.d/10-library.sql`），创建数据库、表结构与演示数据。等待所有容器就绪：

```bash
docker compose ps
docker volume ls | grep smart-library-system
```

默认模式预期 `mysql`、`app`、`nginx` 均为 `running`（MySQL 为 `healthy`），并自动创建：

- `smart-library-system_mysql_data`：MySQL 业务数据
- `smart-library-system_nginx_logs`：Nginx 访问与错误日志

使用 `--profile cache` 启动时还会多出 `redis` 容器；Redis 不持久化，缓存可随时重建。

## 5. 验证部署

```bash
# 健康检查：应返回 code=0、status=UP
curl -s http://localhost/api/health

# 登录接口：应返回 token
curl -s -X POST http://localhost/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"readerNo":"R1001","password":"123456"}'
```

浏览器访问 `http://<服务器IP>/`，使用演示账号登录：

| 身份 | 账号 | 密码 |
| --- | --- | --- |
| 读者 | `R1001` | `123456` |
| 馆员 | `L2001` | `123456` |

## 6. Nginx 与日志

容器内 Nginx 全量配置位于 [`deploy/nginx.conf`](../deploy/nginx.conf)，构建时复制到 `/etc/nginx/nginx.conf`，职责：

- 托管前端静态文件，SPA 路由回退到 `index.html`
- 将 `/api/` 反向代理到 `app:8080`
- 启用 gzip、静态资源缓存与上传大小限制

日志由命名卷 `nginx_logs` 持久化，容器内路径为 `/var/log/library-nginx/`：

```bash
# 实时查看访问日志
docker compose exec nginx tail -f /var/log/library-nginx/access.log

# 查看错误日志
docker compose exec nginx tail -f /var/log/library-nginx/error.log

# 检查配置
docker compose exec nginx nginx -t

# 后端应用日志
docker compose logs -f app
```

### 可选：宿主机 Nginx 反向代理

若服务器已有宿主机 Nginx 并希望复用 80/443 端口，可将 `WEB_PORT` 改为 `8080`，然后由宿主机 Nginx 转发：

```nginx
server {
    listen 80;
    server_name library.example.com;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }
}
```

检查并重载：

```bash
sudo nginx -t
sudo systemctl reload nginx
```

## 7. 备份与恢复

### 备份数据库

```bash
mkdir -p backups
docker compose exec -T mysql sh -c \
  'exec mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines --events library' \
  > "backups/library-$(date +%Y%m%d-%H%M%S).sql"
```

### 恢复数据库

```bash
# 注意：会覆盖现有数据，请先确认
docker compose exec -T mysql sh -c \
  'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" library' \
  < backups/library-20261211-100000.sql
```

### 备份 MySQL 数据卷

```bash
docker run --rm \
  -v smart-library-system_mysql_data:/data \
  -v "$(pwd)/backups":/backup \
  alpine tar czf /backup/mysql-data-$(date +%Y%m%d).tar.gz -C /data .
```

> Compose 项目名固定为 `smart-library-system`，因此命名卷名称稳定，重启或重新部署不会变化。`docker compose down` 保留卷；只有 `docker compose down -v` 会删除卷并清空数据。

### 定时备份示例（crontab）

```bash
crontab -e
# 每天 02:30 备份
30 2 * * * cd /opt/smart-library-system && docker compose exec -T mysql sh -c 'exec mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction library' > "backups/library-$(date +\%Y\%m\%d).sql"
```

## 8. 升级与回滚

```bash
# 拉取新代码后重新构建
docker compose up -d --build

# 只重建后端
docker compose up -d --build app

# 只重建前端与 Nginx
docker compose up -d --build nginx

# 修改 init.sql 后重建数据库镜像（仅对空数据卷生效）
docker compose build mysql

# 回滚：切回旧代码后再次构建
```

> 数据库结构变更需单独编写迁移脚本，避免直接删除数据卷。

## 9. 常见问题

| 现象 | 排查 |
| --- | --- |
| 访问 80 端口超时 | `docker compose ps` 检查 nginx 是否启动；云服务器安全组是否放行 80 |
| `/api/health` 返回 503 | `docker compose logs app` 查看数据库连接；确认 MySQL 已 healthy |
| 登录提示账号或密码错误 | 确认首次启动已执行 `init.sql`；若数据卷已存在，可 `docker compose down -v` 后重新初始化 |
| 修改 `init.sql` 未生效 | 旧数据卷不会重复初始化；先 `docker compose build mysql`，再按需重建空卷 |
| 前端刷新 404 | 确认使用项目自带 Nginx 配置，`try_files` 已回退 `index.html` |
| 修改 `.env` 未生效 | `docker compose up -d` 重新创建容器；必要时 `docker compose down && docker compose up -d` |
| 端口被占用 | 修改 `.env` 中 `WEB_PORT` |
| 中文乱码 | 确认数据库与连接串均为 `utf8mb4`，容器 `TZ=Asia/Shanghai` |

## 10. 安全建议

- 上线前替换所有默认密码与 `JWT_SECRET`
- 不要额外暴露 MySQL、Redis 或后端端口；对外只保留 Nginx 的 80/443
- 为宿主机配置防火墙（UFW）与 HTTPS（Let's Encrypt）
- 定期备份数据库，并验证恢复流程
- 演示环境可将 `CACHE_ENABLED=true` 并通过 `docker compose --profile cache up -d` 启动 Redis 体验缓存；Redis 异常会自动回源 MySQL

```bash
# UFW 示例：仅放行 SSH 与 HTTP/HTTPS
sudo ufw allow OpenSSH
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw enable
```
