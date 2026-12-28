---
sidebar_position: 72
title: 1.2.6 release
---

| Dinky 版本 | Flink 版本 | 二进制程序 | Source |
| --- | --- | --- | --- |
| 1.2.6 | 1.14 | [dinky-release-1.14-1.2.6.tar.gz](https://github.com/DataLinkDC/dinky/releases/download/v1.2.6/dinky-release-1.14-1.2.6.tar.gz) | [Source code (zip)](https://github.com/DataLinkDC/dinky/archive/refs/tags/v1.2.6.zip) |
| 1.2.6 | 1.15 | [dinky-release-1.15-1.2.6.tar.gz](https://github.com/DataLinkDC/dinky/releases/download/v1.2.6/dinky-release-1.15-1.2.6.tar.gz) | [Source code (zip)](https://github.com/DataLinkDC/dinky/archive/refs/tags/v1.2.6.zip) |
| 1.2.6 | 1.16 | [dinky-release-1.16-1.2.6.tar.gz](https://github.com/DataLinkDC/dinky/releases/download/v1.2.6/dinky-release-1.16-1.2.6.tar.gz) | [Source code (zip)](https://github.com/DataLinkDC/dinky/archive/refs/tags/v1.2.6.zip) |
| 1.2.6 | 1.17 | [dinky-release-1.17-1.2.6.tar.gz](https://github.com/DataLinkDC/dinky/releases/download/v1.2.6/dinky-release-1.17-1.2.6.tar.gz) | [Source code (zip)](https://github.com/DataLinkDC/dinky/archive/refs/tags/v1.2.6.zip) |
| 1.2.6 | 1.18 | [dinky-release-1.18-1.2.6.tar.gz](https://github.com/DataLinkDC/dinky/releases/download/v1.2.6/dinky-release-1.18-1.2.6.tar.gz) | [Source code (zip)](https://github.com/DataLinkDC/dinky/archive/refs/tags/v1.2.6.zip) |
| 1.2.6 | 1.19 | [dinky-release-1.19-1.2.6.tar.gz](https://github.com/DataLinkDC/dinky/releases/download/v1.2.6/dinky-release-1.19-1.2.6.tar.gz) | [Source code (zip)](https://github.com/DataLinkDC/dinky/archive/refs/tags/v1.2.6.zip) |
| 1.2.6 | 1.20 | [dinky-release-1.20-1.2.6.tar.gz](https://github.com/DataLinkDC/dinky/releases/download/v1.2.6/dinky-release-1.20-1.2.6.tar.gz) | [Source code (zip)](https://github.com/DataLinkDC/dinky/archive/refs/tags/v1.2.6.zip) |

## Dinky-1.2.6 发行说明

### 升级说明

:::warning 重要
v1.2.6 替换所有 Dinky 相关 jar 后直接重启即可。启动时 Flyway 会自动执行数据库迁移。本次新增一个迁移脚本 `V20261217.1.2.6__fix_token_list_permission.sql`（MySQL、PostgreSQL、H2），它会把「Token 令牌」菜单的权限标识从 `auth:token` 改为 `auth:token:list`，不需要手动执行 SQL。
:::

从 1.2.5 升级前，请先阅读下面的兼容性说明。1.2.6 加强了部分接口的登录和权限校验，已有的集成方式和角色权限可能需要调整。

#### 需要调整的集成和配置

1. **OpenAPI 调用需要携带 Token**（#4601）
   调用 `/openapi/**` 接口时必须携带有效的登录 Token 或在令牌管理中创建的 API Token，放在请求头 `dinky-token` 中。不带 Token 的调用会返回 401。请求以该 Token 对应用户的身份和租户执行，请确认该用户已加入对应租户并拥有所需权限。

2. **LOCAL 资源模式下的 `rs://` 资源访问**（#4605）
   `/download/downloadFromRs` 和 `/download/uploadFromRsByLocal` 现在要求已登录，或者在请求头 `token` 中携带全局设置里配置的 Dinky Token。如果 Dinky Token 仍是出厂默认值，即使携带了它也会被拒绝。
   - 如果使用 LOCAL 资源模式，并且有提交到远程集群（如 YARN、Kubernetes application 模式）的作业需要读取 `rs://` 资源，请在全局设置中把 Dinky Token 改成非默认值。
   - 请确认发布包 `jar/` 目录下的 `dinky-app-*-jar-with-dependencies.jar` 已替换为 1.2.6 版本。
   - 升级后，请重新提交需要读取 `rs://` 资源、且升级前仍在运行的作业。

3. **角色权限**
   以下接口现在会检查已有的菜单权限，没有相应权限的角色调用时会被拒绝：

   | 受影响的功能 | 需要的权限 | 相关 PR |
   | --- | --- | --- |
   | DataStudio 中选择 session 集群、Flink SQL Client 的集群列表（`/api/cluster/list`、`/listEnabledAll`、`/listSessionEnable`） | `registration:cluster:instance` | #4634 |
   | DataStudio 和运维中心作业列表中显示负责人（`/api/user/getUserListByTenantId`） | `auth:tenant:assignUser` | #4640 |
   | 设置中心 > 系统日志中查看日志内容（`/api/system/readFile`） | `settings:systemlog:loglist` | #4624 |
   | 数据源测试连接（`/api/database/testConnect`） | `registration:datasource:list:add` 或 `registration:datasource:list:edit` | #4622 |
   | 注册中心 > 集群配置列表（`/api/clusterConfiguration/list`） | `registration:cluster:config` | #4622 |
   | 修改全局设置（`/api/sysConfig/modifyConfig`） | 对应设置页的编辑权限之一 | #4634 |
   | 全局设置 > LDAP 的测试连接、加载用户、导入用户、测试登录 | `settings:globalsetting:ldap:edit` | #4640 |

   请按实际需要为相关角色分配这些权限。注意：分配 `auth:tenant:assignUser` 也会让该角色获得在租户中分配用户的权限。

4. **Paimon 依赖**（#4638）
   Paimon 相关依赖升级到 2.1.1（`paimon-bundle`、`paimon-s3`、`paimon-flink-1.20`）。这些 jar 不包含在发布包中，如果使用 Paimon，请把自行放置的 Paimon jar 替换为 2.1.1，并删除旧版本的 jar，避免版本冲突。不使用 Paimon 则无需处理。

5. **H2 控制台默认关闭**（#4609）
   使用 H2 配置时，H2 控制台（`/api/h2`）默认关闭。如需开启，请设置环境变量 `H2_CONSOLE_ENABLED=true` 或配置 `spring.h2.console.enabled=true`，开启后只能从本机访问。使用 MySQL 或 PostgreSQL 的部署不受影响。

6. **JVM 参数**（#4573）
   启动脚本 `bin/auto.sh` 现在读取环境变量 `JVM_OPTS`，设置后会整段替换默认参数。物理机默认值为 `-Xms512M -Xmx2048M`，Docker 镜像默认值为 `-XX:+UseContainerSupport -XX:MaxRAMPercentage=70.0`。默认参数中不再包含 `-XX:PermSize` 和 `-XX:MaxPermSize`。

#### 建议升级前后检查的内容

- **数据源 JDBC URL**（#4622、#4632）：数据源的测试连接、保存和心跳会校验 JDBC URL。URL 必须使用受支持的前缀并包含主机，Oracle 的 TNS DESCRIPTION 写法（`jdbc:oracle:thin:@(DESCRIPTION=...)`）不再被接受。URL 中也不能包含 `allowLoadLocalInfile`、`autoDeserialize`、`socketFactory` 等参数。请检查已有数据源的 URL。
- **全局设置中的敏感配置**（#4603、#4643）：Dinky Token、DolphinScheduler Token、LDAP 密码、OSS AccessKey/SecretKey 等配置在页面上以掩码显示。如果保存时提交的仍是掩码，1.2.6 会跳过该项更新，保留原值。如需修改这些配置，请重新输入完整的新值。
- **自定义告警模板和 UDF 模板**（#4618）：模板渲染使用了更严格的配置。内置模板不受影响。自定义模板如果使用了 `?new`、`?api`，或者调用了不允许的 Java 方法，渲染会失败，请检查自定义模板。
- **告警地址**（#4626）：钉钉、飞书、企业微信和 HTTP 告警的地址必须是 http/https 地址，并且不能包含 `user:pass@` 形式的用户信息。官方 webhook 和内网地址不受影响。
- **Flink Web UI、日志和指标**（#4614）：Flink 代理和作业的 JobManager/TaskManager 日志、指标接口需要登录，并且目标地址必须是已登记的集群地址。如果历史作业对应的集群实例已被删除，或记录的地址与集群实例不一致，相关页面可能无法打开。
- **Flink SQL Client**（#4607）：SQL Client 的 WebSocket 连接需要登录 Token，连接地址必须是已登记的集群地址。initSql 中只会替换已登记的全局变量，依赖表达式变量或 `:=` 定义变量的 initSql 行为可能与以前不同。
- **Hive、Presto 驱动**（#4636）：`presto-jdbc` 升级到 0.300，Hive 依赖不再引入 `jetty-all`，`nimbus-jose-jwt` 统一为 9.37.2。这些驱动不包含在发布包中。如果使用 Hive 或 Presto 数据源，建议在测试环境验证连接和元数据。

升级完成后，请重启服务，并刷新浏览器以加载新的前端页面。

### 新功能

- 支持通过 `JVM_OPTS` 环境变量自定义 JVM 内存参数 (#4573)
- 支持 StarRock 的 CDC 数据按目标表的列顺序写入 (#4572)

### 修复

- 修复向 k8s session 提交任务时的 Kerberos 认证问题，以及首次配置邮件告警时可能出现的空指针异常 (#4540)
- 修复注册中心翻页时的分页错误 (#4542)
- 修复 CDCSOURCE 中 JDBC 数据源连接缓存名称冲突的问题 (#4563)
- 修复 MySQL `wait_timeout` 关闭空闲连接后，元数据数据源永久失效的问题 (#4571)
- 修复注册中心文档无法翻页的问题 (#4592)
- 修复项目目录树重复刷新的问题 (#4593)
- 修复创建根目录成功后弹窗再次弹出的问题 (#4594)
- 修复 PostgreSQL 下作业模型概览的问题 (#4595)
- 修复资源同名覆盖后本地 rs 缓存未刷新的问题 (#4596)
- 修复 JAR 作业从 savepoint 恢复时 `allowNonRestoredState` 不生效的问题 (#4597)
- 元数据查询改用布尔字面量和可移植的 SQL，修复 PostgreSQL 作为元数据库时的查询错误 (#4598)
- 修复重命名普通资源文件时物理文件未同步重命名的问题 (#4599)
- 修复管理员无法查看令牌列表的问题，以及保存全局设置时脱敏显示值覆盖原配置的问题 (#4643)

### 优化

- 优化大规模目录结构（2000+）下目录树的加载性能 (#4562)
- 优化告警发送地址处理 (#4626)
- 优化数据源连接和集群配置处理 (#4622)
- 优化模板渲染 (#4618)
- 优化 Flink 代理和地址处理 (#4614)
- 优化 zip 解压路径处理 (#4628)
- 优化系统文件读取 (#4624)
- 优化目录上传路径处理 (#4616)
- 优化 ProTable 排序和筛选字段处理 (#4611)
- 优化 LDAP 登录过滤器处理 (#4620)
- 优化默认 H2 控制台配置 (#4609)
- 优化 OpenAPI 请求处理 (#4601)
- 优化系统配置显示，敏感配置以掩码显示，获取系统配置需要登录 (#4603)
- 优化本地资源上传处理 (#4605)
- 优化集群、配置、令牌和系统文件接口的权限检查 (#4634)
- 优化 SQL Gateway 握手和连接处理 (#4607)
- 优化数据源 JDBC 连接参数处理 (#4632)
- 更新 Hive、Presto 和 Hadoop 认证客户端依赖 (#4636)
- 对齐 Paimon catalog 依赖 (#4638)
- 用户被禁用或删除后，其登录会话立即失效；删除令牌后，该令牌立即失效 (#4642)
- 加强 LDAP 导入和用户列表查询的检查 (#4640)

### 贡献者

- @aiwenmo
- @mengyejiang
- @coderworld321
- @zhuxt2015
