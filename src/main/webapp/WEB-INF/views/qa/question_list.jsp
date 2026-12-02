<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="专家问题" scope="request"/>
<c:set var="workbenchDescription" value="提交问题、查看进度，与专家协作解决疑问。" scope="request"/>
<c:set var="workbenchActive" value="questions" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/qa/question_list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
