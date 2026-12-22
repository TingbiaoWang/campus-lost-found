# Campus Lost & Found 项目开发约定

本项目是校园失物招领系统，默认使用中文交流。

- 技术栈固定为 Java 17、Spring Boot、Vue 3、MySQL。前后端分别在 backend 和 frontend 中开发。
- 修改前先阅读 README.md、doc/开发规范.md 及相关代码。新增功能与项目业务范围保持一致。
- 界面、源码和公开文档统一使用通用校园失物招领系统名称，避免院校及学术项目信息。
- 后端按业务模块及 controller、service、repository、model、dto 职责组织。DTO 不返回密码哈希或未经授权的私密数据，权限与状态规则在后端实现。
- 前端统一通过 api 模块访问后端，路由、导航、布局、共享状态和样式各有独立目录。沿用现有 Element Plus 组件和页面主题。
- 使用 UTF-8。Java 采用 Spotless 的 AOSP 格式，Vue/JS/CSS 采用 Prettier 配置。
- MySQL 使用独立数据库 campus_lost_found，兼容 MySQL 5.7。数据库结构变更纳入版本管理。
- 本地数据库配置、账号密码、构建产物、依赖目录、运行日志遵循 .gitignore。
- 系统尚未实现的业务模块保持明确的建设状态，统计页面使用真实数据或明确标记的演示数据。
- 保护已有用户文件；开发范围与用户当次指令一致。
