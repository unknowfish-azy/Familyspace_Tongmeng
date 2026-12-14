# FamilySpace MySQL root 数据库版说明

本版本已经把后端数据库从 H2 文件数据库切换为 MySQL。

## 当前数据库连接配置

```text
数据库地址：127.0.0.1:3306
数据库名：familyspace
用户名：root
密码：password
上传目录：D:\familyspace-data\uploads
备份目录：D:\familyspace-data\backup
```

后端启动时会自动读取 MySQL 的 `familyspace` 数据库；不再读取旧的 H2 `familyspace.mv.db` 作为主数据库。

## 启动顺序

1. 启动 MySQL 服务
2. 启动后端
3. 启动前端
4. 启动固定公网 Cloudflare Tunnel

## 重要提醒

- `D:\familyspace-data` 是永久数据目录，更新代码时不要删除。
- MySQL 的真实数据在 MySQL 服务的数据目录中，更新代码不会删除 MySQL 数据。
- 每次更新代码前建议执行 `scripts\04-备份MySQL数据库-root.bat`。
- 现在使用 root/password 是为了方便本机开发；正式上线建议改成专用账号，例如 `familyuser`。

## 后端配置文件位置

```text
backend\src\main\resources\application.yml
```

核心配置：

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://127.0.0.1:3306/familyspace?useUnicode=true&characterEncoding=utf8&connectionCollation=utf8mb4_unicode_ci&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    username: root
    password: password
```
