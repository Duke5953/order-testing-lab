// Runs against an independently booted application, never fabricates responses.
// Node 22+; no third-party packages. Public local-only demo credentials.
import assert from 'node:assert/strict';
import {writeFileSync} from 'node:fs';
const base=process.env.LAB_URL ?? 'http://127.0.0.1:8080';
if(new URL(base).hostname!=='127.0.0.1') throw Error('This demo client only targets localhost');
let cookie='', token=''; const steps=[];
async function request(method,path,body,type='application/json') {
 const headers={}; if(cookie) headers.Cookie=cookie; if(token) headers['X-CSRF-TOKEN']=token;
 if(body!==undefined) headers['Content-Type']=type;
 const r=await fetch(base+path,{method,headers,body:body===undefined?undefined:(type==='application/json'?JSON.stringify(body):body),redirect:'manual'});
 const cookies=r.headers.getSetCookie(); for(const c of cookies) if(c.startsWith('JSESSIONID=')) cookie=c.split(';')[0];
 const text=await r.text(); let data; try {data=JSON.parse(text);} catch {data=text;}
 // Do not record session cookies or CSRF secrets in evidence.
 steps.push({method,path,status:r.status,...(path==='/api/csrf'?{}:{response:data})});
 return {status:r.status,data};
}
const started=new Date().toISOString();
try {
 let r=await request('GET','/api/csrf'); assert.equal(r.status,200); token=r.data.token;
 r=await request('POST','/api/login','username=alice&password=alice-demo','application/x-www-form-urlencoded'); assert.equal(r.status,204);
 r=await request('GET','/api/csrf'); token=r.data.token;
 r=await request('GET','/api/products'); assert.equal(r.status,200); const product=r.data[0], before=product.stock;
 r=await request('POST','/api/orders',{productId:product.id,quantity:2}); assert.equal(r.status,201); const id=r.data.id; assert.equal(r.data.total,39.8);
 r=await request('GET','/api/orders/'+id); assert.equal(r.status,200);
 r=await request('GET','/api/products'); assert.equal(r.data[0].stock,before-2);
 for(let i=0;i<2;i++){ r=await request('POST',`/api/orders/${id}/cancel`); assert.equal(r.status,200); assert.equal(r.data.status,'CANCELLED'); }
 r=await request('GET','/api/products'); assert.equal(r.data[0].stock,before);
 r=await request('POST','/api/orders',{productId:product.id,quantity:100}); assert.equal(r.status,409);
 r=await request('POST','/api/orders',{productId:product.id,quantity:0}); assert.equal(r.status,400);
 r=await request('POST','/api/logout'); assert.equal(r.status,204);
 r=await request('GET','/api/orders/'+id); assert.equal(r.status,401);
 writeFileSync(new URL('../evidence/boot-e2e.json',import.meta.url),JSON.stringify({started,ended:new Date().toISOString(),outcome:'PASS',steps},null,2));
 console.log(`PASS: ${steps.length} live HTTP steps; session/CSRF values excluded`);
} catch(error) {
 writeFileSync(new URL('../evidence/boot-e2e.json',import.meta.url),JSON.stringify({started,ended:new Date().toISOString(),outcome:'FAIL',error:String(error),steps},null,2)); throw error;
}
