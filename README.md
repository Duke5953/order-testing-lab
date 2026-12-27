# Order Testing Lab

订单服务与自动化测试实践：基于 AI 辅助搭建的个人学习项目，围绕下单、库存和订单取消开展测试练习，提供源码、运行说明及测试记录。

## 查看材料

- [真实测试报告（脱敏）](evidence/test-report.md)：当前较新记录 14＋21＝35 项，零失败／错误／跳过；不是本次重新执行。
- [逐项测试结果与来源校验值](evidence/test-results.json)
- [需求与验收标准](docs/requirements.md)
- [测试计划与需求追踪](docs/test-plan-traceability.md)
- [执行记录与限制](docs/execution-record.md)
- [Java业务及HTTP测试源码](src/test/java/lab)

## 本地运行

要求 Java 21、已安装 Maven（原执行 Maven 3.9.9）。首次需联网下载依赖。

```sh
mvn -B -ntp verify
java -jar target/order-testing-lab-1.0.0.jar
```

打开 http://127.0.0.1:8080/ 。下单、本人订单和取消页面，以及静态资源一并提供。请先停止正在运行的服务再重新打包，避免 Windows JAR 文件占用。

演示账号 `alice / alice-demo`、`bob / bob-demo` 是刻意公开的本机测试夹具，使用 noop 密码，不是真实凭证；仅允许本机运行，不得部署到公网或用于真实用户。H2内存数据会重置，无真实支付。

可选：应用独立启动后用 Node 22+ 运行 `node tools/e2e.mjs`；默认访问127.0.0.1:8080，覆盖写入本地 evidence/boot-e2e.json。请使用全新启动的演示数据。

## 证据边界

35项是JUnit参数化展开执行，不是35个独立测试方法。14步HTTP流程与10项Edge浏览器检查分别保留，绝不加入35项计数。早期31项记录与当前版本不同。公开报告从已有XML提取，不发布含环境属性的原始XML。文件时间顺序只作为选取较新报告的依据，不伪称重跑或历史字节级溯源。

有限H2双线程断言不等于压力测试、生产安全审计、跨数据库兼容或分布式正确性。本人仍需阅读代码、理解并亲自复现，不能把AI辅助或自动化执行冒称为个人已独立完成。

## 公开范围

仅发布白名单源码、POM、文档、脱敏报告及非敏感JSON；不包含简历或联系方式、.env、浏览器资料、会话、代理配置、工具二进制、依赖缓存、构建产物、原始XML或日志。代码公开不代表应用已部署；没有启用 GitHub Pages。
