<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="${mode == 'edit' ? '编辑样点' : '新建样点'}" scope="request"/>
<c:set var="workbenchActive" value="site" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/site/form_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
