(function(){
 'use strict';const root=document.getElementById('m2-detail');if(!root)return;
 root.querySelectorAll('[data-species-card]').forEach(async card=>{
  const status=card.querySelector('[data-species-status]'),link=card.querySelector('[data-species-link]'),abort=new AbortController(),timer=setTimeout(()=>abort.abort(),8000);link.hidden=true;
  try{const id=card.dataset.speciesId,response=await fetch(root.dataset.context+'/api/species/'+encodeURIComponent(id),{credentials:'same-origin',headers:{Accept:'application/json'},signal:abort.signal});if(!response.ok)throw new Error('unavailable');const result=await response.json(),species=result.code===0?result.data:null;
   if(!species||String(species.id)!==id)throw new Error('unverified');
   const name=species.nameCn||species.name_cn||species.name;card.querySelector('[data-species-name]').textContent=typeof name==='string'?name:'物种 #'+id;status.textContent='已通过正式物种接口核对，可以查看详情。';link.hidden=false;
  }catch(e){status.textContent='物种资料接口暂不可用，当前只能展示已保存的逻辑物种ID；详情跳转尚未验收。';}finally{clearTimeout(timer);}
 });
}());
