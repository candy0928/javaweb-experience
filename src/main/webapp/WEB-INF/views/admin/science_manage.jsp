<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="科普内容" scope="request"/>
<c:set var="workbenchDescription" value="" scope="request"/>
<c:set var="workbenchActive" value="science_manage" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/science_manage_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
