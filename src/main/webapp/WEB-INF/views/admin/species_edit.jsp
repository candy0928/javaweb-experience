<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="编辑物种资料" scope="request"/>
<c:set var="workbenchDescription" value="保存后前台图鉴与该物种详情页立即生效" scope="request"/>
<c:set var="workbenchActive" value="speciesMgr" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/species_edit_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
