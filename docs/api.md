# 接口文档

- 基础地址：`http://<host>/api`
- 认证方式：登录后携带 `Authorization: Bearer <token>`
- 统一响应：`{ "code": 0, "msg": "ok", "data": ... }`
- `code=0` 表示成功；业务异常返回非 0 的 `code` 与中文 `msg`；未登录 / 无权限由拦截器返回 HTTP `401 / 403`
- 需要馆员权限的接口标注为 **馆员**，后端通过 `@RequireRole` 独立校验

## 错误码

| code | HTTP | 含义 |
| --- | --- | --- |
| 0 | 200 | 成功 |
| 400 | 200 | 参数校验失败或业务规则不满足 |
| 401 | 401 | 未登录 / token 过期 |
| 403 | 403 | 角色无权限 |
| 404 | 200 | 资源不存在 |
| 409 | 200 | 冲突，例如条码已存在、副本已被借出 |
| 500 | 200 | 服务器内部错误 |

---

## 1. 认证

### POST /auth/login

公开接口。读者与馆员共用登录入口。

请求体：

```json
{ "readerNo": "R1001", "password": "123456" }
```

响应 `data`（LoginVO）：

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "userId": 1,
  "readerNo": "R1001",
  "name": "张小明",
  "role": "READER"
}
```

### GET /auth/me

返回当前登录用户信息，`token` 为 `null`。

```json
{
  "token": null,
  "userId": 1,
  "readerNo": "R1001",
  "name": "张小明",
  "role": "READER"
}
```

---

## 2. 图书与副本

### GET /books

图书分页检索。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| keyword | string | 否 | 匹配书名、作者、ISBN |
| author | string | 否 | 作者模糊匹配 |
| isbn | string | 否 | ISBN 模糊匹配 |
| page | number | 否 | 默认 1 |
| size | number | 否 | 默认 10，最大 100 |

响应 `data` 为分页对象：

```json
{
  "records": [
    {
      "id": 1,
      "isbn": "9787111213826",
      "title": "Java 编程思想",
      "author": "Bruce Eckel",
      "category": "计算机",
      "publisher": "机械工业出版社",
      "publishYear": 2007,
      "summary": "从面向对象思想出发系统讲解 Java……",
      "totalCopies": 2,
      "availableCopies": 1,
      "copies": []
    }
  ],
  "total": 12,
  "size": 10,
  "current": 1,
  "pages": 2
}
```

> 列表中的 `copies` 为空数组；详情接口会返回完整副本。

### GET /books/{id}

返回单个书目（BookVO），包含完整 `copies` 列表与统计。

### GET /books/{id}/copies

返回副本列表（CopyVO）：

```json
[
  {
    "id": 1,
    "barcode": "BC0001",
    "status": "AVAILABLE",
    "shelfId": 1,
    "shelfCode": "A01",
    "areaId": 2,
    "areaName": "综合阅览区",
    "floorId": 1,
    "floorName": "一层",
    "x": 0.34,
    "y": 0.4
  }
]
```

副本状态：`AVAILABLE` 可借 / `BORROWED` 已借出 / `MAINTENANCE` 维护中。

### POST /books **馆员**

请求体（BookSaveRequest）：

```json
{
  "isbn": "9787111213826",
  "title": "Java 编程思想",
  "author": "Bruce Eckel",
  "category": "计算机",
  "publisher": "机械工业出版社",
  "publishYear": 2007,
  "summary": "内容简介"
}
```

`isbn`、`title`、`author` 必填。

### PUT /books/{id} **馆员**

请求体同 `POST /books`，返回更新后的 BookVO。

### POST /copies **馆员**

登记实体副本（CopySaveRequest）：

```json
{
  "bookId": 1,
  "barcode": "BC0101",
  "shelfId": 1,
  "status": "AVAILABLE"
}
```

`bookId`、`barcode` 必填；`barcode` 全局唯一，重复返回 `409`。

### PUT /copies/{id} **馆员**

```json
{ "barcode": "BC0101", "shelfId": 2, "status": "MAINTENANCE" }
```

字段均可选，只更新传入项。

---

## 3. 借阅

### GET /me/loans

当前登录读者的全部借阅记录，按借阅 ID 倒序。

### GET /loans **馆员**

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| activeOnly | boolean | `true` 仅返回未归还记录，默认 `false` |

LoanVO 示例：

```json
{
  "id": 1,
  "readerId": 1,
  "readerNo": "R1001",
  "readerName": "张小明",
  "copyId": 5,
  "barcode": "BC0005",
  "bookId": 4,
  "bookTitle": "三体",
  "borrowedAt": "2026-12-03T10:00:00",
  "dueAt": "2027-01-02T10:00:00",
  "returnedAt": null,
  "overdue": false,
  "status": "ON_LOAN"
}
```

状态：`ON_LOAN` 在借 / `OVERDUE` 逾期 / `RETURNED` 已归还。

### POST /loans **馆员**

办理借出（LoanCreateRequest）：

```json
{ "readerNo": "R1001", "barcode": "BC0001", "days": 30 }
```

- `readerNo`、`barcode` 必填，`days` 可选（1~90，默认取 `LOAN_DAYS`）
- 内部事务：先用 `UPDATE book_copy SET status='BORROWED' WHERE id=? AND status='AVAILABLE'` 抢占副本，更新成功后才插入借阅记录
- 副本已借出或维护中返回 `409`

### POST /loans/{id}/return **馆员**

归还。使用 `returned_at IS NULL` 条件更新，重复调用返回同一结果，不会重复恢复库存。

---

## 4. 楼层导览与场所

### GET /floors

返回楼层列表（FloorVO）：

```json
[
  { "id": 1, "name": "一层", "mapPath": "/maps/floor-1.svg" },
  { "id": 2, "name": "二层", "mapPath": "/maps/floor-2.svg" }
]
```

### GET /floors/{id}/guide

返回楼层导览（FloorGuideVO）：楼层信息 + 区域列表。每个区域包含：

- `openState`：`OPEN` 开放 / `RESTRICTED` 限馆员 / `CLOSED` 关闭
- `openReason`：可读的判定原因
- `rules`：开放规则
- `shelves`：书架点位
- `facilities`：设施点位

```json
{
  "floor": { "id": 1, "name": "一层", "mapPath": "/maps/floor-1.svg" },
  "areas": [
    {
      "id": 2,
      "floorId": 1,
      "name": "综合阅览区",
      "kind": "READING_ROOM",
      "polygon": "[[0.28,0.32],[0.62,0.32],[0.62,0.82],[0.28,0.82]]",
      "openState": "OPEN",
      "openReason": "开放时段 08:00 - 21:30",
      "status": "OPEN",
      "rules": [
        { "id": 2, "weekday": 0, "startTime": "08:00:00", "endTime": "21:30:00", "accessRole": "ALL" }
      ],
      "shelves": [{ "id": 1, "areaId": 2, "code": "A01", "x": 0.34, "y": 0.4 }],
      "facilities": [
        {
          "id": 3,
          "areaId": 2,
          "name": "饮水机",
          "type": "WATER",
          "x": 0.48,
          "y": 0.38,
          "status": "AVAILABLE"
        }
      ]
    }
  ]
}
```

> 开启缓存时，同一楼层与角色的导览结果缓存 10 分钟；修改区域后会主动失效。

### GET /places

场所与设施搜索。

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| keyword | string | 匹配名称、类型、类型中文名，如“打印”“自习” |
| floorId | number | 可选，限定楼层 |

返回 `PlaceVO` 列表，`type` 为 `AREA` 或 `FACILITY`。

### GET /areas

返回所有区域（`PlaceVO` 中 `type=AREA`），用于活动场地下拉框。

### PUT /areas/{id} **馆员**

维护区域（AreaUpdateRequest），字段均可选：

```json
{
  "name": "静音自习区",
  "kind": "READING_ROOM",
  "status": "CLOSED",
  "polygon": "[[0.62,0.46],[0.82,0.46],[0.82,0.80],[0.62,0.80]]"
}
```

`kind` 取值：`READING_ROOM / SEMINAR / SERVICE / PRINT / EXHIBITION / CORRIDOR`
`status` 取值：`OPEN / CLOSED`
`polygon` 为 0~1 相对坐标的 JSON 数组，格式见 [楼层图说明](floor-map.md)。

---

## 5. 馆内活动

### GET /events

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| from | date | 开始日期（含），格式 `YYYY-MM-DD` |
| to | date | 结束日期（含） |
| areaId | number | 举办区域 |
| keyword | string | 匹配标题或简介 |

按开始时间升序返回 EventVO 列表：

```json
[
  {
    "id": 2,
    "areaId": 4,
    "areaName": "研讨室 A",
    "floorId": 1,
    "floorName": "一层",
    "title": "编程入门讲座：从第一行代码开始",
    "description": "面向零基础读者的编程启蒙讲座……",
    "startsAt": "2026-12-12T14:00:00",
    "endsAt": "2026-12-12T16:00:00",
    "status": "PUBLISHED"
  }
]
```

状态：`PUBLISHED` 已发布 / `DRAFT` 筹备中 / `CANCELLED` 已取消。

### GET /events/{id}

返回单个活动，不存在时 `404`。

### POST /events **馆员**

请求体（EventSaveRequest）：

```json
{
  "areaId": 4,
  "title": "编程入门讲座",
  "description": "活动简介",
  "startsAt": "2026-12-12T14:00",
  "endsAt": "2026-12-12T16:00",
  "status": "PUBLISHED"
}
```

`areaId`、`title`、`startsAt`、`endsAt` 必填，结束时间必须晚于开始时间。

### PUT /events/{id} **馆员**

请求体同 `POST /events`。

---

## 6. 智能咨询

### POST /assistant/query

请求体：

```json
{ "text": "二层有可以外借的 Java 书吗？" }
```

响应（AssistantVO）：

```json
{
  "type": "BOOK",
  "answer": "为你找到 1 本与“Java”相关的图书，共有 1 本可借副本。点击书目可以查看条码、书架和楼层位置。",
  "books": [ ... ],
  "places": [],
  "events": [],
  "links": [
    { "label": "查看楼层导览", "path": "/guide?floor=2" }
  ]
}
```

- `type`：`BOOK / PLACE / EVENT`
- 根据关键词识别“活动 / 场所 / 图书”意图，并提取楼层（支持“二楼”“2层”“F2”）
- 无法识别时返回提示，不编造库存或开放时间

---

## 7. 健康检查

### GET /health

公开接口，用于部署验证。数据库可用返回 HTTP 200：

```json
{
  "code": 0,
  "msg": "ok",
  "data": { "time": "2026-12-11T10:00:00", "status": "UP", "db": "UP" }
}
```

数据库不可用返回 HTTP 503 与 `code=503`，响应中不包含账号、密码或连接串。
