# TodoList

TodoList 是一个使用 Spring Boot、MySQL 和 JWT 实现的个人待办项目。项目包含注册、登录、个人信息、密码修改、待办增删改查和浏览器页面，同时提供自动化测试与可导入 Apifox 的接口定义和调试用例。

![TodoList 浏览器页面](docs/verification/browser-dashboard.png)

## 技术栈与运行环境

- JDK 21
- Spring Boot 4.2.0
- Maven Wrapper
- MySQL 8.0
- MyBatis-Plus 3.5.19
- Spring Security
- JJWT 0.12.6
- Bean Validation
- H2（仅自动化测试）
- 原生 HTML、CSS、JavaScript（不需要 Node.js 或前端构建）
- 开发工具：IntelliJ IDEA 或命令行

## 项目结构

```text
TodoList/
├─ src/main/java/org/example/todolist/
│  ├─ controller/        HTTP 接口
│  ├─ service/           业务逻辑
│  ├─ mapper/            MyBatis-Plus Mapper
│  ├─ entity/            数据库实体
│  ├─ dto/               请求和响应对象
│  ├─ filter/            JWT 过滤器
│  ├─ config/            安全配置和认证失败处理
│  ├─ common/            统一响应、异常、错误输出
│  └─ util/              JWT 和当前用户工具
├─ src/main/resources/
│  ├─ application.yaml   主配置
│  ├─ init.sql           空库初始化脚本
│  └─ static/            浏览器页面资源
├─ src/test/             自动化测试和 H2 测试脚本
├─ config/               本机运行配置示例和本地配置位置
├─ db/                   开发重置脚本和升级脚本
├─ docs/                 OpenAPI、Apifox/Postman、验证记录
├─ pom.xml
└─ README.md
```

## 1. 初始化数据库

应用不会自动创建或修改数据库，`spring.sql.init.mode` 为 `never`，需要手动执行 SQL。

### 空数据库

在 IntelliJ IDEA 的 Database 工具窗口、MySQL Workbench 或 MySQL 客户端中执行：

```sql
SOURCE <项目目录>/src/main/resources/init.sql;
```

`init.sql` 会创建 `todo_db`、`user` 和 `todo` 表，包含用户名唯一约束、`todo.user_id` 索引和 `token_version` 字段。

### 仅在确认可删除开发数据时重置

```sql
SOURCE <项目目录>/db/reset-dev.sql;
SOURCE <项目目录>/src/main/resources/init.sql;
```

`reset-dev.sql` 会删除全部用户和待办。不要对正式数据或需要保留的数据执行它。

## 2. 配置

主配置文件 `src/main/resources/application.yaml` 使用环境变量：

| 变量 | 是否必需 | 说明 |
|---|---|---|
| `DB_URL` | 否 | 默认 `jdbc:mysql://localhost:3306/todo_db?...` |
| `DB_USERNAME` | 是 | 数据库用户 |
| `DB_PASSWORD` | 是 | 数据库口令 |
| `JWT_SECRET` | 是 | JWT 签名密钥，至少 32 字节随机值 |
| `JWT_EXPIRE_MINUTE` | 否 | JWT 有效期，默认 30 分钟 |

推荐本机使用 `local` profile：

1. 将 `config/application-local.example.yaml` 复制为 `config/application-local.yaml`。
2. 填入本地数据库地址、用户名、密码和 JWT 密钥。
3. 启动时激活 `local` profile。

`config/application-local.yaml` 已被 `.gitignore` 排除，不要把真实配置提交到公开仓库，也不要把它打包分发。

也可以不创建本地配置文件，直接在运行环境中设置 `DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`。

## 3. 在 IntelliJ IDEA 中启动

1. 在 IDEA 中选择 `File → Open`，打开 `TodoList` 项目根目录。
2. 确认项目 SDK 是 JDK 21：`File → Project Structure → Project → SDK`。
3. 等待 Maven 自动导入依赖；如果没有导入，打开 Maven 工具窗口点击刷新。
4. 先按“初始化数据库”完成 `init.sql` 或升级脚本。IDEA Ultimate 可以在 `Database` 工具窗口中连接 MySQL 后直接运行 SQL 文件；Community 版本可以使用 MySQL Workbench 或命令行。
5. 打开启动类 `src/main/java/org/example/todolist/TodoListApplication.java`，点击 `main` 方法旁的运行按钮。
6. 编辑运行配置：
   - Main class：`org.example.todolist.TodoListApplication`
   - Working directory：项目根目录，即 `$PROJECT_DIR$`
   - 如果使用 Spring Boot 运行配置，在 `Active profiles` 中填写 `local`。
   - 如果没有 Active profiles 选项，在 Environment variables 中设置：
     ```text
     SPRING_PROFILES_ACTIVE=local
     ```
     或在 VM options 中设置：
     ```text
     -Dspring.profiles.active=local
     ```
7. 启动后访问 `http://localhost:8080/`。

如果使用环境变量方式，则不要设置 `local` profile，直接在运行配置中提供 `DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET` 即可。

### 在 IDEA 中运行测试

- 在 Maven 工具窗口执行 `Lifecycle → test`，或运行：
  ```powershell
  .\mvnw.cmd test
  ```
- 也可以右键 `src/test/java` 运行全部测试。
- 自动化测试使用 H2 内存数据库，不依赖本机 MySQL，也不需要提前启动应用。

## 4. 命令行启动和停止

```powershell
# 编译并打包
.\mvnw.cmd clean package

# 使用本地 profile 启动
java -jar .\target\TodoList-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

服务默认监听 `http://localhost:8080`，按 `Ctrl+C` 停止前台进程。

## 5. 访问地址和页面

- 页面：`http://localhost:8080/`
- 接口：`http://localhost:8080/user/**`、`http://localhost:8080/todo/**`
- 默认没有内置账号，请先在页面上注册，再登录。

页面支持：

- 注册、登录、退出，显示成功和错误提示。
- 查看、修改昵称。
- 修改密码；成功后服务端令牌失效并返回登录页。
- 创建、编辑、完成/未完成、删除待办。
- 刷新页面后通过 `sessionStorage` 中的 JWT 恢复登录状态。
- 收到 401 后清除本地登录状态并回到登录页。

页面和 API 使用同一服务、同一端口，不需要额外启动前端，也不需要全局 CORS。

## 6. 接口说明

除注册、登录和静态页面外，受保护接口都要求：

```http
Authorization: Bearer <token>
```

统一响应：

```json
{
  "code": 200,
  "msg": "成功",
  "data": {}
}
```

错误时 HTTP 状态码与响应体 `code` 保持一致。主要状态：

- `400`：参数不合法
- `401`：未登录、密码错误、令牌无效或失效
- `404`：目标不存在或不属于当前用户
- `409`：用户名重复
- `500`：数据库或服务器异常

接口列表：

| 方法 | 路径 | 鉴权 | 说明 |
|---|---|---|---|
| POST | `/user/register` | 否 | 注册 |
| POST | `/user/login` | 否 | 登录并返回 JWT |
| POST | `/user/logout` | 是 | 使当前用户所有旧令牌失效 |
| GET | `/user/info` | 是 | 查看个人信息 |
| PUT | `/user/nickname` | 是 | 修改昵称 |
| PUT | `/user/password` | 是 | 修改密码 |
| POST | `/todo` | 是 | 创建待办 |
| GET | `/todo/list` | 是 | 查询当前用户待办列表 |
| GET | `/todo/{id}` | 是 | 查询单条待办 |
| PUT | `/todo/content` | 是 | 修改标题和内容 |
| PUT | `/todo/done/{id}?isDone=0或1` | 是 | 标记完成或未完成 |
| DELETE | `/todo/{id}` | 是 | 删除待办 |

完整请求字段、参数校验规则和响应示例见 [docs/openapi.yaml](docs/openapi.yaml)。

## 7. 接口文档与调试用例

- [OpenAPI 接口定义](docs/openapi.yaml)：OpenAPI 3.0.3，包含 11 个路径、12 个操作、15 个数据模型。
- [Postman/Apifox 调试集合](docs/apifox/TodoList.postman_collection.json)：28 个按顺序执行的请求和断言。
- [调试环境](docs/apifox/TodoList.postman_environment.json)：包含 `baseUrl`、`tokenA`、`tokenB` 等变量。
- [导入说明](docs/apifox/README.md)：说明导入方式、用例顺序和查询参数排查。

Apifox 导入步骤：

1. 导入 `docs/openapi.yaml` 作为接口定义。
2. 导入 `docs/apifox/TodoList.postman_collection.json` 和对应环境变量。
3. 从 `00 初始化运行变量并打开页面` 开始按顺序运行到第 27 条。
4. 负向用例 16、18 需要发送查询参数 `isDone=2` 和 `isDone=1`；如果导入后 Params 中丢失，请参考 [导入说明](docs/apifox/README.md) 手动补上。

该集合已用 Newman 对实际 MySQL 服务执行：28 个请求、28 个断言全部通过。Apifox 客户端内的最终导入和运行记录需要使用者用个人 Apifox 账号确认。

## 8. 自动化测试

```powershell
.\mvnw.cmd clean test
```

自动化测试实际结果：14 个用例全部通过。

| 测试类 | 用例数 | 结果 |
|---|---:|---|
| AuthSecurityIntegrationTest | 7 | 通过 |
| TodoIntegrationTest | 4 | 通过 |
| DatabaseFailureIntegrationTest | 1 | 通过 |
| TodoServiceFailureTest | 1 | 通过 |
| TodoListApplicationTests | 1 | 通过 |
| 合计 | 14 | 全部通过 |

覆盖内容：

- 注册、重复注册、非法参数。
- 登录、错误密码、无令牌、无效令牌、过期令牌。
- 查看信息、修改昵称、修改密码。
- 退出和改密后旧令牌失效。
- Todo 新增、列表、详情、修改内容、完成/未完成、删除。
- 用户之间的待办隔离。
- 数据库异常时返回失败，写操作返回 0 时不伪造成功。

测试使用 `src/test/resources/application-test.yaml` 和 H2 内存数据库。真实 MySQL、浏览器和重启验证记录见 [docs/verification/README.md](docs/verification/README.md)。

## 9. 主要设计说明

- 认证：`JwtAuthFilter` 从 `Authorization: Bearer ...` 解析 JWT，验证签名、有效期、用户是否存在及 `token_version`。认证失败时由 Spring Security 的 EntryPoint 输出统一 401 JSON。
- 授权：Controller 之后的业务层按当前用户 ID 过滤待办；访问不属于自己的待办返回 404。
- 密码：使用 BCrypt 保存，不保存明文，也不在接口响应中返回密码。
- 错误处理：Controller/Service 异常由 `GlobalExceptionHandler` 输出统一响应；Security 过滤器阶段的 401/403/500 由 `ApiResponseWriter` 输出。
- 数据保护：接口只接收 DTO，不直接接收数据库实体；待办创建和修改不接收归属、时间和完成状态等非业务字段。
- 页面：静态页面与 API 同源，使用 `fetch` 调用接口，JWT 只保存在当前标签页的 `sessionStorage`。
- 自动化测试：使用 JUnit、Spring Boot Test、Mockito 和 H2；浏览器验证和真实 MySQL 验证单独执行。


