<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 片段3：物种详情（成员4 交付；URL：/species/{id}?fragment=1；物种详情 = 图鉴右栏状态B） --%>
<%-- 返回列表时带上所属分类节点：任务书 3(2) 要求"从物种详情返回时保留目录展开状态和选中位置" --%>
<c:url var="backToList" value="/species/list">
    <c:if test="${not empty taxonIdForBack}"><c:param name="taxonId" value="${taxonIdForBack}"/></c:if>
</c:url>
<a class="sz-text-link" data-md-back href="<c:out value='${backToList}'/>">← 返回物种列表</a>
<section class="sz-panel" data-atlas-species-view>
    <header class="sz-species-heading">
        <div>
            <p class="sz-eyebrow"><c:out value="${species.classPath}" default=""/></p>
            <h1><c:out value="${species.nameCn}"/></h1>
            <p class="sz-latin-name"><c:out value="${species.nameLatin}" default=""/></p>
        </div>
        <span>
            <span class="sz-badge"><c:out value="${species.categoryLabel}"/></span>
            <c:if test="${not empty species.protectionLevel}">
                <span class="sz-badge sz-badge-success"><c:out value="${species.protectionLevelLabel}"/></span>
            </c:if>
        </span>
    </header>

    <div class="sz-species-facts">
        <div><span>中文名</span><strong><c:out value="${species.nameCn}"/></strong></div>
        <div><span>学名</span><em><c:out value="${species.nameLatin}" default="-"/></em></div>
        <div><span>生境</span><strong><c:out value="${species.habitat}" default="-"/></strong></div>
    </div>

    <article class="sz-species-article">
        <p class="sz-eyebrow">物种介绍</p>
        <p><c:out value="${species.intro}" default="暂无简介"/></p>
        <h3>形态特征</h3>
        <p><c:out value="${species.morphology}" default="暂无形态特征描述"/></p>
        <p class="sz-source-note">资料来源：<c:out value="${species.source}" default="课程设计构造数据"/></p>
    </article>

    <%-- 样本计数：没有样本也要显示 0，不能省略（验收要求） --%>
    <section class="sz-species-samples" aria-label="样本统计">
        <h2>样本资料</h2>
        <p class="sz-species-sample-count">
            图像 <strong><c:out value="${empty imageCount ? 0 : imageCount}"/></strong> 份 /
            音频 <strong><c:out value="${empty audioCount ? 0 : audioCount}"/></strong> 份
        </p>
        <p class="sz-source-note">样本由识别与观察模块提供，本页仅统计已关联样本。</p>
    </section>

    <%-- 知识关系图谱：服务端 SVG（不写 JS）；物种节点可跳详情，观察记录节点跳公开观察列表 --%>
    <c:if test="${not empty knowledgeGraphSvg}">
        <section class="sz-species-graph" aria-label="知识关系图谱">
            <h2>知识关系图谱</h2>
            <p class="sz-source-note">点击节点可跳转：<span class="sz-graph-legend sz-graph-legend-species">物种</span>
                跳物种详情，<span class="sz-graph-legend sz-graph-legend-observation">观察记录</span>跳公开观察列表，
                <span class="sz-graph-legend sz-graph-legend-entity">知识实体</span>暂无独立页面。</p>
            ${knowledgeGraphSvg}
        </section>
    </c:if>

    <%-- 知识关系：点击客体（物种）可跳转对应物种详情 --%>
    <section class="sz-species-relations" aria-label="知识关系">
        <h2>知识关系</h2>
        <c:choose>
            <c:when test="${empty relations}">
                <p class="sz-state sz-state-empty">暂无知识关系数据</p>
            </c:when>
            <c:otherwise>
                <ul class="sz-relation-list">
                    <c:forEach items="${relations}" var="rel">
                        <li>
                            <span class="sz-relation-subject"><c:out value="${empty rel.subjectName ? '本条记录主体' : rel.subjectName}"/></span>
                            <span class="sz-relation-type"><c:out value="${rel.relationTypeLabel}"/></span>
                            <c:choose>
                                <c:when test="${rel.objectType == 'SPECIES'}">
                                    <a class="sz-relation-object" href="${pageContext.request.contextPath}/species/${rel.objectRefId}"
                                       data-fragment-url="${pageContext.request.contextPath}/species/${rel.objectRefId}?fragment=1">
                                        <c:out value="${empty rel.objectName ? '相关物种' : rel.objectName}"/> <span aria-hidden="true">→</span>
                                    </a>
                                </c:when>
                                <c:otherwise>
                                    <span class="sz-relation-object"><c:out value="${empty rel.objectName ? '相关知识' : rel.objectName}"/></span>
                                </c:otherwise>
                            </c:choose>
                            <c:if test="${not empty rel.relationDesc}">
                                <small class="sz-relation-desc"><c:out value="${rel.relationDesc}"/></small>
                            </c:if>
                        </li>
                    </c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>
    </section>

    <%-- 挂接知识实体（物种专属知识） --%>
    <c:if test="${not empty entities}">
        <section class="sz-species-entities" aria-label="相关知识">
            <h2>相关知识</h2>
            <ul class="sz-entity-list">
                <c:forEach items="${entities}" var="ent">
                    <li>
                        <span class="sz-badge"><c:out value="${ent.entityTypeLabel}"/></span>
                        <strong><c:out value="${ent.name}"/></strong>
                        <c:if test="${not empty ent.intro}"><small><c:out value="${ent.intro}"/></small></c:if>
                    </li>
                </c:forEach>
            </ul>
        </section>
    </c:if>

    <%-- 收藏操作：登录显示按钮，游客提示登录（写操作 /api/species/** 受登录保护） --%>
    <section class="sz-species-favorite" aria-label="收藏">
        <c:choose>
            <c:when test="${loggedIn}">
                <c:url var="favUrl" value="/species/${species.id}/favorite"/>
                <form method="post" action="<c:out value='${favUrl}'/>" class="sz-favorite-form">
                    <input type="hidden" name="csrfToken" value="${requestScope.csrfToken}">
                    <c:choose>
                        <c:when test="${favorited}">
                            <button class="sz-button" type="submit" data-favorited="true">取消收藏</button>
                        </c:when>
                        <c:otherwise>
                            <button class="sz-button sz-button-primary" type="submit" data-favorited="false">加入收藏</button>
                        </c:otherwise>
                    </c:choose>
                </form>
                <c:url var="mineUrl" value="/my/favorites"/>
                <a href="<c:out value='${mineUrl}'/>">我的收藏</a>
            </c:when>
            <c:otherwise>
                <c:url var="loginUrl" value="/login"/>
                <p class="sz-source-note"><a href="<c:out value='${loginUrl}'/>">登录</a>后可收藏该物种</p>
            </c:otherwise>
        </c:choose>
    </section>

    <%-- 任务书 1(1)：物种详情关联收藏、识别、智能问答与专家求证 --%>
    <section class="sz-species-actions" aria-label="关联入口">
        <h2>接下来可以做什么</h2>
        <div class="sz-species-action-grid">
            <a class="sz-species-action" href="${ctx}/identify/task/new?shell=public">
                <span class="sz-species-action-title">识图</span>
                <span class="sz-species-action-desc">上传照片，核对它是不是这个物种</span>
            </a>
            <a class="sz-species-action" href="${ctx}/audio/task/new?shell=public">
                <span class="sz-species-action-title">识音</span>
                <span class="sz-species-action-desc">上传一段鸣声，先辨识再入档</span>
            </a>
            <a class="sz-species-action" href="${ctx}/qa/session/list">
                <span class="sz-species-action-title">智能问答</span>
                <span class="sz-species-action-desc">围绕该物种提问，回答带知识来源</span>
            </a>
            <a class="sz-species-action" href="${ctx}/expert/question/new?speciesId=${species.id}">
                <span class="sz-species-action-title">专家求证</span>
                <span class="sz-species-action-desc">拿不准的特征交给专家看一眼</span>
            </a>
            <a class="sz-species-action" href="${ctx}/my/favorites">
                <span class="sz-species-action-title">我的收藏</span>
                <span class="sz-species-action-desc">查看已收藏的物种档案</span>
            </a>
        </div>
    </section>
</section>
