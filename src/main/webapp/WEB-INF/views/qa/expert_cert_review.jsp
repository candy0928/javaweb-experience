<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="专家认证审核" scope="request"/>
<c:set var="workbenchDescription" value="按认证状态筛选并审核申请。" scope="request"/>
<c:set var="workbenchActive" value="audit" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/qa/expert_cert_review_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
