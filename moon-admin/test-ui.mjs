import {createRequire} from 'node:module';
import {join} from 'node:path';
import {tmpdir} from 'node:os';
const require=createRequire(import.meta.url);
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
class Element {
 constructor(){this.value='';this.children=[];this.attrs={};this.classList={toggle(){}};this.text=''}
 set textContent(t){this.text=t;this.children=[]}
 get textContent(){return this.text+this.children.map(c=>typeof c==='string'?c:c.textContent).join('')}
 append(...children){this.children.push(...children)}
 add(x){this.children.push(x)} querySelectorAll(){return []} querySelector(){return new Element()} scrollIntoView(){} focus(){} get valueAsNumber(){return Number(this.value)} replaceChildren(...kids){this.children=kids;this.text=''}
 setAttribute(k,v){this.attrs[k]=v}getAttribute(k){return this.attrs[k]}
 getContext(){return new Proxy({},{get:()=>()=>{}})}
}
const ids={};for(const [,id] of fs.readFileSync(new URL('./index.html',import.meta.url),'utf8').matchAll(/id="([^"]+)"/g))ids[id]=new Element;
ids.unit.value='forever';
const env={crypto,TextEncoder,Option:Element,confirm:()=>true,assert,document:{getElementById:id=>ids[id],createElement:()=>new Element},location:{hash:''},history:{replaceState(){}},sessionStorage:{getItem(){}},console};
const source=fs.readFileSync(new URL('./app.js',import.meta.url),'utf8');

ids.state.value='all'; ids.order.value='recent'; ids.unit.value='days';ids.amount.value=30;
async function test(){
 await start();
 assert.equal($('badges').children.length,16);
 for(const label of ['баг хантер','мун ток','друг создателя']){
  $('findBadge').value=label;filterBadges();
  const hits=$('badges').children.filter(e=>!e.hidden);
  assert.equal(hits.length,1);hits[0].onclick()
 }
 assert.equal(custom.join(','),'42,44,43');
 assert.equal($('positions').children.length,3);
 $('who').value='77700777007775555';await $('check').onclick();
 assert.ok(lookupResult?.id);
 $('alias').value='snow cat';await submit(false);
 assert.equal(rows.length,1);assert.equal(rev,1);
 assert.equal($('unit').value,'keep');
 $('search').value='snow';await $('search').oninput();assert.equal($('users').children.length,1);
 $('search').value='77700777007775555';await $('search').oninput();assert.equal($('users').children.length,1);
 const end=selected.expires;
 $('extend').onclick();await submit(false);assert(selected.expires>end);
 $('many').onclick();$('targets').value='77700777007775555\n888888';
 $('badges').children[1].onclick();await $('batch').onclick();
 assert.equal(rows.length,2);
 $('single').onclick();assert(!bulk);
 $('state').value='expired';directory();assert.equal($('users').children.length,0);
 const working=fetch;
 const existing=rows[0];
 const fake={uid:'77700777007775555',handle:'@example',name:'Ирбис',id:existing.id,avatar:'data:image/png;base64,cG5n'};
 globalThis.fetch=async()=>({ok:true,json:async()=>fake});
 $('who').value='example';await $('check').onclick();
 assert.equal(rev,existing.rev);
 assert.ok($('person').textContent.includes('@example'));
 assert.ok($('person').textContent.includes('Ирбис'));
 assert.equal($('person').children[0].children[0].children[0].src,fake.avatar);
 const modal=$('verifyPerson');
 modal.addEventListener=(_,cb)=>modal.finish=cb;
 modal.showModal=()=>{
  assert.ok($('verifyCard').textContent.includes('@example'));
  assert.ok($('verifyCard').textContent.includes(fake.uid));
  modal.returnValue='cancel';modal.finish();
 };
 assert.equal(await confirmRecipient(lookupResult,'Проверка','test','Набор'),false);
 select(null);$('who').value='@example';
 fake.id='MID-'+'A'.repeat(32);fake.avatar='';
 await $('check').onclick();
 assert.ok($('person').textContent.includes('Фото недоступно'));
 $('who').value='someone';$('who').oninput();assert.equal($('person').hidden,true);
 let done;
 globalThis.fetch=()=>new Promise(resolve=>done=resolve);
 const req=$('check').onclick();
 $('who').value='new';$('who').oninput();
 done({ok:true,json:async()=>fake});await req;
 assert.equal($('person').hidden,true);
 console.log('OK: recipient card, existing user, confirmation, fallback and stale response');

 globalThis.fetch=(path,opt)=>path==='/notes'?Promise.resolve({ok:false,status:404,json:async()=>({})}):working(path,opt);
 await start();
 assert.equal($('warning').hidden,false);
 assert.equal($('save').disabled,true);
 assert.match($('problem').textContent,/старая версия/);
 assert.equal($('badges').children.length,16);
 assert.equal($('frames').children.length,4);
 globalThis.fetch=working;
 await start();
 assert.equal($('warning').hidden,true);
 assert.equal($('save').disabled,false);
 console.log('OK: all builtin badges and frames survive old server, recovery OK');
 console.log('OK: admin UI, filtered badges, numeric UID, extending, batch and status filters');
 const design={kind:'badge',title:'Тест',description:'Награда',image:'data:image/webp;base64,UklGRhoAAABXRUJQVlA4TA0AAAAvAAAAEAcQERGIiP4HAA=='};
 await loadDesigns(design);
 await loadDesigns({...design,kind:'frame'});
 assert.equal($('ownBadges').children.length,1);
 const remove=$('ownBadges').children[0].children[2];
 assert.equal(remove.disabled,false);
 globalThis.window={confirm:()=>false};
 await remove.onclick();
 assert.equal((await api('/designs')).length,2);
 window.confirm=()=>true;
 await remove.onclick();
 assert.equal($('ownBadges').children.length,0);
 assert.equal((await api('/designs'))[0].kind,'frame');
 assert.match($('deleteStatus').textContent,/удалён/);
 console.log('OK: delete confirmation and cancellation, frame protected');
}
await (async()=>{
 const {service}=await import('./server.mjs');
 const svc=service(fs.mkdtempSync(join(tmpdir(),'moon-ui-')),true);
 await new Promise(resolve=>svc.admin.listen(0,'127.0.0.1',resolve));
 env.location.hash='#'+svc.token;env.sessionStorage.setItem=()=>{};
 env.fetch=(path,opt)=>fetch('http://127.0.0.1:'+svc.admin.address().port+path,opt);
 try{await vm.runInNewContext(source.replace(/\nstart\(\);\s*$/,'')+'\n('+test.toString()+')()',env)}
 finally{svc.admin.close();svc.db.close()}
})()
