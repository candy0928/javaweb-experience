
# 成员3 前端基座第一轮交付

开发分支：`feature/M3-frontend-workbench`

本轮完成五套JSP布局、统一base.css和公共列表交互，真实账号列表及个人工作台已接入。无独立数据表，未新增SQL，未修改公共类、pom.xml或Spring配置。

源码位于`src/main/webapp/WEB-INF/views/common/`、`views/frontend/`、`static/css/base.css`、`static/js/`及`controller/frontend/LayoutPreviewController.java`。业务源码保留在Maven工程规范位置，本目录存放交付与接入说明。

## 交付文档

- [前端基座交付清单](前端基座交付清单.md)
- [L2布局接入说明](L2布局接入说明.md)
- [列表组件接入说明](列表组件接入说明.md)
- [L1与L3布局接入说明](L1与L3布局接入说明.md)
- [M1与M2布局接入说明](M1与M2布局接入说明.md)
- [给组长的反馈文字](2026-12-01/给组长的反馈.md)

## 本地预览

先按仓库README运行并登录。以下路径均加上本机部署前缀，例如`http://localhost:2008/senzhi`：

- `/home`：个人工作台。
- `/admin/user/list`：真实账号列表。
- `/frontend/preview/public`：L1。
- `/frontend/preview/atlas`：L3。
- `/frontend/preview/mobile`：M1。
- `/frontend/preview/drawer`：M2。

预览数据已显式标注，尚待各模块业务接入；移动H5不是App容器交付。权限菜单、真实删除接口、全组列表检查、App容器及知音业务仍需后续开发或联调。详细边界见交付清单。
