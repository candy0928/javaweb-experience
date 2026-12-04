<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="接口配置" scope="request"/>
<c:set var="workbenchDescription" value="管理外部识别接口的地址、调用模式与启用状态" scope="request"/>
<c:set var="workbenchActive" value="config" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/config_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
