<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:url var="cssUrl" value="/static/css/app.css"/>
<c:url var="newUrl" value="/community/post/new"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>我的帖子 · 森知平台</title>
    <link rel="stylesheet" href="<c:out value="${cssUrl}"/>">
</head>
<body>
<header class="topbar">
    <strong>森知平台</strong>
    <span class="spacer"></span>
    <a href="<c:out value="${newUrl}"/>">新建帖子</a>
</header>
<main class="container">
    <h1>我的帖子</h1>
    <c:if test="${not empty error}">
        <p class="alert-error" role="alert"><c:out value="${error}"/></p>
    </c:if>
    <c:if test="${not empty notice}">
        <p class="alert-info" role="status"><c:out value="${notice}"/></p>
    </c:if>
    <table class="table">
        <thead>
        <tr>
            <th scope="col">标题</th>
            <th scope="col">分类</th>
            <th scope="col">状态</th>
            <th scope="col">创建时间</th>
            <th scope="col">操作</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach items="${page.list}" var="post">
            <tr>
                <td><c:out value="${post.title}"/></td>
                <td><c:out value="${post.categoryLabel}"/></td>
                <td><c:out value="${post.statusLabel}"/></td>
                <td><fmt:formatDate value="${post.createTime}" pattern="yyyy-MM-dd HH:mm:ss"/></td>
                <td>
                    <c:if test="${post.status eq 'DRAFT'}">
                        <c:url var="submitUrl" value="/community/post/${post.id}/submit"/>
                        <form method="post" action="<c:out value="${submitUrl}"/>">
                            <input type="hidden" name="pageNum" value="<c:out value="${page.pageNum}"/>">
                            <input type="hidden" name="pageSize" value="<c:out value="${page.pageSize}"/>">
                            <button type="submit">提交审核</button>
                        </form>
                    </c:if>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty page.list}">
            <tr><td colspan="5" class="empty">暂无帖子</td></tr>
        </c:if>
        </tbody>
    </table>
    <div class="pager">
        <span>共 <strong><c:out value="${page.total}"/></strong> 条，
              <c:if test="${page.totalPages gt 0}">
                  第 <c:out value="${page.pageNum}"/> / <c:out value="${page.totalPages}"/> 页，
              </c:if>
              每页
              <c:forEach var="size" items="${pageSizes}">
                  <c:choose>
                      <c:when test="${page.pageSize eq size}">
                          <strong><c:out value="${size}"/></strong>
                      </c:when>
                      <c:otherwise>
                          <c:url var="sizeUrl" value="/community/post/list">
                              <c:param name="pageNum" value="1"/>
                              <c:param name="pageSize" value="${size}"/>
                          </c:url>
                          <a href="<c:out value="${sizeUrl}"/>"><c:out value="${size}"/></a>
                      </c:otherwise>
                  </c:choose>
              </c:forEach>
              条
        </span>
        <span class="pager-nav">
            <c:choose>
                <c:when test="${page.hasPrev}">
                    <c:url var="prevUrl" value="/community/post/list">
                        <c:param name="pageNum" value="${page.pageNum - 1}"/>
                        <c:param name="pageSize" value="${page.pageSize}"/>
                    </c:url>
                    <a href="<c:out value="${prevUrl}"/>">上一页</a>
                </c:when>
                <c:otherwise><span class="disabled">上一页</span></c:otherwise>
            </c:choose>
            <c:choose>
                <c:when test="${page.hasNext}">
                    <c:url var="nextUrl" value="/community/post/list">
                        <c:param name="pageNum" value="${page.pageNum + 1}"/>
                        <c:param name="pageSize" value="${page.pageSize}"/>
                    </c:url>
                    <a href="<c:out value="${nextUrl}"/>">下一页</a>
                </c:when>
                <c:otherwise><span class="disabled">下一页</span></c:otherwise>
            </c:choose>
        </span>
    </div>
</main>
</body>
</html>
