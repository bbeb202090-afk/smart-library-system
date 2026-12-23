-- ============================================================
-- 智慧图书馆管理与馆内导览系统 - 数据库初始化脚本
-- 适用：MySQL 8.x，空卷首次启动时由官方镜像自动执行
-- 字符集：utf8mb4；时区：Asia/Shanghai (+08:00)
-- 演示账号密码均为 123456
-- ============================================================

CREATE DATABASE IF NOT EXISTS library
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE library;

SET NAMES utf8mb4;
SET time_zone = '+08:00';

-- 楼层：底图与标注共用 0~1 相对坐标
CREATE TABLE floor (
    id       BIGINT       NOT NULL AUTO_INCREMENT,
    name     VARCHAR(64)  NOT NULL,
    map_path VARCHAR(255) NOT NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 区域：阅览室、研讨室、服务台等，归属一个楼层
CREATE TABLE area (
    id       BIGINT       NOT NULL AUTO_INCREMENT,
    floor_id BIGINT       NOT NULL,
    name     VARCHAR(100) NOT NULL,
    kind     VARCHAR(32)  NOT NULL,
    polygon  TEXT         NULL COMMENT 'JSON 数组 [[x,y],...]，0~1 相对坐标',
    status   VARCHAR(16)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN / CLOSED',
    PRIMARY KEY (id),
    KEY idx_area_floor (floor_id),
    CONSTRAINT fk_area_floor FOREIGN KEY (floor_id) REFERENCES floor (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 开放规则：一天可配置多段，weekday=0 表示每天
CREATE TABLE area_open_rule (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    area_id     BIGINT      NOT NULL,
    weekday     TINYINT     NOT NULL COMMENT '1=周一 ... 7=周日；0=每天',
    start_time  TIME        NOT NULL,
    end_time    TIME        NOT NULL,
    access_role VARCHAR(16) NOT NULL DEFAULT 'ALL' COMMENT 'ALL / READER / LIBRARIAN',
    PRIMARY KEY (id),
    KEY idx_rule_area (area_id),
    CONSTRAINT fk_rule_area FOREIGN KEY (area_id) REFERENCES area (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 书架：点位使用 0~1 相对坐标
CREATE TABLE shelf (
    id      BIGINT      NOT NULL AUTO_INCREMENT,
    area_id BIGINT      NOT NULL,
    code    VARCHAR(32) NOT NULL,
    x       DOUBLE      NOT NULL DEFAULT 0,
    y       DOUBLE      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_shelf_area (area_id),
    CONSTRAINT fk_shelf_area FOREIGN KEY (area_id) REFERENCES area (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 设施：打印机、饮水机、服务台等点位
CREATE TABLE facility (
    id      BIGINT       NOT NULL AUTO_INCREMENT,
    area_id BIGINT       NOT NULL,
    name    VARCHAR(100) NOT NULL,
    type    VARCHAR(32)  NOT NULL,
    x       DOUBLE       NOT NULL DEFAULT 0,
    y       DOUBLE       NOT NULL DEFAULT 0,
    status  VARCHAR(16)  NOT NULL DEFAULT 'AVAILABLE' COMMENT 'AVAILABLE / MAINTENANCE',
    PRIMARY KEY (id),
    KEY idx_facility_area (area_id),
    CONSTRAINT fk_facility_area FOREIGN KEY (area_id) REFERENCES area (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 用户：读者与馆员共用一张表，role 区分身份
CREATE TABLE library_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    reader_no     VARCHAR(32)  NOT NULL,
    name          VARCHAR(64)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(16)  NOT NULL COMMENT 'READER / LIBRARIAN',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_reader_no (reader_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 书目：一条记录描述一种书目版本
CREATE TABLE book (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    isbn         VARCHAR(20)   NOT NULL,
    title        VARCHAR(200)  NOT NULL,
    author       VARCHAR(100)  NOT NULL,
    category     VARCHAR(64)   NULL,
    publisher    VARCHAR(100)  NULL,
    publish_year INT           NULL,
    summary      VARCHAR(1000) NULL,
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_book_title (title),
    KEY idx_book_author (author),
    KEY idx_book_isbn (isbn)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 副本：每本实体书独立借还，条码唯一
CREATE TABLE book_copy (
    id       BIGINT      NOT NULL AUTO_INCREMENT,
    book_id  BIGINT      NOT NULL,
    barcode  VARCHAR(32) NOT NULL,
    shelf_id BIGINT      NULL,
    status   VARCHAR(16) NOT NULL DEFAULT 'AVAILABLE' COMMENT 'AVAILABLE / BORROWED / MAINTENANCE',
    PRIMARY KEY (id),
    UNIQUE KEY uk_copy_barcode (barcode),
    KEY idx_copy_book (book_id),
    KEY idx_copy_shelf (shelf_id),
    CONSTRAINT fk_copy_book FOREIGN KEY (book_id) REFERENCES book (id),
    CONSTRAINT fk_copy_shelf FOREIGN KEY (shelf_id) REFERENCES shelf (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 借阅：保留每一次借还历史
CREATE TABLE loan (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    reader_id   BIGINT   NOT NULL,
    copy_id     BIGINT   NOT NULL,
    borrowed_at DATETIME NOT NULL,
    due_at      DATETIME NOT NULL,
    returned_at DATETIME NULL,
    PRIMARY KEY (id),
    KEY idx_loan_reader (reader_id, returned_at),
    KEY idx_loan_copy (copy_id, returned_at),
    CONSTRAINT fk_loan_reader FOREIGN KEY (reader_id) REFERENCES library_user (id),
    CONSTRAINT fk_loan_copy FOREIGN KEY (copy_id) REFERENCES book_copy (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 馆内活动：一项活动关联一个举办区域
CREATE TABLE library_event (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    area_id     BIGINT        NOT NULL,
    title       VARCHAR(200)  NOT NULL,
    description VARCHAR(1000) NULL,
    starts_at   DATETIME      NOT NULL,
    ends_at     DATETIME      NOT NULL,
    status      VARCHAR(16)   NOT NULL DEFAULT 'PUBLISHED' COMMENT 'PUBLISHED / DRAFT / CANCELLED',
    PRIMARY KEY (id),
    KEY idx_event_area (area_id),
    KEY idx_event_start (starts_at),
    CONSTRAINT fk_event_area FOREIGN KEY (area_id) REFERENCES area (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ============================================================
-- 演示数据
-- ============================================================

INSERT INTO floor (id, name, map_path) VALUES
    (1, '一层', '/maps/floor-1.svg'),
    (2, '二层', '/maps/floor-2.svg');

INSERT INTO area (id, floor_id, name, kind, polygon, status) VALUES
    (1, 1, '总服务台', 'SERVICE', '[[0.06,0.62],[0.24,0.62],[0.24,0.82],[0.06,0.82]]', 'OPEN'),
    (2, 1, '综合阅览区', 'READING_ROOM', '[[0.28,0.32],[0.62,0.32],[0.62,0.82],[0.28,0.82]]', 'OPEN'),
    (3, 1, '打印复印区', 'PRINT', '[[0.66,0.52],[0.80,0.52],[0.80,0.70],[0.66,0.70]]', 'OPEN'),
    (4, 1, '研讨室 A', 'SEMINAR', '[[0.68,0.16],[0.90,0.16],[0.90,0.40],[0.68,0.40]]', 'OPEN'),
    (5, 2, '文学阅览区', 'READING_ROOM', '[[0.06,0.30],[0.30,0.30],[0.30,0.80],[0.06,0.80]]', 'OPEN'),
    (6, 2, '科技阅览区', 'READING_ROOM', '[[0.34,0.30],[0.58,0.30],[0.58,0.80],[0.34,0.80]]', 'OPEN'),
    (7, 2, '静音自习区', 'READING_ROOM', '[[0.62,0.46],[0.82,0.46],[0.82,0.80],[0.62,0.80]]', 'OPEN'),
    (8, 2, '展览厅', 'EXHIBITION', '[[0.62,0.14],[0.92,0.14],[0.92,0.40],[0.62,0.40]]', 'OPEN');

INSERT INTO area_open_rule (area_id, weekday, start_time, end_time, access_role) VALUES
    (1, 0, '08:00:00', '21:00:00', 'ALL'),
    (2, 0, '08:00:00', '21:30:00', 'ALL'),
    (3, 0, '09:00:00', '20:00:00', 'ALL'),
    (4, 1, '09:00:00', '18:00:00', 'LIBRARIAN'),
    (4, 2, '09:00:00', '18:00:00', 'LIBRARIAN'),
    (4, 3, '09:00:00', '18:00:00', 'LIBRARIAN'),
    (4, 4, '09:00:00', '18:00:00', 'LIBRARIAN'),
    (4, 5, '09:00:00', '18:00:00', 'LIBRARIAN'),
    (5, 0, '08:00:00', '21:30:00', 'ALL'),
    (6, 0, '08:00:00', '21:30:00', 'ALL'),
    (7, 0, '07:30:00', '22:00:00', 'ALL'),
    (8, 0, '09:00:00', '17:00:00', 'ALL');

INSERT INTO shelf (id, area_id, code, x, y) VALUES
    (1, 2, 'A01', 0.34, 0.40),
    (2, 2, 'A02', 0.34, 0.54),
    (3, 2, 'A03', 0.34, 0.68),
    (4, 5, 'B01', 0.10, 0.42),
    (5, 5, 'B02', 0.10, 0.56),
    (6, 5, 'B03', 0.10, 0.70),
    (7, 6, 'C01', 0.38, 0.42),
    (8, 6, 'C02', 0.38, 0.56),
    (9, 6, 'C03', 0.38, 0.70),
    (10, 7, 'D01', 0.66, 0.58),
    (11, 7, 'D02', 0.66, 0.72),
    (12, 8, 'E01', 0.70, 0.22);

INSERT INTO facility (id, area_id, name, type, x, y, status) VALUES
    (1, 1, '总服务台', 'SERVICE', 0.10, 0.78, 'AVAILABLE'),
    (2, 1, '自助借还机', 'SELF_SERVICE', 0.20, 0.78, 'AVAILABLE'),
    (3, 2, '饮水机', 'WATER', 0.48, 0.38, 'AVAILABLE'),
    (4, 2, '电源插座', 'POWER', 0.55, 0.75, 'AVAILABLE'),
    (5, 3, '激光打印机', 'PRINTER', 0.69, 0.665, 'AVAILABLE'),
    (6, 3, '复印机', 'PRINTER', 0.77, 0.665, 'MAINTENANCE'),
    (7, 5, '饮水机', 'WATER', 0.20, 0.35, 'AVAILABLE'),
    (8, 6, '激光打印机', 'PRINTER', 0.50, 0.35, 'AVAILABLE'),
    (9, 6, '电源插座', 'POWER', 0.52, 0.75, 'AVAILABLE'),
    (10, 7, '电源插座', 'POWER', 0.77, 0.50, 'AVAILABLE'),
    (11, 8, '自助导览屏', 'SELF_SERVICE', 0.85, 0.35, 'AVAILABLE');

-- 演示账号：R1001 / R1002 为读者，L2001 / L2002 为馆员，密码均为 123456
INSERT INTO library_user (id, reader_no, name, password_hash, role) VALUES
    (1, 'R1001', '张小明', '$2b$10$bFkCO/hAv3.B5fFZPOAAeugj3aBHVeQcXAC6X2j70EIaeYykloMV.', 'READER'),
    (2, 'R1002', '李小红', '$2b$10$bFkCO/hAv3.B5fFZPOAAeugj3aBHVeQcXAC6X2j70EIaeYykloMV.', 'READER'),
    (3, 'L2001', '王馆员', '$2b$10$bFkCO/hAv3.B5fFZPOAAeugj3aBHVeQcXAC6X2j70EIaeYykloMV.', 'LIBRARIAN'),
    (4, 'L2002', '赵馆员', '$2b$10$bFkCO/hAv3.B5fFZPOAAeugj3aBHVeQcXAC6X2j70EIaeYykloMV.', 'LIBRARIAN');

INSERT INTO book (id, isbn, title, author, category, publisher, publish_year, summary) VALUES
    (1, '9787111213826', 'Java 编程思想', 'Bruce Eckel', '计算机', '机械工业出版社', 2007, '从面向对象思想出发系统讲解 Java，是经典的 Java 入门与进阶读物。'),
    (2, '9787115546081', 'Java 核心技术 卷 I', 'Cay S. Horstmann', '计算机', '人民邮电出版社', 2021, '覆盖 Java 语言基础、集合、并发与常用 API，适合系统学习。'),
    (3, '9787020002207', '红楼梦', '曹雪芹', '文学', '人民文学出版社', 1996, '中国古典四大名著之一，描绘贾府兴衰与人物群像。'),
    (4, '9787536692930', '三体', '刘慈欣', '文学', '重庆出版社', 2008, '地球文明与三体文明相遇的科幻史诗，雨果奖获奖作品。'),
    (5, '9787115428028', '深入理解计算机系统', 'Randal E. Bryant', '计算机', '机械工业出版社', 2016, '从程序员视角理解计算机系统，连接硬件、操作系统与程序。'),
    (6, '9787111558422', '算法导论', 'Thomas H. Cormen', '计算机', '机械工业出版社', 2013, '算法领域的经典教材，系统介绍算法设计与分析方法。'),
    (7, '9787506365437', '活着', '余华', '文学', '作家出版社', 2012, '以福贵的一生写出普通人在时代中的坚韧与命运。'),
    (8, '9787544253994', '百年孤独', '加西亚·马尔克斯', '文学', '南海出版公司', 2011, '魔幻现实主义代表作，讲述布恩迪亚家族七代人的故事。'),
    (9, '9787530216781', '平凡的世界', '路遥', '文学', '北京十月文艺出版社', 2017, '以孙少安、孙少平兄弟为主线，展现普通人的奋斗与生活。'),
    (10, '9787508647357', '人类简史', '尤瓦尔·赫拉利', '历史', '中信出版社', 2014, '从认知革命到科技革命，重新梳理人类文明的发展脉络。'),
    (11, '9787111075752', '设计模式', 'Erich Gamma 等', '计算机', '机械工业出版社', 2000, '二十三种经典设计模式的奠基之作，软件工程必读。'),
    (12, '9787801656087', '明朝那些事儿', '当年明月', '历史', '中国海关出版社', 2009, '以通俗笔法讲述明朝三百年历史，兼具趣味与史实。');

INSERT INTO book_copy (id, book_id, barcode, shelf_id, status) VALUES
    (1, 1, 'BC0001', 1, 'AVAILABLE'),
    (2, 1, 'BC0002', 3, 'AVAILABLE'),
    (3, 2, 'BC0003', 2, 'BORROWED'),
    (4, 3, 'BC0004', 4, 'AVAILABLE'),
    (5, 4, 'BC0005', 5, 'BORROWED'),
    (6, 4, 'BC0006', 5, 'AVAILABLE'),
    (7, 5, 'BC0007', 7, 'AVAILABLE'),
    (8, 6, 'BC0008', 8, 'AVAILABLE'),
    (9, 7, 'BC0009', 6, 'AVAILABLE'),
    (10, 8, 'BC0010', 4, 'AVAILABLE'),
    (11, 9, 'BC0011', 5, 'AVAILABLE'),
    (12, 10, 'BC0012', 9, 'AVAILABLE'),
    (13, 11, 'BC0013', 9, 'AVAILABLE'),
    (14, 12, 'BC0014', 6, 'AVAILABLE'),
    (15, 1, 'BC0015', 10, 'AVAILABLE'),
    (16, 5, 'BC0016', 7, 'MAINTENANCE');

-- 借阅记录：loan 1、3 为未归还，loan 2、4 为历史记录
INSERT INTO loan (id, reader_id, copy_id, borrowed_at, due_at, returned_at) VALUES
    (1, 1, 5, DATE_SUB(NOW(), INTERVAL 8 DAY), DATE_ADD(NOW(), INTERVAL 22 DAY), NULL),
    (2, 1, 1, DATE_SUB(NOW(), INTERVAL 70 DAY), DATE_SUB(NOW(), INTERVAL 40 DAY), DATE_SUB(NOW(), INTERVAL 40 DAY)),
    (3, 2, 3, DATE_SUB(NOW(), INTERVAL 20 DAY), DATE_ADD(NOW(), INTERVAL 10 DAY), NULL),
    (4, 2, 7, DATE_SUB(NOW(), INTERVAL 100 DAY), DATE_SUB(NOW(), INTERVAL 70 DAY), DATE_SUB(NOW(), INTERVAL 75 DAY));

INSERT INTO library_event (id, area_id, title, description, starts_at, ends_at, status) VALUES
    (1, 8, '摄影展：城市与光', '用镜头记录城市日常与光影变化，展期十天，欢迎自由参观。',
     DATE_ADD(CURDATE(), INTERVAL 3 DAY) + INTERVAL 9 HOUR,
     DATE_ADD(CURDATE(), INTERVAL 10 DAY) + INTERVAL 17 HOUR, 'PUBLISHED'),
    (2, 4, '编程入门讲座：从第一行代码开始', '面向零基础读者的编程启蒙讲座，现场提供练习环境。',
     DATE_ADD(CURDATE(), INTERVAL 1 DAY) + INTERVAL 14 HOUR,
     DATE_ADD(CURDATE(), INTERVAL 1 DAY) + INTERVAL 16 HOUR, 'PUBLISHED'),
    (3, 5, '读书分享会：一起读《三体》', '围绕《三体》的宇宙观与人物选择展开自由讨论。',
     DATE_ADD(CURDATE(), INTERVAL 6 DAY) + INTERVAL 19 HOUR,
     DATE_ADD(CURDATE(), INTERVAL 6 DAY) + INTERVAL 20 HOUR + INTERVAL 30 MINUTE, 'PUBLISHED'),
    (4, 1, '图书馆志愿者培训', '介绍馆藏布局、借还流程与读者服务规范。',
     DATE_ADD(CURDATE(), INTERVAL 2 DAY) + INTERVAL 10 HOUR,
     DATE_ADD(CURDATE(), INTERVAL 2 DAY) + INTERVAL 11 HOUR + INTERVAL 30 MINUTE, 'PUBLISHED'),
    (5, 7, '考研自习互助会', '分享复习计划与资料整理方法，结识同楼层备考伙伴。',
     DATE_ADD(CURDATE(), INTERVAL 8 DAY) + INTERVAL 18 HOUR,
     DATE_ADD(CURDATE(), INTERVAL 8 DAY) + INTERVAL 20 HOUR, 'PUBLISHED'),
    (6, 8, '古籍修复成果展', '展示本学期古籍修复体验活动的成果，筹备中。',
     DATE_ADD(CURDATE(), INTERVAL 15 DAY) + INTERVAL 9 HOUR,
     DATE_ADD(CURDATE(), INTERVAL 20 DAY) + INTERVAL 17 HOUR, 'DRAFT');
