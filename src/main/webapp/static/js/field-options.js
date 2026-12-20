/* 成员8：草稿页「项目 → 区域/分区 → 样点」三级联动。
 * 选项本身由后端按当前账号的授权单位过滤好，这里只负责按父级筛选，
 * 不再额外请求接口，避免前端拿到权限外的数据。
 */
(() => {
  'use strict';

  const form = document.querySelector('form[action$="/field/task/save"]');
  if (!form) return;

  const project = form.elements.projectId;
  const area = form.elements.workAreaId;
  const site = form.elements.surveySiteId;
  if (!project || !area || !site) return;

  // 页面渲染时就存在的完整选项集，之后只做复制和筛选
  const areaSource = Array.from(area.options).filter(o => o.value);
  const siteSource = Array.from(site.options).filter(o => o.value);

  const refill = (target, options, placeholder, keep) => {
    target.replaceChildren(new Option(placeholder, ''));
    options.forEach(o => target.appendChild(o.cloneNode(true)));
    target.value = options.some(o => o.value === keep) ? keep : '';
  };

  const filterSites = keep => {
    refill(site, siteSource.filter(o => o.dataset.areaId === area.value), '不关联样点', keep);
    site.disabled = !area.value;
  };

  // 区域依赖项目
  const filterAreas = () => {
    const candidates = areaSource.filter(o => o.dataset.project === project.value);
    refill(area, candidates,
        !project.value ? '请先选择项目'
            : candidates.length ? '请选择区域 / 分区' : '该项目下暂无区域',
        area.value);
    filterSites(site.value);
  };

  project.addEventListener('change', filterAreas);
  area.addEventListener('change', () => filterSites(''));

  // 首次进入：编辑已有草稿时保留原值，新建时先按默认项目过滤
  filterAreas();
})();
