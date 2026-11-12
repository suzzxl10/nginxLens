const fs = require('fs')
const path = require('path')
const mainPath = 'doc/pulse-prototype/login.html'
const source = fs.readFileSync(mainPath, 'utf8')
if(source.includes('observatory-float'))throw Error('The main login now uses the selected observatory. This archived exploration must not overwrite it.')
const archivePath = 'doc/sketches/002-login-layered/index.html'
fs.mkdirSync(path.dirname(archivePath), { recursive: true })
if (!fs.existsSync(archivePath)) fs.writeFileSync(archivePath, source)
// 此脚本只重建本轮探索，正式登录原型的后续修改不从快照自动覆盖。
const original = fs.readFileSync(archivePath, 'utf8').replaceAll('../../pulse-prototype/index.html','./index.html')
fs.writeFileSync(archivePath,original.replaceAll('href="./index.html"','href="../../pulse-prototype/index.html"').replaceAll("location.assign('./index.html#overview')","location.assign('../../pulse-prototype/index.html#overview')"))
const mark = '<path d="M13 47V24a9 9 0 0 1 9-9h24M51 17v23a9 9 0 0 1-9 9H18" fill="none" stroke="currentColor" stroke-width="3.5" stroke-linecap="round"/><path d="m21 40 10-11 7 5 11-14" fill="none" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>'
const graph = '<path d="M14 48h36M14 36h36M14 24h36" fill="none" stroke="currentColor" opacity=".2"/><path d="M14 44 23 38 31 41 39 27 49 18" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/><circle cx="49" cy="18" r="3" fill="currentColor"/>'
const common = `
.brand-copy{padding-top:40px}
.scene-3d{width:100%;height:320px;position:relative;perspective:1100px;margin:20px 0 10px;pointer-events:none}
.scene-world{--scene-scale:1;position:absolute;left:50%;top:0;width:360px;height:300px;margin-left:-180px;transform-style:preserve-3d}
.scene-3d:after{content:'';position:absolute;left:50%;bottom:18px;width:210px;height:25px;margin-left:-105px;background:#061425;border-radius:50%}
.scene-3d.motion-paused,.scene-3d.motion-paused *{animation-play-state:paused!important}
.scene-controls{text-align:center;margin-top:0}
.motion-toggle{min-height:36px;padding:6px 13px;background:transparent;border:1px solid #31556d;border-radius:7px;color:#b5ddd4;font-size:11px}
.motion-toggle:hover{background:#163a50}.motion-toggle:disabled{opacity:.65;cursor:default}
@media(min-width:761px) and (max-width:1050px){.scene-world{--scene-scale:.8}.scene-3d{height:270px}.brand-copy{padding-top:30px}}
@media(prefers-reduced-motion:reduce){.scene-world{--scene-x:0deg!important;--scene-y:0deg!important}}
@supports not (transform-style:preserve-3d){.scene-3d{display:none}}
`
const motion = `<script>
(function(){
 // 动效独立于登录表单，自动播放并支持暂停、后台暂停与减少动态效果。
 const scene=document.querySelector('.scene-3d'),controls=document.createElement('div'),button=document.createElement('button');
 controls.className='scene-controls';button.type='button';button.className='motion-toggle';controls.appendChild(button);scene.after(controls);
 const reduce=matchMedia('(prefers-reduced-motion:reduce)');let paused=false;
 try{paused=localStorage.getItem('nginxlens-ux-login-motion')==='paused'}catch{}
 function update(){
  scene.classList.toggle('motion-paused',paused||reduce.matches||document.hidden);
  const en=document.documentElement.lang==='en';
  button.textContent=reduce.matches?(en?'Motion is reduced':'已减少动态效果'):paused?(en?'Resume animation':'继续动效'):(en?'Pause animation':'暂停动效');
  button.setAttribute('aria-pressed',String(paused));button.disabled=reduce.matches;
  document.querySelectorAll('[data-variant-zh]').forEach(el=>el.textContent=el.getAttribute(en?'data-variant-en':'data-variant-zh'));
 }
 button.onclick=()=>{paused=!paused;try{localStorage.setItem('nginxlens-ux-login-motion',paused?'paused':'auto')}catch{}update()};
 reduce.addEventListener('change',update);document.addEventListener('visibilitychange',update);new MutationObserver(update).observe(document.documentElement,{attributes:true,attributeFilter:['lang']});update();
})();
</script>`
const variants = [
 {
  id:'002-login-cube', title:'数据立方体', stance:'单个实心立方体作为品牌主体，用真实的六面结构和缓慢旋转表达数据引擎。',
  strength:'形体集中、立体感明确，更适合当前鲜明而克制的登录页。', weakness:'持续旋转会展示不同面，需要控制节奏并保留暂停。',
  html:'<div class="scene-3d" aria-hidden="true"><div class="scene-world"><div class="cube-spin">'+['front','right','back','left','top','bottom'].map((side,i)=>'<div class="cube-face cube-face--'+side+'"><svg viewBox="0 0 64 64" aria-hidden="true">'+(i%2===0?mark:graph)+'</svg></div>').join('')+'</div></div></div>',
  css:`
  .scene-world{transform:scale(var(--scene-scale)) rotateX(-23deg) rotateZ(-9deg);animation:cube-bob 8s ease-in-out infinite}
  .cube-spin{position:absolute;left:100px;top:65px;width:160px;height:160px;transform-style:preserve-3d;transform:rotateY(28deg);animation:cube-turn 28s linear infinite}
  .cube-face{position:absolute;inset:0;display:grid;place-items:center;border:1.5px solid #56eac0;border-radius:2px;backface-visibility:hidden;color:#c1ffe7;background:#087b69}
  .cube-face svg{width:104px;height:104px}
  .cube-face--front{transform:translateZ(80px);background:#087b69}
  .cube-face--right{transform:rotateY(90deg) translateZ(80px);background:#104a6c;border-color:#64b5df;color:#a6dcff}
  .cube-face--back{transform:rotateY(180deg) translateZ(80px);background:#0a5363}
  .cube-face--left{transform:rotateY(-90deg) translateZ(80px);background:#07675c}
  .cube-face--top{transform:rotateX(90deg) translateZ(80px);background:#43dfb0;color:#07584e;border-color:#a6ffe1}
  .cube-face--bottom{transform:rotateX(-90deg) translateZ(80px);background:#082d40;color:#83c9cc}
  @keyframes cube-turn{from{transform:rotateY(28deg)}to{transform:rotateY(388deg)}}
  @keyframes cube-bob{0%,100%{transform:translateY(0) scale(var(--scene-scale)) rotateX(calc(-23deg + var(--scene-x,0deg))) rotateZ(-9deg) rotateY(var(--scene-y,0deg))}50%{transform:translateY(-12px) scale(var(--scene-scale)) rotateX(calc(-19deg + var(--scene-x,0deg))) rotateZ(-6deg) rotateY(var(--scene-y,0deg))}}
  `
 },
 {
  id:'002-login-orbit', title:'轨道数据核心', stance:'中心球体与不同倾角的环轨构成开放轮廓，轨道上的光点自动运行。',
  strength:'更轻盈，具有科技感，与原叠层面板的构图区别明显。', weakness:'更偏抽象品牌表达，立体结构没有实心立方体直接。',
  html:'<div class="scene-3d" aria-hidden="true"><div class="scene-world"><div class="orbit-ring orbit-ring--a"><i></i></div><div class="orbit-ring orbit-ring--b"><i></i></div><div class="orbit-ring orbit-ring--c"><i></i></div><div class="orbit-counter"><div class="orbit-core"><svg viewBox="0 0 64 64" aria-hidden="true">'+mark+'</svg></div></div></div></div>',
  css:`
  .scene-world{transform:scale(var(--scene-scale)) rotateX(62deg) rotateZ(-25deg);animation:orbit-camera 12s ease-in-out infinite}
  .orbit-ring{position:absolute;left:45px;top:15px;width:270px;height:270px;border:1.5px solid #277c82;border-radius:50%;transform-style:preserve-3d}
  .orbit-ring i{position:absolute;left:50%;top:-6px;width:11px;height:11px;border-radius:50%;background:#72f5c8;box-shadow:0 0 0 5px #63dbb318}
  .orbit-ring--a{border-color:#4dcbac;transform:rotateZ(0);animation:orbit-a 16s linear infinite}
  .orbit-ring--b{border-color:#468bb8;transform:rotateY(56deg);animation:orbit-b 21s linear infinite reverse}
  .orbit-ring--b i{background:#7ac9ff}
  .orbit-ring--c{border-color:#286f73;transform:rotateX(52deg);animation:orbit-c 25s linear infinite}
  .orbit-counter{position:absolute;left:128px;top:98px;width:104px;height:104px;transform-style:preserve-3d;transform:rotateZ(25deg) rotateX(-62deg) translateZ(12px)}
  .orbit-core{position:absolute;inset:0;display:grid;place-items:center;border-radius:50%;background:radial-gradient(circle at 30% 25%,#9dffe1 0%,#25c69a 25%,#087b69 62%,#063d46 100%);box-shadow:inset -5px -6px 12px #032f3e55;color:#d9fff0}
  .orbit-core svg{width:66px;height:66px}
  @keyframes orbit-a{to{transform:rotateZ(360deg)}}
  @keyframes orbit-b{to{transform:rotateY(56deg) rotateZ(360deg)}}
  @keyframes orbit-c{to{transform:rotateX(52deg) rotateZ(360deg)}}
  @keyframes orbit-camera{0%,100%{transform:translateY(0) scale(var(--scene-scale)) rotateX(calc(62deg + var(--scene-x,0deg))) rotateZ(-25deg) rotateY(var(--scene-y,0deg))}50%{transform:translateY(-8px) scale(var(--scene-scale)) rotateX(calc(66deg + var(--scene-x,0deg))) rotateZ(-21deg) rotateY(var(--scene-y,0deg))}}
  `
 }
]
function build(v){
 let html=original
 const start=html.indexOf('.brand-copy{padding-top:44px}')
 const end=html.indexOf('</style>',start)
 if(start<0||end<0)throw Error('Scene CSS marker missing')
 html=html.slice(0,start)+common+v.css.trim()+'\n'+html.slice(end)
 html=html.replace(/<div class="scene-3d" aria-hidden="true">[\s\S]*?\n   <\/div>/,v.html)
 html=html.replace(/<script>[\s\S]*?<\/script>/g,m=>m.includes("const scene=document.querySelector('.scene-3d'),controls")?motion:m)
 return html
}
for(const v of variants){
 const dir='doc/sketches/'+v.id;fs.mkdirSync(dir,{recursive:true})
 let html=build(v).replaceAll('href="./index.html"','href="../../pulse-prototype/index.html"').replaceAll("location.assign('./index.html#overview')","location.assign('../../pulse-prototype/index.html#overview')")
 html=html.replace('</body>','<style>.variant-info{position:fixed;right:18px;bottom:16px;padding:8px 12px;border:1px solid #dce7e2;border-radius:7px;background:#fff;color:#52647b;font-size:11px;z-index:5}.variant-info a{margin-left:10px;color:#00796f}@media(max-width:760px){.variant-info{position:static;text-align:center;border:0}}</style><div class="variant-info"><span data-variant-zh="'+v.title+'" data-variant-en="'+(v.id.includes('cube')?'Data cube':'Orbital core')+'">'+v.title+'</span><a href="../login-3d.html" data-variant-zh="对比方案" data-variant-en="Compare">对比方案</a></div><script>document.querySelectorAll("[data-variant-zh]").forEach(el=>el.textContent=el.getAttribute(document.documentElement.lang==="en"?"data-variant-en":"data-variant-zh"))</script></body>')
 fs.writeFileSync(dir+'/index.html',html)
 fs.writeFileSync(dir+'/README.md','# '+v.title+'\n\n'+v.stance+'\n\n## 设计选择\n\n保留已选登录表单、墨蓝与翠青，以及中英文、自动动画、暂停、减少动态效果和手机简化。构图仅改变品牌主体，不改变认证。\n\n## 取舍\n\n优势：'+v.strength+'\n\n取舍：'+v.weakness+'\n\n完整自包含 HTML，可直接打开；所有登录操作仍为模拟。\n')
}
fs.writeFileSync(mainPath,build(variants.find(v=>v.id==='002-login-orbit')))
fs.writeFileSync('doc/sketches/002-login-layered/README.md','# 上一版叠层面板\n\n替换前的登录原型快照，仅用于比较。开发和后续修改以 doc/pulse-prototype/login.html 为准。\n')
fs.writeFileSync('doc/sketches/login-3d.html',`<!doctype html><html lang="zh-CN"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>流镜登录 · 3D 方向对比</title><style>*{box-sizing:border-box}body{margin:0;padding:50px 6vw;background:#f3f7f5;color:#163c3d;font:14px/1.8 "Aptos","Microsoft YaHei",sans-serif}h1{font-size:32px;font-weight:500}p{color:#60796f}.choices{display:grid;grid-template-columns:1fr 1fr;gap:24px;margin:30px 0}.choice{color:inherit;text-decoration:none;background:#fff;border:1px solid #dce7e2;border-radius:12px;overflow:hidden}.choice:hover{border-color:#4fbaa1}.choice img{width:100%;display:block;aspect-ratio:1.4;object-fit:cover;object-position:top}.copy{padding:24px}.copy h2{font-size:22px;font-weight:500;margin:0}.tag{font-size:11px;color:#087b65}a{color:#087b65}a:focus-visible{outline:2px solid #087b65;outline-offset:4px}@media(max-width:760px){body{padding:28px 20px}.choices{grid-template-columns:1fr}h1{font-size:27px}}</style><h1>登录页，换一个 3D 主体。</h1><p>表单和配色保持一致，对比形体、运动和视觉重心。主原型当前采用推荐的立方体。</p><div class="choices">${variants.map((v,i)=>'<a class="choice" href="./'+v.id+'/index.html"><img src="./'+v.id+'/preview.png" alt="'+v.title+'登录页预览"><div class="copy"><span class="tag">'+(i===0?'推荐方向':'另一种方向')+'</span><h2>'+v.title+'</h2><p>'+v.stance+'</p><p>'+v.strength+'</p></div></a>').join('')}</div><p><a href="../pulse-prototype/login.html">查看当前登录主原型</a> · <a href="./002-login-layered/index.html">上一版叠层面板</a></p></html>`)
const board=fs.readFileSync('doc/sketches/login-3d.html','utf8').replace('主原型当前采用推荐的立方体。','主原型已选定轨道数据核心，手机端不展示 3D。').replace('<span class="tag">推荐方向</span>','<span class="tag">备选方案</span>').replace('<span class="tag">另一种方向</span>','<span class="tag">已选定</span>')
fs.writeFileSync('doc/sketches/login-3d.html',board)
console.log('Main login uses the selected orbital core; mobile keeps the form only.')
