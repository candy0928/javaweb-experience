(function(){
 'use strict';const root=document.getElementById('m2-detail');if(!root)return;
 const canvas=document.getElementById('m2-box-overlay'),original=root.querySelector('.m2-original'),boxCard=root.querySelector('[data-boxes]');
 if(canvas&&original&&boxCard&&boxCard.dataset.boxes){const draw=()=>{try{const boxes=JSON.parse(boxCard.dataset.boxes);canvas.width=original.naturalWidth;canvas.height=original.naturalHeight;canvas.style.width='100%';canvas.style.height='auto';const ctx=canvas.getContext('2d');ctx.drawImage(original,0,0);ctx.strokeStyle='#ff3b30';ctx.lineWidth=Math.max(3,canvas.width/350);boxes.forEach(b=>ctx.strokeRect(b[0]*canvas.width,b[1]*canvas.height,(b[2]-b[0])*canvas.width,(b[3]-b[1])*canvas.height));canvas.hidden=false;original.hidden=true;}catch(e){canvas.hidden=true;}};if(original.complete)draw();else original.addEventListener('load',draw);}
 root.querySelectorAll('[data-species-card]').forEach(async card=>{
  const status=card.querySelector('[data-species-status]'),link=card.querySelector('[data-species-link]'),abort=new AbortController(),timer=setTimeout(()=>abort.abort(),8000);link.hidden=true;
  try{const id=card.dataset.speciesId,response=await fetch(root.dataset.context+'/api/species/'+encodeURIComponent(id),{credentials:'same-origin',headers:{Accept:'application/json'},signal:abort.signal});if(!response.ok)throw new Error('unavailable');const result=await response.json(),species=result.code===0?result.data:null;
   if(!species||String(species.id)!==id)throw new Error('unverified');
   const name=species.nameCn||species.name_cn||species.name;card.querySelector('[data-species-name]').textContent=typeof name==='string'?name:'物种 #'+id;status.textContent='已通过正式物种接口核对，可以查看详情。';link.hidden=false;
  }catch(e){status.textContent='物种资料接口暂不可用，当前只能展示已保存的逻辑物种ID；详情跳转尚未验收。';}finally{clearTimeout(timer);}
 });
}());
