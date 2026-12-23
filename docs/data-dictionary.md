# 数据库字典

- 数据库：`library`
- 字符集：`utf8mb4` / `utf8mb4_unicode_ci`
- 引擎：InnoDB
- 时区：`Asia/Shanghai`（`+08:00`）
- 初始化脚本：[`sql/init.sql`](../sql/init.sql)

## 实体关系

```text
floor 1 ── n area 1 ── n area_open_rule
                │
                ├── n shelf 1 ── n book_copy n ── 1 book
                │
                ├── n facility
                │
                └── n library_event

library_user 1 ── n loan n ── 1 book_copy
```

---

## 1. floor 楼层

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | PK, AUTO_INCREMENT | 楼层 ID |
| name | VARCHAR(64) | NOT NULL | 楼层名称，如“一层” |
| map_path | VARCHAR(255) | NOT NULL | 前端 SVG 底图路径 |

## 2. area 区域

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | PK | 区域 ID |
| floor_id | BIGINT | FK → floor.id | 所属楼层 |
| name | VARCHAR(100) | NOT NULL | 区域名称 |
| kind | VARCHAR(32) | NOT NULL | `READING_ROOM` / `SEMINAR` / `SERVICE` / `PRINT` / `EXHIBITION` / `CORRIDOR` |
| polygon | TEXT | NULL | 多边形顶点 JSON，`[[x,y],...]`，0~1 相对坐标 |
| status | VARCHAR(16) | NOT NULL, 默认 `OPEN` | `OPEN` / `CLOSED`，`CLOSED` 优先于开放规则 |

索引：`idx_area_floor(floor_id)`

## 3. area_open_rule 区域开放规则

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | PK | 规则 ID |
| area_id | BIGINT | FK → area.id | 所属区域 |
| weekday | TINYINT | NOT NULL | `1`=周一 … `7`=周日，`0`=每天 |
| start_time | TIME | NOT NULL | 开始时间 |
| end_time | TIME | NOT NULL | 结束时间，可跨午夜（`end < start`） |
| access_role | VARCHAR(16) | NOT NULL, 默认 `ALL` | `ALL` / `READER` / `LIBRARIAN` |

索引：`idx_rule_area(area_id)`

> 判定逻辑：区域 `CLOSED` 直接返回关闭；否则按当前星期与时间匹配规则；馆员可进入任意角色规则，读者遇到仅馆员规则时返回 `RESTRICTED`。

## 4. shelf 书架

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | PK | 书架 ID |
| area_id | BIGINT | FK → area.id | 所属区域 |
| code | VARCHAR(32) | NOT NULL | 书架编号，如 `A01` |
| x | DOUBLE | NOT NULL, 默认 0 | 相对 X 坐标（0~1） |
| y | DOUBLE | NOT NULL, 默认 0 | 相对 Y 坐标（0~1） |

索引：`idx_shelf_area(area_id)`

## 5. facility 设施

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | PK | 设施 ID |
| area_id | BIGINT | FK → area.id | 所属区域 |
| name | VARCHAR(100) | NOT NULL | 设施名称 |
| type | VARCHAR(32) | NOT NULL | `PRINTER` / `WATER` / `SERVICE` / `POWER` / `SELF_SERVICE` |
| x | DOUBLE | NOT NULL, 默认 0 | 相对 X 坐标 |
| y | DOUBLE | NOT NULL, 默认 0 | 相对 Y 坐标 |
| status | VARCHAR(16) | NOT NULL, 默认 `AVAILABLE` | `AVAILABLE` / `MAINTENANCE` |

索引：`idx_facility_area(area_id)`

## 6. library_user 用户

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | PK | 用户 ID |
| reader_no | VARCHAR(32) | NOT NULL, UNIQUE | 读者号 / 馆员号（登录名） |
| name | VARCHAR(64) | NOT NULL | 姓名 |
| password_hash | VARCHAR(100) | NOT NULL | BCrypt 密码哈希 |
| role | VARCHAR(16) | NOT NULL | `READER` / `LIBRARIAN` |
| created_at | DATETIME | NOT NULL, 默认当前时间 | 创建时间 |

唯一索引：`uk_user_reader_no(reader_no)`

> 演示账号密码均为 `123456`，脚本中存放的是 BCrypt 哈希，不保存明文。

## 7. book 书目

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | PK | 书目 ID |
| isbn | VARCHAR(20) | NOT NULL | ISBN |
| title | VARCHAR(200) | NOT NULL | 书名 |
| author | VARCHAR(100) | NOT NULL | 作者 |
| category | VARCHAR(64) | NULL | 分类 |
| publisher | VARCHAR(100) | NULL | 出版社 |
| publish_year | INT | NULL | 出版年份 |
| summary | VARCHAR(1000) | NULL | 内容简介 |
| created_at | DATETIME | NOT NULL, 默认当前时间 | 创建时间 |
| updated_at | DATETIME | NOT NULL, 自动更新 | 更新时间 |

索引：`idx_book_title(title)`、`idx_book_author(author)`、`idx_book_isbn(isbn)`

## 8. book_copy 馆藏副本

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | PK | 副本 ID |
| book_id | BIGINT | FK → book.id | 所属书目 |
| barcode | VARCHAR(32) | NOT NULL, UNIQUE | 图书条码 |
| shelf_id | BIGINT | FK → shelf.id, NULL | 所在书架，允许未上架 |
| status | VARCHAR(16) | NOT NULL, 默认 `AVAILABLE` | `AVAILABLE` / `BORROWED` / `MAINTENANCE` |

唯一索引：`uk_copy_barcode(barcode)`
普通索引：`idx_copy_book(book_id)`、`idx_copy_shelf(shelf_id)`

> 借出时以 `status='AVAILABLE'` 作为条件更新，是并发控制的关键。

## 9. loan 借阅记录

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | PK | 借阅 ID |
| reader_id | BIGINT | FK → library_user.id | 借阅人 |
| copy_id | BIGINT | FK → book_copy.id | 副本 |
| borrowed_at | DATETIME | NOT NULL | 借出时间 |
| due_at | DATETIME | NOT NULL | 应还时间 |
| returned_at | DATETIME | NULL | 归还时间，`NULL` 表示未归还 |

索引：`idx_loan_reader(reader_id, returned_at)`、`idx_loan_copy(copy_id, returned_at)`

> 每次借还保留历史记录；`status`、`overdue` 由服务层按 `returned_at` 与 `due_at` 实时计算，不落库。

## 10. library_event 馆内活动

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | PK | 活动 ID |
| area_id | BIGINT | FK → area.id | 举办区域 |
| title | VARCHAR(200) | NOT NULL | 活动标题 |
| description | VARCHAR(1000) | NULL | 活动简介 |
| starts_at | DATETIME | NOT NULL | 开始时间 |
| ends_at | DATETIME | NOT NULL | 结束时间 |
| status | VARCHAR(16) | NOT NULL, 默认 `PUBLISHED` | `PUBLISHED` / `DRAFT` / `CANCELLED` |

索引：`idx_event_area(area_id)`、`idx_event_start(starts_at)`

---

## 演示数据规模

| 表 | 数量 |
| --- | --- |
| floor | 2 |
| area | 8 |
| area_open_rule | 12 |
| shelf | 12 |
| facility | 11 |
| library_user | 4（2 读者 + 2 馆员） |
| book | 12 |
| book_copy | 16 |
| loan | 4（2 在借 + 2 历史） |
| library_event | 6 |

活动时间基于 `CURDATE()` 相对生成，部署后不会立即过期。
