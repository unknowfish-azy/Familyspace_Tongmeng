# FamilySpace · 童梦空间

> 「童梦空间」是一个集**即时通讯 + 社交动态 + 多款在线棋牌桌游 + AI 助手 + 后台管理**于一体的全栈 Web 应用，可作为课程设计与作品集演示项目。

本项目采用前后端分离架构：后端基于 **Spring Boot 4 + Java 17**，前端基于 **Vue 3 + Vite + Element Plus**，数据层支持 **MySQL / PostgreSQL / H2**，通过 **WebSocket(STOMP)** 实现聊天与对局实时交互，并内置可插拔的 **AI 游戏 Bot 与小梦 AI 助手**。

---

## 目录

- [功能特性](#功能特性)
- [技术栈](#技术栈)
- [仓库目录结构](#仓库目录结构)
- [环境要求](#环境要求)
- [快速开始](#快速开始)
- [配置说明](#配置说明)
- [数据库](#数据库)
- [管理员体系](#管理员体系)
- [API 概览](#api-概览)
- [部署说明](#部署说明)
- [配套资料](#配套资料)
- [安全与隐私说明](#安全与隐私说明)
- [常见问题](#常见问题)
- [许可证](#许可证)

---

## 功能特性

### 社交与通讯
- **账号体系**：真实邮箱注册 + 邮箱验证码、系统 ID / 邮箱 + 密码登录、验证码防刷、封禁账号邮箱不可重复注册。
- **好友系统**：好友申请、同意 / 拒绝、好友列表与关系管理。
- **群组与聊天**：群组管理、REST + WebSocket 实时聊天（STOMP）、消息持久化。
- **朋友圈动态**：发帖、图片媒体、点赞、评论。
- **文件与头像**：文件上传、本地存储与静态资源映射。

### 小游戏大厅（多款可玩对局）
- **五子棋（Gomoku）**：房间对局、悔棋请求、实时棋盘刷新。
- **中国象棋（Chinese Chess）**：完整走子、悔棋、最新行动面板。
- **斗地主（Doudizhu）**：发牌、出牌、Bot 补位、麻将/斗地主风格界面。
- **大众麻将（Mahjong）**：房间对局与 Bot。
- **狼人杀（Werewolf）**：6–15 人板子，狼人 / 平民 / 预言家 / 女巫 / 猎人 / 守卫 / 白痴等角色，完整状态机（夜晚行动 → 天亮公布 → 白天发言 → 放逐投票 → 猎人开枪 → 胜负判定），Bot 自动行为、对局复盘与导出。
- **房间号系统**：真实房间号复制、跨端（手机 / PC）房间名称联动。
- **Bot 补位**：真人与 Bot 混合对战，AI 插件自动托管。

### AI 能力
- **小梦 AI 助手**：全站悬浮窗（可拖拽 / 关闭 / 手机端抽屉），支持全站问答、游戏提示、上局复盘分析、群聊总结、狼人杀 AI 法官台词。
- **多模型预留**：DeepSeek（默认）、豆包、元宝等 OpenAI 兼容接口；外部 AI 不可用时自动回落本地规则 AI。
- **限流与日志**：按角色每日额度（普通 50 / 管理员 200 / 超管 10000）、调用日志、封禁用户禁用。
- **游戏 AI 插件系统**：五子棋、象棋、麻将、斗地主、狼人杀策略插件，支持统一注册与调度。

### 管理与运维
- **三级管理员**：`SUPER_ADMIN`（终极）/ `ADMIN`（分派）/ `USER`（普通）。
- **管理后台**：用户管理、封禁 / 禁言、申诉处理、管理员分派、游戏房间治理（单个删除 / 批量清理）。
- **数据运维**：数据库备份、H2 → 永久目录迁移、固定公网（Cloudflare Tunnel）与阿里云部署脚本。

> 说明：狼人杀当前为“文字流程可玩版”，定位为课程设计 / 毕业设计 / 作品集演示；正式商用实时语音版还需接入 WebSocket 房间广播、语音 SDK/WebRTC、麦序倒计时、私密身份下发、完整服务端状态机与风控。

---

## 技术栈

| 层次 | 技术 |
| --- | --- |
| 后端框架 | Spring Boot 4.0.6、Spring MVC、Spring Security、Spring Data JPA、Spring Validation |
| 认证鉴权 | JWT（jjwt 0.12.6）、邮箱验证码、OAuth 预留（微信 / QQ） |
| 实时通信 | Spring WebSocket + STOMP、前端 @stomp/stompjs / sockjs-client |
| 数据库 | MySQL 8.4 / PostgreSQL / H2（运行时可切换） |
| 邮件 | Spring Boot Starter Mail（SMTP，未配置时验证码写入日志） |
| 文件存储 | 本地磁盘存储 + 静态资源映射（预留 MinIO 配置） |
| AI 接入 | DeepSeek / 豆包 / 元宝 OpenAI 兼容接口 + 本地规则回落 |
| 前端框架 | Vue 3.5、Vite 8、Element Plus 2.9、Pinia 2.3、vue-router 4.5、axios 1.7、lodash-es |
| 部署运维 | Docker Compose、Cloudflare Tunnel、阿里云部署脚本、Maven 打包 |

---

## 仓库目录结构

```
Familyspace_Tongmeng/
├── README.md                          # 本文档
└── familyspace/                       # 项目主体归档
    ├── familyspace-src/
    │   └── familyspace-full-werewolf-upgrade/
    │       └── familyspace-starter/   # ★ 主项目（可独立运行）
    │           ├── backend/           # Spring Boot 后端
    │           │   ├── pom.xml
    │           │   └── src/main/java/com/familyspace/
    │           │       ├── FamilySpaceApplication.java   # 启动类
    │           │       ├── admin/     # 管理与申诉
    │           │       ├── ai/        # AI 助手与游戏 Bot 插件
    │           │       ├── auth/      # 认证 / 邮箱验证 / OAuth
    │           │       ├── chat/      # 聊天 REST + WebSocket
    │           │       ├── common/    # 统一响应 / 异常处理
    │           │       ├── config/    # 安全 / WS / MVC / 初始化配置
    │           │       ├── file/      # 文件存储
    │           │       ├── friend/    # 好友关系
    │           │       ├── game/      # 对局 / 房间 / 复盘（含 werewolf 子包）
    │           │       ├── group/     # 群组
    │           │       ├── security/  # JWT 过滤器 / Token
    │           │       ├── social/    # 动态 / 点赞 / 评论
    │           │       └── user/      # 用户账户与资料
    │           ├── frontend/          # Vue 3 前端（src 源码已恢复）
    │           │   ├── src/           # 37 个 Vue/JS/CSS 源文件
    │           │   ├── package.json
    │           │   ├── vite.config.js
    │           │   └── index.html
    │           ├── database/          # MySQL / PostgreSQL 建表脚本
    │           ├── docs/              # 功能与整改说明文档（12 篇）
    │           ├── deploy/aliyun/     # 阿里云部署说明与命令
    │           ├── scripts/           # Windows .bat / Linux .sh 启动运维脚本
    │           ├── cloudflare/        # Cloudflare Tunnel 配置样例
    │           ├── docker-compose.yml # MySQL + MinIO 编排
    │           └── 启动命令.txt
    ├── familyspace-admin-room-cleanup/   # 管理员房间清理 / 实时刷新补丁副本
    ├── familyspace-board-undo-refresh/   # 棋盘悔棋 / 刷新补丁副本
    ├── familyspace-data/                 # 运行数据（db / logs / uploads / backup）
    └── familyspace-backup/               # 历史 jar / sql / 前端压缩包备份
```

> 补丁副本（`*-cleanup`、`*-undo-refresh`）中的源码目录为空壳，仅保留其 `docs/` 变更说明与 `database/` 迁移脚本，作为版本演进记录；**请以 `familyspace-starter` 为主项目**。

---

## 环境要求

| 组件 | 版本要求 |
| --- | --- |
| JDK | 17 及以上 |
| Maven | 3.8+ |
| Node.js | 18+（Vite 8 建议 Node 20.19+ / 22.12+） |
| MySQL | 8.0 / 8.4（或使用 H2 / PostgreSQL） |
| 浏览器 | 现代浏览器（Chrome / Edge） |

---

## 快速开始

### 1. 启动数据库（可选，H2 模式可跳过）

使用 Docker Compose 一键启动 MySQL 8.4 与 MinIO：

```bash
cd familyspace/familyspace-src/familyspace-full-werewolf-upgrade/familyspace-starter
docker compose up -d
```

或手动启动本机 MySQL，并创建数据库 `familyspace` 与用户 `familyspace`（见 `database/create_familyspace_mysql_root.sql`）。

### 2. 初始化数据库结构

```bash
mysql -u root -p familyspace < database/mysql_schema.sql
```

PostgreSQL 用户执行 `database/postgresql_schema.sql`。

### 3. 启动后端

```bash
cd backend
mvn clean spring-boot:run
```

Windows 用户也可双击 `scripts/01-启动后端-永久数据库.bat`。后端默认运行于 `http://localhost:8080`。

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

Windows 用户也可双击 `scripts/03-启动前端.bat`。前端默认运行于 `http://localhost:5173`。

### 5. 访问

浏览器打开 <http://localhost:5173>，使用注册的邮箱账号登录，或使用内置终极管理员账号（见下节）。

---

## 配置说明

后端核心配置为 `backend/src/main/resources/application.yml`，本地调试配置为 `application-local.yml`。**敏感信息均已改为环境变量占位符**，可通过环境变量注入：

| 环境变量 | 说明 | 默认值（仅本地开发） |
| --- | --- | --- |
| `DB_PASSWORD` | 数据库密码 | `familyspace123` |
| `ADMIN_EMAIL` | 终极管理员邮箱 | `admin@familyspace.local` |
| `ADMIN_PASSWORD` | 终极管理员密码 | `Admin123456` |
| `JWT_SECRET` | JWT 签名密钥（生产必须 ≥32 字节并自定义） | 内置开发占位值 |
| `DEEPSEEK_API_KEY` | DeepSeek API Key | 空（需自行配置） |
| `MYSQL_ROOT_PASSWORD` / `MYSQL_PASSWORD` / `MINIO_ROOT_PASSWORD` | Docker Compose 密码 | `familyspace123` |

常用可调项：
- `server.port`：后端端口（默认 8080）。
- `app.mail.dev-return-code`：未配置 SMTP 时是否在接口返回验证码（本地调试可设 `true`）。
- `app.ai.enabled` / `app.ai.provider`：AI 助手开关与默认供应商。
- `app.ai.limits.*`：各角色每日 AI 调用额度。
- `spring.datasource.url`：数据库连接串；切换 H2 / PostgreSQL 时同步修改 `driver-class-name` 与依赖。

> ⚠️ 生产部署前请务必修改所有默认密码、JWT 密钥，并配置真实 SMTP 与 AI API Key。

---

## 数据库

`database/` 目录提供三种 schema：
- `mysql_schema.sql`：MySQL 建表脚本（推荐）。
- `postgresql_schema.sql`：PostgreSQL 建表脚本。
- `create_familyspace_mysql_root.sql`：创建数据库与授权用户。

JPA 采用 `ddl-auto: update`，首次启动会自动补齐表结构。运行数据（数据库文件、上传文件、备份、日志）默认落在固定目录（Windows 为 `D:\familyspace-data`，Linux 服务器为 `/opt/familyspace-data`），更新项目时请勿删除该目录。

---

## 管理员体系

| 角色 | 权限 |
| --- | --- |
| `SUPER_ADMIN` | 终极管理员：分派管理员、全站管理、房间批量清理、最高 AI 额度 |
| `ADMIN` | 分派管理员：用户管理、申诉处理、房间治理 |
| `USER` | 普通用户 |

内置终极管理员（本地默认，生产环境请修改）：
- 邮箱：`admin@familyspace.local`
- 密码：`Admin123456`
- 管理后台：登录后访问 `/admin`

---

## API 概览

后端统一响应封装为 `ApiResponse`，异常经 `GlobalExceptionHandler` 处理。主要接口前缀：

| 前缀 | 功能 |
| --- | --- |
| `/api/auth/**` | 注册、登录、邮箱验证码、OAuth |
| `/api/users/**` | 用户信息与资料 |
| `/api/friends/**` | 好友关系与申请 |
| `/api/groups/**` | 群组管理 |
| `/api/chat/**` | 聊天消息（REST + WebSocket） |
| `/api/social/**` | 动态、点赞、评论 |
| `/api/games/**` | 房间、对局、行动日志、复盘 |
| `/api/ai/**` | AI 对话、提示、复盘、群总结、法官播报（需登录） |
| `/api/admin/**` | 管理后台接口（需管理员权限） |
| `/api/files/**` | 文件上传与访问 |
| `/actuator/health` | 健康检查 |

WebSocket 端点由 `WebSocketConfig` 配置，前端通过 `composables/useGameWebSocket.js` 接入。

---

## 部署说明

- **本地 / 局域网**：按[快速开始](#快速开始)运行即可。
- **固定公网（Cloudflare Tunnel）**：参见 `cloudflare/config.example.yml`、`scripts/03-启动固定公网Cloudflare.bat` 与 `docs/固定数据库与固定公网部署说明.md`。
- **阿里云服务器**：参见 `deploy/aliyun/README-阿里云服务器部署说明.md` 与 `scripts/aliyun-*.sh`，配合 `mvn package` 打包后端、`npm run build` 构建前端。
- **Docker Compose**：`docker-compose.yml` 提供 MySQL + MinIO 基础服务，应用可容器化后接入。

---

## 配套资料

- `题库错题管理系统.zip`：另一独立项目归档（与 FamilySpace 主项目无关）。
- `familyspace/familyspace-src/.../familyspace-starter/docs/`：12 篇功能迭代与整改说明文档。

> 出于隐私保护，课程作业汇报 PPT、研究/实验报告 PDF 与 DOCX、以及含真实邮箱与验证码的数据库备份均**不纳入本仓库**（仅在本地保留）。

---

## 安全与隐私说明

- 源码中原有的**明文 API Key、数据库密码、JWT 密钥等敏感信息已替换为环境变量占位符**；配置默认值仅用于本地开发。
- `backend/target/`（含编译后的旧配置副本）、`frontend/node_modules/`、`frontend/dist/`、运行数据目录等已通过 `.gitignore` 排除，不会进入仓库。
- 超大归档 `familyspace.zip` 因超过 GitHub 单文件 100MB 限制且包含脱敏前旧代码，未纳入仓库；其源码内容已完整恢复到 `frontend/src` 与后端源码中。
- 所有包含个人信息的课程汇报资料、实验报告与数据库运行备份（`*.sql`）均已排除，不会出现在仓库及其提交历史中。
- 若你发现任何疑似遗留的密钥，请及时通过环境变量覆盖，并联系维护者处理。

---

## 常见问题

**Q：后端启动报数据库连接失败？**
A：确认 MySQL 已启动、库 `familyspace` 与用户 `familyspace` 已创建，密码与 `DB_PASSWORD` / 配置一致；或改用 `application-local.yml`（`-Dspring.profiles.active=local`）。

**Q：邮箱验证码收不到？**
A：未配置 SMTP 时验证码会打印在后端日志中；本地可将 `app.mail.dev-return-code` 设为 `true` 让接口直接返回 `devCode`。

**Q：AI 助手提示不可用？**
A：检查 `DEEPSEEK_API_KEY` 是否配置；未配置时系统会自动回落到本地规则 AI，部分 AI 功能受限。

**Q：前端页面空白或接口 404？**
A：确认前端 `npm install` 已执行、后端 8080 端口正常；检查 `frontend/src/api/http.js` 中的后端地址配置。

**Q：Vite 启动提示 Node 版本过低？**
A：Vite 8 需要 Node.js 20.19+ 或 22.12+，请升级 Node.js。

---

## 许可证

本项目当前未指定开源许可证。如需使用、修改或分发，请联系项目维护者确认授权范围。

---

<div align="center">

FamilySpace · 家庭社交娱乐平台

</div>
