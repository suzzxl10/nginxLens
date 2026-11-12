// 从已启动的隔离无界面浏览器逐帧捕获，不启动可见浏览器。
const fs=require('fs')
const path=require('path')
const {pathToFileURL}=require('url')
;(async()=>{
 const tabs=await(await fetch('http://127.0.0.1:9335/json')).json()
 const target=tabs.find(tab=>tab.type==='page')
 if(!target)throw Error('No isolated browser page found')
 const socket=new WebSocket(target.webSocketDebuggerUrl)
 await new Promise(resolve=>socket.addEventListener('open',resolve,{once:true}))
 let nextId=0
 const pending=new Map(),errors=[]
 socket.onmessage=event=>{
  const message=JSON.parse(event.data)
  if(message.id){const job=pending.get(message.id);pending.delete(message.id);message.error?job.reject(message.error):job.resolve(message.result)}
  if(message.method==='Runtime.exceptionThrown')errors.push(message.params.exceptionDetails.text)
 }
 const call=(method,params={})=>new Promise((resolve,reject)=>{const id=++nextId;pending.set(id,{resolve,reject});socket.send(JSON.stringify({id,method,params}))})
 const evaluate=async expression=>{const result=await call('Runtime.evaluate',{expression,returnByValue:true,awaitPromise:true});if(result.exceptionDetails)throw Error(JSON.stringify(result.exceptionDetails));return result.result.value}
 await call('Runtime.enable')
 await call('Emulation.setDeviceMetricsOverride',{width:560,height:400,deviceScaleFactor:1,mobile:false})
 await call('Emulation.setEmulatedMedia',{features:[{name:'prefers-reduced-motion',value:'no-preference'}]})
 const root=path.join(process.env.TEMP,'nginxlens-orbit-gif')
 for(const name of ['01-orbit','02-saturn','03-gyroscope']){
  const folder=path.join(root,name);fs.mkdirSync(folder,{recursive:true})
  await call('Page.navigate',{url:pathToFileURL(path.join(__dirname,name+'.html')).href+'?capture=1'})
  await new Promise(resolve=>setTimeout(resolve,120))
  for(let frame=0;frame<90;frame++){
   const time=frame*6000/90
   await evaluate("(async()=>{document.getAnimations().forEach(a=>{a.pause();a.currentTime="+time+"});document.querySelector('.world').getBoundingClientRect();await new Promise(requestAnimationFrame)})()")
   const image=await call('Page.captureScreenshot',{format:'png',captureBeyondViewport:false})
   fs.writeFileSync(path.join(folder,String(frame).padStart(3,'0')+'.png'),Buffer.from(image.data,'base64'))
   if(frame%30===29)process.stdout.write(name+': '+(frame+1)+'/90 frames\n')
  }
 }
 if(errors.length)throw Error(JSON.stringify(errors))
 socket.close()
 console.log('Captured all three loops without script errors.')
})().catch(error=>{console.error(error);process.exit(1)})
