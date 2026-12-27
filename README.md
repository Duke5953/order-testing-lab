# Order Testing Lab

订单服务与自动化测试实践：AI 辅助搭建的个人项目，围绕下单、库存和订单取消提供可运行服务、自动化测试、需求追踪及执行记录。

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

35项按JUnit参数化展开计数；14步HTTP流程与10项Edge浏览器检查单独展示。报告整理自已有XML，执行日期、版本关系和来源校验信息详见[测试报告](evidence/test-report.md)。

验证覆盖H2环境下的业务、接口及有限双线程竞争场景；压力、安全审计、跨数据库兼容及分布式一致性不在本次范围内。项目定位为个人实践，AI辅助用于搭建与测试材料整理；个人参与和复现情况以实际操作记录为准。

## 公开范围

仓库提供源码、构建配置、项目文档与脱敏测试记录。运行方式为本地启动，暂无在线演示；个人资料、环境配置与原始环境日志不随仓库发布。
