# 本轮整改说明：数据库保存、Vue 初始化、管理员账号、Bot 管理、阿里云部署

## 1. 数据库与上传文件永久保存

已固定保存到：

```text
D:\familyspace-data\db
D:\familyspace-data\uploads
D:\familyspace-data\backup
```

后端启动时会自动创建目录并连接 H2 文件数据库：

```text
D:\familyspace-data\db\familyspace.mv.db
```

以后更新项目只换代码，不删除 `D:\familyspace-data`，用户账号、好友、群聊、动态、房间、复盘记录都会保留。

## 2. 前端 Vue 初始化

新增脚本：

```text
scripts\06-前端Vue初始化.bat
```

双击后会进入前端目录并执行：

```cmd
npm install
```

## 3. 默认管理员账号

后端首次启动时会自动创建管理员测试账号：

```text
登录类型：邮箱
账号：admin@familyspace.local
密码：Admin123456
玩家ID：000001
昵称：FamilySpace管理员
```

正式上线前请修改：

```text
backend\src\main\resources\application.yml
```

里面的：

```yaml
app:
  admin:
    password: "Admin123456"
```

## 4. Bot 难度可再次修改

房主可以在大厅房间卡片中修改 Bot 难度：

```text
简单 / 中等 / 困难
```

保存后：

1. 房间 Bot 难度会更新。
2. 已补入房间的 Bot 昵称会同步刷新，比如 `Bot-HARD-2`。
3. 五子棋 Bot 落子会读取当前房间 Bot 难度。

## 5. Bot 可补也可删除

大厅房间卡片新增：

```text
补 Bot
删除 Bot
开始游戏
```

现在不是一键全部补满。房主可以先补 1 个 Bot、再删 1 个 Bot，确认人数后再点击开始游戏。

## 6. 五子棋人机识别与复盘导出

五子棋对局页新增：

```text
人机对局 / 人人对局
Bot 难度
复盘已保存到数据库
导出复盘
```

每一步落子、重新开始、结束对局都会写入 `game_action_log`，保留在永久数据库里。

## 7. 阿里云服务器部署说明

新增：

```text
deploy\aliyun\README-阿里云服务器部署说明.md
```

里面包含 ECS 环境安装、永久数据目录、后端启动、前端启动、固定公网域名、备份命令。

## 8. 固定公网

继续使用 Cloudflare Named Tunnel：

```cmd
cloudflared tunnel run familyspace
```

固定访问：

```text
https://app.你的真实域名.com
```

不要再用随机临时地址：

```cmd
cloudflared tunnel --url http://localhost:5173
```

## 9. 本轮新增/调整 API

### Bot 管理

```http
POST /api/games/rooms/{id}/bots/add
Content-Type: application/json

{"botCount": 1}
```

```http
POST /api/games/rooms/{id}/bots/remove
Content-Type: application/json

{"botCount": 1}
```

```http
PUT /api/games/rooms/{id}/bot-level
Content-Type: application/json

{"botLevel": "MEDIUM"}
```

### 开始游戏

```http
POST /api/games/rooms/{id}/start
Content-Type: application/json

{"botCount": 0}
```

说明：新版大厅把“补 Bot”和“开始游戏”拆开了，避免一点开始就全部补满或无法删除 Bot。
