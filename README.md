# 基于区块链的课程成绩认证系统

这是一个面向课程设计答辩的可交付演示系统，采用“链下业务数据 + 链上摘要存证”的架构，覆盖成绩提交、教务审核、凭证签发、公开验真、吊销更正和审计查看。

## 系统组成

| 模块 | 路径 | 说明 |
|---|---|---|
| 智能合约 | `chain/` | Hardhat 本地链与 `GradeCredentialRegistry` 合约 |
| 后端服务 | `backend/` | Spring Boot REST API、H2/MySQL、Web3j/Mock 链适配 |
| 前端工作台 | `frontend/` | Vue3 课程演示驾驶舱和五个业务工作区 |

## 快速启动

无 Docker 时可直接使用 H2 + mock 链完成课程演示：

```powershell
cd backend; mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

另开终端启动前端：

```powershell
cd frontend; npm run dev
```

浏览器打开：

```text
http://127.0.0.1:5173/
```

也可以使用 Docker Compose 一键启动 MySQL、Hardhat 本地链、后端和前端：

```powershell
$env:CHAIN_PRIVATE_KEY="<hardhat-dev-private-key>"
docker compose up --build -d
```

启动完成后访问：

```text
http://127.0.0.1:5173/
```

查看容器状态和日志：

```powershell
docker compose ps
docker compose logs -f chain backend frontend
```

停止服务：

```powershell
docker compose down
```

`CHAIN_PRIVATE_KEY` 只用于本地 Hardhat 开发链，请使用本地演示私钥，不要把真实私钥写入仓库。更多容器说明见 `DOCKER.md`。

使用真实 Hardhat 本地链时：

```powershell
cd chain; npm run node
```

另开终端部署合约，并把输出的地址配置给后端：

```powershell
cd chain; npm run deploy
```

```powershell
$env:CHAIN_MODE="web3j"; $env:CHAIN_CONTRACT_ADDRESS="0x..."; $env:CHAIN_PRIVATE_KEY="<hardhat-dev-private-key>"; cd backend; mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

## 演示账号

| 角色 | 账号 | 密码 |
|---|---|---|
| 任课教师 | `teacher` | `teacher123` |
| 教务管理员 | `registrar` | `registrar123` |
| 学生 | `student` | `student123` |
| 审计员 | `auditor` | `auditor123` |

## 课堂演示路径

1. 打开前端后进入“演示驾驶舱”。
2. 查看系统总览，确认链模式、合约配置、成绩数、凭证数和审计数。
3. 点击“运行黄金路径”，系统会依次完成教师登录、成绩提交、教务登录、审核、签发和公开验真。
4. 在“本次演示凭证”复制 `recordId` 或 JSON，可切到“公开验真”复核。
5. 在“公开验真”查看链上证明：链上状态、摘要比对、链上签发人、元数据 URI、链网络和合约地址。
6. 切到“教务审核”对有效凭证执行更正或吊销。
7. 切到“审计日志”查看操作日志和验真日志。

## 验收命令

```powershell
cd chain; npm test
```

```powershell
cd backend; mvn test
```

```powershell
cd frontend; npm run build
```

## 交付说明

- `deep-research-report.md` 是实现文档，包含架构、数据模型、API、启动和验收说明。
- 前端第一屏是业务工作台，不是介绍页，适合课堂现场演示。
- 默认演示账号、mock 链和 H2 库只用于课程环境；生产化需要接入统一认证、独立密钥、正式链节点和运维监控。
