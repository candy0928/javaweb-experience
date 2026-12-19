<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 获取当前 Web 应用的上下文路径 --%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<%-- 保存表单的请求地址，对应 PostController.saveForm() --%>
<c:url var="saveUrl" value="/community/post/save"/>
<jsp:include page="community_styles.jsp"/>

<section class="sz-panel sz-module-content sz-form-editor">
    <%-- 加载社区导航栏 --%>
    <jsp:include page="community_navigation.jsp"/>
    <%-- 新建页外层工作台已显示标题；编辑和补正仍保留业务标题。 --%>
    <c:if test="${not empty draft.id}">
        <h1 style="margin: 20px 0 20px;">
            <c:out value="${editorTitle}"/>
        </h1>
    </c:if>
    <%-- revisionMode 由 editPost() 设置，提示已发布帖修改需重新审核 --%>
    <c:if test="${revisionMode}">
        <p class="sz-alert sz-alert-info" role="note">这是已发布内容的修改：提交后进入审核，<strong>审核期间公开页面继续显示原版本</strong>，通过后才替换。</p>
    </c:if>
    <%-- correcting 和 rejectionOpinion 来自 editorState()，显示退回原因 --%>
    <c:if test="${correcting and not empty rejectionOpinion}">
        <p>最近一次退回原因：<c:out value="${rejectionOpinion}"/></p>
    </c:if>
    <%-- saveForm() 捕获 422 业务异常后传入 error，重新渲染时显示 --%>
    <c:if test="${not empty error}">
        <p class="alert-error" role="alert"><c:out value="${error}"/></p>
    </c:if>
    <%-- 保存表单：通过 POST 提交，name 对应后端请求参数 --%>
    <form class="form-card" method="post" action="<c:out value="${saveUrl}"/>">
        <%-- csrfToken 来自 prepareEditor()，由 saveForm() 校验 --%>
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
        <%-- draft 是 prepareEditor() 放入 Model 的 PostDraftRequest；已有 ID 表示编辑 --%>
        <c:if test="${not empty draft.id}"><input type="hidden" name="id" value="<c:out value='${draft.id}'/>"></c:if>
        <%-- categories 来自 prepareEditor()；显示分类名称，提交分类编码 --%>
        <label for="category">分类</label>
        <select id="category" name="category" required>
            <option value="">请选择分类</option>
            <%-- selected 用于回显原有分类 --%>
            <c:forEach items="${categories}" var="category">
                <option value="<c:out value="${category.key}"/>"<c:if test="${draft.category eq category.key}"> selected</c:if>><c:out value="${category.value}"/></option>
            </c:forEach>
        </select>
        <%-- 回显标题和正文；提交时由 Spring MVC 绑定到 draft --%>
        <label for="title">标题（最多 200 个字符）</label>
        <input id="title" name="title" type="text" value="<c:out value="${draft.title}"/>" required>
        <label for="content">正文</label>
        <textarea id="content" name="content" rows="8" class="sz-editor-text" required><c:out value="${draft.content}"/></textarea>

        <%-- 图片上传专用 Token，由 JS 读取，不随普通表单提交 --%>
        <input type="hidden" id="postUploadCsrf" value="<c:out value='${uploadCsrf}'/>">
        <input type="hidden" name="clearImages" value="${clearImages eq true}">
        <div class="sz-post-images" data-upload-url="${ctx}/api/file/upload">
            <%-- 文件选择框：允许选择多张图片，由 change 事件触发上传 --%>
            <div class="community-file-picker-row">
                <label class="community-file-picker" for="postImageInput">选择文件</label>
                <input class="community-file-input" type="file" id="postImageInput" accept="image/*" multiple aria-label="选择帖子图片">
                <span class="m2-muted">图片（最多 6 张，JPG/PNG）</span>
            </div>
            <p class="m2-muted" id="postImageHint" aria-live="polite"></p>
            <%-- postImages 是已有图片的 ID 集合，由 editorState() 或 editPost() 提供 --%>
            <div class="sz-post-image-grid" id="postImageList">
                <c:forEach items="${postImages}" var="fid">
                    <figure class="sz-post-image-item" data-file-id="${fid}">
                        <input type="hidden" name="imageFileId" value="${fid}">
                        <img src="${ctx}/api/file/${fid}/content" alt="帖子图片">
                        <button type="button" class="sz-post-image-remove" data-remove-image>移除</button>
                    </figure>
                </c:forEach>
            </div>
        </div>
        <%-- 根据编辑模式改变按钮文字，统一提交到 saveForm() --%>
        <button type="submit"><c:out value="${revisionMode ? '保存并提交审核' : (correcting ? '保存补正' : '保存草稿')}"/></button>
    </form>
    <%-- 已有帖子才显示独立的送审表单，提交的是已保存内容 --%>
    <c:if test="${not empty draft.id}">
        <c:url var="submitUrl" value="/community/post/${draft.id}/submit"/>
        <form method="post" action="<c:out value='${submitUrl}'/>">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <button type="submit"><c:out value="${correcting ? '将已保存内容重新送审' : '提交已保存的草稿审核'}"/></button>
        </form>
    </c:if>
</section>
<script src="${ctx}/static/js/community-post-images.js"></script>
