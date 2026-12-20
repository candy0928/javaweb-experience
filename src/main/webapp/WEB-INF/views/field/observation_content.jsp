<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<fmt:setTimeZone value="Asia/Shanghai"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/field.css?v=20261210h">
<script src="${ctx}/static/js/field.js?v=20261210h" defer></script>
<div class="container m8-workbench-content" data-context="${ctx}" data-user="${loginUser.id}">
    <p id="feedback" role="status" aria-live="polite"></p>
    <c:if test="${not empty task}">
        <p><a href="${ctx}/field/task?id=${task.id}"><c:out value="${task.name}"/></a> · v<c:out value="${task.planVersion}"/></p>
    </c:if>
    <fmt:formatDate var="observedText" value="${observation.observedAt}" pattern="yyyy-MM-dd'T'HH:mm"/>
    <form id="observationForm" method="post" action="${ctx}/field/observation/save" data-draft-key="${taskId}:${observation.id}">
        <input type="hidden" name="csrf" value="${csrf}">
        <label><input type="hidden" name="id" value="${observation.id}" ></label>
        <label><input type="hidden" name="taskId" value="${taskId}" ></label>
        <div class="obs-top-actions">
            <c:if test="${canEditObservation}">
                <button>保存到服务器</button>
            </c:if>
            <button type="button" id="saveOffline">保存本地草稿</button>
            <button type="button" id="restoreOffline">恢复本地草稿</button>
            <button type="button" id="clearOffline">清除本地草稿</button>
        </div>
        <div class="obs-main-panel">
            <label>暂定名<input type="text" name="tentativeName" value="<c:out value="${observation.tentativeName}"/>" required maxlength="120"></label>
            <label>物种<select name="speciesId">
                <option value="">待鉴定</option>
                <c:forEach items="${speciesOptions}" var="s">
                    <option value="${s.id}" ${(observation.speciesId == s.id or confirmedSpeciesId == s.id) ? 'selected' : ''}><c:out value="${s.name}"/>（#${s.id}）</option>
                </c:forEach>
            </select></label>
            <c:if test="${empty speciesOptions}">
                <p>暂无可用物种，请先保存待鉴定记录，物种资料就绪后再补充。</p>
            </c:if>
            <label>观察时间<input type="datetime-local" name="observedAt" value="${observedText}" required></label>
            <label>数量<input type="number" name="quantity" value="${empty observation.quantity ? 1 : observation.quantity}" min="0" required></label>
            <label>生境<input type="text" name="habitat" value="<c:out value="${observation.habitat}"/>" required maxlength="300"></label>
            <label>关联计划点<select name="pointId">
                <option value="">不关联</option>
                <c:forEach items="${points}" var="p">
                    <option value="${p.id}" ${observation.pointId == p.id ? 'selected' : ''}><c:out value="${p.name}"/></option>
                </c:forEach>
            </select></label>
            <label>关联架次<select name="flightId">
                <option value="">不关联</option>
                <c:forEach items="${flights}" var="f">
                    <option value="${f.id}" ${observation.flightId == f.id ? 'selected' : ''}><c:out value="${f.flightNo}"/></option>
                </c:forEach>
            </select></label>
            <label>已上传文件ID<input type="text" name="fileIds" value="" ></label>
            <div class="obs-textareas">
                <label>观察描述/行为说明<textarea name="description" required maxlength="4000"><c:out value="${observation.description}"/></textarea></label>
                <label>超范围例外说明<textarea name="exceptionReason" maxlength="1000"></textarea></label>
            </div>
        </div>
        <div class="obs-right">
            <div class="obs-module" id="individualFields">
                <div class="obs-module-title">个体关联</div>
                <label>方式<select name="individualMode" id="individualMode">
                    <option value="NONE" ${empty observation.individualId ? 'selected' : ''}>不关联</option>
                    <option value="EXISTING" ${not empty observation.individualId ? 'selected' : ''}>选择已有</option>
                    <option value="NEW" ${canCreateIndividual ? '' : 'disabled'}>新建个体</option>
                </select></label>
                <div id="existingIndividual">
                    <label>已有个体<select name="individualId" id="individualId" data-selected="${observation.individualId}">
                        <option value="">先选择观察物种，再加载个体</option>
                        <c:if test="${not empty observation.individualId}">
                            <option value="${observation.individualId}" selected>当前个体 #${observation.individualId}</option>
                        </c:if>
                    </select></label>
                    <button type="button" id="loadIndividuals">加载个体</button>
                    <button type="button" id="moreIndividuals" hidden>加载下一页</button>
                    <p id="individualMessage" role="status"></p>
                </div>
                <div id="newIndividual">
                    <label>个体名称<input name="individualName" maxlength="100"></label>
                    <label>特征描述<textarea name="individualFeatures" maxlength="1000"></textarea></label>
                </div>
                <c:if test="${empty observation and empty taskId}">
                    <div class="obs-module-title">识别结果转存</div>
                    <label>来源<select name="sourceType">
                        <option value="MANUAL">手动观察</option>
                        <option value="IDENTIFY" ${not empty identifySourceId ? 'selected' : ''}>识别结果</option>
                    </select></label>
                    <div class="obs-module-fields">
                        <label>识别结果编号<input type="number" name="sourceId" min="1" value="${identifySourceId}"></label>
                        <label>识别原文件编号<input type="number" name="fileId" min="1" value="${identifyFileId}"></label>
                    </div>
                </c:if>
            </div>
            <div class="obs-module">
                <div class="obs-module-title">位置</div>
                <div class="obs-location-fields obs-module-fields">
                    <label>longitude 经度<input type="number" name="longitude" value="<c:out value="${observation.longitude}"/>" step="0.000001" required></label>
                    <label>latitude 纬度<input type="number" name="latitude" value="<c:out value="${observation.latitude}"/>" step="0.000001" required></label>
                    <label>坐标系<input type="text" name="coordinateSystem" value="WGS84" readonly></label>
                    <label>位置来源<select name="locationSource" data-saved-source="${observation.locationSource}">
                        <c:forEach items="${locations}" var="option">
                            <c:if test="${option.key != 'SIMULATED'}">
                                <option value="${option.key}"><c:out value="${option.value}"/></option>
                            </c:if>
                        </c:forEach>
                        <c:if test="${observation.locationSource == 'SIMULATED'}">
                            <option value="SIMULATED" hidden>测试模拟（历史记录）</option>
                        </c:if>
                    </select></label>
                </div>
                <button type="button" data-gps>获取GPS位置</button>
            </div>
        </div>
    </form>
    <section class="m8-detail-map" data-map-task="<c:out value='${taskId}'/>" data-observation-map hidden aria-label="观察位置地图">
        <div class="m8-map-controls">
            <button class="m8-detail-button" type="button" data-zoom="1.25">放大</button>
            <button class="m8-detail-button" type="button" data-zoom="0.8">缩小</button>
            <button class="m8-detail-button" type="button" id="mapReset">重置</button>
            <button class="m8-detail-button" type="button" data-observation-map-undo disabled>撤销</button>
        </div>
        <svg id="fieldMap" viewBox="0 0 800 450" role="img" aria-label="观察位置经纬度地图"></svg>
        <p id="mapInfo" role="status">正在加载地图…</p>
    </section>
    <h2>观察原始附件</h2>
    <c:if test="${empty media or not media.available}">
        <p class="hint">媒体服务尚未就绪；文件上传、样本关联与正式验收需要团队完成联调。</p>
    </c:if>
    <c:if test="${not empty media and media.available}">
        <p>图片 <c:out value="${media.images}"/> · 音频 <c:out value="${media.audio}"/></p>
    </c:if>
    <c:forEach items="${media.items}" var="m">
        <article class="mobile-card">
            <p>文件 #<c:out value="${m.fileId}"/> · <c:out value="${m.mediaType}"/></p>
            <c:if test="${not empty m.previewPath}">
                <c:url var="previewUrl" value="${m.previewPath}"/>
                <c:choose>
                    <c:when test="${m.mediaType == 'IMAGE'}">
                        <img class="field-media" src="<c:out value='${previewUrl}'/>" alt="观察原始图片">
                    </c:when>
                    <c:when test="${m.mediaType == 'AUDIO'}">
                        <audio class="field-media" controls preload="none" src="<c:out value='${previewUrl}'/>">当前环境不支持音频播放</audio>
                    </c:when>
                </c:choose>
            </c:if>
            <c:if test="${canEditObservation}">
                <form method="post" action="${ctx}/field/observation/unbind">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="id" value="${observation.id}">
                    <input type="hidden" name="fileId" value="${m.fileId}">
                    <button>解绑附件（保留原文件）</button>
                </form>
            </c:if>
        </article>
    </c:forEach>
    <c:if test="${canUploadObservationMedia}">
        <section class="m8-observation-upload" data-upload-observation="${observation.id}" data-csrf="${csrf}" aria-label="上传观察附件">
            <div class="m8-attachment-picker">
                <p id="mediaFileLabel">原始图片或音频</p>
                <div class="m8-attachment-input">
                    <input type="file" id="mediaFile" accept="image/jpeg,image/png,audio/wav,audio/mpeg" hidden>
                    <button type="button" class="sz-button" data-file-picker="mediaFile" aria-describedby="mediaFileLabel mediaFileName">选择文件</button>
                    <span id="mediaFileName" data-file-name aria-live="polite">未选择文件</span>
                </div>
            </div>
            <div class="m8-attachment-picker">
                <p id="cameraFileLabel">现场拍照</p>
                <div class="m8-attachment-input">
                    <input type="file" id="cameraFile" accept="image/*" capture="environment" hidden>
                    <button type="button" class="sz-button" data-file-picker="cameraFile" aria-describedby="cameraFileLabel cameraFileName">选择文件</button>
                    <span id="cameraFileName" data-file-name aria-live="polite">未选择文件</span>
                </div>
            </div>
            <div class="m8-attachment-upload-actions">
                <button type="button" class="sz-button" id="uploadMedia">${observation.status == 'SUBMITTED' ? '补传附件' : '上传文件'}</button>
                <progress id="uploadProgress" max="100" aria-label="附件上传进度" hidden></progress>
            </div>
            <p class="m8-attachment-limit">图片上限20MB，音频上限10MB。</p>
            <p id="uploadMessage" role="status"></p>
        </section>
    </c:if>
    <c:if test="${not empty observation}">
        <p>当前状态：<c:out value="${observation.statusLabel}"/></p>
        <c:if test="${canSubmitObservation}">
            <form method="post" action="${ctx}/field/observation/submit">
                <input type="hidden" name="csrf" value="${csrf}">
                <label><input type="hidden" name="id" value="${observation.id}" ></label>
                <button>提交观察</button>
            </form>
        </c:if>
    </c:if>
</div>
