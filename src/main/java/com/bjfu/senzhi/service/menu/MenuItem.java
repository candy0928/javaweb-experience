package com.bjfu.senzhi.service.menu;

/**
 * 工作台/首页导航菜单项（供 L2 布局的 workbenchMenus 使用）。
 * path 由服务端固定给出，不接受前端参数，避免任意跳转。
 */
public class MenuItem {
    private final String key;
    private final String label;
    private final String path;
    private final boolean allowed;
    /** 分组标题（系统维护 / 内容与审核 / 野外业务 / 账号与权限 / 我的）；null 表示不分组 */
    private final String group;

    public MenuItem(String key, String label, String path, boolean allowed) {
        this(key, label, path, allowed, null);
    }

    public MenuItem(String key, String label, String path, boolean allowed, String group) {
        this.key = key;
        this.label = label;
        this.path = path;
        this.allowed = allowed;
        this.group = group;
    }

    public String getKey() { return key; }
    public String getLabel() { return label; }
    public String getPath() { return path; }
    public boolean isAllowed() { return allowed; }
    public boolean getAllowed() { return allowed; }
    public String getGroup() { return group; }
}
