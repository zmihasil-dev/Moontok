// Only a single public TikTok profile is requested, never an arbitrary URL.
export function handleOf(raw){
 let name=raw.trim().replace(/^＠/,'@');
 if(/^(?:www\.|m\.)?tiktok\.com\/@/i.test(name))name='https://'+name;
 if(/^https:\/\//i.test(name)){
  const url=new URL(name);
  if(!['www.tiktok.com','tiktok.com','m.tiktok.com'].includes(url.hostname)||url.port||url.username||url.password||
   !/^\/@[\w.]{1,24}\/?$/.test(url.pathname))throw Error('Вставь ссылку вида https://www.tiktok.com/@ник');
  name=url.pathname.slice(1).replace(/\/$/,'');
 }
 if(!name.startsWith('@'))name='@'+name;
 if(!/^@[\w.]{1,24}$/.test(name)||name.endsWith('.'))throw Error('Введи UID, Moon ID, @ник или ссылку на профиль TikTok');
 return name.slice(1);
}
export function identify(html,handle){
 for(const tag of html.matchAll(/<script\b[^>]*\bid=["'](__UNIVERSAL_DATA_FOR_REHYDRATION__|SIGI_STATE)["'][^>]*>([\s\S]*?)<\/script>/gi)){
  let body;
  try{body=JSON.parse(tag[2])}catch{continue}
  const users=[body?.__DEFAULT_SCOPE__?.['webapp.user-detail']?.userInfo?.user,
   ...Object.values(body?.UserModule?.users||{})];
  for(const u of users){
   if(typeof u?.uniqueId!=='string'||u.uniqueId.toLowerCase()!==handle.toLowerCase())continue;
   if(typeof u.id!=='string'||!/^[1-9]\d{0,23}$/.test(u.id))continue;
   return {uid:u.id,handle:'@'+u.uniqueId,name:String(u.nickname||'').slice(0,64),
    candidates:[u.avatarMedium,u.avatarThumb,u.avatarLarger].filter(x=>typeof x==='string'&&x.length<4096)};
  }
 }
 throw Error('TikTok не показал UID для этого ника. Введи цифровой UID вручную.');
}
export async function lookup(raw){
 const name=handleOf(raw);
 let body='';
 try{
  const req=await fetch('https://www.tiktok.com/@'+name,{redirect:'error',signal:AbortSignal.timeout(8500),headers:{Accept:'text/html'}});
  if(!req.ok||!req.headers.get('content-type')?.includes('text/html'))throw Error();
  const dec=new TextDecoder();
  let total=0;
  for await(const part of req.body){
   total+=part.length;
   if(total>4*1024*1024)throw Error();
   body+=dec.decode(part,{stream:true});
  }
  body+=dec.decode();
 }catch{throw Error('Профиль недоступен. Проверь ник или введи цифровой UID TikTok.')}
 const {candidates,...person}=identify(body,name);
 return {...person,avatar:await avatarFor(candidates)};
}

export async function avatarFor(candidates,request=fetch){
 const signal=AbortSignal.timeout(4500);
 for(const raw of new Set(candidates)){
  try{
   const url=new URL(raw);
   if(url.protocol!=='https:'||url.port||url.username||url.password||
      !/^[a-z0-9.-]+\.(?:tiktokcdn(?:-eu|-us|-in)?\.com|tiktokcdn\.us|tiktokv\.com|tiktok\.com|byteoversea\.com)$/.test(url.hostname))continue;
   const response=await request(url,{redirect:'error',signal,headers:{Accept:'image/webp,image/jpeg,image/png'}});
   const mime=response.headers.get('content-type')?.split(';')[0].trim().toLowerCase();
   if(!response.ok||!['image/jpeg','image/webp','image/png'].includes(mime)||Number(response.headers.get('content-length'))>524288){
    await response.body?.cancel();continue;
   }
   const chunks=[];let size=0;
   for await(const part of response.body){
    size+=part.length;
    if(size>524288)throw Error('avatar too large');
    chunks.push(part);
   }
   if(size)return 'data:'+mime+';base64,'+Buffer.concat(chunks).toString('base64');
  }catch{if(signal.aborted)break}
 }
 return '';
}
