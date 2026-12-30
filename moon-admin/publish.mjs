import {spawn} from 'node:child_process';
import {createHash} from 'node:crypto';
import {existsSync} from 'node:fs';
import {fileURLToPath} from 'node:url';
const bundled=fileURLToPath(new URL('../tools/gh/bin/gh.exe',import.meta.url));
const gh=existsSync(bundled)?bundled:'gh';
const endpoint='repos/zmihasil-dev/Moontok/contents/v1/catalog';
function api(args,input){
 return new Promise((ok,fail)=>{
  const child=spawn(gh,['api',...args],{windowsHide:true,timeout:45000,env:{...process.env,GH_PROMPT_DISABLED:'1'}});
  let result='';
  child.stdout.on('data',chunk=>{result+=chunk});
  child.stderr.resume();child.on('error',fail);child.stdin.on('error',fail);
  child.on('close',code=>{
   if(code!==0){
    try{if(String(JSON.parse(result).status)==='404')return fail(Error('missing'))}catch{}
    return fail(Error('GitHub CLI'));
   }
   try{ok(JSON.parse(result))}catch(e){fail(e)}
  });
  child.stdin.end(input?JSON.stringify(input):undefined);
 });
}
export async function publish(rows,remote=api,extra=null){
 const file=await remote([endpoint+'?ref=awards']);
 if(!file.content||!file.sha)throw Error('catalog');
 const previous=Buffer.from(file.content,'base64').toString('utf8').trim().split('\n');
 if(previous.shift()!=='# Moon ID v1')throw Error('version');
 const records=new Map(rows.map(r=>[r.code.split('.')[1],r]));
 for(const old of previous){
  const [,id,rev]=old.split('.');
  const current=records.get(id);
  if(!current||current.rev<Number(rev))throw Error('remote is newer');
  if(current.rev===Number(rev)){
   if(current.code.slice(0,current.code.lastIndexOf('.'))!==old.slice(0,old.lastIndexOf('.')))throw Error('conflict');
   current.code=old;
  }
 }
 const content=['# Moon ID v1',...rows.map(r=>r.code)].join('\n')+'\n';
 if(Buffer.byteLength(content)>960000)throw Error('catalog full');
 const encoded=Buffer.from(content).toString('base64');
 if(extra){
  const address=endpoint.replace('/v1/', '/v2/');
  let old;
  try{old=await remote([address+'?ref=awards'])}catch(e){if(e.message!=='missing')throw e}
  const before=old?Buffer.from(old.content,'base64').toString('utf8').split('\n')[1]:'';
  const after=extra.split('\n')[1];
  if(before!==after){
   if(before){
    const a=JSON.parse(before),b=JSON.parse(after);
    const known=new Set((b.replaced||[]).map(r=>r.slot+':'+r.digest));
    if(a.revision>b.revision||(a.replaced||[]).some(r=>!known.has(r.slot+':'+r.digest))||
     a.items.some((item,i)=>{
      const next=b.items[i];
      if(JSON.stringify(item)===JSON.stringify(next))return false;
      const digest=createHash('sha256').update(JSON.stringify(item)).digest('hex');
      return !next||next.slot!==item.slot||item.kind!=='badge'||!known.has(item.slot+':'+digest);
     }))throw Error('stale designs');
   }
   await remote([address,'-X','PUT','--input','-'],{branch:'awards',message:'Update signed Moon ID designs',...(old?{sha:old.sha}:{}),content:Buffer.from(extra).toString('base64')});
  }
 }
 if(encoded===file.content.replace(/\s/g,''))return;
 await remote([endpoint,'-X','PUT','--input','-'],{branch:'awards',message:'Update signed Moon ID catalog',sha:file.sha,content:encoded});
}
