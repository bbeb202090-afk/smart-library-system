# Railway 部署说明

本项目原本面向单机 `docker compose` 部署，根目录没有 Dockerfile，且前端 Nginx 通过服务名 `app:8080` 访问后端。直接连接 GitHub 仓库部署到 Railway 时，Railway 会在根目录用 Railpack 构建，找不到可识别的入口，通常几十秒内就会显示 **Deployment failed**。

仓库现已补充 Railway 适配文件，部署时使用 **2 个服务**：一个 Web 服务（前端 + 后端同容器）+ 一个 MySQL 服务。本地 `docker compose up -d --build` 方式保持不变。

## 已做的修改

| 文件 | 作用 |
| --- | --- |
| 根目录 `Dockerfile` | 多阶段构建：Node 编译前端 → Maven 打出包含前端静态资源的 `library-app.jar` → Java 21 JRE 运行，单服务即可提供页面与 `/api` |
| 根目录 `.dockerignore` | 排除 `node_modules`、`dist`、`target`、`.env`、文档等构建无关文件 |
| `backend/src/main/resources/application.yml` | 端口改为 `${PORT:${APP_PORT:8080}}`，优先使用 Railway 注入的 `PORT` |
| `backend/.../controller/SpaController.java` | 前端 history 路由（如 `/catalog`、`/admin/books`）刷新时回退到 `index.html` |
| `sql/Dockerfile` | 增加 `EXPOSE 3306`，便于 Railway 识别端口 |

## 部署步骤

### 1. 创建 Web 服务

1. Railway 项目 → **New → GitHub Repo**，选择本仓库。
2. 服务设置里 **Root Directory** 留空（仓库根目录），Railway 会自动识别根目录 `Dockerfile`。
3. 不需要设置 Build / Start Command。
4. 在 **Variables** 中填写：

| 变量 | 值 | 说明 |
| --- | --- | --- |
| `DB_HOST` | `mysql.railway.internal` | 与下方 MySQL 服务名一致；如果改名则同步修改 |
| `DB_PORT` | `3306` | |
| `DB_NAME` | `library` | |
| `DB_USER` | `library` | |
| `DB_PASSWORD` | 自定义强密码 | 与 MySQL 服务的 `MYSQL_PASSWORD` 保持一致 |
| `JWT_SECRET` | 32 位以上随机字符串 | 例如 `openssl rand -base64 36` |
| `JWT_EXPIRE_HOURS` | `12` | 可选 |
| `LOAN_DAYS` | `30` | 可选 |
| `CACHE_ENABLED` | `false` | 不启用 Redis 缓存 |

> 不要手动设置 `PORT`，Railway 会自动注入；应用已改为监听 `PORT`。

5. **Settings → Deploy → Healthcheck Path** 填写 `/api/health`，超时保持默认 300 秒即可。
6. **Settings → Networking → Public Networking → Generate Domain** 生成访问域名。

### 2. 创建 MySQL 服务

1. 在同一项目中 **New → GitHub Repo**，再次选择本仓库，服务名设为 `mysql`。
2. **Settings → Source → Root Directory** 填写 `sql`（该目录内包含 `Dockerfile` 与 `init.sql`）。
3. 在 **Variables** 中填写：

| 变量 | 值 |
| --- | --- |
| `MYSQL_ROOT_PASSWORD` | 自定义强密码 |
| `MYSQL_DATABASE` | `library` |
| `MYSQL_USER` | `library` |
| `MYSQL_PASSWORD` | 与 Web 服务的 `DB_PASSWORD` 一致 |

4. **Settings → Volumes → Add Volume**，挂载路径填写 `/var/lib/mysql`，保证数据持久化。
5. 不需要、也不要为 MySQL 生成公网域名；Web 服务通过内网 `mysql.railway.internal:3306` 访问。

### 3. 触发部署与验证

1. 先部署 MySQL 服务，确认其日志出现 `ready for connections`。
2. 部署或重新部署 Web 服务，等待 Healthcheck 通过。
3. 访问 Railway 生成的域名，使用演示账号登录：

| 身份 | 账号 | 密码 |
| --- | --- | --- |
| 读者 | `R1001` | `123456` |
| 馆员 | `L2001` | `123456` |

4. 也可访问 `https://<你的域名>/api/health`，出现 `"status":"UP"` 即表示后端与数据库连接正常。

## 注意事项

- **首次初始化**：`init.sql` 仅在 MySQL 数据卷为空时自动执行。如果先挂了非空卷或中途失败，需要删除卷后重新部署，或手动导入 `sql/init.sql`。
- **查看失败原因**：Railway 服务卡片上的 `Deployment failed` 只是结果，点进该部署的 **Deploy Logs** 才能看到具体报错（是 Build 阶段还是 Deploy 阶段）。修改后若仍失败，优先看日志中的第一条红色错误。
- **前端刷新 404**：单服务部署下由 `SpaController` 回退到 `index.html`；若新增前端路由，记得同步补充到 `SpaController` 的映射里。
- **Redis 缓存**：Railway 方案默认关闭；如需要使用缓存，可再添加一个 Redis 服务并把 `REDIS_HOST` / `REDIS_PORT` / `CACHE_ENABLED=true` 配好，Redis 不可用时代码会自动回源 MySQL。
- **Docker Compose**：根目录 `Dockerfile` 只用于 Railway/PaaS 单服务部署；本地 Compose 仍按 `docker-compose.yml` 使用 `backend/Dockerfile`、`frontend/Dockerfile` 和 `deploy/nginx.conf`。
