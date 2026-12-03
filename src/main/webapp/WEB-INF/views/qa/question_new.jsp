<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="向专家提问" scope="request"/>
<c:set var="workbenchDescription" value="核对并完善问题后提交，管理员将为你分派专家。" scope="request"/>
<c:set var="workbenchActive" value="expertQ" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/qa/question_new_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
