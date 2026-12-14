# 小梦 AI 助手完整嵌入说明

本版本已经把“小梦”从单独设计方案升级为可运行的全站 AI 助手骨架，包含：

1. Spring Boot 后端 AI Controller、AI 路由、权限控制、每日限流、调用日志。
2. DeepSeek / 豆包 / 元宝等 OpenAI 兼容接口预留，外部 AI 不可用时自动回落本地规则 AI。
3. 游戏 AI 插件系统，已内置五子棋、象棋、麻将、斗地主、狼人杀策略插件。
4. Vue 小梦悬浮窗，支持拖拽、关闭、首页重新启动、手机端底部抽屉、当前页面和游戏场景识别。
5. 小梦支持全站问答、游戏提示、复盘、群聊总结、狼人杀 AI 法官台词。

## 后端新增接口

- GET `/api/ai/usage`：查看当天 AI 使用额度。
- POST `/api/ai/chat`：全站对话。
- POST `/api/ai/game/hint`：游戏提示。
- POST `/api/ai/game/replay`：上一局复盘分析。
- POST `/api/ai/group/summary`：群聊总结。
- POST `/api/ai/werewolf/judge`：狼人杀 AI 法官播报。

## 权限和安全

- 所有 `/api/ai/**` 接口都需要登录。
- 封禁用户不能使用小梦。
- 普通用户默认每日 50 次。
- 分派管理员默认每日 200 次。
- 终极管理员默认每日 10000 次。
- AI 不允许暴露他人邮箱、密码、IP 等隐私。
- 真人联机局只基于公开信息给提示。

## 外部 AI 配置

在 `application.yml` 中配置：

```yaml
app:
  ai:
    enabled: true
    default-provider: deepseek
    fallback-provider: local
    providers:
      deepseek:
        enabled: true
        api-key: "你的 DeepSeek Key"
        endpoint: "https://api.deepseek.com/chat/completions"
        model: "deepseek-chat"
      doubao:
        enabled: false
        api-key: "你的豆包 Key"
        endpoint: "你的豆包 OpenAI兼容接口"
        model: "你的豆包模型"
      yuanbao:
        enabled: false
        api-key: "你的元宝 Key"
        endpoint: "你的元宝 OpenAI兼容接口"
        model: "你的元宝模型"
```

没有配置外部 Key 时，小梦自动使用本地规则 AI，不会影响网站运行。

## 前端使用方式

登录后左侧导航出现“启动小梦”按钮；首页也有“启动小梦 AI 助手”按钮。

悬浮窗规则：

- 电脑端右下角悬浮，可拖拽。
- 手机端自动变成底部抽屉。
- 右上角 × 关闭后不再显示。
- 想重新打开，需要回首页或侧边栏点击“启动小梦”。

## 游戏插件说明

- 五子棋：最后落子红圈、推荐区域、活三冲四提示、大师级策略说明。
- 象棋：最后走子红圈、将军防守、候选走法提示。
- 麻将：出牌建议、碰杠吃、危险牌、听牌方向、快捷交流。
- 斗地主：抢地主、出牌、记牌、加倍、复盘建议。
- 狼人杀：AI 法官台词、夜晚狼人战术窗提示、发言分析、投票复盘。

## 上线更新命令

上传 zip 到 `/opt` 后执行：

```bash
cd /opt
rm -rf /opt/familyspace-src
mkdir -p /opt/familyspace-src
unzip -o /opt/familyspace-xiaomeng-integrated-ai-final.zip -d /opt/familyspace-src

cd /opt/familyspace-src/familyspace-full-werewolf-upgrade/familyspace-starter/backend
mvn clean package -DskipTests
cp target/familyspace-backend-0.0.1-SNAPSHOT.jar /opt/familyspace/backend/familyspace-backend.jar
systemctl restart familyspace
sleep 10
curl http://127.0.0.1:8080/actuator/health

cd /opt/familyspace-src/familyspace-full-werewolf-upgrade/familyspace-starter/frontend
rm -rf node_modules package-lock.json
npm config set registry https://registry.npmmirror.com
npm config set audit false
npm config set fund false
npm install --registry=https://registry.npmmirror.com --no-audit --no-fund
npm run build
rm -rf /opt/familyspace/frontend/dist
cp -r dist /opt/familyspace/frontend/
nginx -t
systemctl restart nginx
```
