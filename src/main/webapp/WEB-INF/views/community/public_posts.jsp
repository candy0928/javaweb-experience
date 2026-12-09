<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="publicTitle" value="社区帖子" scope="request"/>
<c:set var="publicContent" value="/WEB-INF/views/community/list_fragment.jsp" scope="request"/>
<%-- 列表页筛选已位于 list_fragment；详情页仍保留独立分类侧栏。 --%>
<c:set var="publicActive" value="community" scope="request"/>
<c:set var="publicCommunity" value="${true}" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-public.jsp"/>
