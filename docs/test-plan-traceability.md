# 测试计划与需求追踪

## 策略与准入/退出
先评审需求边界，再运行 JUnit5 业务集成测试（真实Spring/JPA/H2，非Mockito单元测试），REST Assured随机端口HTTP集成测试，最后对独立启动jar做Node HTTP端到端验证。每个测试前重置订单/商品，测试运行串行；竞争用例内部才启动两个线程。Maven verify同时运行Surefire与Failsafe；仅test不含HTTP IT。

准入：Java21、校验过的Maven3.9.9、依赖可下载。退出：verify退出0、报告无失败错误、独立启动E2E通过；所有限制披露。失败先保留原始日志，修改后回归。测试不输出会话或CSRF值；公开演示密码不是真实账号凭证。

## 可执行用例映射（方法名即测试ID）
|需求|OrderServiceTest|OrderApiIT|
|---|---|---|
|R1|—|publicProducts|
|R2|—|loginRejectsWrongPassword, anonymousCannotReadOrders, anonymousWithCsrfCannotCreate, csrfRequiredEvenAfterLogin, logoutInvalidatesSession|
|R3|quantityBoundary(-1,0,101), maximumQuantityAcceptedWhenStockAvailable, exactStockBoundary|invalidQuantity(0,-1,101,null,1.5,abc), missingFieldsAndMalformedJson|
|R4|exactMoneyAndStock, insufficientStockRollsBack, missingProductDoesNotCreateOrder, missingOrder|insufficientStockIsAtomic, nonexistentResources, completeLifecycle|
|R5|otherOwnerCannotReadOrCancel|anotherUserCannotAccessOrCancel|
|R6|cancelTwiceRestoresOnce, invalidStateCannotRestoreStock|completeLifecycle|
|R7|simultaneousOrdersCannotOversell, simultaneousCancellationRestoresOnce|—|
|R8|源码配置审查|独立jar启动日志与 tools/e2e.mjs|

每项实际断言、输入与准备步骤以 src/test/java/lab 下同名方法为准；参数化每个输入算一次执行，不能把HTTP请求数当测试用例数。最终数量由XML汇总，不预填通过数。

## 风险与未覆盖
H2不等同MySQL/PostgreSQL；两个线程一次竞争不构成压力/性能或分布式一致性证明。未做浏览器兼容、生产TLS、真实支付、跨实例会话、渗透或负载测试。HTTP仅localhost，cookie因此未启用Secure；公开noop密码仅学习夹具，不能用于真实服务。会话固定攻击防护与CSRF由Spring默认机制提供，本项目不声称全面安全审计。缺少创建幂等键、限流、迁移、审计与生产监控。

## 真实执行结果
执行环境、命令、结果与明确未覆盖项见 `docs/execution-record.md`；原始XML含本机环境属性，不公开。当前公开版本基于较新的实跑XML：Surefire14 + Failsafe21 =35项，0 failures/errors/skipped；详见 evidence/test-report.md。独立jar启动14步真实HTTP E2E记录在 `evidence/boot-e2e.json`。参数化展开数字是测试运行数，不是方法数或请求数。

## 人工学习/复现建议（未声称已完成）
解释事务代理和锁边界；对照XML找到每个用例；修改数据并预测金额与库存；解释401/403/409差异；自己运行工具并记录结果。面试前必须能独立讲清这些内容，不把AI生成或当前自动执行说成本人已独立完成。

## 当前版本补充映射
- R1／页面静态资源：homepageAndAssetsArePublic。
- R2／会话与CSRF：anonymousCannotListOrders、csrfStillRequiredForLoginAndLogout。
- R5／本人订单列表隔离与排序：ownOrderListIsFilteredAndNewestFirst。
- 10项浏览器检查为单独历史验收记录，不计入35项JUnit执行数，也不代表全面浏览器兼容测试。
