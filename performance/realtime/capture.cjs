// Headless Chrome launched by this program, with its own temporary profile.
const fs=require('node:fs'), os=require('node:os'), path=require('node:path');
const {spawn}=require('node:child_process');
const {WebSocket}=require('../../frontend/node_modules/next/dist/compiled/ws');
const profile=fs.mkdtempSync(path.join(os.tmpdir(),'outpick-presence-capture-'));
const chrome=spawn(process.env.CHROME || '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
 ['--headless=new','--disable-background-networking','--remote-debugging-port=0','--user-data-dir='+profile,'about:blank'],{stdio:'ignore'});
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
async function run(){
 const portFile=path.join(profile,'DevToolsActivePort');
 for(let i=0;!fs.existsSync(portFile)&&i<100;i++)await sleep(100);
 const [port,endpoint]=fs.readFileSync(portFile,'utf8').trim().split('\n');
 const ws=new WebSocket('ws://127.0.0.1:'+port+endpoint);
 await new Promise((resolve,reject)=>{ws.on('open',resolve);ws.on('error',reject);});
 let id=0; const pending=new Map();
 ws.on('message',buf=>{const m=JSON.parse(buf);if(pending.has(m.id)){const [ok,fail]=pending.get(m.id);pending.delete(m.id);m.error?fail(Error(m.error.message)):ok(m.result);}});
 function call(method,params={},sessionId){return new Promise((r,j)=>{const i=++id;pending.set(i,[r,j]);ws.send(JSON.stringify({id:i,method,params,sessionId}));});}
 const dest=process.env.RESULT_DIR || path.join(__dirname,'results');fs.mkdirSync(dest,{recursive:true});const checks=[];
 try {
  for (const width of [375,1440]){
   const {targetId}=await call('Target.createTarget',{url:'about:blank'});
   const {sessionId}=await call('Target.attachToTarget',{targetId,flatten:true});
   const c=(m,p)=>call(m,p,sessionId);
   await c('Emulation.setDeviceMetricsOverride',{width,height:width===375?812:900,mobile:width===375,deviceScaleFactor:1});
   const read=async expression=>(await c('Runtime.evaluate',{expression,returnByValue:true})).result.value;
   for(const [name,route] of [['home','/'],['place','/places/detail/?id=175']]){
     await c('Page.navigate',{url:'http://localhost:31439'+route});
     let text; const selector=name==='place'?'section[aria-label="장소 조회 현황"]':'header span[title="현재 화면을 열어 둔 브라우저 수"]';
     for(let i=0;i<65;i++){await sleep(350);text=await read('document.querySelector('+JSON.stringify(selector)+')?.innerText');if(text)break;}
     if(!text)throw Error('Live data not visible on '+route+' width '+width);
     if(name==='place')await read('document.querySelector('+JSON.stringify(selector)+').scrollIntoView({block:"center"})');
     const screen=await c('Page.captureScreenshot',{format:'png'});
     fs.writeFileSync(path.join(dest,name+'-'+width+'.png'),Buffer.from(screen.data,'base64'));
     checks.push({name,width,scrollWidth:await read('document.documentElement.scrollWidth'),text});
     if(name==='place'){
       const current=()=>read('document.querySelector('+JSON.stringify(selector)+')?.innerText || ""');
       await c('Network.enable',{});
       const setOffline=offline=>c('Network.emulateNetworkConditions',{offline,latency:0,downloadThroughput:-1,uploadThroughput:-1});
       await setOffline(true);
       for(let i=0;i<50 && await current();i++)await sleep(100);
       if(await current())throw Error('Stale statistics after network loss');
       if(width===375 && process.env.RESTART_DIR){
         const dir=process.env.RESTART_DIR;
         fs.writeFileSync(path.join(dir,'browser-ready'),'');
         for(let i=0;i<600 && !fs.existsSync(path.join(dir,'server-up'));i++)await sleep(200);
         if(!fs.existsSync(path.join(dir,'server-up')))throw Error('Server restart deadline');
       }
       const start=Date.now();await setOffline(false);
       for(let i=0;i<100 && !(await current());i++)await sleep(150);
       if(!(await current()))throw Error('No statistics after reconnection');
       checks.push({name:'offline-online',width,recoveryMs:Date.now()-start});
       await c('Page.reload',{ignoreCache:true});
       for(let i=0;i<100;i++){await sleep(150);if(await current())break;}
       if(await current()!==text)throw Error('Unexpected count after reload');
       checks.push({name:'reload',width,unchanged:true});
     }
   }
   await call('Target.closeTarget',{targetId}); await sleep(1200);
  }
  fs.writeFileSync(path.join(dest,'browser.json'),JSON.stringify(checks,null,2));
 } finally {ws.close();}
}
run().catch(e=>{console.error(e.message);process.exitCode=1;}).finally(()=>chrome.kill());
