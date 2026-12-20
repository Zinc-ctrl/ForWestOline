# Apifox 接口定义与调试用例

本目录提供两份可导入文件：

- `../openapi.yaml`：接口定义，包含 11 个路径、12 个操作和 15 个数据模型，可直接作为 Apifox 的 OpenAPI 导入源。
- `TodoList.postman_collection.json`：Postman Collection v2.1 调试用例集合，包含 28 个按顺序执行的请求和接口断言。Apifox 支持从 Postman 集合导入接口及脚本。
- `TodoList.postman_environment.json`：与上述集合配套的环境变量，默认 `baseUrl=http://localhost:8080`。

## 导入步骤

1. 先按项目 README 完成数据库初始化和启动。
2. 在 Apifox 中新建项目，选择导入 OpenAPI，导入 `docs/openapi.yaml`，确认接口按“用户”“待办”两个业务分组展示。
3. 导入 `TodoList.postman_collection.json`，作为调试用例集合。
4. 导入或手动创建环境 `TodoList 本地调试`，至少包含以下变量：
   - `baseUrl`：`http://localhost:8080`
   - `usernameA`、`usernameB`
   - `passwordA`、`passwordB`
   - `newPasswordA`
   - `tokenA`、`tokenB`
   - `userIdA`
   - `todoId`
   - `todoTitle`
   - `todoTitleUpdated`
5. 将环境中的 `baseUrl` 改成实际运行地址。
6. 从 `00 初始化运行变量并打开页面` 开始，按顺序运行整个集合。`00` 会生成一次运行的唯一用户名和测试密码；不需要导入真实账号凭据。

## 调试用例覆盖

| 编号范围 | 覆盖内容 |
|---|---|
| 00 | 页面无需登录即可访问，并生成本次运行的唯一测试数据变量 |
| 01-03 | 注册 A、重复注册 409、注册 B |
| 04-07 | A/B 登录、密码不回传、错误密码 401、无令牌访问 401 |
| 08-09 | 查看本人信息、修改本人昵称 |
| 10-12 | 创建待办、列表只包含自己的待办、查看详情 |
| 13-15 | B 查看/修改/删除 A 的待办均返回 404 |
| 16 | 非法完成状态返回 400 |
| 17-18 | 修改内容、标记完成 |
| 19-21 | 错误原密码被拒绝、修改密码、旧令牌失效 |
| 22-26 | 旧密码不能登录、新密码登录、删除待办、退出、旧令牌失效 |
| 27 | A 退出不影响 B 的令牌 |

每个受保护请求使用 `Authorization: Bearer {{tokenA}}` 或 `Authorization: Bearer {{tokenB}}`。未登录用例不设置 Authorization 请求头。

## 导入后的检查点

- 接口数量应为 12 个操作。
- 受保护接口应显示 Bearer JWT 鉴权配置。
- 读取个人信息的响应示例中不应存在 `password` 字段。
- 越权用例应看到 404，而不是 200。
- 退出或修改密码后的旧令牌请求应看到 401。
- 集合中不应出现真实数据库密码、真实 JWT 或有效账号凭据。

## 导入后检查查询参数

如截图所示，部分 Apifox 版本从 Postman 集合导入时可能丢失 URL 中的查询参数。集合中的两个请求：

- `16 A 使用非法完成状态`：必须在 Params 中设置 `isDone=2`，URL 应为 `{{baseUrl}}/todo/done/{{todoId}}?isDone=2`。
- `18 A 标记待办完成`：必须在 Params 中设置 `isDone=1`，URL 应为 `{{baseUrl}}/todo/done/{{todoId}}?isDone=1`。

如果导入后 URL 中看不到 `isDone`，Apifox 会返回“缺少请求参数：isDone”，这不是后端逻辑错误。可以在该请求的 Params 页签手动补上参数；本仓库集合文件已改为同时提供原始 URL 和显式 query 数组，重新导入到干净项目时更稳妥。

另外，16 是一个负向用例，脚本期望 HTTP 400。Apifox 接口的“校验响应”若仍按接口的默认成功示例 200 检查，会单独显示 200 校验失败；这不等同于接口返回错误，也不影响该请求自身“断言结果”中 400 的断言。建议把负向请求保存为单独的接口用例，并将期望状态设置为 400。

