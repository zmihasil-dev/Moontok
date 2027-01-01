import {collectDownloads} from './downloads.mjs';
import assert from 'node:assert/strict';
const file=(name,download_count)=>({name,download_count,state:'uploaded'});
const release=(v,n)=>({tag_name:'v'+v,assets:[file('Moontok-'+v+'.apk',150),file('Moontok-'+v+'-first.apk',n)]});
const rows=[release('1.0.17',7),release('1.0.18',3),{...release('1.0.19',50),draft:true},
 {tag_name:'v1.0.16',assets:[file('Moontok-1.0.16.apk',1000)]}];
let pages=0;
const result=await collectDownloads(async()=>({ok:true,json:async()=>++pages===1?Array(100).fill(rows[0]):rows}));
assert.equal(result.total,10);
assert.equal(pages,2);
await assert.rejects(collectDownloads(async()=>({ok:false,status:403})));
console.log('First download statistics OK');
