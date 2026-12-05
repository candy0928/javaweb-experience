<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="知识关系" scope="request"/>
<c:set var="workbenchDescription" value="维护物种与知识实体的关联，保存后物种详情页立即生效" scope="request"/>
<c:set var="workbenchActive" value="knowledgeMgr" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/knowledge_manage_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
