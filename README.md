# 校园失物招领系统

面向校园场景的失物招领系统。技术路线为 Java 17 + Spring Boot、Vue 3、MySQL，采用前后端分离架构。

## 当前阶段

系统支持账号注册与管理、类别和地点字典、寻物与拾物发布审核、公开检索、操作日志、智能匹配、认领交接及站内通知。匹配按物品类别设置权重，用户可查看各项得分。拾获者核验申请后约定交接时间和地点，双方确认后完成归还，管理员可处理交接争议。

审核通过的记录会定期参与匹配，用户也可在智能匹配页手动刷新。启动后端时会为现有数据库补建所需业务表。

## 技术栈

- 后端：Java 17、Spring Boot 3.5.11、Spring MVC、Spring Security、Spring JDBC、Maven
- 前端：Vue 3、Vite 7、Vue Router、Element Plus
- 数据库：MySQL 5.7（兼容本机 phpStudy），字符集 utf8mb4
- 接口：JSON、REST API；登录使用服务端会话与 CSRF 防护

## 本地运行

### 1. 数据库

启动 phpStudy 的 MySQL 服务，连接 127.0.0.1:3306，创建独立数据库：

```sql
CREATE DATABASE IF NOT EXISTS campus_lost_found
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

将 `backend/config/application-local.yml.example` 复制为 `backend/config/application-local.yml`，配置本机 MySQL 密码和初始管理员密码。该文件已加入 Git 忽略列表。后端启动时会创建用户表，并在不存在管理员账号时初始化管理员。

可使用环境变量 DB_URL、DB_USERNAME、DB_PASSWORD、APP_ADMIN_USERNAME、APP_ADMIN_PASSWORD 配置连接及初始账号。

### QQ 邮箱注册验证码

注册需要输入邮箱并验证六位数字验证码。发件邮箱为 3777252553@qq.com，收件邮箱由注册用户填写。

登录发件 QQ 邮箱，在设置中启用 SMTP 服务并生成授权码。把授权码填写到 `backend/config/application-local.yml` 的 `spring.mail.password`，或设置环境变量 `QQ_MAIL_AUTH_CODE`，重新启动后端即可。SMTP 使用 `smtp.qq.com:465`（SSL）。验证码有效期10分钟，同一邮箱60秒后可重新获取，连续5次输入错误后须重新获取。

### 2. 后端

安装 JDK 17 和 Maven 3.9，或使用 IntelliJ IDEA 内置的 JDK 17 与 Maven。本机可通过 IntelliJ IDEA 2023.3 的 jbr 目录设置 JAVA_HOME，然后使用其 plugins/maven/lib/maven3/bin/mvn.cmd 启动。

```powershell
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

后端地址：`http://127.0.0.1:8080`。健康检查：`GET /api/health`。

### 3. 前端

使用 Node.js 20.19+ 或 22.12+（本机已安装 Node.js 24）。

```powershell
cd frontend
npm ci
npm run dev
```

浏览器访问 `http://127.0.0.1:5180`。前端通过 Vite 代理访问后端 API。管理员使用本地配置中的初始账号登录，普通用户通过注册页面创建账号。

构建命令：后端 `mvn package`，前端 `npm run build`。

## 项目目录

```text
campus-lost-found/
├── backend/
│   ├── config/                      # 本地配置模板
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/campus/lostfound/
│       │   ├── common/              # 通用响应、异常、健康检查
│       │   ├── config/              # 安全配置和初始化
│       │   ├── report/              # 物品发布、审核、字典及状态日志
│       │   ├── matching/            # 匹配计算、策略配置和推荐记录
│       │   ├── claim/               # 认领、交接和争议
│       │   ├── notification/        # 站内通知与已读状态
│       │   ├── user/                # 用户与权限业务
│       │   │   ├── controller/
│       │   │   ├── service/
│       │   │   ├── repository/
│       │   │   ├── model/
│       │   │   └── dto/
│       │   └── CampusLostFoundApplication.java
│       └── resources/               # Spring 配置、数据库初始化 SQL
├── frontend/
│   ├── public/                      # 网页标签图标、公共品牌资源
│   ├── src/
│   │   ├── api/                     # HTTP 客户端及业务接口
│   │   ├── components/              # 可复用界面组件
│   │   ├── config/                  # 导航配置
│   │   ├── layouts/                 # 通用界面布局
│   │   ├── router/                  # 路由、权限守卫
│   │   ├── stores/                  # 登录会话等共享状态
│   │   ├── styles/                  # 基础样式和主题
│   │   ├── views/                   # 业务页面
│   │   ├── App.vue
│   │   └── main.js
│   └── package.json
├── doc/                             # 技术文档
├── .editorconfig
├── .gitignore
└── README.md
```

详细开发规范见 [doc/开发规范.md](doc/开发规范.md)。界面布局参考 MultiCam_ReID，并按校园失物招领业务重新实现。
