# 执行记录（公开整理版）

已有记录执行日期：2026-12-21；公开整理日期：2026-12-27。此次整理未重新运行测试。

较新完整离线 verify 的 Surefire 14 项、Failsafe 21 项，0 failures/errors/skipped；来源为 target/offline-tests 下 XML，按参数化展开计数。具体用例、时间、来源校验值见 [公开报告](../evidence/test-report.md) 和 JSON。旧的31项执行不作为当前版本总数。

公开复现命令：`mvn -B -ntp verify`。原本机使用独立构建目录及离线依赖；本仓库不附带缓存、代理配置或本地工具。构建成功后 `java -jar target/order-testing-lab-1.0.0.jar`，仅监听127.0.0.1。运行时先停服务再重建，避免Windows占用JAR。

14步HTTP与10项浏览器检查是独立历史证据，不并入35项；HTTP记录早于当前UI版本。未公开原始环境日志、XML和浏览器配置。未声称个人独立开发、个人已复现或生产可用。
