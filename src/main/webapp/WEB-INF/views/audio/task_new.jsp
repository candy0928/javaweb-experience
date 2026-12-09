<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="知音 · 声音辨识" scope="request"/>
<c:set var="workbenchDescription" value="" scope="request"/>
<c:set var="hideWorkbenchQuickJump" value="${true}" scope="request"/>
<%-- 知音统一使用顶部导航，页面布局不随登录角色切换成侧栏。 --%>
<c:set var="shellPublic" value="${true}" scope="request"/>
<c:set var="workbenchActive" value="audio" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/audio/task_new_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
