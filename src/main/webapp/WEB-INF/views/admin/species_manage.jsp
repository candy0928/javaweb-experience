<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="物种资料" scope="request"/>
<c:set var="workbenchDescription" value="改完保存，前台图鉴与物种详情立即生效" scope="request"/>
<c:set var="workbenchActive" value="speciesMgr" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/species_manage_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
