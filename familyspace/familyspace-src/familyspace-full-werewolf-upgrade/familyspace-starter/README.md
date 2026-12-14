# FamilySpace / 童梦家庭空间系统

基于 **Spring Boot + Vue 3 + 数据库** 的家庭社交娱乐平台项目骨架。

已经包含：

- 邮箱注册、邮箱登录、JWT 鉴权
- 用户资料完善
- 微信/QQ 登录接口骨架与配置位
- 朋友圈/空间动态发布、好友动态流
- 好友申请、同意好友、好友列表
- 群聊基础表、WebSocket/STOMP 群消息示例
- 游戏大厅、创建房间、加入房间、不足人数自动补 Bot、游戏操作日志
- 本地文件上传与文件元数据保存
- MySQL / PostgreSQL 建表示例
- Vue 3 + Vite + Pinia + Router 前端页面骨架

> 注意：斗地主、炸金花、麻将等只能做纯娱乐积分，不要加入充值、提现、现金兑换、赌博房间等功能。


## 本版本固定数据库与固定公网说明

本版本已经按最后要求改为固定数据目录：

```text
D:\familyspace-data\db
D:\familyspace-data\uploads
D:\familyspace-data\backup
```

后端 `application.yml` 已默认使用：

```yaml
spring.datasource.url: jdbc:h2:file:D:/familyspace-data/db/familyspace
app.upload.dir: D:/familyspace-data/uploads
```

以后更新项目时，只更新代码，不删除 `D:\familyspace-data`，用户账号、好友、群聊、动态、房间、对局记录就不会丢。

公网不再建议使用随机 Quick Tunnel：

```cmd
cloudflared tunnel --url http://localhost:5173
```

正式固定公网请使用 Cloudflare Named Tunnel：

```cmd
cloudflared tunnel run familyspace
```

固定访问地址示例：

```text
https://app.你的域名.com
```

详细步骤见：

```text
docs/固定数据库与固定公网部署说明.md
scripts/00-初始化永久数据目录.bat
scripts/01-启动后端-永久数据库.bat
scripts/02-启动前端.bat
scripts/03-启动固定公网Cloudflare.bat
scripts/04-备份永久数据库.bat
scripts/05-从旧项目迁移H2数据库到永久目录.bat
```

## 目录结构

```text
familyspace-starter
├─ backend/                 Spring Boot 后端
├─ frontend/                Vue 前端
├─ database/                MySQL / PostgreSQL SQL
├─ docker-compose.yml       可选：MySQL + MinIO 开发环境
└─ README.md
```

## 需要安装的工具

必装：

1. JDK 17 或更高版本
2. Maven 3.6.3 或更高版本
3. Node.js 20.19+ 或 22.12+
4. MySQL 8 或 PostgreSQL 15+
5. IntelliJ IDEA 或 VS Code
6. Postman / Apifox，用于测试接口
7. Git

可选：

1. Docker Desktop，用来启动 MySQL、PostgreSQL、MinIO
2. DBeaver / Navicat，用来查看数据库
3. Redis，后续做在线用户、消息缓存、匹配队列时再加
4. MinIO / 阿里 OSS / 腾讯 COS，后续替代本地文件上传

## 快速启动：后端

默认使用 H2 文件数据库，方便你先跑起来。后续可切换 MySQL/PostgreSQL。

```bash
cd backend
mvn spring-boot:run
```

访问：

```text
http://localhost:8080/actuator/health
```

## 快速启动：前端

```bash
cd frontend
npm install
npm run dev
```

访问：

```text
http://localhost:5173
```

## 切换 MySQL

先创建数据库：

```sql
CREATE DATABASE familyspace DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

然后修改 `backend/src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/familyspace?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: root
    password: 你的密码
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: update
```

## 测试账号流程

1. 打开前端登录页
2. 注册邮箱账号
3. 登录后自动保存 token
4. 到首页发布动态
5. 到游戏大厅创建房间并开始游戏，系统会自动补 Bot

## 第三方登录怎么继续做

`AuthController` 里已经预留：

```text
GET /api/auth/wechat/url
GET /api/auth/wechat/callback
GET /api/auth/qq/url
GET /api/auth/qq/callback
```

你需要去微信开放平台、QQ 互联申请网站应用，拿到：

```text
client-id / appid
client-secret / appkey
redirect-uri / 回调地址
```

然后在 `application.yml` 的 `app.oauth` 配置中填入即可。真实回调逻辑在 `OAuthService` 中补全。

## 推荐开发顺序

1. 先把邮箱登录、用户资料、前端路由跑通
2. 再做朋友圈动态、评论、点赞、图片上传
3. 再做好友系统、群聊 WebSocket
4. 先完成五子棋游戏规则和 Bot
5. 再做中国象棋
6. 最后再考虑斗地主、麻将、炸金花、狼人杀

## 说明

这是“课程设计 / 毕设 / 作品集”的起步骨架，不是一次性完整商业系统。代码重点是帮你把项目结构、接口风格、数据库模型和开发方向搭起来。
