<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="物种建议审核" scope="request"/>
<c:set var="workbenchDescription" value="审核专家提交的物种资料建议，采纳后直接更新物种档案。" scope="request"/>
<c:set var="workbenchActive" value="speciesSuggestReview" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/suggestion_review_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
