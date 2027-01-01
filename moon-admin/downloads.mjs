const endpoint='https://api.github.com/repos/zmihasil-dev/Moontok/releases';
export async function collectDownloads(request=fetch){
 const seen=new Set();
 let total=0;
 for(let page=1;page<=100;page++){
  const res=await request(endpoint+'?per_page=100&page='+page,{
   headers:{Accept:'application/vnd.github+json','User-Agent':'Moontok-admin'},signal:AbortSignal.timeout(12000)
  });
  if(!res.ok)throw Error('GitHub '+res.status);
  const releases=await res.json();
  if(!Array.isArray(releases))throw Error('Ожидался список релизов');
  for(const release of releases){
   if(release.draft||!/^v\d+\.\d+\.\d+$/.test(release.tag_name)||seen.has(release.tag_name))continue;
   const version=release.tag_name.slice(1);
   const asset=release.assets.find(a=>a.name==='Moontok-'+version+'-first.apk'&&a.state==='uploaded');
   if(!asset)continue;
   if(!Number.isSafeInteger(asset.download_count)||asset.download_count<0)throw Error('Некорректный счётчик');
   seen.add(release.tag_name);
   total+=asset.download_count;
  }
  if(releases.length<100)return {total,at:Date.now()};
 }
 throw Error('Превышен лимит страниц');
}
let cache,pending;
export async function downloadStats(){
 if(cache&&Date.now()-cache.at<60000)return cache;
 if(!pending)pending=collectDownloads().then(result=>cache=result).catch(error=>{
  if(cache)return {...cache,stale:true};
  throw error;
 }).finally(()=>{pending=null;});
 return pending;
}
