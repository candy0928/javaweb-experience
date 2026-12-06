<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 专家问答公开页（顶部导航进入）：介绍 + 已公开问答；工作台只保留记录列表 --%>
<c:set var="publicTitle" value="专家问答" scope="request"/>
<c:set var="publicActive" value="expertQ" scope="request"/>
<c:set var="publicPageClass" value="sz-public-preview" scope="request"/>
<c:set var="publicContent" value="/WEB-INF/views/qa/question_hub_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-public.jsp"/>
