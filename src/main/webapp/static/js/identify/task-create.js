(function(){
 'use strict';
 const root=document.getElementById('m2-new');if(!root)return;
 const upload=document.getElementById('m2TaskUpload'),input=document.getElementById('m2TaskImage'),button=document.getElementById('m2UploadButton');
 const create=document.getElementById('m2TaskCreate'),start=document.getElementById('m2CreateButton'),fileId=document.getElementById('m2TaskFileId'),feedback=document.getElementById('m2TaskFeedback'),progress=document.getElementById('m2TaskProgress');
 const preview=document.getElementById('m2Preview'),image=document.getElementById('m2PreviewImage'),name=document.getElementById('m2PreviewName'),fileName=document.getElementById('m2TaskFileName');let objectUrl=null,uploading=false,submitting=false;
 const descriptions={ANIMAL_ID:['动物识别','上传动物照片，系统将根据已有样例返回识别结果，暂时无法确认的将标记为「待鉴定」。'],PLANT_ID:['植物识别','上传植物照片，系统将根据已有样例返回识别结果，暂时无法确认的将标记为「待鉴定」。'],INDIVIDUAL_MATCH:['',''],UAV_COUNT:['','目前仅支持使用航拍示例图片进行计数。']};
 const speciesPicker=document.getElementById('m2-individual-species'),individualPicker=document.getElementById('m2-individual-options');
 if(speciesPicker)speciesPicker.addEventListener('change',async()=>{const speciesName=speciesPicker.options[speciesPicker.selectedIndex]?speciesPicker.options[speciesPicker.selectedIndex].text:'个体';individualPicker.replaceChildren(new Option('正在加载…',''));try{const r=await fetch(root.dataset.context+'/api/identify/individual/options?speciesId='+encodeURIComponent(speciesPicker.value),{credentials:'same-origin'}),j=await r.json();if(!r.ok||j.code!==0)throw new Error(j.message||'无权查询');individualPicker.replaceChildren(new Option('请选择有效个体',''));j.data.list.forEach(i=>individualPicker.add(new Option(speciesName+'（演示档案 #'+i.id+'）',i.id)));if(!j.data.list.length)individualPicker.replaceChildren(new Option('暂无可访问个体',''));}catch(e){individualPicker.replaceChildren(new Option(e.message,''));}});
 function type(){return document.querySelector('input[name=taskType]:checked').value;}
 function update(){const selected=type(),pending=selected==='INDIVIDUAL_MATCH'||selected==='UAV_COUNT';document.getElementById("m2-reference").hidden=selected!=="INDIVIDUAL_MATCH";document.querySelectorAll("#m2-reference [name]").forEach(i=>{i.required=selected==="INDIVIDUAL_MATCH";i.disabled=selected!=="INDIVIDUAL_MATCH";});document.getElementById('m2TypeHeading').textContent=descriptions[selected][0];document.getElementById('m2TypeDescription').textContent=descriptions[selected][1];start.textContent=submitting?'正在保存，请稍候…':(pending?'开始专属演示 →':'开始模拟识别 →');start.disabled=!fileId.value||uploading||submitting;}
 function tell(text,error){feedback.textContent=text;feedback.classList.toggle('is-error',!!error);}
 document.querySelectorAll('input[name=taskType]').forEach(r=>r.addEventListener('change',update));

 //接收文件，执行函数
 input.addEventListener('change',()=>{fileId.value='';preview.hidden=true;if(objectUrl){URL.revokeObjectURL(objectUrl);objectUrl=null;}const f=input.files[0];if(fileName)fileName.textContent=f?f.name:'未选择文件';if(!f){tell('请选择图片。');update();return;}
  if(!/\.(jpe?g|png)$/i.test(f.name)){tell('仅支持JPG、JPEG、PNG图片。',true);update();return;}
  if(!f.size||f.size>20*1024*1024){tell(!f.size?'不能上传空文件。':'文件不能超过20MB。',true);update();return;}
  objectUrl=URL.createObjectURL(f);image.src=objectUrl;name.textContent=f.name;preview.hidden=false;tell('预览仅在本机显示，请点击“上传图片”保存原件。');update();
 });
 upload.addEventListener('submit',event=>{event.preventDefault();if(uploading||submitting)return;const f=input.files[0];if(!f){tell('请先选择本地图片，或直接使用已载入的本人文件。',true);return;}
  if(!/\.(jpe?g|png)$/i.test(f.name)||!f.size||f.size>20*1024*1024){tell('请选择20MB以内的非空JPG、JPEG或PNG图片。',true);return;}
  uploading=true;fileId.value='';button.disabled=true;input.disabled=true;progress.hidden=false;progress.value=0;tell('正在上传并校验图片…');update();
  const xhr=new XMLHttpRequest();xhr.open('POST',upload.action);xhr.setRequestHeader('X-CSRF-Token',upload.dataset.csrf);xhr.setRequestHeader('X-Requested-With','XMLHttpRequest');xhr.timeout=120000;
  function finish(){uploading=false;button.disabled=false;input.disabled=false;progress.hidden=true;update();}
  xhr.upload.onprogress=e=>{if(e.lengthComputable)progress.value=Math.round(100*e.loaded/e.total);};
  xhr.onload=()=>{try{const result=JSON.parse(xhr.responseText);if(xhr.status>=200&&xhr.status<300&&result.code===0&&result.data.mediaType==='IMAGE'){fileId.value=result.data.fileId;tell('图片上传成功，文件 #'+result.data.fileId+'。现在可以创建任务。');}else tell(result.message||'上传失败，请检查文件后重试。',true);}catch(e){tell('返回格式异常，请先在“我的文件”检查是否已保存，避免重复上传。',true);}finish();};
  xhr.onerror=()=>{tell('网络连接失败，图片未确认保存，请检查“我的文件”后重试。',true);finish();};xhr.ontimeout=()=>{tell('请求超时，请先在“我的文件”确认上传结果。',true);finish();};const data=new FormData();data.append('file',f);xhr.send(data);
 });
 create.addEventListener('submit',event=>{if(submitting||uploading||!fileId.value){event.preventDefault();return;}submitting=true;button.disabled=true;input.disabled=true;update();tell('正在创建任务，请勿重复提交。');});
 window.addEventListener('pageshow',()=>{submitting=false;button.disabled=false;input.disabled=false;update();});window.addEventListener('pagehide',()=>{if(objectUrl)URL.revokeObjectURL(objectUrl);});update();
}());
