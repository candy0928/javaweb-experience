<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 从知音卡片进入时使用知音外观，公共列表的数据、权限和分页仍由原 Service 提供。 --%>
<c:set var="audioMode" value="${param.module eq 'audio'}" scope="request"/>
<c:if test="${audioMode}">
    <c:set var="shellPublic" value="${true}" scope="request"/>
    <c:set var="workbenchDescription" value="" scope="request"/>
    <c:set var="workbenchActive" value="audio" scope="request"/>
    <c:set var="hideWorkbenchQuickJump" value="${true}" scope="request"/>
    <%-- 复制筛选条件再添加 module，让翻页保留知音外观，不修改 Controller 的只读 Map。 --%>
    <jsp:useBean id="audioListFilters" class="java.util.LinkedHashMap" scope="request"/>
    <c:forEach items="${requestScope.listFilters}" var="filter"><c:set target="${audioListFilters}" property="${filter.key}" value="${filter.value}"/></c:forEach>
    <c:set target="${audioListFilters}" property="module" value="audio"/>
    <c:set var="listFilters" value="${audioListFilters}" scope="request"/>
</c:if>
