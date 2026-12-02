<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<section class="sz-mobile-section-heading"><div><p class="sz-eyebrow">影像与声音</p><h2>为发现，留下线索。</h2></div></section>
<section class="sz-mobile-card"><span class="sz-badge sz-badge-success">识图 · 页面示例</span><h2>从一张照片开始</h2><p>动物、植物、个体比对与目标计数，共用影像识别入口。</p><button class="sz-button sz-button-primary" type="button" disabled title="识别服务尚未接入">上传图片 · 待接入</button></section>
<section class="sz-mobile-card" id="sound-intro"><span class="sz-badge sz-badge-success">知音 · 模拟辨识</span><h2>听见自然的声音</h2><p>上传并试听MP3或WAV音频，保存声音任务并查看明确标注的模拟结果。</p><p class="sz-mobile-file-hint">单文件不超过10MB；物种服务未接入时结果为待鉴定。</p><c:forEach items="${requestScope.workbenchMenus}" var="menu"><c:if test="${menu.key == 'audio'}"><c:choose><c:when test="${menu.allowed}"><c:url var="soundEntryUrl" value="${menu.path}"/><a class="sz-button sz-button-primary" href="<c:out value='${soundEntryUrl}'/>">前往声音辨识</a></c:when><c:otherwise><p>当前账号没有声音辨识权限。</p></c:otherwise></c:choose></c:if></c:forEach></section>
<p class="sz-mobile-footnote">影像区域仍为预览，知音入口进入真实上传和任务页面。</p>
