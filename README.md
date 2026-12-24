# 校园失物招领系统

面向校园场景的失物招领系统。技术路线为 Java 17 + Spring Boot、Vue 3、MySQL，采用前后端分离架构。

## 当前阶段

系统支持账号注册与管理、类别和地点字典、寻物与拾物发布审核、公开检索、操作日志、智能匹配、认领交接及站内通知。匹配按物品类别设置权重，用户可查看各项得分。拾获者核验申请后约定交接时间和地点，双方确认后完成归还，管理员可处理交接争议。

审核通过的记录会定期参与匹配，用户也可在智能匹配页手动刷新。启动后端时会为现有数据库补建所需业务表。

寻物支持填写估计时间区间。推荐页显示分项得分和有效证据权重；只有满足重点候选条件的匹配才生成站内提醒，仍由用户核验物品归属。参见[匹配与离线评估说明](doc/匹配与评估.md)。

管理员可以查看真实业务统计，并归档及恢复已结束的发布记录。统计支持近 7、30 和 90 天；归档会保留操作日志和历史归还量。参见[后台统计、归档与回归验证](doc/后台统计与归档.md)。

个人中心的「个性化设置」提供 10 套主题色与 5 种侧栏配色预览，还支持侧栏折叠、登录后的默认入口及表格密度。偏好即时生效，按账号保存在当前浏览器，可恢复默认。手机通过顶部按钮打开完整导航。

## 技术栈

- 后端：Java 17、Spring Boot 3.5.11、Spring MVC、Spring Security、Spring JDBC、Maven
- 前端：Vue 3、Vite 7、Vue Router、Element Plus
- 数据库：MySQL 5.7（兼容本机 phpStudy），字符集 utf8mb4
- 接口：JSON、REST API；登录使用服务端会话与 CSRF 防护

## 在新电脑上运行（Windows / PowerShell）

以下步骤适用于在新电脑上启动系统，并在这台电脑的浏览器中访问。需要让其他设备访问时，继续参考[部署为网站](#部署为网站)。

### 1. 安装环境并获取代码

安装 Git、JDK 17、Maven 3.9、Node.js 22.12 或更新的 22.x 版本，以及 MySQL（项目兼容 5.7，可使用 phpStudy 自带的 MySQL）。安装后重新打开 PowerShell，确认工具可以执行：

```powershell
git --version
java -version
mvn -version
node --version
npm.cmd --version
```

`mvn -version` 应显示 Maven 正在使用 Java 17。选择一个用于存放项目的目录，执行：

```powershell
git clone --branch main https://github.com/TingbiaoWang/campus-lost-found.git
Set-Location .\campus-lost-found
```

如果新电脑上已经克隆过项目，进入项目目录，切换到 `main` 后执行 `git pull --ff-only`。

### 2. 创建数据库和配置文件

启动 MySQL，在 phpStudy 的数据库管理工具或 MySQL 客户端中连接 `127.0.0.1:3306`，执行：

```sql
CREATE DATABASE IF NOT EXISTS campus_lost_found
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

空库由后端启动时自动建表，无需手动执行 `schema.sql`。旧版本数据库先按[升级已有数据库](#升级已有数据库)操作。如需保留旧电脑的数据，先按[迁移已有数据](#迁移已有数据)操作，再启动后端。

首次部署时，在项目根目录复制配置模板：

```powershell
Copy-Item .\backend\config\application-local.yml.example .\backend\config\application-local.yml
```

打开 `backend/config/application-local.yml`，填写以下配置：

| 配置项 | 填写方式 |
| --- | --- |
| `spring.datasource.username` / `password` | 新电脑实际使用的 MySQL 用户名和密码。 |
| `spring.datasource.url` | MySQL 使用默认地址时可省略。若主机或端口不同，参考 `backend/src/main/resources/application.yml` 中的 JDBC URL，修改其中的主机和端口。 |
| `app.admin.username` / `password` | 设置初始管理员账号和密码，模板中的账号为 `admin`。密码只在首次创建该账号时生效，修改配置不会重置已存在的账号密码。 |
| `spring.mail.password` | 填写发件邮箱的 SMTP 授权码。不使用邮箱注册时可以留空。 |

发件邮箱默认为 `3777252553@qq.com`。需要开放注册时，在发件 QQ 邮箱中启用 SMTP 并生成授权码，填写的是授权码。后端连接 `smtp.qq.com:465`（SSL），部署机器需要能访问该地址。验证码有效期 10 分钟，同一邮箱 60 秒后可重新获取，连续 5 次输错需重新获取。

实际配置文件已被 Git 忽略，换电脑后需要重新配置。也可使用环境变量 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`APP_ADMIN_USERNAME`、`APP_ADMIN_PASSWORD` 和 `QQ_MAIL_AUTH_CODE`；采用这种方式时，可跳过复制本地配置文件，避免同一配置填两份。

### 3. 启动后端

在第一个 PowerShell 窗口中，从项目根目录执行：

```powershell
Set-Location .\backend
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

保留此窗口。在浏览器打开 `http://127.0.0.1:8080/api/health`，看到 `status` 和 `database` 都为 `UP` 表示后端和数据库已连通。启动时应处于 `backend` 目录，Spring Boot 才会通过 `local` 配置读取该目录下的 `config/application-local.yml`。

### 4. 启动前端

另开一个 PowerShell 窗口，进入项目根目录后执行：

```powershell
Set-Location .\frontend
npm.cmd ci
npm.cmd run dev
```

浏览器访问 `http://127.0.0.1:5180`。管理员使用已配置的账号登录；配置好邮箱授权码后，普通用户可在注册页面获取验证码。开发模式的前端只监听本机，默认把 `/api` 请求转发到 `127.0.0.1:8080`。停止时，在两个启动窗口分别按 `Ctrl+C`。

## 部署为网站

需要在局域网或服务器上长期运行时，可用 Nginx 提供前端页面并转发 API。以下示例中，Nginx 和后端运行在同一台电脑。先按上面的步骤创建数据库并配置后端。

### 1. 构建前后端

在装好 JDK、Maven 和 Node.js 的电脑上，从项目根目录执行：

```powershell
Set-Location .\backend
mvn clean package

Set-Location ..\frontend
npm.cmd ci
npm.cmd run build
```

如果构建和部署不在同一台电脑，把 `backend/target/campus-lost-found-0.1.0-SNAPSHOT.jar` 和 `frontend/dist/` 复制到部署机器。配置文件在部署机器上单独填写。部署机器用 Java 17 运行 JAR，用 Nginx 提供静态文件。

### 2. 运行后端 JAR

进入包含 `config/application-local.yml` 的后端工作目录。以下命令假定 JAR 位于该目录的 `target/` 下：

```powershell
java -jar target/campus-lost-found-0.1.0-SNAPSHOT.jar --spring.profiles.active=local --server.address=127.0.0.1
```

这条命令会在前台运行。长期使用时，将相同命令和工作目录配置到系统服务中，设置开机启动及故障重启，并通过服务日志排查问题。

### 3. 配置 Nginx

把以下 `server` 配置加到 Nginx 的 `http` 配置块。将 `root` 换成实际的 `dist` 绝对路径（Windows 路径使用正斜杠，如 `D:/sites/campus-lost-found/dist`）。已有站点使用 80 端口时，请配置独立站点名或更换监听端口。

```nginx
server {
    listen 80;
    server_name _;
    root /var/www/campus-lost-found/dist;
    index index.html;

    location /api/ {
        client_max_body_size 50m;
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $http_host;
        proxy_set_header X-Forwarded-Proto $scheme;
    }

    location / {
        try_files $uri $uri/ /index.html;
    }
}
```

前端和 API 通过同一个站点访问。`proxy_pass` 的目标地址省略末尾的斜杠，以保留请求中的 `/api/` 前缀。网页子路由直接打开或刷新时，由 `index.html` 接管。

使用 `nginx -t` 检查配置，启动 Nginx；已经运行时可使用 `nginx -s reload` 重新加载。局域网其他设备可通过部署机器的局域网 IP 访问，防火墙放行 Nginx 的站点端口即可。公网部署应使用域名和 HTTPS，后端端口和数据库端口保留在内网或本机。

### 4. 确认部署结果

- 在站点地址后加 `/api/health`，确认服务和数据库均返回 `UP`。
- 在站点首页登录管理员账号，刷新任一系统页面，确认路由和会话正常。
- 如启用了邮箱注册，在注册页确认能收到验证码。

## 迁移已有数据

Git 仓库包含代码和建表脚本。若要保留旧电脑的账号、发布记录、认领记录及图片，还需迁移 `campus_lost_found` 数据库；上传图片也存在这个数据库中。

1. 在旧电脑停止后端，使用 MySQL 管理工具将 `campus_lost_found` 的表结构和数据导出为 SQL 文件。
2. 在新电脑创建同名空库，在首次启动后端前导入 SQL 文件。如果目标库已有数据，先备份并确认导入范围。
3. 如果导出的是旧版数据库，按下节升级表结构。根据新电脑的数据库账号重新填写配置，再启动后端。导入的管理员沿用原数据库里的账号和密码，邮箱 SMTP 授权码需要单独配置。

## 升级已有数据库

如果之前运行过尚不支持遗失时间区间的版本，停止后端并备份 `campus_lost_found`。在数据库管理工具中选中该库，执行一次 [002_interval_matching.sql](backend/database/migrations/002_interval_matching.sql)，再启动新版后端。全新建库时跳过此步骤。

可以先执行 `SHOW COLUMNS FROM item_report LIKE 'occurred_at_start';`。当前库原先没有该列时才需要此升级；如果此前升级中断，请先用备份恢复或核对各表的迁移进度，再执行剩余语句。脚本保留原发布记录、账号、认领与通知。原匹配结果会在后端下次刷新时重新计算。

后台统计和归档复用现有状态和操作日志表，已完成上述升级的数据库无需再执行 SQL。

## 常见启动问题

| 现象 | 排查方法 |
| --- | --- |
| 后端提示数据库连接失败 | 确认 MySQL 已启动、库名与端口正确、账号有该库的建表和读写权限。检查后端命令的工作目录和 `local` 配置。 |
| 页面能打开，登录提示无法获取会话 | 先访问后端 `/api/health`，再访问页面所用地址下的 `/api/health`，判断是后端未启动还是代理配置有误。 |
| 端口已被占用 | 默认端口为后端 `8080`、前端开发服务 `5180`。如果通过 `SERVER_PORT` 修改后端端口，同步修改 `frontend/vite.config.js` 或 Nginx 的代理目标。 |
| 注册收不到验证码 | 确认使用 SMTP 授权码、修改配置后已重启后端，并检查服务器到 `smtp.qq.com:465` 的连接及后端日志。 |

## 项目目录

```text
campus-lost-found/
├── backend/
│   ├── config/                      # 本地配置模板
│   ├── database/migrations/         # 已有数据库的升级脚本
│   ├── evaluation/                 # 可复现的离线评估样例
│   ├── scripts/                     # 本机接口回归脚本
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/campus/lostfound/
│       │   ├── common/              # 通用响应、异常、健康检查
│       │   ├── config/              # 安全配置和初始化
│       │   ├── report/              # 物品发布、审核、归档、字典及状态日志
│       │   ├── matching/            # 匹配计算、策略配置和推荐记录
│       │   ├── claim/               # 认领、交接和争议
│       │   ├── notification/        # 站内通知与已读状态
│       │   ├── statistics/          # 后台业务统计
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
