<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="${empty config.id ? '新建接口配置' : '编辑接口配置'}" scope="request"/>
<c:set var="workbenchDescription" value="维护外部识别接口的地址、调用方式与启停状态" scope="request"/>
<c:set var="workbenchActive" value="config" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/config_form_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
