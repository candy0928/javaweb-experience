<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-public-section">
    <p class="sz-eyebrow">科普</p>
    <h1 class="sz-serif" style="font-size:clamp(30px,3vw,44px);margin:14px 0 12px">把好奇，变成可以复查的记录。</h1>
    <p style="color:var(--color-muted);font-size:17px;line-height:2;max-width:760px">
        观察方法、物种常识与野外记录规范。以下两篇是最常被问到的两个问题。
    </p>

    <div class="sz-science-articles">
        <article class="sz-article">
            <p class="sz-article-tag">观察方法</p>
            <h2>怎样记录一次有效的野外观察</h2>
            <p>一次能复查的观察，通常包含五件事：<strong>对象</strong>（物种或待鉴定）、<strong>时间</strong>、<strong>地点</strong>（坐标或可描述的方位）、<strong>数量或现象</strong>，以及<strong>证据</strong>（照片、声音或样方记录）。</p>
            <p>照片尽量包含整体与细节：整株或整只的轮廓，再补一张叶背、花、果实、趾型等关键特征；声音记录先留 10 秒环境声，再录目标鸣叫，避免人声与脚步干扰。</p>
            <p>拿不准的物种不要硬填名字，标记为「待鉴定」并写清判断依据，交由专家复核；这样即使判断有误，记录本身仍然可用。</p>
        </article>

        <article class="sz-article">
            <p class="sz-article-tag">物种常识</p>
            <h2>为什么同一种树，叶子长得不一样</h2>
            <p>同一物种在不同年龄、不同光照下，叶形会有差异。以银杏为例：幼树与萌蘖枝上的叶片常分裂更深，成年树冠外围的叶片更接近扇形；同一棵树上，阳面叶比阴面叶更厚、更小。</p>
            <p>这类差异不是「变种」，而是对光照与水分的响应。识别时优先看<strong>稳定的特征</strong>：叶脉走向、叶柄长度、芽的形态、树皮裂纹，而不是单看叶片大小。</p>
            <p>记录时把「哪一株、哪个部位、什么光照条件」写清楚，比只拍一张特写更有价值。</p>
        </article>
    </div>

    <p style="margin-top:30px"><a class="sz-button sz-button-primary" href="${ctx}/">返回首页</a></p>
</section>
