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
