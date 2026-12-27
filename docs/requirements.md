# 需求与验收标准

本项目创建于 2026-12-21，围绕订单服务开展个人测试实践，交付可运行服务、需求验收标准、自动化用例及执行记录。AI 辅助使用方式与项目范围见仓库首页。

|需求|验收标准|
|---|---|
|R1 商品|匿名 GET /api/products 返回商品、两位小数价格和库存|
|R2 认证|Spring Security 表单登录、Servlet 服务端会话；错误密码401；未登录订单请求401；变更必须带会话CSRF令牌，否则403；退出后不可访问|
|R3 下单|productId 为正整数；quantity 为整数1..100（含边界）；缺失/null/小数/非法JSON返回400；成功201|
|R4 一致性|BigDecimal计算总额；库存不足409且无订单或库存副作用；不存在资源404|
|R5 权限|仅订单所有者可查询/取消；其他用户403且不改变数据|
|R6 取消|CREATED→CANCELLED且恢复库存；再次取消返回同一已取消状态，不重复恢复；其他状态409|
|R7 竞争|事务内悲观行锁；本机H2双线程竞争下单不超卖、竞争取消只恢复一次|
|R8 运行边界|监听127.0.0.1；H2内存、关闭控制台；仅公开的演示账号，不得部署到公网|

## API合同
GET /api/csrf 返回 headerName 与 token，并设置会话。POST /api/login 使用 application/x-www-form-urlencoded 的 username/password 与 X-CSRF-TOKEN。登录后重新 GET /api/csrf（框架轮换会话与CSRF）。其余写接口使用 application/json。

POST /api/orders 请求 `{"productId":1,"quantity":2}`；GET /api/orders/{id}；POST /api/orders/{id}/cancel；POST /api/logout。

业务/校验错误结构为 status/message；认证与CSRF错误由框架处理，不保证相同错误正文。无支付、发货、后台管理API；SHIPPED仅测试夹具用于验证非法状态。取消幂等不代表创建订单幂等，重试下单可能创建新订单。
