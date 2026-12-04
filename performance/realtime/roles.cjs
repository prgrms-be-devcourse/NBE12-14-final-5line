// Uses a newly generated synthetic account in the disposable fixture only.
const {execFileSync}=require('node:child_process');
const {randomUUID}=require('node:crypto');
const assert=require('node:assert/strict');
const fs=require('node:fs'),path=require('node:path');
const base='http://127.0.0.1:18439/api/v1';
const jar=new Map(), results={};
const email='presence-'+randomUUID()+'@example.invalid', password=randomUUID()+'z8!';
const dockerName=process.env.PRESENCE_TEST_CONTAINER||'';
if(!/^outpick-presence-(?:check-\d+|nbdcca)$/.test(dockerName)) throw Error('Disposable container required');
async function request(url,method='GET',body){
 const headers={Origin:'http://localhost:3000',Cookie:[...jar].map(([k,v])=>k+'='+v).join('; ')};
 if(method==='POST'){
  const {headerName,token}=await (await request('/auth/csrf')).json();
  headers[headerName]=token;
  headers.Cookie=[...jar].map(([k,v])=>k+'='+v).join('; ');
  headers['Content-Type']='application/json';
 }
 const res=await fetch(base+url,{method,headers,body:body&&JSON.stringify(body)});
 for(const cookie of res.headers.getSetCookie()){const part=cookie.split(';')[0],i=part.indexOf('=');jar.set(part.slice(0,i),part.slice(i+1));}
 return res;
}
async function check(){
 results.guest=(await request('/admin/presence')).status;assert.equal(results.guest,401);
 assert.ok((await request('/auth/signup','POST',{email,password,nickname:'측정용 계정'})).ok);
 const signIn=()=>request('/auth/login','POST',{email,password});
 assert.ok((await signIn()).ok);
 results.member=(await request('/admin/presence')).status;assert.equal(results.member,403);
 assert.ok((await request('/auth/logout','POST')).ok);
 const sql="UPDATE user SET role='ADMIN' WHERE email='"+email+"' AND role='USER'";
 execFileSync('docker',['exec',dockerName,'sh','-c','MYSQL_PWD="$MYSQL_PASSWORD" exec mysql -uperf outpick_presence -e "$1"','sh',sql]);
 assert.ok((await signIn()).ok);
 const authorized=await request('/admin/presence');results.admin=authorized.status;assert.equal(results.admin,200);
 const data=await authorized.json();assert.ok(Array.isArray(data.places) && Number.isFinite(data.active) && 'total' in data.views);
 assert.ok((await request('/auth/logout','POST')).ok);
 results.loggedOut=(await request('/admin/presence')).status;assert.equal(results.loggedOut,401);
 fs.writeFileSync(path.join(process.env.RESULT_DIR||path.join(__dirname,'results'),'roles.json'),JSON.stringify(results,null,2));
}
check().catch(e=>{console.error(e.message);process.exitCode=1;});
