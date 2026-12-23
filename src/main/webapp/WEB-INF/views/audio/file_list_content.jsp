<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/audio/sound-page.css?v=20261223b">
<div class="m2-page sz-audio sz-audio-records">
    <jsp:include page="/WEB-INF/views/audio/_navigation.jsp"/>
    <c:if test="${not empty error}"><div class="sz-alert sz-alert-error" role="alert"><c:out value="${error}"/></div></c:if>
    <section class="sz-panel m2-record" id="m2-file-list" data-sound-list
             data-can-delete="${workbenchPermissions['IDENTIFY']}"
             data-csrf="<c:out value='${uploadCsrf}'/>" data-total="${page.total}"
             data-page-num="${page.pageNum}" data-page-size="${page.pageSize}"
             data-delete-url="${ctx}/api/audio/files/batchDelete" data-object-label="音频文件"
             data-delete-impact="音频将从我的文件移除，已引用它的识别结果、观察和专家问题仍可播放。">
        <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>
        <form method="get" action="${ctx}/identify/file/list" class="m2-actions" data-list-filter aria-label="筛选音频文件">
            <input type="hidden" name="module" value="audio">
            <input type="hidden" name="pageSize" value="${page.pageSize}">
            <label>关键词<input class="sz-field" name="keyword" maxlength="80" value="<c:out value='${listFilters.keyword}'/>" placeholder="原始文件名"></label>
            <label>格式
                <select class="sz-field" name="fileType">
                    <option value="">全部格式</option>
                    <option value="audio/mpeg" <c:if test="${fileType == 'audio/mpeg'}">selected</c:if>>MP3</option>
                    <option value="audio/wav" <c:if test="${fileType == 'audio/wav'}">selected</c:if>>WAV</option>
                </select>
            </label>
            <button class="sz-button" type="submit">查询</button>
            <a class="sz-button" data-list-reset href="${ctx}/identify/file/list?module=audio">重置</a>
        </form>
        <div class="m2-table-scroll">
            <table class="sz-table">
                <thead><tr>
                    <th class="sz-audio-select"><input type="checkbox" data-list-all aria-label="全选本页音频"></th>
                    <th>编号</th><th>原始文件名</th><th>格式</th><th>大小（字节）</th><th>上传时间</th><th>操作</th>
                </tr></thead>
                <tbody>
                <c:forEach items="${page.list}" var="f">
                    <tr data-sound-row>
                        <td data-label="选择"><input type="checkbox" data-list-row value="${f.fileId}" aria-label="选择音频${f.fileId}"></td>
                        <td data-label="编号">#<c:out value="${f.fileId}"/></td>
                        <td class="m2-name-cell" data-label="原始文件名"><c:out value="${f.originalName}"/></td>
                        <td data-label="格式"><c:out value="${f.fileType == 'audio/mpeg' ? 'MP3' : (f.fileType == 'audio/wav' ? 'WAV' : f.fileType)}"/></td>
                        <td data-label="大小（字节）"><c:out value="${f.fileSize}"/></td>
                        <td class="m2-nowrap" data-label="上传时间"><fmt:formatDate value="${f.createTime}" pattern="MM-dd HH:mm" timeZone="Asia/Shanghai"/></td>
                        <td data-label="操作"><div class="sz-audio-row-actions">
                            <c:url var="preview" value="${f.url}"/>
                            <a class="sz-button" href="<c:out value='${preview}'/>" target="_blank" rel="noopener">查看原件</a>
                            <c:if test="${workbenchPermissions['IDENTIFY']}">
                                <a class="sz-button" href="${ctx}/audio/task/new?fileId=${f.fileId}">声音辨识</a>
                            </c:if>
                            <button type="button" class="sz-button sz-audio-delete" data-list-delete-one="${f.fileId}" disabled>删除</button>
                        </div></td>
                    </tr>
                </c:forEach>
                <c:if test="${empty page.list}"><tr><td colspan="7"><div class="sz-state sz-state-empty">暂无音频文件。</div></td></tr></c:if>
                </tbody>
            </table>
        </div>
        <c:set var="listBasePath" value="/identify/file/list" scope="request"/>
        <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
    </section>
</div>
<script src="${ctx}/static/js/audio/sound-list.js?v=20261222c" defer></script>
