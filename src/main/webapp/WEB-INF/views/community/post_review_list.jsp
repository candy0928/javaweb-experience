<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="帖子审核" scope="request"/>
<c:set var="workbenchActive" value="postAudit" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/community/post_review_list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
