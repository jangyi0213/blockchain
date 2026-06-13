# 基于区块链的课程成绩认证系统 MVP 开发文档

## 1. 项目目标

本项目面向课程设计场景，实现一个可运行、可演示、可验收的“课程成绩可信认证系统”。系统采用“链下主存储 + 链上摘要存证”的架构：成绩明文、用户、课程和凭证 JSON 保存在业务数据库中；区块链只保存不可逆摘要、记录编号、版本关系、签发人和吊销状态。

本 MVP 不重做完整教务系统，只覆盖成绩认证闭环：

1. 教师录入课程成绩。
2. 教务管理员审核成绩。
3. 教务管理员签发成绩凭证。
4. 系统计算规范化凭证摘要并写入 Hardhat 本地区块链。
5. 学生或第三方通过公开页面核验凭证。
6. 教务管理员可吊销或更正凭证，链上保留历史痕迹。
7. 审计人员可查看关键操作日志。

## 2. MVP 范围

### 2.1 必做功能

| 模块 | 功能 | 说明 |
|---|---|---|
| 本地认证 | 演示账号登录、角色识别、Bearer Token | 不接 CAS/OIDC |
| 成绩管理 | 创建成绩、查看列表、审核通过 | 成绩创建后进入待审核 |
| 凭证签发 | 生成凭证 JSON、计算摘要、调用合约上链 | 单课程成绩凭证 |
| 链上存证 | 签发、吊销、更正、摘要核验 | Hardhat 本地链 |
| 公开验真 | 使用 `recordId + credentialJson` 或 `recordId + digestHex` 验证 | 无需登录 |
| 审计日志 | 记录登录、提交、审核、签发、验真、吊销、更正 | 便于答辩展示 |
| 前端工作台 | 教师、教务、学生、验证、审计五个工作区 | 第一屏即业务系统 |
| 演示驾驶舱 | 系统总览、一键黄金路径、本次凭证证据 | 便于课堂演示和验收 |

### 2.2 暂不实现

| 能力 | MVP 处理方式 |
|---|---|
| FISCO BCOS | 作为扩展路线保留，MVP 使用 Hardhat 本地链 |
| 校园 CAS/OIDC | 使用本地演示账号和 token |
| PDF 生成 | MVP 只生成 JSON 凭证 |
| MinIO/OSS | MVP 凭证 JSON 存数据库 |
| GraphQL | MVP 只提供 REST API |
| WeIdentity/W3C VC/Blockcerts | 放入扩展计划 |
| 批量 Excel 导入 | 放入扩展计划 |

## 3. 技术栈

| 层次 | 技术 | 版本/说明 |
|---|---|---|
| 智能合约 | Solidity + Hardhat | Hardhat 3，本地链 `31337` |
| 后端 | Spring Boot + Maven | Spring Boot 3.5.14，Java 17 |
| 链交互 | Web3j | 工程实现使用 4.12.0 以兼容 Java 17；4.14.0 可在 Java 21+ 环境评估 |
| 数据库 | MySQL | Docker Compose 提供本地 MySQL |
| 前端 | Vue3 + TypeScript + Vite | 单页工作台 |
| 图标 | lucide-vue-next | 工具栏和操作按钮 |
| 测试 | Hardhat test、JUnit/MockMvc、Vite build、Playwright | 覆盖核心闭环 |

## 4. 总体架构

```mermaid
flowchart LR
    FE[Vue3 工作台] --> API[Spring Boot REST API]
    API --> DB[(MySQL)]
    API --> CHAIN_ADAPTER[ChainGateway]
    CHAIN_ADAPTER --> WEB3J[Web3j]
    WEB3J --> HH[Hardhat Local Node]
    HH --> SC[GradeCredentialRegistry]

    PUBLIC[公开验真页] --> API
    API --> AUDIT[审计日志]
    AUDIT --> DB
```

核心原则：

- 链上只保存 `recordId`、`studentIdHash`、`courseKey`、`gradeDigest`、`metadataURI`、状态和版本关系。
- 链下保存学生姓名、学号、课程名称、成绩和凭证 JSON。
- 所有写链动作由后端完成，前端不接触链上私钥。
- 更正不修改旧记录，而是“旧记录吊销 + 新记录签发 + `supersedes` 关联”。

## 5. 角色与演示账号

| 角色 | 账号 | 密码 | 权限 |
|---|---|---|---|
| 任课教师 | `teacher` | `teacher123` | 录入成绩、查看自己提交的成绩 |
| 教务管理员 | `registrar` | `registrar123` | 审核成绩、签发凭证、吊销、更正 |
| 学生 | `student` | `student123` | 查看凭证、复制验真材料 |
| 审计员 | `auditor` | `auditor123` | 查看审计日志和验证记录 |

## 6. 数据模型

### 6.1 核心表

| 表名 | 用途 |
|---|---|
| `user_account` | 演示用户、角色、账号状态 |
| `course_offering` | 开课信息 |
| `grade_submission` | 成绩提交、审核状态、链状态 |
| `transcript_certificate` | 凭证记录、凭证 JSON、链上摘要和状态 |
| `chain_anchor_task` | 上链任务、回执、失败信息 |
| `verification_log` | 公开验真日志 |
| `audit_log` | 内部操作审计 |

### 6.2 状态机

成绩状态：

```text
SUBMITTED -> APPROVED
SUBMITTED -> REJECTED
```

凭证状态：

```text
ACTIVE -> REVOKED
ACTIVE -> SUPERSEDED
```

链状态：

```text
NONE -> PENDING_CHAIN -> ANCHORED
PENDING_CHAIN -> FAILED
ANCHORED -> REVOKED
```

## 7. 摘要与标识规则

系统使用固定顺序生成规范化 JSON，再计算 Keccak-256：

```text
studentIdHash = keccak256(studentNo + ":" + schoolSalt)
courseKey = keccak256(courseCode + ":" + termCode)
gradeDigest = keccak256(canonicalCredentialJson)
recordId = keccak256("record:" + submissionId + ":" + issuedAt)
```

链上所有 `bytes32` 使用 `0x` 开头的 64 位十六进制字符串。公开验真时，用户可以提交完整凭证 JSON，也可以直接提交 `digestHex`。

## 8. 智能合约

合约文件：`chain/contracts/GradeCredentialRegistry.sol`

### 8.1 写接口

| 方法 | 权限 | 说明 |
|---|---|---|
| `grantIssuer(address issuer)` | owner | 授权签发账户 |
| `revokeIssuer(address issuer)` | owner | 撤销签发账户 |
| `issueCredential(bytes32 recordId, bytes32 studentIdHash, bytes32 courseKey, bytes32 gradeDigest, string metadataURI, bytes32 supersedes)` | issuer | 签发凭证 |
| `revokeCredential(bytes32 recordId, uint8 revokeCode)` | issuer | 吊销凭证 |
| `correctCredential(bytes32 oldRecordId, bytes32 newRecordId, bytes32 studentIdHash, bytes32 courseKey, bytes32 gradeDigest, string metadataURI)` | issuer | 更正并签发新版本 |

### 8.2 读接口

| 方法 | 说明 |
|---|---|
| `getCredential(bytes32 recordId)` | 查询链上凭证详情 |
| `verifyCredential(bytes32 recordId, bytes32 expectedDigest)` | 返回摘要是否匹配、记录状态、签发人和版本关系 |

### 8.3 事件

| 事件 | 用途 |
|---|---|
| `IssuerGranted` | 授权审计 |
| `IssuerRevoked` | 权限变更审计 |
| `CredentialIssued` | 签发回执 |
| `CredentialRevoked` | 吊销回执 |
| `CredentialCorrected` | 更正回执 |

## 9. REST API

统一响应：

```json
{
  "code": "OK",
  "message": "success",
  "data": {}
}
```

### 9.1 认证

```http
POST /api/auth/login
Content-Type: application/json
```

```json
{
  "username": "teacher",
  "password": "teacher123"
}
```

### 9.2 成绩

```http
POST /api/grade-submissions
Authorization: Bearer <token>
Content-Type: application/json
```

```json
{
  "courseOfferingId": 1,
  "studentNo": "2023123456",
  "studentName": "陈一",
  "rawScore": 93.5,
  "finalGrade": "A",
  "gradePoint": 4.0,
  "remark": "课程成绩已复核"
}
```

```http
GET /api/grade-submissions
Authorization: Bearer <token>
```

```http
POST /api/grade-submissions/{id}/approve
Authorization: Bearer <token>
```

### 9.3 凭证

```http
POST /api/credentials/issue
Authorization: Bearer <token>
Content-Type: application/json
```

```json
{
  "submissionId": 1,
  "credentialType": "COURSE_GRADE",
  "templateCode": "GRADE_CERT_V1",
  "shareMode": "JSON"
}
```

```http
GET /api/credentials/{recordId}
Authorization: Bearer <token>
```

```http
GET /api/credentials
Authorization: Bearer <token>
```

```http
POST /api/credentials/{recordId}/revoke
Authorization: Bearer <token>
Content-Type: application/json
```

```json
{
  "revokeCode": 1,
  "reason": "教务更正后作废"
}
```

```http
POST /api/credentials/{recordId}/correct
Authorization: Bearer <token>
Content-Type: application/json
```

```json
{
  "rawScore": 95.0,
  "finalGrade": "A",
  "gradePoint": 4.0,
  "reason": "复查后更正成绩"
}
```

### 9.4 公开验真

```http
POST /api/verify
Content-Type: application/json
```

```json
{
  "recordId": "0x...",
  "credentialJson": "{...}"
}
```

或：

```json
{
  "recordId": "0x...",
  "digestHex": "0x..."
}
```

返回：

```json
{
  "valid": true,
  "resultCode": "VALID",
  "recordStatus": "ACTIVE",
  "chainStatus": "ACTIVE",
  "digestHex": "0x...",
  "digestMatched": true,
  "chainAccepted": true,
  "txHash": "0x...",
  "blockNo": 12,
  "chainIssuer": "0x...",
  "metadataUri": "db://credential/0x...",
  "chainMode": "web3j",
  "chainId": "31337",
  "contractAddress": "0x..."
}
```

前端会把这些字段作为“链上证明”展示：链上状态、链上签发人、元数据 URI、链网络、合约地址、摘要比对结果和链上验真结果。

### 9.5 审计

```http
GET /api/audit-logs
Authorization: Bearer <token>
```

```http
GET /api/verification-logs
Authorization: Bearer <token>
```

### 9.6 系统概览

```http
GET /api/system/overview
```

该接口公开只读，不需要登录，用于前端演示驾驶舱展示课程数、成绩数、凭证数、链模式、链 ID、合约地址配置状态、审计日志数和验真日志数。接口不会返回链私钥。

## 10. 前端页面

前端第一屏为工作台，不做介绍页。

| 工作区 | 目标用户 | 主要控件 |
|---|---|---|
| 教师录入 | 任课教师 | 成绩表单、提交按钮、课程选择 |
| 教务审核 | 教务管理员 | 待审核列表、审核按钮、签发按钮、吊销/更正入口 |
| 学生凭证 | 学生 | 凭证列表、复制 `recordId`、复制 JSON |
| 公开验真 | 第三方 | `recordId` 输入、凭证 JSON 输入、摘要输入、验真结果 |
| 审计日志 | 审计员 | 操作日志、验证日志 |
| 演示驾驶舱 | 答辩演示者 | 系统状态、链配置、黄金路径按钮、演示凭证 |

设计风格采用安静、密集、校务后台式界面：左侧导航，顶部身份切换，主体为表单和数据表格。按钮使用图标 + 文本，状态使用明确色标，不使用营销式 hero。

## 11. 启动部署

### 11.1 启动 MySQL

```powershell
docker compose up -d mysql
```

### 11.2 安装并测试合约

```powershell
cd chain
npm install
npm test
```

### 11.3 启动 Hardhat 本地链

```powershell
cd chain
npm run node
```

### 11.4 部署合约

另开终端：

```powershell
cd chain
npm run deploy
```

部署脚本会输出 `GradeCredentialRegistry` 合约地址。将地址配置给后端：

```powershell
$env:CHAIN_MODE="web3j"
$env:CHAIN_CONTRACT_ADDRESS="0x..."
```

### 11.5 启动后端

```powershell
cd backend
mvn spring-boot:run
```

默认 API 地址：

```text
http://localhost:8080/api
```

如果本机没有启动 Docker Desktop，可用 H2 本地文件库完成演示：

```powershell
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

### 11.6 启动前端

```powershell
cd frontend
npm install
npm run dev
```

默认前端地址：

```text
http://localhost:5173
```

## 12. 测试验收

### 12.1 自动化测试

```powershell
cd chain
npm test
```

```powershell
cd backend
mvn test
```

```powershell
cd frontend
npm run build
```

### 12.2 联调验收路径

1. 用 `teacher / teacher123` 登录。
2. 创建一条课程成绩。
3. 切换到 `registrar / registrar123`。
4. 审核该成绩。
5. 签发凭证。
6. 复制 `recordId` 和凭证 JSON。
7. 打开公开验真工作区并提交验真。
8. 确认返回 `VALID`。
9. 教务管理员吊销该凭证。
10. 再次验真，确认返回 `REVOKED` 或 `valid=false`。
11. 执行更正，确认旧凭证作废，新凭证可验真。
12. 切换到 `auditor / auditor123`，查看审计日志。

也可以在前端“演示驾驶舱”点击“运行黄金路径”，自动完成教师登录、创建成绩、教务登录、审核、签发和公开验真，并保留本次演示凭证的 `recordId`、摘要和 JSON。

## 13. 扩展计划

| 阶段 | 能力 |
|---|---|
| 二期 | Excel 批量导入、PDF 凭证、MinIO 对象存储、分页筛选 |
| 三期 | FISCO BCOS 适配器、WeBASE-Sign、校园 CAS/OIDC |
| 四期 | W3C VC/WeIdentity、跨校读验证、国密算法评估 |
| 五期 | Prometheus/Grafana 监控、链上链下对账任务、灾备演练 |

## 14. 参考资料

- Spring Boot 3.5 System Requirements: https://docs.spring.io/spring-boot/3.5/system-requirements.html
- Hardhat 3 Getting Started: https://hardhat.org/docs/getting-started
- Vite: https://vite.dev/
- Web3j Developer Guide: https://docs.web3j.io/4.14.0/references/developer_guide/
