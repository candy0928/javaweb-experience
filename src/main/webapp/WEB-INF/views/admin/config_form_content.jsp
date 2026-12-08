<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-list-page">
    <header class="sz-page-heading">
        <div>
            <p class="sz-eyebrow">管理 · 系统</p>
            <h1><c:out value="${empty config.id ? '新建接口配置' : '编辑接口配置'}"/></h1>
        </div>
        <a class="sz-button" href="${ctx}/admin/config">返回列表</a>
    </header>

    <form class="sz-form" method="post" action="${ctx}/admin/config/save">
        <c:if test="${not empty config.id}"><input type="hidden" name="id" value="${config.id}"></c:if>
        <label class="sz-field">
            <span>接口编码 <em>*</em></span>
            <input type="text" name="apiCode" value="<c:out value='${config.apiCode}'/>" required maxlength="50"
                   placeholder="例如 SPECIES_IDENTIFY">
            <small>唯一标识，保存时自动转大写</small>
        </label>
        <label class="sz-field">
            <span>接口名称 <em>*</em></span>
            <input type="text" name="apiName" value="<c:out value='${config.apiName}'/>" required maxlength="100"
                   placeholder="例如 物种图像识别">
        </label>
        <label class="sz-field">
            <span>接口地址</span>
            <input type="text" name="baseUrl" value="<c:out value='${config.baseUrl}'/>" maxlength="300"
                   placeholder="https://api.example.com/v1/identify">
        </label>
        <label class="sz-field">
            <span>模型名</span>
            <input type="text" name="modelName" value="<c:out value='${config.modelName}'/>" maxlength="60"
                   placeholder="deepseek-chat（仅问答类接口需要）">
        </label>
        <label class="sz-field">
            <span>密钥</span>
            <input type="password" name="secretKey" maxlength="200" autocomplete="new-password"
                   placeholder="<c:out value='${config.secretConfigured ? \"已配置，留空表示不修改\" : \"尚未配置\"}'/>">
            <small>只写不回显；留空表示保持原值</small>
        </label>
        <label class="sz-field">
            <span>调用模式</span>
            <select name="callMode">
                <option value="SIMULATED" <c:if test="${config.callMode ne 'REMOTE_API'}">selected</c:if>>模拟结果（课程演示）</option>
                <option value="REMOTE_API" <c:if test="${config.callMode eq 'REMOTE_API'}">selected</c:if>>远程接口</option>
            </select>
        </label>
        <label class="sz-field">
            <span>状态</span>
            <select name="status">
                <option value="ACTIVE" <c:if test="${config.status ne 'INACTIVE'}">selected</c:if>>启用</option>
                <option value="INACTIVE" <c:if test="${config.status eq 'INACTIVE'}">selected</c:if>>停用</option>
            </select>
        </label>
        <label class="sz-field">
            <span>备注</span>
            <input type="text" name="remark" value="<c:out value='${config.remark}'/>" maxlength="300">
        </label>
        <div class="sz-form-actions">
            <button type="submit" class="sz-button sz-button-primary">保存</button>
            <a class="sz-button" href="${ctx}/admin/config">取消</a>
        </div>
    </form>
</section>
