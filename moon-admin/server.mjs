import {downloadStats} from './downloads.mjs';
import {lookup} from './recipient.mjs';
import {publish} from './publish.mjs';
import {createServer} from 'node:http';
import {generateKeyPairSync,createPrivateKey,createPublicKey,randomBytes,sign,createHash} from 'node:crypto';
import {DatabaseSync} from 'node:sqlite';
import {watchFile,unwatchFile,readFileSync,writeFileSync,mkdirSync,existsSync} from 'node:fs';
import {join,resolve,dirname} from 'node:path';
import {fileURLToPath} from 'node:url';
import {spawn} from 'node:child_process';
const here=dirname(fileURLToPath(import.meta.url));
export function moon(uid){
 if(!/^[1-9][0-9]{0,23}$/.test(uid))throw Error('Нужен цифровой UID TikTok или Moon ID');
 return 'MID-'+createHash('sha256').update('moontok:v1:'+uid).digest('hex').slice(0,32).toUpperCase();
}
export function service(dir,init=false,push=null){
 mkdirSync(dir,{recursive:true,mode:0o700});
 const key=join(dir,'owner.pem');
 if(init && !existsSync(key)){
  if(existsSync(join(dir,'moon.db')))throw Error('Восстановите ключ из резервной копии');
  const pair=generateKeyPairSync('ec',{namedCurve:'prime256v1'});
  writeFileSync(key,pair.privateKey.export({format:'pem',type:'pkcs8'}),{mode:0o600,flag:'wx'});
 }
 const owner=createPrivateKey(readFileSync(key));
 const pub=createPublicKey(owner).export({format:'der',type:'spki'}).toString('base64');
 const db=new DatabaseSync(join(dir,'moon.db'));
 db.exec('CREATE TABLE IF NOT EXISTS events(rev INTEGER PRIMARY KEY AUTOINCREMENT,id TEXT NOT NULL,b INTEGER NOT NULL,f INTEGER NOT NULL,ts INTEGER NOT NULL); CREATE INDEX IF NOT EXISTS byid ON events(id,rev)');
 // NULL keeps the exact expiry encoded by Alpha 3, including previously published records.
 if(!db.prepare('PRAGMA table_info(events)').all().some(c=>c.name==='expires'))
  db.exec('ALTER TABLE events ADD COLUMN expires INTEGER');
 if(!db.prepare('PRAGMA table_info(events)').all().some(c=>c.name==='custom'))
  db.exec("ALTER TABLE events ADD COLUMN custom TEXT NOT NULL DEFAULT '[]'");
 if(!db.prepare('PRAGMA table_info(events)').all().some(c=>c.name==='places'))
  db.exec("ALTER TABLE events ADD COLUMN places TEXT NOT NULL DEFAULT '[]'");
 db.exec('CREATE TABLE IF NOT EXISTS designs(slot INTEGER PRIMARY KEY AUTOINCREMENT,kind TEXT,title TEXT,description TEXT,image TEXT)');
 db.exec("CREATE TABLE IF NOT EXISTS notes(id TEXT PRIMARY KEY,label TEXT NOT NULL,note TEXT NOT NULL); CREATE TABLE IF NOT EXISTS sync_state(k INTEGER PRIMARY KEY,pending INTEGER NOT NULL)");
 const pending=()=>db.prepare('SELECT pending FROM sync_state WHERE k=1').get()?.pending===1;
 const mark=value=>db.prepare('INSERT OR REPLACE INTO sync_state VALUES (1,?)').run(Number(value));
 const designs=()=>db.prepare('SELECT * FROM designs ORDER BY slot').all();
 db.exec('CREATE TABLE IF NOT EXISTS removed_badges(slot INTEGER PRIMARY KEY, through_rev INTEGER NOT NULL)');
 db.exec('CREATE TABLE IF NOT EXISTS badge_versions(slot INTEGER, digest TEXT, PRIMARY KEY(slot,digest))');
 function remember(item){
  const hash=createHash('sha256').update(JSON.stringify(item)).digest('hex');
  db.prepare('INSERT OR IGNORE INTO badge_versions VALUES(?,?)').run(item.slot,hash);
 }
 // Older Android clients require consecutive, non-shrinking slot numbers.
 function emptySlot(slot){
  return {slot,kind:'badge',title:'',description:'',image:'data:image/webp;base64,UklGRhoAAABXRUJQVlA4TA0AAAAvAAAAEAcQERGIiP4HAA==',removed:true};
 }
 function removeBadge({slot,title,count}){
  const badge=designs().find(d=>d.slot===slot&&d.kind==='badge'&&slot>=1&&slot<=40);
  if(!badge||badge.title!==title)throw Error('Значок изменился или уже удалён. Обнови страницу.');
  const current=list(),holders=current.filter(r=>r.custom.includes(slot));
  if(holders.length!==count)throw Error('Список получателей изменился. Обнови страницу.');
  const insert=db.prepare('INSERT INTO events(id,b,f,ts,expires,custom,places) VALUES(?,?,?,?,?,?,?)');
  for(const r of holders){
   insert.run(r.id,r.b,r.f,Math.floor(Date.now()/1000),r.expires,
    JSON.stringify(r.custom.filter(i=>i!==slot)),JSON.stringify(r.places.filter(([k])=>k!=='moon_custom'+slot)));
  }
  remember(badge);
  db.prepare('INSERT OR REPLACE INTO removed_badges VALUES(?,?)').run(slot,current[0]?.rev||0);
  db.prepare('DELETE FROM designs WHERE slot=? AND kind=?').run(slot,'badge');
 }
 function history(id){
  const removed=new Map(db.prepare('SELECT * FROM removed_badges').all().map(r=>[r.slot,r.through_rev]));
  return db.prepare('SELECT * FROM events WHERE id=? ORDER BY rev DESC LIMIT 100').all(id).map(row=>{
   const r=record(row);
   r.custom=r.custom.filter(slot=>r.rev>(removed.get(slot)||0));
   r.places=r.places.filter(([key])=>!key.startsWith('moon_custom')||r.custom.includes(Number(key.slice(11))));
   return r;
  });
 }
 function create({kind,title,description,image}){
  if(!['badge','frame'].includes(kind)||typeof title!=='string'||!title.trim()||title.length>42||
     typeof description!=='string'||!description.trim()||description.length>220)throw Error('Проверь тип, название и описание');
  if(typeof image!=='string'||image.length>22000||!/^data:image\/webp;base64,[a-zA-Z0-9+/]+=*$/.test(image))throw Error('Выбери другую картинку');
  const bytes=Buffer.from(image.split(',')[1],'base64');
  if(bytes.length<30||bytes.toString('ascii',0,4)!=='RIFF'||bytes.toString('ascii',8,12)!=='WEBP')throw Error('Неверное изображение');
  if(designs().length>=40)throw Error('В этой версии доступно 40 своих наград');
  if(kind==='badge'&&title.trim().toLowerCase()==='поддержавший')throw Error('Это название встроенного значка');
  if(designs().some(d=>d.kind===kind&&d.title.toLowerCase()===title.trim().toLowerCase()))throw Error('Такое название уже есть');
  const used=new Set(designs().map(d=>d.slot));
  const retired=db.prepare('SELECT slot FROM removed_badges ORDER BY slot').all().map(r=>r.slot);
  let slot=Math.max(0,...used,...retired)+1;
  if(slot>40)slot=retired.find(i=>!used.has(i));
  if(!slot)throw Error('Нет свободных мест для наград');
  if(retired.includes(slot))remember(emptySlot(slot));
  db.prepare('INSERT INTO designs(slot,kind,title,description,image) VALUES(?,?,?,?,?)').run(slot,kind,title.trim(),description.trim(),image);
 }
 function catalog(rows){
  const items=designs();
  for(const {slot} of db.prepare('SELECT slot FROM removed_badges').all()){
   if(!items.some(d=>d.slot===slot))items.push(emptySlot(slot));
  }
  items.sort((a,b)=>a.slot-b.slot);
  const replaced=db.prepare('SELECT slot,digest FROM badge_versions ORDER BY slot,digest').all();
  // Keep the reserved supporter badge outside the artwork list for Alpha 5 clients.
  const awards=rows.filter(r=>r.custom.some(i=>i<41)).map(r=>[r.code.split('.')[1],r.rev,r.custom.filter(i=>i<41)]);
  const specials=rows.filter(r=>r.custom.some(i=>i>=42)).map(r=>[r.code.split('.')[1],r.rev,r.custom.filter(i=>i>=42)]);
  const supporters=rows.filter(r=>r.custom.includes(41)).map(r=>[r.code.split('.')[1],r.rev]);
  const layouts=rows.filter(r=>r.places.length).map(r=>[r.code.split('.')[1],r.rev,r.places]);
  const body=JSON.stringify({version:2,items,awards,layouts,supporters,specials,revision:rows[0]?.rev||0,...(replaced.length?{replaced}:{})});
  if(Buffer.byteLength(body)>950000)throw Error('Каталог заполнен');
  return sign('sha256',Buffer.from(body),owner).toString('base64')+'\n'+body;
 }
 const latest=db.prepare('SELECT * FROM events WHERE rev IN (SELECT MAX(rev) FROM events GROUP BY id) ORDER BY rev DESC');
 const token=randomBytes(32).toString('hex');
 function record(r){
  const expires=r.expires??(r.ts+2592000);
  const payload=['M1','PUB-'+createHash('sha256').update(r.id).digest('hex').slice(0,32).toUpperCase(),r.rev,r.b,r.f,expires].join('.');
  return {...r,places:JSON.parse(r.places),custom:JSON.parse(r.custom),expires,code:payload+'.'+sign('sha256',Buffer.from(payload),owner).toString('base64url')};
 }
 const list=()=>latest.all().map(record);
 function canonical(raw){
  if(typeof raw!=='string')throw Error('Нужен цифровой UID TikTok или Moon ID');
  const id=raw.trim().toUpperCase();
  return /^MID-[A-F0-9]{32}$/.test(id)?id:moon(id);
 }
 const last=id=>db.prepare('SELECT * FROM events WHERE id=? ORDER BY rev DESC LIMIT 1').get(id);
 const active=r=>!!(r&&(r.b||r.f||r.custom.length)&&r.expires>Math.floor(Date.now()/1000));
 function note(id,label,text){
  if(typeof label!=='string'||label.length>65||typeof text!=='string'||text.length>500)throw Error('Проверь имя и заметку');
  db.prepare('INSERT OR REPLACE INTO notes VALUES(?,?,?)').run(id,label.trim(),text.trim());
 }
 function update({id,b,f,rev,hours=720,custom=[],places=[],layoutOnly=false,keepExpiry=false,until=null}){
  if(typeof id!=='string')throw Error('Укажите Moon ID');
  id=id.trim().toUpperCase();
  if(!/^MID-[A-F0-9]{32}$/.test(id))id=moon(id);
  if(!Number.isInteger(b)||b<0||b>7||!Number.isInteger(f)||f<0||f>3)throw Error('Неверная награда');
  if((db.prepare('SELECT max(rev) AS n FROM events WHERE id=?').get(id).n||0)!==rev)throw Error('Запись уже существует или обновлена. Откройте её из списка.');
  if(hours!=='forever'&&(!Number.isInteger(hours)||hours<1||hours>876000))
   throw Error('Укажите целое число от 1 часа до 36 500 дней');
  if(!Array.isArray(custom)||custom.length>53||new Set(custom).size!==custom.length)throw Error('Неверный список');
  const kinds=new Map(designs().map(d=>[d.slot,d.kind]));
  for(let i=41;i<=53;i++)kinds.set(i,'badge');
  if(custom.some(slot=>!kinds.has(slot))||custom.filter(slot=>kinds.get(slot)==='frame').length+(f?1:0)>1)throw Error('Выбери одну рамку');
  const allowed=[0,1,2].filter(i=>b&(1<<i)).map(i=>'moon_badge'+i)
   .concat(custom.filter(i=>kinds.get(i)==='badge').map(i=>'moon_custom'+i));
  if(!Array.isArray(places)||places.length>allowed.length||places.some(p=>!Array.isArray(p)||p.length!==2||
    !allowed.includes(p[0])||!Number.isInteger(p[1])||p[1]<0||p[1]>108)||
    new Set(places.map(p=>p[0])).size!==places.length)throw Error('Проверь позиции значков');
  const visible=places.filter(p=>p[1]>0);
  if(new Set(visible.map(p=>p[1])).size!==visible.length)throw Error('Укажи разные места для видимых значков');
  let prior;
  if(layoutOnly){
   prior=db.prepare('SELECT * FROM events WHERE id=? AND rev=?').get(id,rev);
   if(!prior||prior.b!==b||prior.f!==f||prior.custom!==JSON.stringify(custom))
    throw Error('Набор изменился. Для нового набора используй выдачу наград.');
  }
  const now=prior?.ts??Math.floor(Date.now()/1000);
  // Ten digits retain compatibility with the signed M1 format.
  let expires=(!b&&!f&&!custom.length)||hours==='forever'?9999999999:now+hours*3600;
  if(!layoutOnly&&(b||f||custom.length)){
   if(keepExpiry){
    const row=last(id);
    if(!row||!active(record(row)))throw Error('Срок уже истёк. Выбери новый срок.');
    expires=row.expires??(row.ts+2592000);
   }else if(until!=null){
    if(!Number.isSafeInteger(until)||until<=now||until>=9999999999)throw Error('Выбери будущую дату окончания');
    expires=until;
   }
  }
  db.prepare('INSERT INTO events(id,b,f,ts,expires,custom,places) VALUES(?,?,?,?,?,?,?)').run(id,b,f,now,prior?(prior.expires??(prior.ts+2592000)):expires,JSON.stringify(custom),JSON.stringify(places));
 }
 function batch({targets,b=0,custom=[],hours}){
  if(!Array.isArray(targets)||!targets.length||targets.length>50||!Number.isInteger(b)||b<0||b>7||
    !Array.isArray(custom)||(!b&&!custom.length)||custom.includes(41)||new Set(custom).size!==custom.length)
   throw Error('Выбери значки и от 1 до 50 получателей. Поддержавший выдаётся отдельно.');
  const badges=new Set(designs().filter(x=>x.kind==='badge').map(x=>x.slot));
  for(let n=42;n<=53;n++)badges.add(n);
  if(custom.some(n=>!badges.has(n)))throw Error('Групповая выдача доступна только для значков');
  const seen=new Set();
  let count=0;
  for(const target of targets){
   const id=canonical(target.id);
   if(seen.has(id))throw Error('Повторяющийся получатель');
   seen.add(id);
   const raw=last(id),r=raw&&record(raw);
   if((r?.rev||0)!==target.rev)throw Error('Список обновился. Обнови страницу и повтори проверку.');
   const old=active(r)?r:null;
   const items=[...new Set([...(old?.custom||[]),...custom])];
   const mask=(old?.b||0)|b;
   if(old&&old.b===mask&&items.length===old.custom.length)continue;
   update({id,rev:target.rev,b:mask,f:old?.f||0,places:old?.places||[],custom:items,hours,keepExpiry:!!old});
   count++;
  }
  if(!count)throw Error('Все выбранные награды уже выданы');
  return count;
 }
 const send=(res,status,data,type='application/json')=>{
  res.writeHead(status,{'Content-Type':type+'; charset=utf-8','Cache-Control':'no-store','X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer','Content-Security-Policy':"default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'"});
  res.end(typeof data==='string'?data:JSON.stringify(data));
 };
 let busy=false;
 const admin=createServer(async(req,res)=>{
  const origin='http://127.0.0.1:'+admin.address().port;
  if('http://'+req.headers.host!==origin||req.headers.origin&&req.headers.origin!==origin)return send(res,403,{});
  if(req.method==='GET'&&req.url==='/admin-version')return send(res,200,{app:'moontok-admin',protocol:2});
  const files=new Map([['/',['index.html','text/html']],['/app.js',['app.js','text/javascript']],['/style.css',['style.css','text/css']]]);
  if(req.method==='GET'&&files.has(req.url)){
   const [file,type]=files.get(req.url);
   return send(res,200,readFileSync(join(here,file),'utf8'),type);
  }
  if(req.headers.authorization!=='Bearer '+token)return send(res,403,{error:'Откройте панель через запуск от владельца'});
  try{
   if(req.method==='POST'&&req.url==='/stop'&&admin.stopLocal){
    if(busy)return send(res,409,{error:'Дождись завершения синхронизации'});
    res.once('finish',admin.stopLocal);
    return send(res,200,{ok:true});
   }
   if(req.method==='GET'&&req.url==='/downloads'){
    try{return send(res,200,await downloadStats());}
    catch{return send(res,503,{error:'Статистика GitHub временно недоступна'});}
   }
   if(req.method==='GET'&&req.url==='/notes')return send(res,200,db.prepare('SELECT * FROM notes').all());
   if(req.method==='POST'&&['/resolve','/history','/note'].includes(req.url)&&req.headers['content-type']==='application/json'){
    req.setEncoding('utf8');let body='';
    for await(const part of req){body+=part;if(body.length>4096)throw Error('Слишком много данных')}
    const input=JSON.parse(body);
    if(req.url==='/resolve'){
     const raw=String(input.value||'').trim();
     if(!raw||raw.length>512)throw Error('Введи ID или @ник');
     const found=/^(?:[0-9]+|MID-.*)$/i.test(raw)?{uid:/^\d+$/.test(raw)?raw:undefined}:await lookup(raw);
     return send(res,200,{...found,id:canonical(found.uid||raw)});
    }
    const id=canonical(input.id);
    if(req.url==='/history')return send(res,200,history(id));
    if(!last(id))throw Error('Сначала выдай награду');
    note(id,input.label,input.note);
    return send(res,200,{ok:true});
   }
   if(req.method==='GET'&&req.url==='/designs')return send(res,200,designs());
   if(req.method==='POST'&&['/update','/designs','/batch','/remove-badge'].includes(req.url)&&req.headers['content-type']==='application/json'){
    req.setEncoding('utf8');let body=''; for await(const part of req){body+=part;if(body.length>26000)throw Error('Слишком много данных')}
    if(busy)return send(res,409,{error:'Дождитесь публикации'});
    db.exec('BEGIN IMMEDIATE');
    try{
     const payload=JSON.parse(body);
     if(req.url==='/designs')create(payload);
     else if(req.url==='/remove-badge')removeBadge(payload);
     else if(req.url==='/batch')res.setHeader('X-Changed',batch(payload));
     else{
      update(payload);
      if(payload.contact)note(canonical(payload.id),payload.contact.label,payload.contact.note);
     }
     if(push)mark(true);
     catalog(list());
     db.exec('COMMIT');
    }catch(error){db.exec('ROLLBACK');throw error}
   }else if(!(req.method==='POST'&&req.url==='/sync')&&!(req.method==='GET'&&req.url==='/list'))return send(res,404,{});
   const rows=list();
   if(req.method==='POST'&&push){
    if(busy)return send(res,409,{error:'Дождитесь публикации'});
    busy=true;
    try{await push(rows,undefined,catalog(rows));mark(false)}catch{mark(true)}
    finally{busy=false}
   }
   if(pending())res.setHeader('X-Moon-Sync','pending');
   send(res,200,req.url==='/designs'?designs():rows);
  }catch(e){send(res,400,{error:e.message})}
 });
 const feed=createServer((req,res)=>{
  if(req.method==='GET'&&req.url==='/v2/catalog')return send(res,200,catalog(list()),'text/plain');
  if(req.method!=='GET'||req.url!=='/v1/catalog')return send(res,404,{});
  send(res,200,list().map(r=>r.code).join('\n'),'text/plain');
 });
 return {admin,feed,db,pub,token,list,update,create,designs,catalog};
}
if(process.argv[1]&&resolve(process.argv[1])===fileURLToPath(import.meta.url)){
 const svc=service(process.env.MOON_HOME||join(here,'..','keys','moon'),process.argv.includes('--init'),publish);
 const publicFile=join(here,'..','assets','moontok','owner.pub');
 if(process.argv.includes('--init'))writeFileSync(publicFile,svc.pub+'\n',{flag:'wx'});
 if(readFileSync(publicFile,'utf8').trim()!==svc.pub)throw Error('Ключ не соответствует APK');
 if(!process.argv.includes('--init')){
  const opening=process.argv.includes('--open')&&process.platform==='win32';
  const base='http://127.0.0.1:8791/';
  const signal=join(here,'.reopen');
  const launch=()=>spawn('rundll32.exe',['url.dll,FileProtocolHandler',base+'#'+svc.token],{windowsHide:true});
  svc.admin.on('error',async error=>{
   if(error.code==='EADDRINUSE'&&opening){
    try{
     const check=await fetch(base+'admin-version',{redirect:'error',signal:AbortSignal.timeout(2000)});
     const v=await check.json();
     if(v.app==='moontok-admin'&&v.protocol===2){
      // A local signal only. Never persist or return the owner session token.
      writeFileSync(signal,String(Date.now()));
      svc.db.close();
      return;
     }
    }catch{}
    console.error('Останови старое окно Moon ID и повтори запуск.');
   }else console.error(error.message);
   process.exitCode=1;
  });
  svc.admin.listen(8791,'127.0.0.1',()=>{
   svc.feed.on('error',()=>console.error('Локальный каталог на 8792 недоступен.'));
   svc.feed.listen(8792,'127.0.0.1');
   svc.admin.stopLocal=()=>{
    unwatchFile(signal);
    if(svc.feed.listening)svc.feed.close();
    svc.admin.close(()=>svc.db.close());
   };
   if(process.platform==='win32'){
    watchFile(signal,{interval:650},(next,prev)=>{if(next.mtimeMs>prev.mtimeMs)launch()});
   }
   if(opening)launch();else console.log(base+'#'+svc.token);
   console.log('Moon ID · Для остановки нажмите Ctrl+C');
  });
 }
}
