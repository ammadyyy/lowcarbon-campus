# 低碳校园资源循环流转桌面系统

> 2026 软件构造课程分组实验 · 迭代四最终交付（v1.0.0）
> Java 8 兼容 · Swing · SQLite · Maven · JUnit 5 · 106 个用例全绿

面向校园场景的闲置资源流转系统：学生**发布、检索、收藏、留言、流转、互评**，管理员维护分类与账号治理。
桌面程序形态，数据存本地 SQLite，双击 Jar 即可运行，无需部署服务器。

迭代四在迭代三的 Swing 界面上补齐了**数据统计与 CSV 导出**，并对代码做了一轮系统重构
（组合根 `ApplicationContext`、控制台命令模式、DAO 模板方法下沉、金额格式化统一），
用例从 82 个扩展到 106 个。

---

## 1. 快速开始

### 1.1 环境

| 项目 | 要求 | 本机验证环境 |
| --- | --- | --- |
| JDK | 8 及以上（源码 `release 8`，可在 8/11/17/21 运行） | JDK 21.0.10 与 JDK 1.8.0_212 均通过 |
| 构建工具 | Maven 3.6+ | Maven 3.9.9 |
| 数据库 | SQLite（`sqlite-jdbc` 内嵌，无需安装） | sqlite-jdbc 3.45.3.0 |
| 屏幕 | 1280×800 及以上（界面按 1200×780 设计） | Windows 11 |

### 1.2 从源码构建

```bash
cd lowcarbon-campus
mvn clean package          # 编译 + 106 个用例 + 打 fat jar，约 40 秒
```

产物：

- `target/lowcarbon-campus-1.0.0.jar` —— 含 SQLite 驱动的可执行 fat jar（13.9 MB）
- `target/surefire-reports/` —— 测试报告（每个类的 `Tests run / Failures / Errors`）

> 首次构建需联网下载依赖（sqlite-jdbc、slf4j、junit，约 15 MB）。只想跑测试用 `mvn test`。
> 仓库不提交 `target/`、`data/`、`exports/`，克隆后先构建再运行。

### 1.3 运行

```bash
java -jar target/lowcarbon-campus-1.0.0.jar            # 图形界面（默认）
java -jar target/lowcarbon-campus-1.0.0.jar demo       # 十一段业务演示（验收推荐）
java -jar target/lowcarbon-campus-1.0.0.jar console    # 控制台交互菜单（无图形环境兜底）
```

Windows 也可以直接双击 `run.bat`（内部就是上面第一条命令，找不到 jar 时会先提示构建）。

首次运行自动创建 `data/campus.db`、建表、写入 5 个分类与管理员账号。
`gui` 模式在无图形环境（`java.awt.headless=true`）时自动回退到控制台。

### 1.4 账号与编码

| 账号 | 口令 | 角色 | 用途 |
| --- | --- | --- | --- |
| `admin` | `admin123` | 管理员 | 分类维护、封禁解封、调整信用分、强制下架 |
| `demo_owner` | `demo1234` | 学生 | 演示脚本中的卖家 |
| `demo_buyer` | `demo1234` | 学生 | 演示脚本中的买家 |
| `demo_third` | `demo1234` | 学生 | 演示"其它申请被自动拒绝" |

口令以 PBKDF2 散列存储（120000 次迭代、随机盐、常量时间比较），不落明文。

控制台中文乱码时先 `chcp 65001`，或加参数：`java "-Dfile.encoding=UTF-8" -jar ... demo`。

---

## 2. 目录结构

```
lowcarbon-campus/
├── pom.xml                          Maven 配置（Java 8 / JUnit 5 / shade fat jar）
├── run.bat                          Windows 双击启动
├── README.md                        本文件
├── db/
│   ├── schema.sql                   建表脚本（8 张表 + 4 个索引 + 分类初始数据）
│   └── seed_data.sql                内置数据（管理员 + 分类，可重复执行）
├── docs/
│   ├── 课程设计报告.docx             最终报告（需求/设计/模式/重构/测试/部署）
│   ├── 迭代一与迭代二说明.docx        迭代一二的设计与实现
│   ├── 迭代三交接文档.docx            流转/评价/留言与界面交接
│   ├── 中期验收讲解稿.docx            8 分钟口播稿、演示脚本、答辩问答
│   ├── 测试报告.md                   106 个用例的分层、关键用例、缺陷记录
│   ├── 重构记录.md                   坏味道 → 手法 → 前后行数
│   ├── 小组工作记录.md                分工、提交记录、会议纪要
│   ├── 部署说明.md                   安装、运行、常见问题
│   ├── 答辩PPT.pptx                 答辩用幻灯片
│   ├── 演示视频脚本.md                分镜与口播稿
│   ├── screenshots/                 7 张界面截图（登录 + 主要页签）
│   ├── 运行结果-迭代四-*.txt          JDK 21 / JDK 8 的 demo 实际输出与日志
│   └── 作业要求原文.txt              作业说明（从 docx 提取，便于检索）
└── src/
    ├── main/java/com/campus/lowcarbon/
    │   ├── App.java                 入口（gui / console / demo）
    │   ├── ApplicationContext.java  组合根：8 个服务的装配
    │   ├── DemoRunner.java          十一段业务演示
    │   ├── config/AppConfig.java    配置读取（系统属性 > config.properties > 默认值）
    │   ├── common/                  异常体系、PBKDF2、校验器、金额格式化
    │   ├── domain/                  实体、值对象、两个状态机（Item/Exchange）
    │   ├── dao/ + dao/jdbc/         DAO 接口、查询对象、JDBC 实现、模板方法、工厂
    │   ├── service/                 业务服务 + 统计快照 + CSV 导出
    │   ├── ui/ + ui/panel/ + ui/model/  Swing 界面（9 个页签、表模型、事件总线）
    │   └── console/                 命令模式控制台（12 条命令）
    ├── main/resources/db/schema.sql 打包进 jar 的建表脚本
    └── test/java/com/campus/lowcarbon/
        ├── common/                 口令、校验器、金额、CSV 转义
        ├── domain/                 实体与状态机
        ├── service/                业务规则、统计口径、导出内容
        ├── dao/                    JDBC 测试 + 流转全链路集成测试（@TempDir 临时库）
        ├── ui/                     表模型测试（headless）
        ├── console/                命令注册表测试
        └── support/                TestContext + 内存 DAO 替身
```

---

## 3. 架构与设计

### 3.1 分层

```
App（装配 ApplicationContext）→ ui（Swing）/ console（命令模式）
        ↓ 只依赖 service
service（业务规则：账号、发布、状态机、权限、流转、评价、统计、导出）
        ↓ 只依赖 dao 接口
dao（接口 + ItemQuery + DaoFactory + 模板方法）/ dao.jdbc（JDBC 实现）
        ↓ 只依赖 domain + common
domain（不可变实体、值对象、枚举与状态机）
common（异常、口令、校验、金额）
```

依赖单向向下；`service` 与 `dao` 之间靠 8 个接口解耦，测试用内存替身替换实现，
因此业务规则测试不启动数据库。界面层只调 service，通过 `AppEventBus`（观察者）广播变更，
9 个页签互不直接引用。装配集中在 `ApplicationContext`，新增服务只改容器与 `App` 两处。

### 3.2 设计模式（作业要求"至少 3 种"，实际 7 种）

| 模式 | 落点 | 解决的问题 |
| --- | --- | --- |
| 单例 | `dao/Database.java`（双重检查锁 + `volatile`） | 全局唯一数据库门面，连接参数不散落 |
| 工厂 | `dao/DaoFactory` | 集中创建 8 个 DAO，测试可整体替换 |
| 模板方法 | `dao/BaseJdbcDao`（`withConnection`/`inTransaction`/`queryList`/`bind`） | JDBC 样板代码只写一次，DAO 平均少 30% 行数 |
| 策略 | `ItemSortStrategy` + `SortOrder` 枚举 | 排序可替换，ORDER BY 来自常量，杜绝拼接 |
| 建造者 | 8 个实体的 Builder + `ItemQuery`/`ItemDraft` | 多参数构造 + 不可变 + 构造期校验 |
| 观察者 | `ui/AppEventBus` + `AppEvent` | 面板解耦刷新，写操作后自动一致 |
| 命令 | `console/Command` + `Commands` 注册表 | 替换 247 行 if-else，新增命令只加一个类 |

### 3.3 防御性编程

- **实体不可变**：字段全 `final`，修改返回新对象（`withXxx` / `toBuilder`）。
- **构造期校验**：`Builder.build()` 校验标题长度、价格精度、信用分范围、用户名正则，非法对象创建不出来。
- **异常分层**：`BusinessException(code)` → `Validation/Duplicate/NotFound/Auth/Permission/Dao`，上层按类型提示。
- **双状态机**：`ItemStatus`（在架→下架/交易中；交易中→完成/在架；下架→在架；完成终态）与
  `ExchangeStatus`（待确认→交易中/已拒绝/已取消；交易中→完成/已取消）。
- **权限**：`Item.ensureOwnedBy/ensureEditableBy`、`ExchangeRecord.ensureOwner/ensureRequester`，
  管理员强制下架单独校验。
- **事务**：收藏"写关系 + 改计数"、流转"改状态 + 锁物品"在同一事务；失败回滚并把原因挂到原异常。
- **SQL 安全**：全部参数化；模糊查询转义 `% _ \` 并用 `ESCAPE '\'`；排序子句只来自枚举。
- **口令**：PBKDF2-HMAC-SHA256、120000 次迭代、16 字节随机盐、256 位摘要、`MessageDigest.isEqual`，
  登录失败统一提示，不泄露账号是否存在。
- **金额与时间**：金额用 `BigDecimal`，写入 `toPlainString()`、展示走 `Money.format`；
  时间统一 ISO-8601 文本，SQLite 可直接比较与 `strftime` 聚合。

### 3.4 数据库（8 张表）

| 表 | 用途 | 状态 |
| --- | --- | --- |
| `users` | 账号、PBKDF2 散列、角色、信用分、封禁 | ✅ 迭代二 |
| `categories` | 物品分类（管理员维护，5 条初始数据） | ✅ 迭代二 |
| `items` | 物品、价格、流转方式、成色、状态、标签、收藏数 | ✅ 迭代二 |
| `favorites` | 收藏关系（联合主键、级联删除） | ✅ 迭代二 |
| `exchange_records` | 流转：申请留言、五态机、完成时间 | ✅ 迭代三 |
| `reviews` | 评价：1~5 星、一单一评、驱动信用分 | ✅ 迭代三 |
| `item_messages` | 围绕物品的留言沟通 | ✅ 迭代三 |
| `operation_logs` | 操作审计 | 已建表，后续接入 |

约束与索引：用户名/分类名 `UNIQUE`；`role/status/trade_type/condition_level` 用 `CHECK`；
`price >= 0`、`credit_score BETWEEN 0 AND 100`、`score BETWEEN 1 AND 5`；
外键 `ON DELETE CASCADE`；`reviews(record_id, rater_id)` 唯一；
`items` 上 4 个索引（状态+时间、分类+状态、发布者、价格），`item_messages` 与 `favorites` 各有连接索引。

---

## 4. 功能清单（v1.0.0）

| 模块 | 能力 |
| --- | --- |
| 账号 | 注册、登录、改密码、改联系方式、信用分与封禁治理、管理员注册、用户列表 |
| 物品 | 发布（分类/标题/描述/价格/流转方式/成色/标签）、修改、下架、重上架、删除（交易中禁止）、我的物品 |
| 检索 | 关键词（标题/描述/标签模糊）、分类、价格区间、流转方式、状态、四种排序、分页 |
| 收藏 | 收藏/取消、我的收藏、计数事务一致，不能收藏自己的物品 |
| 沟通 | 物品留言（不能给自己的物品留言），详情页展示留言时间线 |
| 流转 | 申请（附留言）、接受/拒绝、撤回、取消、完成；接受后物品锁定且其它申请自动拒绝；取消后物品回到在架 |
| 评价 | 完成后互评、一单一评、`(score-3)*2` 调整信用分并裁剪 0~100、展示均分与列表 |
| 管理员 | 账号封禁/解封与信用分调整、违规物品强制下架、分类新增/修改/启停 |
| 统计 | 用户/物品/流转/评价总量，在架率、成交率、平均信用分、平均评分、分类分布、近 6 个月趋势、漏斗、热门物品、最可信用户 |
| 导出 | 物品/流转/用户/汇总四张 CSV，UTF-8 BOM + RFC 4180 转义，Excel 直接打开 |
| 界面 | 登录/注册窗口；主窗口 **9 个页签**（物品广场、发布闲置、我的物品、我的收藏、流转中心、评价与信用、数据统计、个人中心、管理员后台） |
| 控制台 | 12 条命令（浏览、检索、发布、我的物品、收藏、我的收藏、流转、评价、统计、导出、改密、退出） |

界面截图：`docs/screenshots/01-登录.png` … `07-数据统计.png`。

---

## 5. 测试

```bash
cd lowcarbon-campus
mvn test          # 106 个用例，约 4 秒
```

当前结果：**`Tests run: 106, Failures: 0, Errors: 0, Skipped: 0`**。

分层：纯函数（26）→ 领域对象（11）→ 业务服务（30）→ 数据访问（27）→ 界面模型（6）→ 集成链路（6）。
明细与关键用例见 `docs/测试报告.md`。

其中集成测试 `ExchangeFlowIntegrationTest` 用真实 SQLite 覆盖：
留言 → 申请 → 重复申请拦截 → 接受（物品锁定 + 他人申请自动拒绝）→ 完成 → 双向互评 → 信用分变化
→ 取消回滚 → 权限与评价护栏。

---

## 6. 迭代路线

| 迭代 | 内容 | 状态 |
| --- | --- | --- |
| 迭代一（1-2 周） | 需求分析、UML、数据库设计、模块划分与分工 | ✅ `docs/迭代一与迭代二说明.docx` |
| 迭代二（3-4 周） | 实体、DAO、服务、基础数据存取、JUnit | ✅ 60 个用例 |
| 迭代三（5-6 周） | Swing GUI、流转/评价/留言、管理员后台、集成测试 | ✅ 82 个用例，`docs/迭代三交接文档.docx` |
| 迭代四（7-8 周） | 重构、统计与 CSV、打包、报告与 PPT | ✅ 106 个用例，`docs/课程设计报告.docx` |

---

## 7. 说明与限制

- 源码 UTF-8，`pom.xml` 固定 `sourceEncoding=UTF-8`，surefire 传 `-Dfile.encoding=UTF-8`。
- 界面用 Swing 手写布局（无第三方 UI 依赖），字体优先"微软雅黑"。
- 标签以逗号存 `items` 一列，是刻意简化；拆表与全文检索列入后续计划（见报告第 11 章）。
- 无并发控制（单机桌面程序），多开同一数据库可能更新丢失，后续引入乐观锁。
- 仓库只收源码、脚本与文档：`target/`、`data/`、`exports/` 均在 `.gitignore` 中。
- 部署与常见问题（双击无反应、乱码、数据库重置）见 `docs/部署说明.md`。
