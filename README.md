# SenZhi · 森知野生动植物识别与知识服务平台（SSM 骨架 v1.0）

> JavaWeb 课程设计（2025—2026 第一学期，8 人组）｜题目一
> 本工程是**骨架**，不是成品：只打通「页面 → Controller → Service → Mapper → MySQL」一条竖切 + 登录/拦截/退出，**不含任何业务功能**。
> 生成并实测时间：2026-11-30 晚｜实测环境：JDK 1.8.0_504 / Tomcat 9.0.122 / MySQL 8.4 / macOS
>
> 📘 **开始写代码前先读 [开发指南](开发指南.md)**：照抄哪 7 个文件、目录约定、三条接口点、五条禁止事项、提问模板。
> 🗂 **看不懂工程结构就看 [目录说明](目录说明.md)**
> 📋 **表怎么分、初始化数据谁供，看 [数据库与初始化数据分工](数据库与初始化数据分工.md)**
> 🔤 **status 该填什么值，只看 [状态字典](状态字典.md)**：所有状态字段的唯一取值，别自己发明。

---

## 1 三句话说明这是什么

1. 一个能跑起来的空房子：访问 `/senzhi/hello` 能看到**从数据库里查出来的**用户名。
2. 所有业务模块在此基础上长：每人从自己的分支加 Controller / Service / Mapper / JSP。
3. **不要**在这里加业务表以外的建表语句，也不要改公共类（`Result`、`PageQuery`、`LoginInterceptor`）的签名。

---

## 2 三步跑起来（新机器照做即可）

### 第 1 步：建库（约 30 秒）

```bash
mysql -uroot -p123456 < sql/00-reset.sql      # 可选：清库重来
mysql -uroot -p123456 < sql/01-schema.sql     # 建库建表（可重复执行）
mysql -uroot -p123456 < sql/02-init-data.sql  # 初始化 3 个演示账号（可重复执行）
```

执行完应看到：

```
item        cnt
roles         6
users         3
user_roles    3
```

### 第 2 步：改本机数据库口令（约 10 秒）

打开 `src/main/resources/jdbc.properties`，**只改 `jdbc.password` 一行**：

```properties
jdbc.url=jdbc:mysql://localhost:3306/senzhi?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
jdbc.username=root
jdbc.password=123456      # ← 你本机 MySQL 的 root 口令
```

> 课程设计要求统一 123456；只有本机不是时才需要改。**这个文件是唯一允许写口令的地方**，
> 且已被 `.gitignore` 忽略，不会进仓库。新机器请复制 `jdbc.properties.example` 再改。

### 第 3 步：打包部署（约 60 秒）

```bash
mvn clean package -DskipTests
cp target/senzhi.war  $CATALINA_HOME/webapps/
$CATALINA_HOME/bin/startup.sh          # Windows: startup.bat
```

浏览器打开 **`http://localhost:8080/senzhi/`**。

**没装 Maven 怎么办**（本机就是这种情况，`which mvn` 为空）：

| 方式 | 做法 | 适用 |
| --- | --- | --- |
| A. 装 Maven | `brew install maven`（Mac）然后 `mvn -v` 确认 | 长期开发，推荐 |
| B. 用 Eclipse | 导入工程后 右键项目 → `Run As → Maven build...` → Goals 填 `clean package` | 已装 Eclipse EE |
| C. 直接用现成 war | 找组长要 `dist/senzhi.war`（13MB，已构建好） | 只想先看效果 |

> 首次构建要联网下载约 25 个 jar。国内建议在 `~/.m2/settings.xml` 配阿里云镜像，
> 否则可能卡在下载阶段（不是构建失败，是网速）。

> ⚠️ **war 文件名 = contextPath**。必须叫 `senzhi.war`，如果拷成 `senzhi-备份.war` 或带中文的名字，
> 访问路径就会变成 `/senzhi-备份`、`/senzhi-本机可直接部署`，再访问 `/senzhi/` 就是 404。
> 拿到的 war 不管原本叫什么，部署时一律先改名为 `senzhi.war`。

> ⚠️ **改了 `spring-*.xml` 或 `mybatis/mapper/*.xml` 必须重启 Tomcat**（重新部署目录不够，
> 容器会把旧配置缓存住）。只改 Java 类或 JSP 时刷新即可。

> ⚠️ 端口以 `conf/server.xml` 里的 `<Connector port="...">` 为准。本仓库配套的
> `javaweb-lab/tools/tomcat` 用的是 **8081**（因为 8080 被 Homebrew 的 tomcat@9 占用），
> 所以那台机器上要访问 `http://localhost:8081/senzhi/`。

---

## 3 验收清单（6 条，缺一条说明没跑通）

| # | 检查 | 期望结果 |
| --- | --- | --- |
| 1 | `mvn clean package` | 生成 `target/senzhi.war`，无 ERROR |
| 2 | 启动 Tomcat | 日志无异常；`/senzhi/health` 返回 `OK` + `users=3` |
| 3 | 打开 `/senzhi/hello` | 显示「超级管理员 / superadmin / 用户总数 3」，且**改库里姓名后刷新会变** |
| 4 | 未登录访问 `/senzhi/admin/user/list` | 302 跳到 `/senzhi/login?redirect=...` |
| 5 | `superadmin / 123456` 登录 | 进入 `/senzhi/home`，右上角显示姓名；退出后直接访问受限地址必须重新登录 |
| 6 | 停掉 MySQL 再访问 `/senzhi/hello` | 显示友好错误页（错误码 500 + 提示），不是 Tomcat 堆栈 |
| 7 | 登录后访问 `/senzhi/admin/user/list` | 显示分页条：总条数、第 x/y 页、每页 10/20/50/100 可切换；传 `pageSize=999` 会被纠正为 10 |
| 8 | 访问 `/senzhi/legacy/register`，提交一次注册 | 纯 Servlet + 纯 JDBC 写入成功；重复账号提示“已存在”；密码短于 6 位被拒 |
| 9 | 连续输错密码 5 次 | 第 1~4 次提示“账号或密码不正确”，第 5 次提示“已锁定”，且库里 `status=LOCKED` |
| 10 | 看 `logs/catalina.out` | 能看到 `[AOP] UserService.login() 失败 耗时=...` 这类切面日志 |

命令行快速自检（可选）：

```bash
B=http://localhost:8080/senzhi
curl -s $B/health                                  # OK / users=3
curl -s -o /dev/null -w "%{http_code}\n" $B/admin/user/list   # 302
curl -s -c /tmp/c -d "account=superadmin&password=123456" $B/login
curl -s -b /tmp/c $B/home | grep 欢迎
```

---

## 4 演示账号（口令均为 `123456`）

| 账号 | 姓名 | 角色 |
| --- | --- | --- |
| `superadmin` | 超级管理员 | SUPER_ADMIN（is_super=1） |
| `admin01` | 内容管理员 | ADMIN |
| `user01` | 林小知 | USER |

> 密码摘要 = `SHA-256(明文 + "senzhi2026")`，见 `util/PasswordUtil`。
> **全组统一此算法**（基线文档里 BCrypt 的说法作废，见 问题汇总 D1）。

---

## 5 目录结构与责任人

```
SenZhi/
├─ pom.xml                    war 打包、finalName=senzhi、Java 8
├─ README.md                  本文
├─ sql/
│  ├─ 00-reset.sql            一键清库（DROP DATABASE）
│  ├─ 01-schema.sql           可重复执行；当前 3 张表 + 后续表清单注释
│  └─ 02-init-data.sql        可重复执行；6 角色 + 3 账号
├─ src/main/java/com/bjfu/senzhi/
│  ├─ controller/             HelloController（竖切）、LoginController、AdminUserController
│  ├─ service/ + impl/        UserService（登录校验、账号列表）
│  ├─ mapper/                 UserMapper（接口）
│  ├─ entity/ + dto/          SysUser（JavaBean）、UserRow、Result、PageQuery、PageResult
│  ├─ aspect/                 OperationLogAspect（AOP 操作日志，课程知识点）
│  ├─ servlet/                RegisterServlet（纯 Servlet + 纯 JDBC，课程知识点）
│  ├─ interceptor/            LoginInterceptor（L1 登录态 + 禁用即时生效）
│  ├─ exception/              BizException、GlobalExceptionHandler
│  └─ util/                   PasswordUtil
├─ src/main/resources/
│  ├─ spring/                 spring-context.xml（IoC/数据源/事务）、spring-mvc.xml（MVC/拦截器）
│  ├─ mybatis/                mybatis-config.xml、mapper/UserMapper.xml
│  ├─ jdbc.properties(.example)
│  └─ log4j.properties
└─ src/main/webapp/
   ├─ WEB-INF/web.xml         编码过滤器 + ContextLoaderListener + DispatcherServlet("/")
   ├─ WEB-INF/views/          hello / login / home / error / admin/user_list /
   │                           legacy/register（Servlet 示例）/ mobile/index
   ├─ index.jsp               → 重定向 /hello
   │                          （移动端页面已移入 WEB-INF，见下方「为什么」）
   └─ static/css/app.css
```

owner 划分见群文件《成员分工 v1.0》第 2 节：
- **P1 骨架 / P2 数据库脚本 / P7 统一响应与异常** → 组长（已交付）
- **P3 分页与批量删除组件 / P4 布局模板 / P5 移动端容器 / P8 列表检查清单** → 成员3（未交付）

---

## 6 已实现 / 未实现（诚实边界）

### 6.1 课程知识点落位（任务书 5 节，逐条对得上）

| 知识点 | 本骨架中的落点 | 状态 |
| --- | --- | --- |
| HTML 表单与 HTTP（GET 读 / POST 写） | `/legacy/register`（GET 显示、POST 写入）、`/login`（POST） | ✅ 可直接演示 |
| **Servlet（独立示例）** | `servlet/RegisterServlet` + `web.xml` 注册，**不经过 Spring** | ✅ |
| 会话与 Cookie | `HttpSession` 登录态、`session.invalidate()`、`http-only` Cookie | ✅ |
| **JSP + JavaBean + 三作用域** | `SysUser` 为 JavaBean；EL 取值；`request`（拦截器放 loginUser）、`session`（登录）、`application`（`servletContext` 版本信息） | ✅ |
| **JDBC（独立练习）** | `RegisterServlet`：`DriverManager` + `PreparedStatement` + `try-with-resources` 释放 | ✅ |
| MyBatis 条件查询 / 分页 | `selectByAccount`（条件）、`selectPage`（`LIMIT`）、`PageQuery/PageResult` | ✅ |
| MyBatis 一对一 / 一对多 | `GROUP_CONCAT` 聚合角色（一对多）；一对一留给各模块（示例：样本→文件） | 🟡 一对一待补 |
| **Spring IoC** | `@Service`/`@Controller`/`@Autowired`，Mapper 由扫描注册 | ✅ |
| **Spring AOP** | `aspect/OperationLogAspect`，`@Around` 记录 Service 调用与耗时 | ✅ |
| **Spring 声明式事务** | `@Transactional`；并演示 `REQUIRES_NEW` 独立事务（`LoginAttemptService`） | ✅ |
| Spring MVC | 参数绑定、转发/重定向、全局异常 `@ControllerAdvice` | ✅ |
| 统一响应体 | `Result` + 错误码约定（页面层暂未使用，接口层直接用） | 🟡 待接口接入 |
| 多对多 | 未建（如 帖子-标签、项目-作业区） | ⬜ 各模块补 |

### 6.2 已实现（可直接用）

- 登录 / 退出 / Session 换新（防会话固定）/ 拦截器白名单
- **禁用或锁定账号，下一次请求即失效**（拦截器每次回库校验）
- 失败 5 次锁定（独立事务，避免被回滚）
- 账号分页列表 + 每页条数切换 + 非法参数纠正
- AOP 日志（不打印方法参数，避免泄漏口令）
- 全局异常 → 友好错误页（堆栈只进日志）
- 中文全链路 UTF-8；SQL 全部 `#{}` 预编译；JSP 全部 `c:out` 转义
- SQL 脚本可重复执行；war 名固定 `senzhi`；本机口令走 `jdbc.properties.local`

### 6.3 未实现（按分工由对应人补，不要以为骨架已经做完）

| 缺什么 | 归谁 | 备注 |
| --- | --- | --- |
| 复选 / 全选本页 / 已选数 / 批量删除组件 | 成员3（P3） | 分页条已给，勾选与批量删未做 |
| 统一布局模板、移动端容器与底部导航 | 成员3（P4/P5） | `/mobile` 只有占位页 |
| L2 功能权限、L3 数据归属、L4 业务状态校验 | 成员1 + 各模块 | 骨架只做了 L1 登录态 |
| 操作日志落库（`operation_log`） | 成员1 | AOP 目前只写日志文件，表未建 |
| 其余 38 张表 + 5 张新表 | 各 owner | 见成员分工第 2 节 |
| 所有业务模块（识图/知音/物种/问答/社区/作业区/任务） | 各模块 | — |
| 文件上传/受控下载、注册、重置密码接口 | 成员2 / 成员1 | `RegisterServlet` 只是教学示例，不是正式注册 |
| 接口层 JSON（`@ResponseBody`）与统一错误体 | 成员1 | jackson 依赖已引，代码未用 |

> **为什么移动端页面必须放 `WEB-INF/views`**：JSP 由容器的 JspServlet 直接处理，
> **不走 DispatcherServlet**，所以也不经过 Spring 拦截器。早期把页面放在
> `webapp/mobile/*.jsp`，任何人直接敲地址都能打开（实测 404/绕过）。
> 规则：**所有 JSP 一律放 `WEB-INF/views`，由 Controller 转发**。

## 7 六个人人都会踩的坑

| 症状 | 原因 | 处理 |
| --- | --- | --- |
| `Unsupported class file major version 61` | 用了 JDK 17 编译/运行 | 必须 **JDK 8**；IDEA：Project SDK + Maven Runner 都改 1.8 |
| 启动报 `Access denied for user 'root'` | `jdbc.properties` 口令与本机不符 | 只改 `jdbc.password` |
| 页面中文变问号 | 库或连接串不是 utf8 | 库：`utf8mb4`；URL 带 `characterEncoding=utf8`；JSP 有 `pageEncoding="UTF-8"` |
| 访问 `/senzhi` 404 | war 名不是 `senzhi` | 不要改 `finalName`；或改访问路径 |
| 静态资源 404 | 忘了 `mvc:resources` | 已在 `spring-mvc.xml` 配好 `/static/**` |
| 定时任务/上传目录乱码 | 未指定默认编码 | JVM 参数加 `-Dfile.encoding=UTF-8` |

---

## 8 版本记录

| 日期 | 版本 | 变更 |
| --- | --- | --- |
| 2026-11-30 | v1.0 | 骨架首次生成：登录竖切 + 拦截器 + 全局异常 + 3 表脚本；实测 21 项通过 |

## 9 提交物命名（提醒）

- 压缩包：`班级_组号_森知平台.zip`
- 个人材料：`学号_姓名_个人工作说明.docx`
- 系统验收：不晚于 2026-12-13 17:00（**越早越加分**，建议 12/10 首验）
- 材料提交：2026-12-20 14:00 前上传云盘「课程设计2026」
