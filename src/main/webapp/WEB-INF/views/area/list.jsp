<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>作业区列表 · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
</head>
<body>
<header class="topbar">
    <strong>森知平台</strong>
    <span class="badge">作业区管理</span>
    <span class="spacer"></span>
    <span class="user-name"><c:out value="${loginUser.realName}"/></span>
    <a href="${ctx}/logout" class="logout">退出系统</a>
</header>

<main class="container">
    <h1>作业区列表</h1>
    <p class="hint">
        数据来自 <code>work_area</code> 表（区域 AREA / 分区 ZONE 同表，用 <code>parent_id</code> 自关联）。
        区域排在前面、分区缩进显示。点右上角「新建区域」进入地图绘制。
    </p>

    <div style="margin:10px 0">
        <a class="btn" href="${ctx}/area/map">＋ 新建区域（地图绘制）</a>
        <span class="muted">当前共 <strong><c:out value="${page.total}"/></strong> 个作业区</span>
    </div>

    <table class="table">
        <thead>
        <tr>
            <th>ID</th>
            <th>编码</th>
            <th>名称</th>
            <th>层级</th>
            <th>边界</th>
            <th>所属单位</th>
            <th>所属项目</th>
            <th>面积</th>
            <th>状态</th>
            <th>版本</th>
            <th>创建时间</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach items="${page.list}" var="a">
            <tr>
                <td><c:out value="${a.id}"/></td>
                <td><code><c:out value="${a.areaCode}"/></code></td>
                <td>
                    <%-- 分区向右缩进，一眼能看出层级关系 --%>
                    <c:if test="${a.nodeType == 'ZONE'}">&nbsp;&nbsp;&nbsp;&nbsp;└ </c:if>
                    <c:out value="${a.areaName}"/>
                </td>
                <td><c:out value="${a.nodeTypeLabel}"/></td>
                <td><c:out value="${a.boundaryTypeLabel}"/></td>
                <td>单位 <c:out value="${a.orgId}"/></td>
                <td>
                    <c:choose>
                        <c:when test="${empty a.projectName}">-</c:when>
                        <c:otherwise><c:out value="${a.projectName}"/></c:otherwise>
                    </c:choose>
                </td>
                <td><c:out value="${a.areaSizeText}"/></td>
                <td><c:out value="${a.statusLabel}"/></td>
                <td>v<c:out value="${a.versionNo}"/></td>
                <td><c:out value="${a.createTime}"/></td>
            </tr>
        </c:forEach>
        <c:if test="${empty page.list}">
            <tr><td colspan="11" class="empty">暂无作业区，去「新建区域」画一个</td></tr>
        </c:if>
        </tbody>
    </table>

    <div class="pager">
        <span>共 <strong><c:out value="${page.total}"/></strong> 条，
              第 <c:out value="${page.pageNum}"/> / <c:out value="${page.totalPages}"/> 页，每页
              <c:forEach var="size" items="${pageSizes}">
                  <c:choose>
                      <c:when test="${page.pageSize == size}">
                          <strong><c:out value="${size}"/></strong>
                      </c:when>
                      <c:otherwise>
                          <a href="${ctx}/area/list?pageNum=1&pageSize=${size}"><c:out value="${size}"/></a>
                      </c:otherwise>
                  </c:choose>
              </c:forEach>
              条
        </span>
        <span class="pager-nav">
            <c:choose>
                <c:when test="${page.hasPrev}">
                    <a href="${ctx}/area/list?pageNum=${page.pageNum - 1}&pageSize=${page.pageSize}">上一页</a>
                </c:when>
                <c:otherwise><span class="disabled">上一页</span></c:otherwise>
            </c:choose>
            <c:choose>
                <c:when test="${page.hasNext}">
                    <a href="${ctx}/area/list?pageNum=${page.pageNum + 1}&pageSize=${page.pageSize}">下一页</a>
                </c:when>
                <c:otherwise><span class="disabled">下一页</span></c:otherwise>
            </c:choose>
        </span>
    </div>
</main>
</body>
</html>
