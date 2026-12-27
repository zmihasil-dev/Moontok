const $=id=>document.getElementById(id);
const secret=location.hash.slice(1)||sessionStorage.getItem('moon');
if(secret)sessionStorage.setItem('moon',secret);
history.replaceState(null,'','/');
const names=['Основатель','Команда','Звезда'],frames=['Без рамки','Затмение','Аврора','Солнце'];
let rows=[],rev=0,b=0,f=0;
function duration(){
 const unit=$('unit').value,amount=$('amount');
 const forever=unit==='forever';
 amount.hidden=forever;
 amount.max=unit==='days'?36500:876000;
 const n=amount.valueAsNumber;
 const valid=Number.isInteger(n)&&n>=1&&n<=Number(amount.max);
 const hours=n*(unit==='days'?24:1);
 $('deadline').textContent=forever?'Без срока окончания. Можно отозвать вручную.':valid?'До '+new Date(Date.now()+hours*3600000).toLocaleString('ru'):'Введи целое число от 1 до '+amount.max;
 $('save').textContent=forever?'Выдать навсегда':'Выдать награды';
 return forever?'forever':valid?hours:null;
}
$('unit').onchange=duration;$('amount').oninput=duration;duration();
function render(){
 for(const [key,items] of [['badges',names],['frames',frames]]){
  const badges=key==='badges';
  $(key).replaceChildren();
  items.forEach((name,i)=>{
   const el=document.createElement('button'),icon=document.createElement('b');
   icon.textContent=badges?['☾','M','★'][i]:i?'◯':'–';
   icon.className='c'+(badges?i:i-1);
   el.append(icon,name);
   el.setAttribute('aria-pressed',String(badges?!!(b&(1<<i)):f===i));
   el.onclick=()=>{if(badges)b^=1<<i;else f=i;$('result').hidden=true;render()};
   $(key).append(el);
  });
 }
 $('revoke').disabled=!rev;
 $('who').readOnly=!!rev;
 $('heading').textContent=rev?'Изменить награды':'Новая выдача';
 $('count').textContent=rows.length;
 $('users').replaceChildren();
 for(const r of rows.filter(r=>r.id.includes($('search').value.toUpperCase().trim()))){
  const el=document.createElement('button'),info=document.createElement('span');
  const end=new Date(r.expires*1000);
  info.textContent=!(r.b||r.f)?'Отозвано':(r.expires===9999999999?'Навсегда':end<=Date.now()?'Истекло':'До '+end.toLocaleString('ru'))+' · '+[...names.filter((n,i)=>r.b&(1<<i)),frames[r.f]].join(', ');
  el.append(r.id,info);el.onclick=()=>select(r);$('users').append(el);
 }
 if(!$('users').children.length)$('users').textContent=rows.length?'Нет совпадений':'Пока никому не выданы награды.';
}
function select(r){
 const active=r&&(r.b||r.f);
 const hours=active?(r.expires-r.ts)/3600:720;
 $('unit').value=active&&r.expires===9999999999?'forever':hours%24?'hours':'days';
 $('amount').value=$('unit').value==='forever'?30:hours%24?hours:hours/24;
 duration();
 rev=r?.rev||0;b=r?.b||0;f=r?.f||0;$('who').value=r?.id||'';
 $('result').hidden=!r;$('code').value=r?.code||'';$('status').textContent='';render();
}
async function request(data){
 const res=await fetch(data==='sync'?'/sync':data?'/update':'/list',{method:data?'POST':'GET',headers:{Authorization:'Bearer '+secret,'Content-Type':'application/json'},body:data?JSON.stringify(data):undefined});
 const json=await res.json();if(!res.ok)throw Error(json.error||'Ошибка запроса');
 rows=json;render();return res.headers.get('X-Moon-Sync')!=='pending';
}
async function submit(revoke){
 const hours=revoke?'forever':duration();
 if(hours===null){$('amount').focus();return}
 if(!revoke&&!b&&!f){$('status').textContent='Выбери награды или нажми «Отозвать всё»';return}
 if(revoke&&!confirm('Отозвать все награды '+$('who').value+'?'))return;
 $('save').disabled=true;
 try{
  const online=await request({id:$('who').value,b:revoke?0:b,f:revoke?0:f,rev,hours});
  select(rows[0]);$('status').textContent=online?'Опубликовано. Обновление у пользователей займёт несколько минут.':'Сохранено только локально. Проверь вход в GitHub CLI и нажми «Синхронизировать».';
 }catch(e){$('status').textContent=e.message}
 finally{$('save').disabled=false}
}
$('copy').onclick=async()=>{try{await navigator.clipboard.writeText($('code').value);$('status').textContent='Код скопирован'}catch{$('code').select()}};
$('save').onclick=()=>submit(false);$('revoke').onclick=()=>submit(true);
$('search').oninput=render;$('reset').onclick=()=>select(null);
request().catch(e=>$('status').textContent=e.message);

$('sync').onclick=async()=>{
 try{$('status').textContent=await request('sync')?'Каталог синхронизирован':'Проверь вход GitHub CLI и доступ к сети';}
 catch(e){$('status').textContent=e.message}
};
