# 真实测试执行摘要（脱敏公开版）

本报告于 2026-12-27 整理自 2026-12-21 已有 Maven 执行 XML，不是本次重新执行。
当前源码文件修改时间早于所选报告；导出源码 SHA-256 清单见 [JSON](test-results.json)。时间顺序不等于历史源码字节一致性的证明。

**合计：35 项参数化展开执行，0 failures、0 errors、0 skipped。业务集成测试 14 项，HTTP 集成测试 21 项。**

原始 XML 含本机路径和环境属性，不公开。JSON 只保留套件计数、用例名称、结果、耗时、原报告时间及校验值，未包含 properties、stdout、stderr。

环境：Windows 11、Java 21、Maven 3.9.9；Spring Boot / JPA / H2 / JUnit 5 / REST Assured。

复现：安装 Java 21 和 Maven 后在仓库根目录执行 `mvn -B -ntp verify`。首次需要下载依赖；这里没有打包本机 Maven 或依赖缓存。

|套件|执行数|失败|错误|跳过|
|---|---:|---:|---:|---:|
|lab.OrderServiceTest|14|0|0|0|
|lab.OrderApiIT|21|0|0|0|

## lab.OrderServiceTest

原报告时间：XML未提供时间字段；来源文件校验值见JSON。

|用例（参数化展开）|结果|
|---|---|
|`quantityBoundary(int)[1]`|passed|
|`quantityBoundary(int)[2]`|passed|
|`quantityBoundary(int)[3]`|passed|
|`maximumQuantityAcceptedWhenStockAvailable`|passed|
|`otherOwnerCannotReadOrCancel`|passed|
|`missingOrder`|passed|
|`cancelTwiceRestoresOnce`|passed|
|`insufficientStockRollsBack`|passed|
|`missingProductDoesNotCreateOrder`|passed|
|`invalidStateCannotRestoreStock`|passed|
|`simultaneousOrdersCannotOversell`|passed|
|`exactMoneyAndStock`|passed|
|`simultaneousCancellationRestoresOnce`|passed|
|`exactStockBoundary`|passed|

## lab.OrderApiIT

原报告时间：XML未提供时间字段；来源文件校验值见JSON。

|用例（参数化展开）|结果|
|---|---|
|`insufficientStockIsAtomic`|passed|
|`anotherUserCannotAccessOrCancel`|passed|
|`nonexistentResources`|passed|
|`publicProducts`|passed|
|`anonymousCannotReadOrders`|passed|
|`completeLifecycle`|passed|
|`csrfStillRequiredForLoginAndLogout`|passed|
|`missingFieldsAndMalformedJson`|passed|
|`logoutInvalidatesSession`|passed|
|`anonymousCannotListOrders`|passed|
|`ownOrderListIsFilteredAndNewestFirst`|passed|
|`homepageAndAssetsArePublic`|passed|
|`anonymousWithCsrfCannotCreate`|passed|
|`loginRejectsWrongPassword`|passed|
|`invalidQuantity(String)[1]`|passed|
|`invalidQuantity(String)[2]`|passed|
|`invalidQuantity(String)[3]`|passed|
|`invalidQuantity(String)[4]`|passed|
|`invalidQuantity(String)[5]`|passed|
|`invalidQuantity(String)[6]`|passed|
|`csrfRequiredEvenAfterLogin`|passed|

## 独立历史证据与限制

- [14 步 HTTP 端到端记录](boot-e2e.json)：早于当前 UI 版本的独立启动应用记录，不声称是当前源码的新一次执行。
- [10 项浏览器检查记录](ui-browser.json)：独立记录，不计入 35 项 JUnit 执行数；仅已安装 Edge 的有限流程。
- 早期 14＋17＝31 的记录属于旧版本，不能与当前 35 项混用。
- 本报告记录自动化测试执行结果；项目介绍与 AI 辅助使用说明见仓库首页，个人参与内容应结合实际复现记录说明。
- 仅本机 H2、有限双线程场景；不代表生产安全、压力、跨数据库或分布式一致性验证。
