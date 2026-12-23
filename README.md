# 智慧图书馆管理与馆内导览系统

一套面向课程验收的完整演示项目：读者可以检索馆藏、查看副本位置、浏览借阅记录、使用楼层导览、查看馆内活动，并通过自然语言向“图书馆助手”提问；馆员可以维护书目与副本、发布活动、办理借还、调整区域开放状态。

界面采用“深松绿 + 米纸色 + 金色”的图书馆主题，包含主视觉、玻璃质感卡片、手绘风楼层 SVG、活动日历与聊天式智能咨询，适配桌面与移动端。

## 功能模块

| 模块 | 角色 | 说明 |
| --- | --- | --- |
| 图书目录与详情 | 读者 | 关键词 / 作者 / ISBN 组合检索，查看书目信息、副本条码、可借状态与馆藏位置 |
| 我的借阅 | 读者 | 查看在借、逾期、已归还记录，显示应还时间与剩余天数 |
| 楼层导览 | 读者 | 楼层切换、区域点击、开放状态实时判定、书架与设施点位、场所关键词搜索 |
| 馆内活动 | 读者 | 按日期、区域、关键词筛选活动，跳转到举办地点 |
| 智能咨询 | 读者 | 自然语言识别“找书 / 找场所 / 找活动”意图，返回结构化结果与跳转链接 |
| 图书管理 | 馆员 | 书目新增与编辑、副本登记、副本状态调整 |
| 馆内活动管理 | 馆员 | 活动新增与编辑、场地与时间维护、发布状态切换 |
| 借还工作台 | 馆员 | 输入读者号与条码借出，按在借 / 全部查看记录并归还 |
| 空间维护 | 馆员 | 区域名称、类型、边界、开放状态维护，临时关闭快捷操作 |

## 技术栈

- **前端**：Vue 3、Vite 5、Vue Router 4、Pinia 2、Axios，纯手写 CSS 主题，无重型 UI 框架
- **后端**：Spring Boot 3.3.4、Java 21、MyBatis-Plus 3.5.7、JWT（jjwt 0.12.6）、BCrypt
- **数据**：MySQL 8.4，可选 Redis 7 缓存
- **部署**：Docker Compose、Nginx、Ubuntu 22.04；每个服务独立 Dockerfile

## 目录结构

```text
smart-library-system/
├─ backend/                 Spring Boot 后端
│  ├─ src/main/java/com/xian/library/
│  │  ├─ controller/        REST 接口
│  │  ├─ service/           业务逻辑（借还事务、开放判定、智能查询）
│  │  ├─ mapper/            MyBatis-Plus 数据访问
│  │  ├─ entity/ dto/ vo/   数据模型
│  │  ├─ security/          JWT、拦截器、角色校验
│  │  └─ config/            缓存、跨域、分页配置
│  ├─ src/main/resources/
│  │  ├─ application.yml    配置（环境变量优先）
│  │  └─ mapper/*.xml       关联查询 SQL
│  └─ Dockerfile            Maven 构建 + Java 21 JRE 运行
├─ frontend/                Vue 3 前端
│  ├─ Dockerfile            Node 编译 + Nginx 托管/代理
│  ├─ package-lock.json     npm ci 依赖锁
│  ├─ src/views/            读者端与管理端页面
│  ├─ src/components/       卡片、楼层图、图标等组件
│  ├─ src/api/              Axios 接口封装
│  ├─ src/assets/main.css   主题变量与通用样式
│  └─ public/maps/          楼层 SVG 底图
├─ sql/
│  ├─ Dockerfile            MySQL 8.4 初始化镜像
│  └─ init.sql              建库、建表、索引与演示数据
├─ deploy/
│  ├─ nginx.conf            Nginx 全量配置（含 events 与 http）
│  └─ redis/Dockerfile      可选缓存镜像
├─ docs/                    接口、数据字典、部署、楼层图与验收清单
├─ docker-compose.yml       默认 MySQL + 后端 + Nginx；Redis 通过 cache profile 可选
├─ .env / .env.example      环境变量
└─ README.md
```

## 快速开始（Docker Compose）

> 需要 Docker 24+ 与 Docker Compose v2。`sql/init.sql` 已打入 MySQL 镜像，首次启动自动建库并写入演示数据；MySQL 数据卷与 Nginx 日志卷由 Compose 自动创建并复用，部署时无需手工挂载宿主机目录。

```bash
cd smart-library-system

# 1. 准备环境变量（仓库已附 .env，可按需修改密码）
cp .env.example .env

# 2. 构建并启动（默认 mysql + app + nginx）
docker compose up -d --build

# 3. 查看状态与健康检查
docker compose ps
curl http://localhost/api/health
```

打开浏览器访问 `http://localhost` 即可。若 80 端口被占用，可在 `.env` 中修改 `WEB_PORT` 后重新启动。

需要体验 Redis 缓存时，把 `.env` 中的 `CACHE_ENABLED` 改为 `true`，然后使用 cache profile 启动：

```bash
docker compose --profile cache up -d --build
# 关闭缓存并回到默认三服务
docker compose --profile cache stop redis
# 记得把 CACHE_ENABLED 改回 false
```

### 演示账号

| 身份 | 账号 | 密码 |
| --- | --- | --- |
| 读者 | `R1001` | `123456` |
| 读者 | `R1002` | `123456` |
| 馆员 | `L2001` | `123456` |
| 馆员 | `L2002` | `123456` |

### 常用运维命令

```bash
docker compose logs -f app                                         # 后端日志
docker compose exec nginx tail -f /var/log/library-nginx/access.log   # Nginx 访问日志
docker compose exec nginx tail -f /var/log/library-nginx/error.log    # Nginx 错误日志
docker compose exec nginx nginx -t                                 # 检查 Nginx 配置
docker compose restart app                                         # 重启后端
docker compose down                                                # 停止容器（保留命名卷）
docker compose down -v                                             # 停止并删除命名卷（会清空数据库）
docker volume ls                                                   # 查看 smart-library-system_mysql_data / nginx_logs
```

> `init.sql` 修改后需要执行 `docker compose build mysql` 重建数据库镜像；已有数据卷不会重复初始化，结构变更请另写增量 SQL。

## 本地开发

### 后端

```bash
# 先在本地 MySQL 8.x 执行 sql/init.sql（Compose 中的 mysql 默认不向宿主机暴露端口）
cd backend
mvn spring-boot:run
```

默认连接 `localhost:3306/library`，可通过环境变量覆盖：

```bash
DB_HOST=localhost DB_PORT=3306 DB_NAME=library \
DB_USER=library DB_PASSWORD=Library@2026 \
mvn spring-boot:run
```

### 前端

```bash
cd frontend
npm install
npm run dev
```

开发服务器运行在 `http://localhost:5173`，通过 Vite 代理把 `/api` 转发到 `http://localhost:8080`。

## 验收演示路径

1. **图书管理**：馆员登录 `L2001` → 图书管理 → 新增或编辑书目 → 返回读者端图书目录检索，确认列表与详情同步。
2. **借还事务**：馆员进入借还工作台 → 输入 `R1001` 与可借条码（如 `BC0001`）→ 借出成功 → 读者端“我的借阅”出现记录 → 工作台点击归还 → 副本恢复可借。
3. **馆内活动**：馆员发布活动并选择楼层区域 → 读者端活动日历出现新活动 → 点击“在导览中查看”定位到对应区域。
4. **开放判定**：馆员在空间维护临时关闭某区域 → 读者端楼层导览立即显示“已关闭”；重新开放后恢复。
5. **智能查询**：在智能咨询分别提问“二层有可以外借的 Java 书吗？”“哪里有打印机？”“最近有什么活动？”。

## 接口约定

- 统一前缀 `/api`，响应体固定为 `{ "code": 0, "msg": "ok", "data": ... }`，`code=0` 表示成功。
- 受保护接口通过 `Authorization: Bearer <token>` 传递 JWT。
- 馆员接口在后端独立校验角色，前端路由守卫仅作为体验层限制。
- 借出使用条件更新抢占副本，归还使用 `returned_at IS NULL` 幂等更新，详见 [接口文档](docs/api.md)。

## 文档

- [接口文档](docs/api.md)
- [数据库字典](docs/data-dictionary.md)
- [部署与运维（Ubuntu 22.04）](docs/deploy.md)
- [Railway 云端部署](docs/railway.md)
- [部署验收清单与分工表](docs/acceptance.md)
- [楼层图与坐标说明](docs/floor-map.md)

## 设计要点

- **借还一致性**：`book_copy` 的状态更新带 `status = 'AVAILABLE'` 条件，只有更新成功才写入 `loan`，同一副本被并发借出时只会成功一次；归还通过条件更新保证重复请求幂等。
- **开放范围判定**：按当前星期与时间匹配 `area_open_rule`，结合读者 / 馆员身份返回 `OPEN / RESTRICTED / CLOSED`，并给出可读原因。
- **智能查询**：从自然语言中提取楼层、主题与意图，调用同一套只读 Service；无法识别时提示补充条件，不编造库存或开放时间。
- **缓存降级**：`CACHE_ENABLED=false` 时完全不访问 Redis；开启后缓存异常会自动回源 MySQL，不影响主流程。

---

课程设计演示项目 · 智慧图书馆管理与馆内导览系统
