
# 成员3 交付与接入说明

12月3日开发分支：`feature/M3-public-master-detail`。公共首页和主从视图演示、成员1弹窗接入已实现；真实数据与正式公开路由待联调，不代表本轮所有任务完成。

12月2日本轮分支：`feature/M3-audio-vertical-slice`。已完成知音模拟竖切、社区与作业区列表接入、公共筛选槽位，详细边界及验证见下方本轮文档。

12月1日前端基座分支：`feature/M3-frontend-workbench`（已由组长合入main）。

第一轮完成五套JSP布局、统一base.css和公共列表交互，真实账号列表及个人工作台已接入。无独立数据表，未新增SQL，未修改公共类、pom.xml或Spring配置。

源码位于`src/main/webapp/WEB-INF/views/common/`、`views/frontend/`、`static/css/base.css`、`static/js/`及`controller/frontend/LayoutPreviewController.java`。业务源码保留在Maven工程规范位置，本目录存放交付与接入说明。

## 交付文档

- [12月4日：补齐识图、问答及野外任务旧页面样式](2026-12-04/页面样式统一说明.md)
- [12月3日最新：主干同步后真实页面联调](2026-12-03/主干同步后真实页面联调.md)
- [12月3日公共首页与主从基座接入说明](2026-12-03/公共首页与主从基座接入说明.md)
- [12月2日主干同步、统一菜单及物种接口依赖](2026-12-02/主干同步与菜单联调.md)
- [12月2日知音竖切交付说明](2026-12-02/知音竖切交付说明.md)
- [12月2日布局接入与筛选槽位](2026-12-02/布局接入与筛选槽位.md)
- [12月2日给组长的反馈](2026-12-02/给组长的反馈.md)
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
- `/audio/task/new`：真实音频上传与模拟声音辨识任务（需要IDENTIFY权限）。
- `/community/post/list`、`/area/list`：已接入L2的真实列表。
- `/frontend/preview/public`：L1。
- `/frontend/preview/atlas`：L3。
- `/frontend/preview/mobile`：M1。
- `/frontend/preview/drawer`：M2。

布局预览数据已显式标注，尚待各模块业务接入；移动H5不是App容器交付。成员1已接入权限菜单；知音本轮可走通上传→任务→模拟结果，物种解析、真实识别及完整历史/样本闭环待后续开发。真实删除接口、全组列表检查与App容器仍需各owner后续联调。第一轮交付清单记录的是12月1日范围，本轮以12月2日文档为准。
