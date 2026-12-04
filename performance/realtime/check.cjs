// Run only against the disposable OUTPICK benchmark environment on loopback.
const {WebSocket} = require('../../frontend/node_modules/next/dist/compiled/ws');
const fs = require('node:fs');
const path = require('node:path');
const assert = require('node:assert/strict');
const tls = process.argv[2] === 'wss';
const port=tls ? '18443' : (process.env.PRESENCE_TEST_PORT||'18439');
if(!['18439','18441','18443'].includes(port))throw Error('Isolated port required');
const base = (tls ? 'https' : 'http') + '://127.0.0.1:'+port;
const sleep = ms => new Promise(r => setTimeout(r, ms));
const places = [175, 136, 160];
const origin = tls ? base : 'http://localhost:3000';
const clients = new Set();
const result = {started:new Date().toISOString(), steps:[]};
const dest = process.env.RESULT_DIR || path.join(__dirname,'results');
const file = path.join(dest,({wss:'wss.json',http:'http.json',hold:'hold.json',visibility:'visibility.json'}[process.argv[2]] || 'connections.json'));
function save() { fs.writeFileSync(file, JSON.stringify(result,null,2)); }
function pct(values,p) { const sorted=[...values].sort((a,b)=>a-b); return sorted[Math.max(0,Math.ceil(p*sorted.length)-1)]; }
async function until(check, limit=16000) {
  const start=performance.now();
  while (!check()) { if (performance.now()-start>limit) throw Error('State did not converge within deadline'); await sleep(50); }
  return Math.round(performance.now()-start);
}
function remember(res,jar) {
  for(const cookie of res.headers.getSetCookie()) { const first=cookie.split(';')[0]; const i=first.indexOf('='); jar[first.slice(0,i)]=first.slice(i+1); }
}
async function tab(jar={}, place=175) {
  const headers=()=>({Origin:origin,Cookie:Object.entries(jar).map(([k,v])=>k+'='+v).join('; ')});
  const csrf=await fetch(base+'/api/v1/auth/csrf',{headers:headers()});
  assert.equal(csrf.status,200); remember(csrf,jar); const {headerName,token}=await csrf.json();
  const grant=await fetch(base+'/api/v1/presence/ticket',{method:'POST',headers:{...headers(),[headerName]:token}});
  assert.equal(grant.status,200); remember(grant,jar); const {ticket}=await grant.json();
  const start=performance.now();
  const socket=new WebSocket((tls ? 'wss' : 'ws')+'://127.0.0.1:'+port+'/ws',['v12.stomp'],{origin});
  const frame=(command,params)=>socket.send(command+'\n'+Object.entries(params).map(([k,v])=>k+':'+v).join('\n')+'\n\n\0');
  const client={socket,jar,global:null,room:null,received:0,connectMs:null,firstMs:null,place};
  clients.add(client);
  const listen=id=>frame('SUBSCRIBE',{id:'place-'+id,destination:'/topic/presence/places/'+id});
  client.move=id=>{frame('UNSUBSCRIBE',{id:'place-'+client.place}); client.place=id;client.room=null;listen(id);};
  client.stop=()=>socket.terminate();
  socket.on('error',()=>{client.error=true;});
  socket.on('open',()=>frame('CONNECT',{'accept-version':'1.2','heart-beat':'0,0',ticket}));
  socket.on('close',()=>{clearInterval(client.pulse);clients.delete(client);});
  socket.on('message',raw=>{
    for (const item of raw.toString().split('\0')) {
      const data=item.trimStart();
      if(data.startsWith('CONNECTED\n')) {
        client.connectMs=Math.round(performance.now()-start);
        frame('SUBSCRIBE',{id:'global',destination:'/topic/presence/global'});
        listen(place);
        client.pulse=setInterval(()=>frame('SEND',{destination:'/app/presence/heartbeat'}),30000);
      } else if(data.startsWith('MESSAGE\n')) {
        client.received++; const [head,body]=data.split('\n\n');
        if(head.split('\n').includes('subscription:global')) client.global=JSON.parse(body).active;
        else {client.room=JSON.parse(body);client.firstMs??=Math.round(performance.now()-start);}
      } else if(data.startsWith('ERROR')) client.error=true;
    }
  });
  await until(()=>client.room!==null||client.error);
  assert(!client.error); assert(client.room.available!==false);
  return client;
}
async function closeAll() { const all=[...clients]; for(const c of all)c.stop(); await until(()=>clients.size===0); await sleep(1200); }
async function correctness(){
  const a=await tab(), b=await tab(a.jar), c=await tab();
  await until(()=>a.global===2 && a.room.active===2 && b.room.active===2);
  const day=a.room.today;
  b.move(136); await until(()=>b.room?.active===1 && b.global===2);
  a.stop(); await until(()=>c.room.active===1 && c.global===2);
  b.move(175); await until(()=>c.room.active===2 && b.room?.today===day);
  const mark=performance.now();b.stop();await until(()=>c.global===1 && c.room.active===1);
  result.steps.push({case:'dedup/move/revisit/abrupt close',pass:true,closeToUpdateMs:Math.round(performance.now()-mark)});
  await closeAll();
}
async function load(n) {
  const start=performance.now(), all=[]; const epochStart=Date.now();
  for(let i=0;i<n;i+=10) {
    if(fs.existsSync(process.env.PRESSURE_FILE || path.join(dest,'pressure.stop'))) throw Error('Resource guard stopped the ramp');
    const batch=await Promise.allSettled(Array.from({length:Math.min(10,n-i)},(_,j)=>tab({},places[(i+j)%places.length])));
    for(const entry of batch){if(entry.status==='rejected')throw entry.reason;all.push(entry.value);}
  }
  await until(()=>all.every(c=>c.global===n && c.room?.active===all.filter(p=>p.place===c.place).length));
  const durationMs=Math.round(performance.now()-start);
  const connections=all.map(c=>c.connectMs), delays=all.map(c=>c.firstMs);
  result.steps.push({case:'distributed ramp',target:n,epochStart,epochEnd:Date.now(),connected:all.length,durationMs,expectedEqualsObserved:true,
    connectP95Ms:pct(connections,.95),fromSocketStartToFirstPlaceMs:{p50:pct(delays,.5),p95:pct(delays,.95),p99:pct(delays,.99)},
    received:all.reduce((s,c)=>s+c.received,0),connections,delays});save(); await closeAll();
}
async function httpRun(label,port) {
 const routes=['/api/v1/places?size=20','/api/v1/places/recommendations','/api/v1/places/175'];
 for(const route of routes){
   const samples=[]; const epochStart=Date.now(); let errors=0;
   for(let i=0;i<65;i++) {
     const t=performance.now(), r=await fetch('http://127.0.0.1:'+port+route);
     await r.arrayBuffer(); if(!r.ok)errors++;
     if(i>=5)samples.push(+(performance.now()-t).toFixed(2));
   }
   result.steps.push({case:label,route,epochStart,epochEnd:Date.now(),p50:pct(samples,.5),p95:pct(samples,.95),p99:pct(samples,.99),errors,samples});save();
   assert.equal(errors,0);
 }
}
function sampleDatabase(){
 const {execFileSync}=require('node:child_process');
 const query="SELECT SUM(COUNT_STAR) FROM performance_schema.events_statements_summary_by_account_by_event_name WHERE USER='perf' AND EVENT_NAME LIKE 'statement/sql/%'";
 return Number(execFileSync('docker',['exec',process.env.PRESENCE_TEST_CONTAINER,'sh','-c','MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot -BN -e "$1"','sh',query],{encoding:'utf8'}).trim());
}
function sampleHost(){
 const {execFileSync}=require('node:child_process'), pid=process.env.PRESENCE_TEST_PID;
 if(process.platform!=='darwin') return null;
 return {threads:execFileSync('ps',['-M','-p',pid],{encoding:'utf8'}).trim().split('\n').length-1,
    rssKiB:Number(execFileSync('ps',['-o','rss=','-p',pid],{encoding:'utf8'}).trim())};
}
async function main(){
 if (tls) {
   const client = await tab();
   await until(() => client.global === 1 && client.room.active === 1);
   result.steps.push({case:'HTTPS ticket and WSS through service Nginx', tlsCertificateVerified:true,
     stompConnected:true, active:client.global, placeActive:client.room.active});
   return;
 }
 if(process.argv[2]==='visibility'){
   const name=process.env.PRESENCE_TEST_CONTAINER;
   if(!/^outpick-presence-(?:check-\d+|nbdcca)$/.test(name||''))throw Error('Disposable container required');
   const fixtureSql=query=>require('node:child_process').execFileSync('docker',['exec',name,'sh','-c','MYSQL_PWD="$MYSQL_PASSWORD" exec mysql -uperf outpick_presence -BN -e "$1"','sh',query],{encoding:'utf8'}).trim();
   const place=136;
   const published=fixtureSql('SELECT publish_status FROM place WHERE place_id=136');
   assert.equal(published,'1');const c=await tab({},place);
   const day=c.room.today;
   try {
     fixtureSql('UPDATE place SET publish_status=0 WHERE place_id=136');
     const start=Date.now();await until(()=>c.room?.available===false);
     const privateMs=Date.now()-start;
     assert.deepEqual(Object.keys(c.room),['available']);
     assert.equal((await fetch(base+'/api/v1/places/136')).status,404);
     const before=fixtureSql('SELECT SUM(views) FROM place_view_day WHERE place_id=136');
     await assert.rejects(()=>tab({},place));
     assert.equal(fixtureSql('SELECT SUM(views) FROM place_view_day WHERE place_id=136'),before);
     result.steps.push({case:'withdrawn public place',privateMs,existingSubscriptionCleared:true,newSubscriptionDenied:true,noExtraViews:true});
   }finally{fixtureSql('UPDATE place SET publish_status=1 WHERE place_id=136');}
   await until(()=>c.room?.today===day);return;
 }
 if(process.argv[2]==='hold'){
   const n=50,all=[];
   for(let i=0;i<n;i+=10)all.push(...await Promise.all(Array.from({length:10},()=>tab())));
   await until(()=>all.every(c=>c.global===n && c.room.active===n));
   const epochStart=Date.now();
   const startQueries=sampleDatabase();
   const startHost=sampleHost();
   const observations=[];
   for(let i=0;i<12;i++){
     await sleep(10000);
     assert.ok(!fs.existsSync(process.env.PRESSURE_FILE||path.join(dest,'pressure.stop')));
     assert.ok(all.every(c=>c.global===n && c.room.active===n));
     observations.push({at:Date.now(),connected:clients.size});
   }
   result.steps.push({case:'single place sustained',target:n,epochStart,epochEnd:Date.now(),observations,
     applicationSQL:sampleDatabase()-startQueries,startHost,endHost:sampleHost()});return;
 }
 if(process.argv[2]==='http'){
   await httpRun('before',18440); await httpRun('idle',18439);
   const users=await Promise.all(Array.from({length:10},()=>tab()));
   await httpRun('active10',18439);
   let move=false;const change=setInterval(()=>{move=!move; for(const c of users)c.move(move?136:175);},1500);
   try { await httpRun('active10_with_room_changes',18439); } finally { clearInterval(change); }
 } else {
   await correctness(); save();
   for(const n of [1,10,50,100,200,500]) await load(n);
   const first=await tab(); const observer=await tab();clearInterval(first.pulse);
   const t=performance.now();await until(()=>observer.global===1 && observer.room.active===1,98000);
   result.steps.push({case:'no application heartbeat',expiredAfterMs:Math.round(performance.now()-t),observerStillActive:true});
 }
}
main().then(()=>{result.complete=true;}).catch(e=>{result.stop=e.message;process.exitCode=1;}).finally(async()=>{save();await closeAll();});
