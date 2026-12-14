# FamilySpace 阿里云服务器部署说明

本项目仍然支持本地 Windows 开发启动；如果要长期给用户访问，建议部署到阿里云 ECS，并把域名解析到服务器或继续使用 Cloudflare Tunnel 固定域名。

## 1. ECS 推荐配置

- 系统：Ubuntu 22.04 LTS 或 Alibaba Cloud Linux 3
- CPU/内存：2 核 4G 起步
- 磁盘：40G 起步
- 安全组开放：80、443；如直接暴露开发端口，临时开放 5173、8080，但正式部署不建议直接暴露。

## 2. 服务器永久数据目录

服务器上也要把数据独立出来，不放在代码目录：

```bash
sudo mkdir -p /data/familyspace/db /data/familyspace/uploads /data/familyspace/backup
sudo chown -R $USER:$USER /data/familyspace
```

如果部署到 Linux，请把 `backend/src/main/resources/application.yml` 中的路径改为：

```yaml
spring:
  datasource:
    url: "jdbc:h2:file:/data/familyspace/db/familyspace;MODE=MySQL;DATABASE_TO_LOWER=TRUE;AUTO_SERVER=TRUE"

app:
  data:
    db-dir: "/data/familyspace/db"
    backup-dir: "/data/familyspace/backup"
  upload:
    dir: "/data/familyspace/uploads"
```

## 3. 安装环境

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk maven nodejs npm unzip
java -version
mvn -v
node -v
npm -v
```

## 4. 启动后端

```bash
cd /你的项目路径/familyspace-starter/backend
mvn clean spring-boot:run
```

## 5. 启动前端

```bash
cd /你的项目路径/familyspace-starter/frontend
npm install
npm run dev -- --host 0.0.0.0
```

## 6. 固定公网域名

生产推荐使用：

```bash
cloudflared tunnel run familyspace
```

公网固定到：

```text
https://app.你的真实域名.com
```

不要再使用随机临时公网：

```bash
cloudflared tunnel --url http://localhost:5173
```

## 7. 备份数据库

```bash
mkdir -p /data/familyspace/backup
cp -r /data/familyspace/db /data/familyspace/backup/db_$(date +%Y%m%d_%H%M%S)
```
