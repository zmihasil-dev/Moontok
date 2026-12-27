import {publish} from './publish.mjs';
import {createServer} from 'node:http';
import {generateKeyPairSync,createPrivateKey,createPublicKey,randomBytes,sign,createHash} from 'node:crypto';
import {DatabaseSync} from 'node:sqlite';
import {readFileSync,writeFileSync,mkdirSync,existsSync} from 'node:fs';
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
 const latest=db.prepare('SELECT * FROM events WHERE rev IN (SELECT MAX(rev) FROM events GROUP BY id) ORDER BY rev DESC');
 const token=randomBytes(32).toString('hex');
 function record(r){
  const expires=r.expires??(r.ts+2592000);
  const payload=['M1','PUB-'+createHash('sha256').update(r.id).digest('hex').slice(0,32).toUpperCase(),r.rev,r.b,r.f,expires].join('.');
  return {...r,expires,code:payload+'.'+sign('sha256',Buffer.from(payload),owner).toString('base64url')};
 }
 const list=()=>latest.all().map(record);
 function update({id,b,f,rev,hours=720}){
  if(typeof id!=='string')throw Error('Укажите Moon ID');
  id=id.trim().toUpperCase();
  if(!/^MID-[A-F0-9]{32}$/.test(id))id=moon(id);
  if(!Number.isInteger(b)||b<0||b>7||!Number.isInteger(f)||f<0||f>3)throw Error('Неверная награда');
  if((db.prepare('SELECT max(rev) AS n FROM events WHERE id=?').get(id).n||0)!==rev)throw Error('Запись уже существует или обновлена. Откройте её из списка.');
  if(hours!=='forever'&&(!Number.isInteger(hours)||hours<1||hours>876000))
   throw Error('Укажите целое число от 1 часа до 36 500 дней');
  const now=Math.floor(Date.now()/1000);
  // Ten digits retain compatibility with the signed M1 format.
  const expires=(!b&&!f)||hours==='forever'?9999999999:now+hours*3600;
  db.prepare('INSERT INTO events(id,b,f,ts,expires) VALUES(?,?,?,?,?)').run(id,b,f,now,expires);
 }
 const send=(res,status,data,type='application/json')=>{
  res.writeHead(status,{'Content-Type':type+'; charset=utf-8','Cache-Control':'no-store','X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer','Content-Security-Policy':"default-src 'none'; script-src 'self'; style-src 'self'; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'"});
  res.end(typeof data==='string'?data:JSON.stringify(data));
 };
 let busy=false;
 const admin=createServer(async(req,res)=>{
  const origin='http://127.0.0.1:'+admin.address().port;
  if('http://'+req.headers.host!==origin||req.headers.origin&&req.headers.origin!==origin)return send(res,403,{});
  const files=new Map([['/',['index.html','text/html']],['/app.js',['app.js','text/javascript']],['/style.css',['style.css','text/css']]]);
  if(req.method==='GET'&&files.has(req.url)){
   const [file,type]=files.get(req.url);
   return send(res,200,readFileSync(join(here,file),'utf8'),type);
  }
  if(req.headers.authorization!=='Bearer '+token)return send(res,403,{error:'Откройте панель через запуск от владельца'});
  try{
   if(req.method==='POST'&&req.url==='/update'&&req.headers['content-type']==='application/json'){
    let body=''; for await(const part of req){body+=part;if(body.length>2048)throw Error('Слишком много данных')}
    if(busy)return send(res,409,{error:'Дождитесь публикации'});
    update(JSON.parse(body));
   }else if(!(req.method==='POST'&&req.url==='/sync')&&!(req.method==='GET'&&req.url==='/list'))return send(res,404,{});
   const rows=list();
   if(req.method==='POST'&&push){
    if(busy)return send(res,409,{error:'Дождитесь публикации'});
    busy=true;
    try{await push(rows)}catch{res.setHeader('X-Moon-Sync','pending')}
    finally{busy=false}
   }
   send(res,200,rows);
  }catch(e){send(res,400,{error:e.message})}
 });
 const feed=createServer((req,res)=>{
  if(req.method!=='GET'||req.url!=='/v1/catalog')return send(res,404,{});
  send(res,200,list().map(r=>r.code).join('\n'),'text/plain');
 });
 return {admin,feed,db,pub,token,list,update};
}
if(process.argv[1]&&resolve(process.argv[1])===fileURLToPath(import.meta.url)){
 const svc=service(process.env.MOON_HOME||join(here,'..','keys','moon'),process.argv.includes('--init'),publish);
 const publicFile=join(here,'..','assets','moontok','owner.pub');
 if(process.argv.includes('--init'))writeFileSync(publicFile,svc.pub+'\n',{flag:'wx'});
 if(readFileSync(publicFile,'utf8').trim()!==svc.pub)throw Error('Ключ не соответствует APK');
 if(!process.argv.includes('--init')){
  svc.feed.listen(8792,'127.0.0.1');
  svc.admin.listen(8791,'127.0.0.1',()=>{
   const url='http://127.0.0.1:8791/#'+svc.token;
   if(process.argv.includes('--open')&&process.platform==='win32')spawn('rundll32.exe',['url.dll,FileProtocolHandler',url],{windowsHide:true});
   else console.log(url);
   console.log('Moon ID · Для остановки нажмите Ctrl+C');
  });
 }
}
