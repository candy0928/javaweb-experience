<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="我的专家认证" scope="request"/>
<c:set var="workbenchDescription" value="查看申请状态，提交专家认证申请。" scope="request"/>
<c:set var="workbenchActive" value="attr" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/qa/expert_cert_mine_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
