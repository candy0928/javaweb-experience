<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="物种知识建议" scope="request"/>
<c:set var="workbenchDescription" value="提交物种资料的纠错或补充，管理员审核通过后直接更新档案。" scope="request"/>
<c:set var="workbenchActive" value="speciesSuggest" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/species/suggestion_mine_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
