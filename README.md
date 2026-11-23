# 低碳校园资源循环流转桌面系统

> 2026 软件构造课程分组实验 · 迭代三交付物
> Java 8 兼容 · Swing · SQLite · Maven · JUnit 5

本项目面向校园场景，让闲置教材、数码配件、文体用品等物品在学生之间**发布、检索、收藏、流转、互评**，用可运行的桌面程序演示"资源循环"的完整业务闭环。迭代三在迭代二的实体与数据层之上，补齐了**完整 Swing 界面、供需沟通与流转记录、评价与信用分、管理员后台**，并新增集成测试，从登录界面即可跑通"注册 → 发布 → 检索 → 留言 → 申请流转 → 接受 → 完成 → 互评 → 信用分变化"全流程。

---

## 1. 快速开始

### 1.1 环境

| 项目 | 要求 | 本机验证环境 |
| --- | --- | --- |
| JDK | 8 及以上（源码按 Java 8 编译，可在 8/11/17/21 运行） | JDK 21.0.10 与 JDK 1.8.0_212 均验证通过 |
| 构建工具 | Maven 3.6+ | Maven 3.9.9（分别配 JDK 21 与 JDK 8 编译打包，两次均通过） |
| 数据库 | SQLite（由 `sqlite-jdbc` 驱动内嵌，无需安装） | sqlite-jdbc 3.45.3.0 |

### 1.2 从源码构建

```bash
cd lowcarbon-campus
mvn clean package
```

产物：

- `target/lowcarbon-campus-0.3.0.jar` —— 含 SQLite 驱动的可执行 fat jar（可直接 `java -jar` 运行）
- `target/surefire-reports/` —— 单元测试报告（HTML + TXT）

> 首次构建需要联网下载依赖（sqlite-jdbc、slf4j、junit 等，约 15 MB）。只想跑测试用 `mvn test`，只打包用 `mvn clean package -DskipTests`。
> 仓库不提交 `target/`（构建产物）与 `data/`（运行时数据库），克隆后先构建再运行。

### 1.3 运行

```bash
java -jar target/lowcarbon-campus-0.3.0.jar          # 图形界面（默认，迭代三）
java -jar target/lowcarbon-campus-0.3.0.jar demo     # 自动演示 10 段业务场景（推荐用于验收）
java -jar target/lowcarbon-campus-0.3.0.jar console  # 控制台交互菜单（无图形环境时的兜底）
```

首次运行会自动创建 `data/campus.db`、建表、写入分类与管理员账号。`demo` 模式覆盖账号、发布、检索、收藏、权限状态机、统计、**留言与流转、完成与互评、管理员后台**共 10 段场景，可反复执行；`gui` 模式在没有图形环境（`java.awt.headless=true`）时会自动退回控制台。

### 1.4 账号与编码

默认管理员：`admin / admin123`（首次登录后请修改密码）。演示账号：`demo_owner / demo1234`（卖家）、`demo_buyer / demo1234`（买家）、`demo_third / demo1234`（第三人，用于演示"其它申请被自动拒绝"）。

若控制台中文乱码，先执行 `chcp 65001`，或加编码参数启动：`java "-Dfile.encoding=UTF-8" -jar target/lowcarbon-campus-0.3.0.jar demo`。

---

## 2. 目录结构

```
lowcarbon-campus/
├── pom.xml                          Maven 配置（Java 8 release、shade fat jar、surefire）
├── db/
│   ├── schema.sql                   建表脚本（8 张表 + 索引 + 分类初始数据）
│   └── seed_data.sql                内置数据（管理员账号 + 分类）
├── docs/
│   ├── 迭代一与迭代二说明.docx        需求、UML、数据库设计、测试用例与结论
│   ├── 迭代三交接文档.docx            迭代三设计、分工、接口契约、构建与测试说明
│   ├── 中期验收讲解稿.docx            8 分钟口播稿、演示脚本、答辩问答
│   ├── 作业要求原文.txt              作业说明（从 docx 提取，便于检索）
│   ├── gui-login.png                 登录界面截图
│   └── 运行结果-*.txt                本机 JDK 21 / JDK 8 的实际运行输出
└── src/
    ├── main/java/com/campus/lowcarbon/
    │   ├── App.java                 程序入口（gui / console / demo 三种模式）
    │   ├── ConsoleApp.java          控制台交互菜单（无图形环境兜底）
    │   ├── DemoRunner.java          10 段业务演示
    │   ├── config/AppConfig.java    配置读取（系统属性 > config.properties > 默认值）
    │   ├── common/                  异常体系、PBKDF2 口令、通用校验器
    │   ├── domain/                  实体与值对象（User/Item/Category/ExchangeRecord/Review/ItemMessage + 枚举）
    │   ├── dao/                     DAO 接口、查询对象、单例、工厂、模板方法、排序策略
    │   │   └── jdbc/                六个 JDBC 实现
    │   ├── service/                 业务服务（用户/物品/分类/流转/评价/留言/播种）
    │   └── ui/                      Swing 界面（登录窗口、主窗口、7+1 个功能面板、表模型、事件总线）
    ├── main/resources/db/schema.sql 打包进 jar 的建表脚本
    └── test/java/com/campus/lowcarbon/
        ├── common/                  口令与校验器测试
        ├── domain/                  实体与状态机测试
        ├── service/                 业务规则测试（内存 DAO 替身）
        ├── dao/                     JDBC 集成测试 + 流转全链路集成测试（@TempDir 临时库）
        ├── ui/                      表模型测试（headless，不依赖窗口）
        └── support/                 TestContext + 三个内存 DAO 替身
```

---

## 3. 架构与设计

### 3.1 分层

```
App / ui（表现层：Swing 窗口 + 面板；无图形环境回退 ConsoleApp）
        ↓ 只依赖 service
service（业务规则：注册登录、发布校验、状态机、权限、收藏、流转、评价与信用分）
        ↓ 只依赖 dao 接口
dao（DAO 接口 + ItemQuery + DaoFactory）/ dao.jdbc（JDBC 实现）
        ↓ 只依赖 domain + common
domain（不可变实体、值对象、枚举与状态机）
common（异常、口令、校验、配置）
```

依赖方向单向向下，`service` 与 `dao` 之间靠接口解耦：单元测试用 `InMemoryUserDao/ItemDao/CategoryDao` 替换真实实现，因此业务规则测试**不启动数据库**，秒级完成。界面层只调用 service，通过 `ui/AppEventBus`（观察者模式）在面板之间广播"物品/收藏/流转/评价/账号"变更事件，面板各自刷新，互不直接引用。

### 3.2 设计模式落地（作业要求的"至少 3 种"）

| 模式 | 落点 | 解决的问题 |
| --- | --- | --- |
| 单例 | `dao/Database.java`（双重检查锁 + `volatile`） | 全局唯一连接门面，避免连接参数散落各处 |
| 工厂 | `dao/DaoFactory.java` | 集中创建六个 DAO，测试时可整体替换实现 |
| 模板方法 | `dao/BaseJdbcDao.java`（`withConnection`/`inTransaction`/`generatedKey`） | 把获取连接、提交、回滚、关流等样板代码收敛到父类 |
| 策略 | `dao/ItemSortStrategy` + `dao/SortOrder`（`NEWEST/PRICE_ASC/PRICE_DESC/POPULAR`） | 排序规则可替换，新增排序无需改 DAO 的 SQL 拼接逻辑 |
| 建造者 | `User/Item/Category/ItemQuery/ItemDraft/ExchangeRecord/Review/ItemMessage` 的 Builder | 多参数构造 + 不可变对象 + 构造期校验 |
| 观察者 | `ui/AppEventBus` + `ui/AppEvent` | 一个面板改了数据，其它面板无需互相持有引用即可刷新 |
| 状态机 | `ItemStatus` / `ExchangeStatus` 的 `canTransitionTo` + 实体的 `changeStatus` | 非法状态迁移在领域层直接拒绝，界面与 DAO 都不承担业务判断 |

### 3.3 防御性编程要点

- **实体不可变**：所有字段 `final`，修改一律返回新对象（`withXxx`/`toBuilder`），避免共享可变状态。
- **构造期校验**：`Builder.build()` 内校验标题长度、价格精度、信用分范围、用户名正则等，非法对象根本创建不出来。
- **异常分层**：`BusinessException`（带 `code`）→ `ValidationException/DuplicateException/NotFoundException/AuthException/PermissionException/DaoException`，上层按类型给出提示，不用 `e.getMessage().contains(...)` 判断。
- **状态机**：`ItemStatus.canTransitionTo()` 只允许 `在架→下架/交易中`、`交易中→完成/在架`、`下架→在架`，非法迁移直接抛异常。
- **权限校验**：`Item.ensureOwnedBy()` 保证只有发布者能改/下架/删除；管理员封禁规则单独校验。
- **事务**：收藏关系与 `favorite_count` 在同一事务内增减，异常自动回滚（`inTransaction` + `addSuppressed`）。
- **SQL 注入防护**：全部使用 `PreparedStatement` 参数化；模糊查询对 `% _ \` 做转义并使用 `ESCAPE '\'`。
- **口令安全**：PBKDF2-HMAC-SHA256、120000 次迭代、16 字节随机盐、256 位摘要，`MessageDigest.isEqual` 常量时间比较，登录失败信息不区分"用户不存在/口令错误"。

### 3.4 数据库设计（8 张表）

| 表 | 用途 | 状态 |
| --- | --- | --- |
| `users` | 账号、PBKDF2 散列、角色、信用分、封禁 | ✅ 迭代二 |
| `categories` | 物品分类（管理员维护） | ✅ 迭代二 |
| `items` | 闲置物品、价格、流转方式、成色、状态、标签、收藏数 | ✅ 迭代二 |
| `favorites` | 用户收藏（联合主键，级联删除） | ✅ 迭代二 |
| `exchange_records` | 流转记录：申请留言、状态机（待确认→交易中→已完成）、完成时间 | ✅ 迭代三 |
| `reviews` | 交易评价（1~5 星、一单一评，驱动信用分） | ✅ 迭代三 |
| `item_messages` | 围绕物品的供需沟通留言 | ✅ 迭代三 |
| `operation_logs` | 关键操作审计 | 迭代四接入 |

约束与索引：用户名/分类名 `UNIQUE`；`role/status/trade_type/condition_level` 用 `CHECK` 限定取值；`price >= 0`、`credit_score BETWEEN 0 AND 100`、`score BETWEEN 1 AND 5`；外键 `ON DELETE CASCADE`（删除用户级联删除其物品、收藏、流转、评价与留言）；`reviews(record_id, rater_id)` 唯一，保证一条流转每人只能评一次。

---

## 4. 功能清单（迭代三）

| 模块 | 能力 |
| --- | --- |
| 账号 | 注册、登录、改密码、更新联系方式、信用分调整、封禁/解封、管理员注册、用户列表 |
| 物品 | 发布（分类/标题/描述/价格/流转方式/成色/标签）、修改、下架、重新上架、删除（交易中禁止）、我的物品 |
| 检索 | 关键词（标题/描述/标签模糊匹配）、分类、价格区间、流转方式、状态、排序（最新/价格升降/最热）、分页 |
| 收藏 | 收藏、取消收藏、我的收藏、收藏计数（事务保证一致） |
| 沟通 | 围绕物品留言（不能给自己的物品留言）、物品详情页展示留言时间线 |
| 流转 | 发起申请（附留言）、发布者接受/拒绝、撤回、取消、确认完成；接受时其它申请自动拒绝、物品锁定；取消时物品回到在架 |
| 评价 | 流转完成后双方互评（1~5 星 + 评语）、一单一评、信用分按 `(score-3)*2` 调整并限制在 0~100、展示收到的评价与平均分 |
| 管理员后台 | 账号封禁/解封与信用分调整、违规物品强制下架、分类新增/修改/启用停用 |
| 界面 | Swing 登录/注册窗口；主窗口 8 个页签（物品广场、发布闲置、我的物品、我的收藏、流转中心、评价与信用、个人中心、管理员后台），检索栏 + 表格 + 详情面板 |
| 统计 | 用户数、在架/交易中物品数、分类数、流转数 |

界面截图见 `docs/gui-login.png`；主窗口为左侧表格 + 右侧详情，底部状态栏显示"在架物品 / 我的收藏 / 待我处理的申请"。

---

## 5. 测试

```bash
cd lowcarbon-campus
mvn test
```

当前结果：**82 个用例全部通过**（`Tests run: 82, Failures: 0, Errors: 0`）。

| 测试类 | 用例数 | 覆盖内容 |
| --- | --- | --- |
| `PasswordsTest` | 7 | 散列格式、盐随机性、正确/错误口令、非法编码串、随机口令 |
| `ValidatorsTest` | 8 | 用户名/口令/价格/文本长度/标签规范化 |
| `UserDomainTest` | 6 | Builder 校验、封禁、信用分裁剪、不可变 withXxx |
| `ItemDomainTest` | 5 | 标题/价格校验、状态机合法与非法迁移、权限异常 |
| `UserServiceTest` | 9 | 注册重复、登录失败一致性、封禁、改密码、信用分、管理员规则 |
| `ItemServiceTest` | 8 | 发布校验、越权、上下架状态机、交易中禁删、收藏规则、检索 |
| `JdbcUserDaoTest` | 4 | 增删改查、唯一约束翻译、封禁持久化 |
| `JdbcItemDaoTest` | 9 | 关键词/价格/类型筛选、排序、分页、状态过滤、更新、收藏事务、删除 |
| `JdbcExchangeRecordDaoTest` | 5 | 流转记录增查、按物品/申请方/发布者查询、进行中判定、状态更新与计数 |
| `JdbcReviewDaoTest` | 3 | 评价增查、平均分、一单一评唯一约束 |
| `JdbcItemMessageDaoTest` | 2 | 留言增查、收件箱排序、计数 |
| `DatabaseSchemaTest` | 4 | 8 张表建表、幂等初始化、外键级联、目录自动创建 |
| `ExchangeFlowIntegrationTest` | 6 | **全链路集成**：留言→申请→重复申请拦截→接受后物品锁定且他人申请自动拒绝→完成→互评→信用分变化→取消回滚→权限与评价守卫→级联清理 |
| `TableModelTest` | 6 | 四个界面表模型的列名、格式化（价格/星级/时间）、越界取值 |

---

## 6. 迭代路线

| 迭代 | 内容 | 状态 |
| --- | --- | --- |
| 迭代一（1-2 周） | 需求分析、UML 类图/时序图、数据库表设计、模块划分与分工 | ✅ 完成（见 `docs/迭代一与迭代二说明.docx`） |
| 迭代二（3-4 周） | 实体业务模块、数据库访问层、JUnit 单元测试、基础数据存取 | ✅ 完成 |
| 迭代三（5-6 周） | Swing GUI、供需沟通与流转记录、评价与信用分、管理员后台、集成测试 | ✅ 本次交付（见 `docs/迭代三交接文档.docx`） |
| 迭代四（7-8 周） | 代码重构、CSV 导出与统计报表、打包发布、报告与 PPT | ⏳ 计划中 |

---

## 7. 说明与限制

- 源码统一 UTF-8 编码，`pom.xml` 已固定 `sourceEncoding=UTF-8`，surefire 也传入了 `-Dfile.encoding=UTF-8`。若在旧版控制台看到日志乱码，先 `chcp 65001`，或加 `-Dfile.encoding=UTF-8` 启动。
- 界面用 Swing 手写布局（无第三方 UI 依赖），字体优先"微软雅黑"，在 1280×800 及以上分辨率显示完整；无图形环境时自动退回控制台版本。
- 流转的状态机是刻意设计的：接受申请会把物品锁成"交易中"并自动拒绝其它申请，取消交易把物品放回"在架"，完成流转后物品进入终态"已完成"且双方才能互评——这些都写在 `domain` 层，界面与 DAO 不重复判断。
- `tags` 目前以逗号分隔存于 `items` 一列，是刻意的简化；迭代四重构时可拆为标签表并加分页缓存。
- 仓库只收录源码、脚本与文档：`target/`（jar 与测试报告）和 `data/campus.db`（运行时数据库）已写入 `.gitignore`，`mvn clean package` 可随时重新生成；首次运行数据库会自动建库建表，不需要提交二进制库文件。
