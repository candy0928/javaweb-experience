<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="分类目录" scope="request"/>
<c:set var="workbenchDescription" value="维护界—门—纲—目—科—属—种分类树；有子分类或关联物种时不能删除。" scope="request"/>
<c:set var="workbenchActive" value="taxon_manage" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/taxon_manage_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
