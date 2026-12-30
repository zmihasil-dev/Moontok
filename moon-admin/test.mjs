import {service,moon} from './server.mjs';
import assert from 'node:assert/strict';
import {mkdtempSync,writeFileSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {once} from 'node:events';
import {createPublicKey,verify} from 'node:crypto';
const dir=mkdtempSync(join(tmpdir(),'moon-tests-'));
const s=service(dir,true);
async function start(server){
 server.listen(0,'127.0.0.1');await once(server,'listening');return 'http://127.0.0.1:'+server.address().port;
}
const a=await start(s.admin),f=await start(s.feed);
try{
 const headers={Authorization:'Bearer '+s.token,'Content-Type':'application/json'};
 const post=(body,h=headers)=>fetch(a+'/update',{method:'POST',headers:h,body:JSON.stringify(body)});
 assert.equal((await fetch(a+'/list')).status,403);
 assert.equal((await post({},{...headers,Origin:'https://example.org'})).status,403);
 assert.equal((await fetch(f+'/update',{method:'POST'})).status,404);
 for(const file of ['/','/app.js','/style.css'])assert.equal((await fetch(a+file)).status,200);
 const uid='123456789';
 const data={id:uid,b:5,f:2,rev:0};
 assert.equal((await post({...data,b:8})).status,400);
 assert.equal((await post({...data,id:'wrong'})).status,400);
 const [row]=await (await post(data)).json();
 assert.equal(row.id,moon(uid));
 assert.equal((await post(data)).status,400);
 const publicKey=createPublicKey({key:Buffer.from(s.pub,'base64'),format:'der',type:'spki'});
 const parts=row.code.split('.'), sig=Buffer.from(parts.pop(),'base64url');
 assert(verify('sha256',Buffer.from(parts.join('.')),publicKey,sig));
 assert(!verify('sha256',Buffer.from(parts.join('.')+'x'),publicKey,sig));
 assert((await (await fetch(f+'/v1/catalog')).text()).startsWith('M1.PUB-'));
 const [revoke]=await (await post({id:row.id,b:0,f:0,rev:row.rev})).json();
 assert(revoke.rev>row.rev&&revoke.b===0&&revoke.f===0);
 assert.equal(s.list().length,1);
 if(process.argv[2])writeFileSync(process.argv[2],[s.pub,row.code,revoke.code].join('\n'));
 console.log('OK: admin, origin, catalog, grant, validation, signature, revoke');
}finally{s.admin.close();s.feed.close();s.db.close()}
const reopened=service(dir);
assert.equal(reopened.list()[0].b,0);reopened.db.close();
import {publish} from './publish.mjs';
let body=Buffer.from('# Moon ID v1\n').toString('base64'),writes=0;
async function mock(args,data){
 if(!data)return {content:body,sha:'example'};
 assert.equal(data.branch,'awards');
 assert.equal(data.sha,'example');
 writes++;body=data.content;
}
const demo=service(mkdtempSync(join(tmpdir(),'moon-publish-')),true);
demo.update({id:'123456789',b:7,f:1,rev:0});
await publish(demo.list(),mock);
const first=Buffer.from(body,'base64').toString();
assert(!first.includes('MID-')&&first.includes('M1.PUB-'));
await publish(demo.list(),mock);assert.equal(writes,1);
demo.update({id:'123456789',b:0,f:0,rev:1});
await publish(demo.list(),mock);assert.equal(writes,2);
assert(Buffer.from(body,'base64').toString().includes('.2.0.0.'));
await assert.rejects(publish([],mock));
demo.db.close();
console.log('OK: anonymous feed format, retry, revocation and stale catalog guard');
const legacyDir=mkdtempSync(join(tmpdir(),'moon-time-'));
const setup=service(legacyDir,true);
setup.db.exec('ALTER TABLE events DROP COLUMN expires');
setup.db.prepare('INSERT INTO events(id,b,f,ts) VALUES(?,?,?,?)').run(moon('123456789'),5,2,1700000000);
setup.db.close();
const timing=service(legacyDir);
const [legacy]=timing.list();
assert.equal(legacy.expires,1702592000);
let state={id:legacy.id,b:5,f:2,rev:1};
for(const hours of [0,null,'30',-1,3.2,876001]) assert.throws(()=>timing.update({...state,hours}));
const records=[];
for(const hours of [1,48,'forever']){
 timing.update({...state,hours});
 const [entry]=timing.list();
 assert.equal(entry.expires,hours==='forever'?9999999999:entry.ts+hours*3600);
 assert.equal(Number(entry.code.split('.')[5]),entry.expires);
 state.rev=entry.rev;records.push(entry.code);
}
timing.db.close();
const persisted=service(legacyDir);
assert.equal(persisted.list()[0].expires,9999999999);
persisted.update({...state,b:0,f:0});
assert.equal(persisted.list()[0].f,0);
assert.equal(persisted.list()[0].b,0);
if(process.argv[2])writeFileSync(process.argv[2]+'.time',[persisted.pub,legacy.code,...records].join('\n'));
persisted.db.close();
console.log('OK: Alpha 3 migration, custom durations, permanent grant, restart and revoke');

{
const customDir=mkdtempSync(join(tmpdir(),'moon-custom-'));
const creator=service(customDir,true);
const design={kind:'badge',title:'Луна',description:'Ночная серия',image:'data:image/webp;base64,UklGRjoAAABXRUJQVlA4IC4AAADQAQCdASoQABAAAUAmJaACdLoB+AADsAD++LUX/zNDPJR5cP/SbPE2eJs+AAAA'};
creator.create(design);
assert.throws(()=>creator.create(design));
assert.throws(()=>creator.create({...design,image:'oops'}));
creator.create({...design,kind:'frame'});
const issue={id:'1234567890123456789',b:0,f:0,rev:0,hours:'forever',custom:[1,2]};
assert.throws(()=>creator.update({...issue,f:2}));
assert.throws(()=>creator.update({...issue,custom:[3]}));
creator.update(issue);
const snapshot=creator.catalog(creator.list());
const [signature,payload]=snapshot.split('\n');
const verifier=createPublicKey({key:Buffer.from(creator.pub,'base64'),format:'der',type:'spki'});
assert(verify('sha256',Buffer.from(payload),verifier,Buffer.from(signature,'base64')));
assert(!verify('sha256',Buffer.from(payload+'!'),verifier,Buffer.from(signature,'base64')));
assert(!payload.includes(issue.id));
assert.deepEqual(JSON.parse(payload).awards,[[creator.list()[0].code.split('.')[1],1,[1,2]]]);
const files=new Map([['v1', {content:Buffer.from('# Moon ID v1\n').toString('base64'),sha:'start'}]]);
let changes=0;
async function remote(args,data){
 const key=args[0].includes('/v2/')?'v2':'v1';
 if(data){
  assert.equal(data.branch,'awards');
  assert.equal(data.sha,files.get(key)?.sha);
  files.set(key,{sha:String(++changes),content:data.content});
 }else if(!files.has(key))throw Error('missing');
 return files.get(key);
}
await publish(creator.list(),remote,snapshot);
await publish(creator.list(),remote,creator.catalog(creator.list()));
assert.equal(changes,2);
creator.db.close();
const reopened=service(customDir);
assert.deepEqual(reopened.list()[0].custom,[1,2]);
reopened.update({...issue,rev:1,custom:[]});
await publish(reopened.list(),remote,reopened.catalog(reopened.list()));
assert.equal(changes,4);
assert.deepEqual(JSON.parse(reopened.catalog(reopened.list()).split('\n')[1]).awards,[]);
reopened.db.close();
const owner=service(customDir,false,(rows,_,extra)=>publish(rows,remote,extra));
const address=await start(owner.admin);
try{
 owner.update({...issue,rev:2,hours:48,b:1,places:[['moon_custom1',2],['moon_badge0',1]]});
 const prior=owner.list()[0];
 owner.update({...issue,id:'123456789',custom:[1]});
 const remove=(slot,count=2,token=owner.token)=>fetch(address+'/remove-badge',{method:'POST',
  headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},body:JSON.stringify({slot,count,title:design.title})});
 assert.equal((await remove(1,2,'wrong')).status,403);
 for(const slot of [2,41,42])assert.equal((await remove(slot)).status,400);
 assert.equal((await remove(1,0)).status,400);
 assert.equal(owner.designs().length,2);
 const response=await remove(1);
 assert.equal(response.status,200);
 assert.equal(response.headers.get('X-Moon-Sync'),null);
 const updated=await response.json(),kept=updated.find(r=>r.id===prior.id);
 assert.deepEqual(kept.custom,[2]);assert.equal(kept.expires,prior.expires);
 assert.deepEqual(kept.places,[['moon_badge0',1]]);assert.equal(kept.b,1);
 assert.deepEqual(updated.find(r=>r.id!==prior.id).custom,[]);
 assert.equal((await remove(1,0)).status,400);
 assert.deepEqual(owner.designs().map(d=>d.slot),[2]);
 const published=JSON.parse(Buffer.from(files.get('v2').content,'base64').toString().split('\n')[1]);
 assert.equal(published.items[0].removed,true);assert.equal(published.items[1].kind,'frame');
 assert.deepEqual(published.awards.map(row=>row[2]),[[2]]);
 const history=await fetch(address+'/history',{method:'POST',headers:{Authorization:'Bearer '+owner.token,'Content-Type':'application/json'},body:JSON.stringify({id:issue.id})});
 assert((await history.json()).every(r=>!r.custom.includes(1)));
 owner.create({...design,title:'Новая луна'});
 assert.deepEqual(owner.designs().map(d=>d.slot),[2,3]);
 await publish(owner.list(),remote,owner.catalog(owner.list()));
 console.log('OK: custom badge deletion, history, expiry, layouts, signed sync');
}finally{owner.admin.close();owner.db.close()}
console.log('OK: custom designs, UID, signed feed, publication, restart, revoke');
}

{
 const admin=service(mkdtempSync(join(tmpdir(),'moon-order-')),true);
 const initial={id:'123456789',b:7,f:0,hours:48,rev:0};
 admin.update(initial);
 const [first]=admin.list();
 const places=[['moon_badge1',1],['moon_badge0',3],['moon_badge2',0]];
 const edit={...initial,rev:first.rev,hours:'forever',layoutOnly:true,places};
 assert.throws(()=>admin.update({...edit,b:1,places:[]}));
 assert.throws(()=>admin.update({...edit,places:[['moon_badge1',2],['moon_badge2',2]]}));
 assert.throws(()=>admin.update({...edit,places:[['moon_custom5',1]]}));
 admin.update(edit);
 const [last]=admin.list();
 assert.equal(first.expires,last.expires);
 assert.equal(first.ts,last.ts);
 assert.deepEqual(JSON.parse(admin.catalog([last]).split('\n')[1]).layouts,[[last.code.split('.')[1],last.rev,places]]);
 admin.update({...initial,b:0,rev:last.rev});
 assert.deepEqual(JSON.parse(admin.catalog(admin.list()).split('\n')[1]).layouts,[]);
 admin.db.close();
 console.log('OK: signed badge placement, hiding, unchanged expiry, revocation');
}

{
 const owner=service(mkdtempSync(join(tmpdir(),'moon-support-')),true);
 const item={id:'123456789',b:0,f:0,hours:'forever',rev:0,custom:[41],places:[['moon_custom41',2]]};
 owner.update(item);
 const feed=()=>JSON.parse(owner.catalog(owner.list()).split('\n')[1]);
 assert.equal(feed().supporters.length,1);
 assert.equal(feed().awards.length,0);
 assert.equal(feed().items.length,0);
 assert.equal(feed().layouts[0][2][0][0],'moon_custom41');
 owner.update({...item,rev:1,custom:[],places:[]});
 assert.equal(feed().supporters.length,0);
 owner.db.close();
 console.log('OK: supporter grant, ordering, compatibility and revocation');
}

{
 const owner=service(mkdtempSync(join(tmpdir(),'moon-specials-')),true);
 const ids=Array.from({length:12},(_,i)=>42+i);
 const rec={id:'123456789',b:1,f:1,hours:'forever',rev:0,custom:[41,...ids],places:[['moon_custom53',1]]};
 assert.throws(()=>owner.update({...rec,custom:[54]}));
 owner.update(rec);
 const feed=()=>JSON.parse(owner.catalog(owner.list()).split('\n')[1]);
 assert.deepEqual(feed().specials[0][2],ids);
 assert.equal(feed().supporters.length,1);
 assert.equal(feed().awards.length,0);
 owner.update({...rec,rev:1,custom:[],places:[]});
 assert.equal(feed().specials.length,0);
 owner.db.close();
 console.log('OK: 12 special badges, placement, supporter, revocation');
}

{
 const {identify,handleOf}=await import('./recipient.mjs');
 const handle='Moon_test';
 const uid='7654321098765432100';
 assert.equal(handleOf('https://www.tiktok.com/@Moon_test?lang=ru'),handle);
 assert.equal(handleOf('@Moon_test'),handle);
 assert.equal(handleOf('  Moon_test  '),handle);
 assert.equal(handleOf('tiktok.com/@Moon_test/'),handle);
 assert.equal(handleOf('＠Moon_test'),handle);
 assert.throws(()=>handleOf('https://www.tiktok.com.bad/@Moon_test'));
 assert.throws(()=>handleOf('https://www.tiktok.com/@Moon_test/video/123'));
 const profile={uniqueId:handle,id:uid,nickname:'Tester'};
 const html='<script id="__UNIVERSAL_DATA_FOR_REHYDRATION__" type="application/json">'+JSON.stringify({__DEFAULT_SCOPE__:{'webapp.user-detail':{userInfo:{user:profile}}}})+'</script>';
 assert.equal(identify(html,handle).uid,uid);
 assert.throws(()=>identify(html,'Not_test'));
 assert.throws(()=>identify('<html></html>',handle));
 const temp=mkdtempSync(join(tmpdir(),'moon-management-'));
 let pushes=0,allow=true;
 const local=service(temp,true,async function(rows,_,data){
  pushes++;if(!allow)throw Error('offline');
  assert(!JSON.stringify(rows).includes('local_only'));
  assert(!data.includes('local_only'));
 });
 const addr=await start(local.admin);
 const call=(route,body)=>fetch(addr+route,{method:body?'POST':'GET',headers:{Authorization:'Bearer '+local.token,'Content-Type':'application/json'},body:body?JSON.stringify(body):undefined});
 try{
  const id=moon(uid);
  assert.equal((await (await call('/resolve',{value:uid})).json()).id,id);
  assert.equal((await call('/resolve',{value:'https://example.com/@someone'})).status,400);
  assert.equal((await fetch(addr+'/notes')).status,403);
  const until=Math.floor(Date.now()/1000)+98765;
  const rec={id:uid,b:2,f:2,rev:0,custom:[42],places:[['moon_custom42',4]],until,contact:{label:'local_only',note:'x'}};
  const first=(await (await call('/update',rec)).json())[0];
  assert.equal(first.expires,until);
  assert.equal((await call('/note',{id,label:'local_only',note:'test'})).status,200);
  assert.equal((await (await call('/notes')).json())[0].note,'test');
  assert.equal(pushes,1);
  assert.equal((await call('/update',{...rec,until:1,rev:1})).status,400);
  const batch={targets:[{id:'100',rev:0},{id,rev:first.rev}],b:1,custom:[43],hours:'forever'};
  assert.equal((await call('/batch',{...batch,targets:[batch.targets[0],{id,rev:0}]})).status,400);
  assert.equal(local.list().length,1);
  assert.equal((await call('/batch',{...batch,custom:[41]})).status,400);
  const response=await call('/batch',batch);
  assert.equal(response.headers.get('X-Changed'),'2');
  const results=await response.json();
  const prior=results.find(r=>r.id===id);
  assert.equal(prior.expires,until);assert.equal(prior.f,2);assert.equal(prior.b,3);
  assert.deepEqual(prior.custom,[42,43]);assert.deepEqual(prior.places,rec.places);
  assert.equal(results.find(r=>r.id!==id).expires,9999999999);
  allow=false;
  const updated=await call('/update',{...rec,rev:prior.rev,until:null,keepExpiry:true,hours:1});
  assert.equal(updated.headers.get('X-Moon-Sync'),'pending');
  assert.equal((await call('/list')).headers.get('X-Moon-Sync'),'pending');
  const events=await (await call('/history',{id})).json();
  assert.equal(events.length,3);assert.equal(events[0].expires,until);
  allow=true;
  const res=await fetch(addr+'/sync',{method:'POST',headers:{Authorization:'Bearer '+local.token}});
  assert.equal(res.headers.get('X-Moon-Sync'),null);
  console.log('OK: UID, handle matching, local notes, exact expiry, batch rollback, history, retry');
 }finally{local.admin.close();local.db.close()}
}

{
 const {avatarFor,identify}=await import('./recipient.mjs');
 let calls=0;
 const image=async()=>{calls++;return new Response('png',{headers:{'Content-Type':'image/png'}})};
 const url='https://p16-common-sign.tiktokcdn-eu.com/test';
 const profile={uniqueId:'test',id:'222',avatarThumb:url,nickname:'Тест'};
 const html='<script id="SIGI_STATE">'+JSON.stringify({UserModule:{users:{test:profile}}})+'</script>';
 const user=identify(html,'TEST');
 assert.equal(user.name,'Тест');
 assert.equal(await avatarFor(user.candidates,image),'data:image/png;base64,cG5n');
 assert.equal(await avatarFor(['https://example.com/image.jpg','http://img.tiktokcdn.com/test','https://p16.tiktokcdn.com.example.com/x'],image),'');
 assert.equal(calls,1);
 assert.equal(await avatarFor([url],async()=>new Response('bad',{headers:{'Content-Type':'text/html'}})),'');
 assert.equal(await avatarFor([url],async()=>new Response(new Uint8Array(524289),{headers:{'Content-Type':'image/jpeg'}})),'');
 assert.equal(await avatarFor([url],async()=>{throw Error('offline')}),'');
 console.log('OK: avatar source checks, size limit, invalid content, unavailable photo');
}
