<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="操作日志" scope="request"/>
<c:set var="workbenchDescription" value="按操作人、业务类型、结果与时间查询关键操作记录" scope="request"/>
<c:set var="workbenchActive" value="log" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/log_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
