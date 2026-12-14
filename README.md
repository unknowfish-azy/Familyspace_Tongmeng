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
- [用户注册与登录](#用户注册与登录)
- [管理员体系与账号管理](#管理员体系与账号管理)
- [API 概览](#api-概览)
- [部署说明](#部署说明)
- [源码包下载](#源码包下载)
- [配套资料](#配套资料)
- [项目评估：优点、不足与改进](#项目评估优点不足与改进)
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

## 用户注册与登录

账号体系以**真实邮箱 + 邮箱验证码**为核心，配合系统生成的唯一玩家 ID 与 JWT 无状态会话。

### 注册流程

1. **获取验证码** `POST /api/auth/email/code`（别名 `/api/auth/verification-code/request`）
   - 校验邮箱格式，**拒绝临时邮箱域名**（mailinator / 10minutemail / tempmail / guerrillamail / yopmail）。
   - 注册用途下校验该邮箱**未被占用**，且**未曾绑定被封禁账号**（封禁邮箱不可再次注册）。
   - 同一邮箱 **1 分钟内只允许发送 1 次**；验证码为 6 位随机数字，默认 **10 分钟**有效（`app.mail.code-expire-minutes` 可调）。
   - 记录请求 IP 与 User-Agent（`device_hint`）用于风控排查。
2. **提交注册** `POST /api/auth/email/register`（别名 `/api/auth/account/register`）
   - 参数：`email`、`password`（6–40 位）、`nickname`（可选，≤80 字）、`verificationCode`（4–8 位）。
   - 服务端**校验并消费**验证码（一次性，`usedAt` 标记），随后创建账号：
     - 生成唯一 **6 位玩家 ID**（`publicId`，范围 100000–999999，冲突自动重试）。
     - 密码使用 **BCrypt** 加密存储；`role=USER`、`status=1`、`emailVerified=true`。
     - 自动创建默认 `UserProfile`（昵称默认「Family 用户」，`familyRole=朋友`）。
   - 返回 `AuthResponse`：`userId`、`publicId`、`email`、`role`、`status` 与 **JWT**。

### 登录流程

- 接口：`POST /api/auth/email/login`（别名 `/api/auth/account/login`、`/api/auth/admin/login`）。
- 参数：`account`（邮箱或 6 位玩家 ID）、`password`、`loginType`（`AUTO` / `EMAIL` / `ID` / `ADMIN`）。
- `ADMIN` 类型仅允许 `ADMIN` / `SUPER_ADMIN` 角色登录，便于管理端复用同一入口。
- 校验逻辑：BCrypt 比对密码 → 账号状态（`status != 1` 时拒绝并返回封禁原因）→ 必要时补齐 `publicId` → 签发 JWT。
- **JWT**：`HS256` 签名，`sub` 为用户 ID，附带 `email` 声明，默认有效期 **10080 分钟（7 天）**，可通过 `JWT_SECRET` 与 `app.jwt.expiration-minutes` 配置。
- 安全框架为**无状态**（`SessionCreationPolicy.STATELESS`、CSRF 关闭），由 `JwtAuthFilter` 解析 `Authorization: Bearer <token>` 并写入 `SecurityContext`。

### 邮件发送

`EmailSenderService` 支持**双 SMTP 兜底**：优先 QQ 邮箱（`smtp.qq.com:465`），失败后自动尝试网易邮箱（`smtp.163.com:465`），均使用 SMTPS + 15 秒超时。未配置 SMTP 时验证码只写入数据库并打印到后端日志，接口返回提示；本地调试可设 `app.mail.dev-return-code=true` 让响应携带 `devCode`。

### 第三方登录（QQ / 微信）

QQ / 微信 OAuth 入口当前**已停用**：`/api/auth/qq/mock-login`、`/api/auth/wechat/mock-login` 直接返回「请使用真实邮箱验证码注册」的提示，`app.oauth.*` 配置位保留，防止恶意刷小号。

### 相关代码

| 类 | 职责 |
| --- | --- |
| `auth/AuthController` | 注册 / 登录 / 验证码接口 |
| `auth/AuthService` | 注册、登录、玩家 ID 生成 |
| `auth/EmailVerificationService` | 验证码生成、限流、校验与消费、临时邮箱黑名单 |
| `auth/EmailSenderService` | QQ / 网易双 SMTP 发信 |
| `security/TokenService` / `JwtAuthFilter` | JWT 签发与请求鉴权 |
| `config/SecurityConfig` | 无状态安全策略、放行路径、BCrypt |
| `user/UserAccount` / `UserProfile` | 账号与资料实体 |

---

## 管理员体系与账号管理

### 角色模型

| 角色 | 权限 |
| --- | --- |
| `SUPER_ADMIN` | 终极管理员：分派 / 撤销管理员、全站管理、房间批量清理、最高 AI 额度 |
| `ADMIN` | 分派管理员：用户管理、封禁 / 禁言、申诉处理、房间治理 |
| `USER` | 普通用户 |

**内置终极管理员**（启动时由 `BootstrapDataInitializer` 自动创建 / 校正，生产环境请用环境变量覆盖）：

- 邮箱：`admin@familyspace.local`（`ADMIN_EMAIL`）
- 密码：`Admin123456`（`ADMIN_PASSWORD`）
- 玩家 ID：`000001`（`app.admin.public-id`，冲突时自动分配 6 位号段）
- 昵称：`FamilySpace终极管理员`；管理后台：登录后访问 `/admin`

### 账号管理接口（`/api/admin/**`）

| 接口 | 说明 | 所需角色 |
| --- | --- | --- |
| `GET /users` | 用户列表（按创建时间倒序，最多 100 条） | ADMIN+ |
| `POST /admins` | 指派管理员：可传入 `email`（不存在则新建账号）+ 可选 `publicId` / `password`（≥6 位） | SUPER_ADMIN |
| `DELETE /admins/{publicId}` | 撤销管理员（降级为 USER，并重置其密码为随机串） | SUPER_ADMIN |
| `POST /users/ban` | 封禁账号（记录原因与时间，`status=0`） | ADMIN+ |
| `POST /users/{publicId}/unban` | 解封账号 | ADMIN+ |
| `POST /users/mute` | 禁言（1 分钟–30 天，`mutedUntil`） | ADMIN+ |
| `POST /password` | 修改本人密码（校验旧密码，新密码 ≥6 位且两次一致） | 登录即可 |
| `GET /appeals` / `POST /appeals` | 申诉列表 / 提交申诉 | ADMIN+ / 登录即可 |
| `POST /appeals/{id}/handle` | 处理申诉（`APPROVED` 时自动解封账号） | ADMIN+ |
| `POST /ai/chat` | 管理端 AI 助手（本地规则，预留 DeepSeek / 豆包接入） | ADMIN+ |

### 游戏房间治理

- `GET /rooms`：房间统计（总数 / `WAITING` / `PLAYING` / `FINISHED`），并列出**闲置房间**（已结束，或等待超 30 分钟）。
- `DELETE /rooms/cleanup`：批量清理，模式 `finished`（已结束）/ `idle`（超 30 分钟无人）/ `all-idle`（两者），清理时级联删除对局记录与玩家记录。
- `DELETE /rooms/{roomId}`：删除指定房间。

### 权限校验说明

管理接口统一在服务层通过 `AdminService.requireAdmin` / `requireSuperAdmin` 校验角色；`SUPER_ADMIN` 受保护操作（撤销超管、封禁超管）会被显式拒绝。JWT 过滤器本身对所有用户授予 `ROLE_USER`，管理权限不依赖方法级注解——这是当前实现的特点，也是后续可加固的点（见[项目评估](#项目评估优点不足与改进)）。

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

## 源码包下载

仓库根目录提供开箱即用的源码压缩包：

| 文件 | 说明 |
| --- | --- |
| `familyspace-source.zip` | **干净源码包**：仅含源码、配置、脚本与文档（主项目 + 本 README），不含 `node_modules` / `target` / `dist` / 备份 / 运行数据，配置已脱敏 |

下载后使用：

```bash
unzip familyspace-source.zip
cd familyspace-starter
# 后端
cd backend && mvn clean spring-boot:run
# 前端（另开终端）
cd frontend && npm install && npm run dev
```

> 说明：本地另有一份 303MB 的完整归档 `familyspace.zip`（含 `node_modules`、构建产物、运行日志与数据库备份），因**包含真实邮箱、验证码、明文密钥与个人隐私数据**，未纳入公开仓库。需要离线完整包时请向维护者单独索取。

---

## 配套资料

- `题库错题管理系统.zip`：另一独立项目归档（与 FamilySpace 主项目无关）。
- `familyspace/familyspace-src/.../familyspace-starter/docs/`：12 篇功能迭代与整改说明文档。

> 出于隐私保护，课程作业汇报 PPT、研究/实验报告 PDF 与 DOCX、以及含真实邮箱与验证码的数据库备份均**不纳入本仓库**（仅在本地保留）。

---

## 项目评估：优点、不足与改进

> 基于当前代码实现的客观评估，供继续完善时参考。

### 优点

- **功能覆盖完整**：账号体系、好友、群组、聊天、朋友圈、5 款棋牌/狼人杀、AI 助手、管理后台、部署运维一条龙。
- **工程化程度高**：邮箱验证码（限流 + 临时邮箱黑名单 + 一次性消费）、双 SMTP 兜底、BCrypt、JWT、环境变量脱敏、封禁/禁言/申诉闭环。
- **可移植性好**：MySQL / PostgreSQL / H2 三套 schema，JPA `ddl-auto: update` 自动补表；本地 / Docker / 阿里云 / Cloudflare Tunnel 多种部署路径。
- **扩展性设计**：AI 多模型可插拔 + 本地规则回落、游戏 Bot 插件化、WebSocket 实时通信、前端组件化（Pinia / 组合式函数）。
- **安全意识**：封禁邮箱不可复注册、管理员越权保护、敏感配置环境变量化、游戏操作日志留痕。

### 不足与风险

1. **JWT 缺少失效机制**：无刷新令牌、无黑名单，令牌在过期前始终有效（默认 7 天），登出/改密后旧令牌仍可用。
2. **管理权限依赖服务层手写校验**：未使用 Spring Security 方法级授权（`@PreAuthorize`），新增接口时容易遗漏鉴权。
3. **登录无防爆破**：无失败次数限制、锁定或图形验证码，仅靠 BCrypt 慢哈希缓解。
4. **无密码找回流程**：普通用户忘记密码只能由管理员在后台重置/改密，缺少邮箱找回链接。
5. **验证码限流维度单一**：仅按邮箱 1 分钟限流，缺少 IP / 设备维度限制。
6. **默认凭据偏弱**：配置中仍保留 `Admin123456` 等默认值（虽支持环境变量覆盖），生产环境易被忽视。
7. **数据库结构靠 JPA 自动更新**：`ddl-auto: update` 不适合生产，缺少 Flyway / Liquibase 迁移版本管理。
8. **缺少测试与 CI**：后端无单元 / 集成测试，前端无组件测试，无自动化流水线。
9. **管理操作无审计日志**：管理员的封禁、指派、清理等操作未落审计表，难以追责。
10. **AI 与 Bot 部分为规则实现**：游戏 Bot / 法官台词等以本地规则为主，真实模型能力有限；AI 助手在外部模型不可用时功能降级。
11. **前端为纯 JavaScript**：无 TypeScript 类型约束，大型迭代时维护成本上升。
12. **单点部署**：房间 / WebSocket 状态在单机内存，未做 Redis 等分布式会话与水平扩展。
13. **狼人杀为文字流程版**：尚无实时语音、麦序、私密身份下发等商用级能力。
14. **部分硬编码上限**：用户列表、房间统计等固定取前 50 / 100 条，数据量增长后需分页改造。

### 后续改进方向

| 优先级 | 改进项 | 建议方案 |
| --- | --- | --- |
| 高 | 令牌失效与刷新 | 引入 Refresh Token + Redis 黑名单，支持登出与改密后旧令牌作废 |
| 高 | 管理授权体系 | 改用 `@PreAuthorize("hasRole('ADMIN')")` + 细粒度 RBAC，统一在安全层校验 |
| 高 | 登录防爆破 | 失败次数锁定 + 图形验证码 / 短信验证码，异常登录提醒 |
| 高 | 密码找回 | 邮箱重置链接（一次性 token）+ 前端流程 |
| 中 | 数据库迁移 | 引入 Flyway，schema 变更纳入版本管理，生产关闭 `ddl-auto: update` |
| 中 | 审计与可观测 | 管理操作审计表、关键行为日志、监控告警 |
| 中 | 测试与 CI | 后端 JUnit + Testcontainers，前端 Vitest，接入 GitHub Actions |
| 中 | 对象存储 | 落地 MinIO / 阿里云 OSS，替换本地磁盘存储 |
| 中 | 分布式扩展 | Redis 会话 / 房间状态，WebSocket 多实例广播（STOMP broker relay） |
| 低 | 前端 TS 化 | 逐步迁移 TypeScript，补充组件测试 |
| 低 | 商用能力 | 实时语音（WebRTC）、麦序、私密身份下发、完整风控 |

---

## 安全与隐私说明

- 源码中原有的**明文 API Key、数据库密码、JWT 密钥等敏感信息已替换为环境变量占位符**；配置默认值仅用于本地开发。
- `backend/target/`（含编译后的旧配置副本）、`frontend/node_modules/`、`frontend/dist/`、运行数据目录等已通过 `.gitignore` 排除，不会进入仓库。
- 超大归档 `familyspace.zip`（303MB，含 `node_modules`、构建产物与脱敏前旧代码）因超过 GitHub 单文件 100MB 限制且**包含隐私数据**，未纳入仓库；仓库改提供清理后的 `familyspace-source.zip` 供下载。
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
