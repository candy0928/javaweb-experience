<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<c:url var="saveUrl" value="/community/post/save"/>
<jsp:include page="community_styles.jsp"/>

<section class="sz-panel sz-module-content sz-form-editor">
    <jsp:include page="community_navigation.jsp"/>
    <%-- 新建页外层工作台已显示标题；编辑和补正仍保留业务标题。 --%>
    <c:if test="${not empty draft.id}">
        <h1><c:out value="${editorTitle}"/></h1>
    </c:if>
    <c:if test="${revisionMode}">
        <p class="sz-alert sz-alert-info" role="note">这是已发布内容的修改：提交后进入审核，<strong>审核期间公开页面继续显示原版本</strong>，通过后才替换。</p>
    </c:if>
    <c:if test="${correcting and not empty rejectionOpinion}">
        <p>最近一次退回原因：<c:out value="${rejectionOpinion}"/></p>
    </c:if>
    <c:if test="${not empty error}">
        <p class="alert-error" role="alert"><c:out value="${error}"/></p>
    </c:if>
    <form class="form-card" method="post" action="<c:out value="${saveUrl}"/>">
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
        <c:if test="${not empty draft.id}"><input type="hidden" name="id" value="<c:out value='${draft.id}'/>"></c:if>
        <label for="category">分类</label>
        <select id="category" name="category" required>
            <option value="">请选择分类</option>
            <c:forEach items="${categories}" var="category">
                <option value="<c:out value="${category.key}"/>"<c:if test="${draft.category eq category.key}"> selected</c:if>><c:out value="${category.value}"/></option>
            </c:forEach>
        </select>
        <label for="title">标题（最多 200 个字符）</label>
        <input id="title" name="title" type="text" value="<c:out value="${draft.title}"/>" required>
        <label for="content">正文</label>
        <textarea id="content" name="content" rows="8" class="sz-editor-text" required><c:out value="${draft.content}"/></textarea>

        <input type="hidden" id="postUploadCsrf" value="<c:out value='${uploadCsrf}'/>">
        <div class="sz-post-images" <c:if test="${not empty draft.id}">data-edit-id="${draft.id}"</c:if> data-upload-url="${ctx}/api/file/upload" data-image-base="${ctx}/community/post/${draft.id}/image/" data-file-base="${ctx}/api/file/">
            <div class="community-file-picker-row">
                <label class="community-file-picker" for="postImageInput">选择文件</label>
                <input class="community-file-input" type="file" id="postImageInput" accept="image/*" multiple aria-label="选择帖子图片">
                <span class="m2-muted">图片（最多 6 张，JPG/PNG）</span>
            </div>
            <p class="m2-muted" id="postImageHint" aria-live="polite"></p>
            <div class="sz-post-image-grid" id="postImageList">
                <c:forEach items="${postImages}" var="fid">
                    <figure class="sz-post-image-item" data-file-id="${fid}">
                        <img src="${ctx}/community/post/${draft.id}/image/${fid}" alt="帖子图片">
                        <button type="button" class="sz-post-image-remove" data-remove-image>移除</button>
                    </figure>
                </c:forEach>
            </div>
        </div>
        <button type="submit"><c:out value="${revisionMode ? '保存并提交审核' : (correcting ? '保存补正' : '保存草稿')}"/></button>
    </form>
    <c:if test="${not empty draft.id}">
        <c:url var="submitUrl" value="/community/post/${draft.id}/submit"/>
        <form method="post" action="<c:out value='${submitUrl}'/>">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <button type="submit"><c:out value="${correcting ? '将已保存内容重新送审' : '提交已保存的草稿审核'}"/></button>
        </form>
    </c:if>
</section>
<script>
    (function () {
        var input = document.getElementById('postImageInput');
        if (!input) { return; }
        var list = document.getElementById('postImageList');
        var hint = document.getElementById('postImageHint');
        var csrf = document.getElementById('postUploadCsrf').value;
        var uploadUrl = list.closest('[data-upload-url]').getAttribute('data-upload-url');
        var imageBase = list.closest('[data-image-base]').getAttribute('data-image-base');
        var fileBase = list.closest('[data-file-base]').getAttribute('data-file-base');
        function count() { return list.querySelectorAll('figure').length; }
        function addImage(fileId) {
            var figure = document.createElement('figure');
            figure.className = 'sz-post-image-item';
            figure.setAttribute('data-file-id', fileId);
            var img = document.createElement('img');
            // 新帖还没保存时没有帖子ID：预览直接走本人文件的读取接口
            img.src = (list.closest('[data-edit-id]') ? imageBase : fileBase) + fileId + (list.closest('[data-edit-id]') ? '' : '/content');
            img.alt = '帖子图片';
            var button = document.createElement('button');
            button.type = 'button';
            button.className = 'sz-post-image-remove';
            button.textContent = '移除';
            figure.appendChild(img);
            figure.appendChild(button);
            list.appendChild(figure);
        }
        list.addEventListener('click', function (event) {
            var button = event.target.closest('[data-remove-image]');
            if (!button) { return; }
            button.closest('figure').remove();
        });
        input.addEventListener('change', function () {
            var files = Array.prototype.slice.call(input.files || []);
            files.forEach(function (file) {
                var name = (file.name || '').toLowerCase();
                var okType = file.type === 'image/jpeg' || file.type === 'image/png';
                var okName = /\.(jpe?g|png)$/.test(name);
                if (!okType || !okName) {
                    hint.textContent = '只支持 JPG / PNG；iPhone 的 HEIC 照片请先转成 JPG（或直接截图后上传）';
                    return;
                }
                if (count() >= 6) { hint.textContent = '最多 6 张图片'; return; }
                var data = new FormData();
                data.append('file', file);
                hint.textContent = '正在上传 ' + file.name + '…';
                fetch(uploadUrl, {method: 'POST', body: data, headers: {'X-CSRF-Token': csrf}, credentials: 'same-origin'})
                    .then(function (response) { return response.json(); })
                    .then(function (json) {
                        var view = json && (json.data || json);
                        if (!view || !view.fileId) { throw new Error((json && json.message) || '上传失败'); }
                        addImage(view.fileId);
                        hint.textContent = '已上传 ' + count() + ' 张';
                    })
                    .catch(function (error) { hint.textContent = '上传失败：' + error.message; });
            });
            input.value = '';
        });
        // 提交前把图片 ID 转成表单字段
        var form = input.closest('form');
        form.addEventListener('submit', function () {
            form.querySelectorAll('input[name="imageFileId"]').forEach(function (node) { node.remove(); });
            list.querySelectorAll('figure').forEach(function (figure) {
                var hidden = document.createElement('input');
                hidden.type = 'hidden';
                hidden.name = 'imageFileId';
                hidden.value = figure.getAttribute('data-file-id');
                form.appendChild(hidden);
            });
        });
    })();
</script>
