# Docker 启动说明

本项目已经配置为 Docker Compose 一键启动，并默认使用本地 Hardhat 链。

## 启动

先确认 Docker Desktop 已启动，然后在项目根目录执行：

```powershell
cd D:\desktop\区块链
$env:CHAIN_PRIVATE_KEY="<hardhat-dev-private-key>"
docker compose up --build -d
```

启动完成后访问：

```text
http://127.0.0.1:5173/
```

## 容器组成

- `mysql`: MySQL 8.4，保存后端业务数据。
- `chain`: 本地 Hardhat 节点，启动后会自动部署 `GradeCredentialRegistry` 合约。
- `backend`: Spring Boot 后端，使用 `CHAIN_MODE=web3j` 连接 Hardhat 链。
- `frontend`: Nginx 托管前端静态文件，并把 `/api` 反向代理到后端。

## 查看状态和日志

```powershell
docker compose ps
```

```powershell
docker compose logs -f chain backend frontend
```

合约地址由 `chain` 容器启动时自动写入共享卷中的 `/chain-state/contract.env`，后端会等待这个文件出现后再启动。

## 停止

```powershell
docker compose down
```

如果想连 MySQL 数据和合约地址缓存一起清掉：

```powershell
docker compose down -v
```
