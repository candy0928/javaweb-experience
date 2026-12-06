<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="待我鉴定" scope="request"/>
<c:set var="workbenchDescription" value="管理员分派给我的鉴定与问答，按状态处理。" scope="request"/>
<c:set var="workbenchActive" value="verifyTodo" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/qa/question_list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
