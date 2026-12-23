# 部署运维验收清单

对应架构文档第 7 节「六项部署运维验收」。正式报告请把「预期结果」替换为本组机器上的真实结果并附截图，截图中隐去密码、JWT 等凭据。

## 0. 演示前准备

```bash
cd /opt/smart-library-system
cat /etc/os-release                 # 记录正式主机版本
docker --version
docker compose version
cp .env.example .env                # 首次部署
vi .env                             # 修改密码、JWT_SECRET、端口
```

默认启动 `mysql`、`app`、`nginx` 三个容器；需要体验缓存时再启用 `cache` profile。

```bash
docker compose up -d --build
docker compose ps
docker volume ls | grep smart-library-system   # mysql_data / nginx_logs 由 Compose 自动创建
docker compose exec nginx nginx -t
curl -i http://localhost/api/health
```

> 不需要手动创建或挂载宿主机目录：`init.sql` 已打入 MySQL 镜像，MySQL 数据与 Nginx 日志分别使用命名卷。

---

## 1. 数据库部署

**现场操作**

```bash
# 从空数据卷初始化（会清空演示库，请在演示前执行）
docker compose down -v
docker compose up -d --build

# 版本、字符集、时区与 UTC 偏移
docker compose exec -T mysql sh -c \
  'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "SELECT VERSION(); SHOW VARIABLES LIKE \"character_set_server\"; SHOW VARIABLES LIKE \"time_zone\"; SELECT TIMEDIFF(NOW(), UTC_TIMESTAMP()) AS utc_offset;"'

# 业务表与外键
docker compose exec -T mysql sh -c \
  'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" library -e "SHOW TABLES; SELECT TABLE_NAME, CONSTRAINT_NAME, REFERENCED_TABLE_NAME FROM information_schema.KEY_COLUMN_USAGE WHERE TABLE_SCHEMA=\"library\" AND REFERENCED_TABLE_NAME IS NOT NULL;"'

# 新增一笔借阅并记录 ID
docker compose exec -T mysql sh -c \
  'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" library -e "INSERT INTO loan(reader_id,copy_id,borrowed_at,due_at) VALUES(1,2,NOW(),DATE_ADD(NOW(),INTERVAL 30 DAY)); SELECT LAST_INSERT_ID() AS loan_id;"'
```

**预期结果**

- MySQL 8.4；`character_set_server=utf8mb4`；`time_zone=+08:00`；`utc_offset=08:00:00`
- 10 张业务表存在，`area / area_open_rule / shelf / facility / book_copy / loan / library_event` 外键可见
- 新增借阅返回 `loan_id`

**持久化验证**

```bash
docker compose restart mysql
# 等 MySQL healthy 后按上一步得到的 ID 回查
docker compose exec -T mysql sh -c \
  'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" library -e "SELECT id, reader_id, copy_id, borrowed_at FROM loan ORDER BY id DESC LIMIT 5;"'
```

**证据**：版本/字符集/时区截图、外键列表、重启后同一 `loan_id` 仍存在。

---

## 2. 应用镜像

**现场操作**

```bash
# 查看后端构建阶段与运行阶段
docker compose build app
docker compose images

# 确认运行阶段只保留 JRE + JAR
docker compose exec app sh -c 'java -version; ls -lh /app'

# 通过 Nginx 请求健康接口与登录接口
curl -s http://localhost/api/health
curl -s -X POST http://localhost/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"readerNo":"R1001","password":"123456"}'
```

**预期结果**

- `backend/Dockerfile` 第一阶段 Maven 构建成功，第二阶段基于 Java 21 JRE
- 运行阶段 JAR 路径固定为 `/app/app.jar`（构建产物为 `target/library-app.jar`）
- `app` 容器 `running`，健康接口 HTTP 200、`code=0`、`db=UP`
- 登录接口返回 `token`

**证据**：构建成功日志、`docker compose images`、健康接口截图（隐去凭据）。

---

## 3. 服务编排

**现场操作**

```bash
# 一条命令启动 / 停止
docker compose up -d
docker compose ps
docker volume ls | grep smart-library-system

docker compose stop
docker compose ps

docker compose start
docker compose ps
```

**预期结果**

- 默认启动 3 个核心容器：`sl-mysql`、`sl-app`、`sl-web`
- `mysql` 为 `healthy`
- 停止后全部为 `exited`，启动后恢复 `running`
- 自动创建命名卷 `smart-library-system_mysql_data`、`smart-library-system_nginx_logs`
- `docker-compose.yml` 中服务名为 `mysql`、`app`、`nginx`，Nginx 代理目标为 `app:8080`
- mysql、app、nginx 均由各自 Dockerfile 构建，无需手工挂载源码或 SQL 文件

**证据**：启停前后 `docker compose ps`、Compose 文件中的服务名与 `proxy_pass` 截图。

---

## 4. Nginx

**现场操作**

```bash
# 配置语法与关键指令（全量配置位于 /etc/nginx/nginx.conf）
docker compose exec nginx nginx -t
docker compose exec nginx sh -c 'grep -nE "proxy_pass|try_files|access_log|error_log|client_max_body_size" /etc/nginx/nginx.conf'

# 首页与 API
curl -I http://localhost/
curl -s http://localhost/api/health

# 日志（命名卷 nginx_logs，容器内路径 /var/log/library-nginx/）
docker compose exec nginx tail -n 20 /var/log/library-nginx/access.log
docker compose exec nginx tail -n 20 /var/log/library-nginx/error.log
```

**故障演练（502 / 504）**

```bash
# 502：停掉后端，确认 Nginx 仍返回静态页面，/api/ 返回 502
docker compose stop app
curl -i http://localhost/api/health
docker compose logs --tail=50 nginx
docker compose start app

# 504：观察 upstream timed out；确认后端与数据库响应时间后恢复
docker compose exec nginx grep -i "upstream timed out" /var/log/library-nginx/error.log || true
```

**预期结果**

- `nginx -t` 输出 `syntax is ok`、`test is successful`
- 首页 200；`/api/health` 200
- 停掉 `app` 后静态页面仍可访问，`/api/` 返回 502；恢复 `app` 后同一请求恢复 200
- 访问日志与错误日志均落盘在命名卷 `smart-library-system_nginx_logs`（容器内 `/var/log/library-nginx/`）

**证据**：带注释的配置、`nginx -t`、502 定位过程、恢复后 200 截图。

---

## 5. 运行维护

**健康检查与日志**

```bash
curl -s http://localhost/api/health
docker compose logs --tail=100 app
docker compose logs --tail=50 nginx
```

**备份与恢复演练**（恢复到独立演练库，不覆盖业务库）

```bash
mkdir -p backups

# 导出业务库
docker compose exec -T mysql sh -c \
  'exec mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines --events "$MYSQL_DATABASE"' \
  > backups/library.sql

# 新建演练库并导入
docker compose exec -T mysql sh -c \
  'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "CREATE DATABASE library_restore_01 CHARACTER SET utf8mb4"'
docker compose exec -T mysql sh -c \
  'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" library_restore_01' < backups/library.sql

# 对比借阅记录
docker compose exec -T mysql sh -c \
  'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" library_restore_01 -e "SELECT id, reader_id, copy_id, returned_at FROM loan ORDER BY id DESC LIMIT 5"'
```

**重启主机**

```bash
# 重启前记录一笔借阅 ID
docker compose exec -T mysql sh -c \
  'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" library -e "SELECT id FROM loan ORDER BY id DESC LIMIT 1"'

sudo reboot
```

重连后：

```bash
cd /opt/smart-library-system
docker compose ps                     # 容器自动恢复
curl -s http://localhost/api/health   # 200 / UP
# 打开“我的借阅”核对重启前的借阅记录
```

**日志清理**

```bash
# 容器标准输出由 Docker 管理；演示环境可将命名卷中的 Nginx 日志归档后清空
docker compose exec nginx sh -c \
  'cp /var/log/library-nginx/access.log /tmp/access-sample.log'
docker cp sl-web:/tmp/access-sample.log backups/access-sample.log
docker compose exec nginx sh -c 'truncate -s 0 /var/log/library-nginx/access.log'
```

**预期结果**

- 健康接口持续 200
- 备份文件非空，演练库记录数与业务库一致
- 宿主机重启后容器自动恢复，原借阅记录仍在
- 日志可查看、可归档、可清理

**证据**：备份前后同一条借阅、重启前后 `docker compose ps` 与借阅截图、日志维护结果。

---

## 6. Linux 命令行

**现场操作**

```bash
cat /etc/os-release
uname -a
sudo systemctl status docker --no-pager
docker compose ps
docker compose logs --tail=100 app
```

**预期结果**

- 正式主机为 Ubuntu 22.04（或架构文档允许的 openEuler 24.03 / CentOS 7.9）
- Docker 服务开机自启
- 全部部署、启停、排障、备份恢复均通过终端完成

**证据**：系统版本、Docker 服务状态、终端操作记录。

---

## 7. 小组分工表（模板）

按卷面表 1 填写，成员本人现场操作各自负责的模块。

| 姓名 | 学号 | 负责模块 | 具体工作 | 验收时演示 |
| --- | --- | --- | --- | --- |
|  |  | 后端业务 | 图书、活动、借还、导览、智能咨询接口与事务 | 借还一致性、开放判定 |
|  |  | 数据库 | 建表、外键、索引、演示数据、备份恢复 | 空卷初始化、恢复演练 |
|  |  | 容器与部署 | Dockerfile、Compose、环境变量、健康检查 | 一键启停、镜像构建 |
|  |  | Nginx 与静态资源 | 路由回退、`/api/` 代理、日志、gzip | 首页/接口、502 排障 |
|  |  | 前端与交互 | 读者端页面、管理端页面、主题与响应式 | 两个主模块增查改 |
|  |  | 文档与演示 | README、接口/数据字典/部署文档、演示脚本 | 5 分钟演示与答辩 |

## 8. 交付材料清单

| 交付件 | 路径 | 状态 |
| --- | --- | --- |
| 完整源码 | 项目根目录 | ✅ |
| 数据库初始化脚本 | `sql/init.sql` | ✅ |
| 数据库镜像 | `sql/Dockerfile` | ✅ |
| 后端镜像 | `backend/Dockerfile` | ✅ |
| 前端与 Nginx 镜像 | `frontend/Dockerfile` | ✅ |
| 可选缓存镜像 | `deploy/redis/Dockerfile` | ✅ |
| 服务编排 | `docker-compose.yml` | ✅ |
| 环境变量模板 | `.env.example` | ✅ |
| Nginx 配置（含注释） | `deploy/nginx.conf` | ✅ |
| 接口文档 | `docs/api.md` | ✅ |
| 数据字典 | `docs/data-dictionary.md` | ✅ |
| 部署运维文档 | `docs/deploy.md` | ✅ |
| 楼层图说明 | `docs/floor-map.md` | ✅ |
| 验收清单与分工表 | `docs/acceptance.md` | ✅ |
| 部署运维报告（Word/PDF） | 由本组整理截图后提交 | ⬜ |
| 演示视频（可选，≤3 分钟） | 由本组录制 | ⬜ |

> 本机若未安装 Docker，可先在具备 Docker 的环境执行 `docker compose config` 校验编排，再按本文档逐项验收。
