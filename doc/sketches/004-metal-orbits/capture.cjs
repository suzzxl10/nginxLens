// 只连接隔离无界面浏览器，按确定时间捕获材质帧。
const fs=require('fs'),path=require('path'),{pathToFileURL}=require('url')
;(async()=>{
 const tabs=await(await fetch('http://127.0.0.1:9335/json')).json()
 const socket=new WebSocket(tabs.find(tab=>tab.type==='page').webSocketDebuggerUrl)
 await new Promise(resolve=>socket.addEventListener('open',resolve,{once:true}))
 let id=0;const pending=new Map(),errors=[]
 socket.onmessage=event=>{const m=JSON.parse(event.data);if(m.id){const p=pending.get(m.id);pending.delete(m.id);m.error?p.reject(m.error):p.resolve(m.result)}if(m.method==='Runtime.exceptionThrown')errors.push(m.params.exceptionDetails.text)}
 const call=(method,params={})=>new Promise((resolve,reject)=>{const n=++id;pending.set(n,{resolve,reject});socket.send(JSON.stringify({id:n,method,params}))})
 const run=async expression=>{const r=await call('Runtime.evaluate',{expression,returnByValue:true});if(r.exceptionDetails)throw Error(JSON.stringify(r.exceptionDetails));return r.result.value}
 await call('Runtime.enable');await call('Emulation.setDeviceMetricsOverride',{width:560,height:400,deviceScaleFactor:1,mobile:false})
 const names=['01-titanium','02-black-titanium','03-silver-links']
 for(let variant=0;variant<names.length;variant++){
  const name=names[variant],folder=path.join(process.env.TEMP,'nginxlens-metal-gif',name)
  fs.mkdirSync(folder,{recursive:true})
  await call('Page.navigate',{url:pathToFileURL(path.join(__dirname,'render.html')).href+'?variant='+variant})
  await new Promise(resolve=>setTimeout(resolve,180))
  if(!await run('!!window.renderReady'))throw Error('Renderer did not initialize')
  for(let frame=0;frame<72;frame++){
   await run('window.renderFrame('+(frame*6/72)+')')
   const shot=await call('Page.captureScreenshot',{format:'png',captureBeyondViewport:false})
   fs.writeFileSync(path.join(folder,String(frame).padStart(3,'0')+'.png'),Buffer.from(shot.data,'base64'))
   if(frame%24===23)console.log(name+': '+(frame+1)+'/72')
  }
 }
 if(errors.length)throw Error(JSON.stringify(errors))
 socket.close();console.log('Metal render capture completed.')
})().catch(error=>{console.error(error);process.exit(1)})
