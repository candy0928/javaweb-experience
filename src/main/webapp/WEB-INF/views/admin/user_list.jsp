<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<<<<<<< HEAD
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>账号列表 · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
</head>
<body>
<header class="topbar">
    <strong>森知平台</strong>
    <span class="badge">账号管理</span>
    <span class="spacer"></span>
    <span class="user-name"><c:out value="${loginUser.realName}"/></span>
    <a href="${ctx}/logout" class="logout">退出系统</a>
</header>

<main class="container">
    <h1>账号列表</h1>

    <c:if test="${not empty okMsg}">
        <div class="alert-info"><c:out value="${okMsg}"/></div>
    </c:if>
    <c:if test="${not empty errMsg}">
        <div class="alert-error"><c:out value="${errMsg}"/></div>
    </c:if>
    <p class="hint">
        本页演示统一分页：<code>PageQuery</code> + <code>PageResult</code> + MyBatis <code>LIMIT</code>。
        复选 / 全选本页 / 已选数 / 批量删除 由成员3 的列表组件接入（P3），
        接入时只替换表格区，分页参数不用改。
    </p>

    <!-- 关键词查询 + 状态筛选（任务书 8(4) 要求） -->
    <form method="get" action="${ctx}/admin/user/list" class="search-bar">
        <input type="text" name="keyword" value="<c:out value='${keyword}'/>"
               placeholder="账号或姓名" maxlength="50">
        <select name="status">
            <option value="">全部状态</option>
            <c:forEach items="${statusOptions}" var="e">
                <option value="${e.key}" <c:if test="${status == e.key}">selected</c:if>>
                    <c:out value="${e.value}"/>
                </option>
            </c:forEach>
        </select>
        <input type="hidden" name="pageSize" value="${page.pageSize}">
        <button type="submit" class="btn-mini">查询</button>
        <a href="${ctx}/admin/user/list" class="btn-mini">重置</a>
    </form>

    <table class="table">
        <thead>
        <tr>
            <th style="width:40px"><input type="checkbox" disabled title="全选（组件接入后启用）"></th>
            <th>ID</th>
            <th>账号</th>
            <th>姓名</th>
            <th>角色</th>
            <th>状态</th>
            <th>最后登录</th>
            <th style="width:170px">操作</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach items="${page.list}" var="u">
            <tr>
                <td><input type="checkbox" disabled></td>
                <td><c:out value="${u.id}"/></td>
                <td><c:out value="${u.account}"/></td>
                <td><c:out value="${u.realName}"/></td>
                <td><c:out value="${u.roleNames}"/></td>
                <td><c:out value="${u.statusLabel}"/></td>
                <td><c:out value="${u.lastLoginTime}"/></td>
                <td>
                    <a href="${ctx}/admin/user/role?id=${u.id}" class="btn-mini">授权</a>
                    <c:choose>
                        <c:when test="${u.status == 'ENABLED'}">
                            <form method="post" action="${ctx}/admin/user/status" style="display:inline"
                                  onsubmit="return confirm('确定禁用账号「${u.account}」？禁用后该账号将无法登录。')">
                                <input type="hidden" name="id" value="${u.id}">
                                <input type="hidden" name="status" value="DISABLED">
                                <button type="submit" class="btn-mini btn-danger">禁用</button>
                            </form>
                        </c:when>
                        <c:otherwise>
                            <form method="post" action="${ctx}/admin/user/status" style="display:inline"
                                  onsubmit="return confirm('确定启用账号「${u.account}」？')">
                                <input type="hidden" name="id" value="${u.id}">
                                <input type="hidden" name="status" value="ENABLED">
                                <button type="submit" class="btn-mini">启用</button>
                            </form>
                        </c:otherwise>
                    </c:choose>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty page.list}">
            <tr><td colspan="8" class="empty">暂无数据</td></tr>
        </c:if>
        </tbody>
    </table>

    <%-- 分页条：与 docs/05 约定一致（总条数 / 当前页 / 每页条数） --%>
    <div class="pager">
        <span>共 <strong><c:out value="${page.total}"/></strong> 条，
              第 <c:out value="${page.pageNum}"/> / <c:out value="${page.totalPages}"/> 页，
              每页
              <c:forEach var="size" items="${pageSizes}">
                  <c:choose>
                      <c:when test="${page.pageSize == size}">
                          <strong><c:out value="${size}"/></strong>
                      </c:when>
                      <c:otherwise>
                          <c:url var="sizeUrl" value="/admin/user/list">
                              <c:param name="pageNum" value="1"/>
                              <c:param name="pageSize" value="${size}"/>
                              <c:param name="keyword" value="${keyword}"/>
                              <c:param name="status" value="${status}"/>
                          </c:url>
                          <a href="${sizeUrl}"><c:out value="${size}"/></a>
                      </c:otherwise>
                  </c:choose>
              </c:forEach>
              条
        </span>
        <span class="pager-nav">
            <c:choose>
                <c:when test="${page.hasPrev}">
                    <c:url var="prevUrl" value="/admin/user/list">
                        <c:param name="pageNum" value="${page.pageNum - 1}"/>
                        <c:param name="pageSize" value="${page.pageSize}"/>
                        <c:param name="keyword" value="${keyword}"/>
                        <c:param name="status" value="${status}"/>
                    </c:url>
                    <a href="${prevUrl}">上一页</a>
                </c:when>
                <c:otherwise><span class="disabled">上一页</span></c:otherwise>
            </c:choose>
            <c:choose>
                <c:when test="${page.hasNext}">
                    <c:url var="nextUrl" value="/admin/user/list">
                        <c:param name="pageNum" value="${page.pageNum + 1}"/>
                        <c:param name="pageSize" value="${page.pageSize}"/>
                        <c:param name="keyword" value="${keyword}"/>
                        <c:param name="status" value="${status}"/>
                    </c:url>
                    <a href="${nextUrl}">下一页</a>
                </c:when>
                <c:otherwise><span class="disabled">下一页</span></c:otherwise>
            </c:choose>
        </span>
    </div>
</main>
</body>
</html>
=======
<%-- L2调用入口：内容路径固定在服务端，不接受请求参数。 --%>
<c:set var="workbenchTitle" value="账号列表" scope="request"/>
<c:set var="workbenchDescription" value="查看平台账号与当前状态" scope="request"/>
<c:set var="workbenchActive" value="users" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/user_list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
>>>>>>> origin/feature/M3-frontend-workbench
