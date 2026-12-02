<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<div class="sz-taxonomy-heading"><p class="sz-eyebrow">探索物种</p><h2>生物分类目录</h2><p class="sz-count">分类路径示例</p></div>
<label class="sz-search-label" for="taxonomy-search">搜索中文名或学名</label>
<input id="taxonomy-search" class="sz-field" type="search" placeholder="试试“银杏”" data-atlas-search autocomplete="off">
<p class="sz-tree-feedback" data-atlas-search-result role="status" aria-live="polite"></p>
<nav class="sz-taxonomy-tree" aria-label="植物分类示例" data-atlas-tree>
    <details open data-taxon-id="kingdom"><summary><span>植物界</span><span class="sz-taxonomy-rank">界</span></summary>
        <details open data-taxon-id="division"><summary><span>银杏门</span><span class="sz-taxonomy-rank">门</span></summary>
            <details open data-taxon-id="class"><summary><span>银杏纲</span><span class="sz-taxonomy-rank">纲</span></summary>
                <details open data-taxon-id="order"><summary><span>银杏目</span><span class="sz-taxonomy-rank">目</span></summary>
                    <details open data-taxon-id="family"><summary><button type="button" data-atlas-category="银杏科">银杏科</button><span class="sz-taxonomy-rank">科</span></summary>
                        <details open data-taxon-id="genus"><summary><button type="button" data-atlas-category="银杏属">银杏属</button><span class="sz-taxonomy-rank">属</span></summary>
                            <button type="button" class="sz-taxon-leaf is-active" data-atlas-species="ginkgo" data-keywords="银杏 ginkgo biloba" aria-pressed="true"><span>银杏</span><span class="sz-taxonomy-rank">种</span></button>
                        </details>
                    </details>
                </details>
            </details>
        </details>
    </details>
</nav>
<div class="sz-state sz-state-empty" data-atlas-no-match hidden>未找到匹配物种</div>
<p class="sz-taxonomy-note">本页仅使用任务书中的银杏分类路径演示布局，正式目录由物种模块提供。</p>
