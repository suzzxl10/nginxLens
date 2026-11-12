const fs=require('fs')
const dir=__dirname
const mark='<svg viewBox="0 0 64 64" fill="none" aria-hidden="true"><path d="M13 47V24a9 9 0 0 1 9-9h24M51 17v23a9 9 0 0 1-9 9H18" stroke="currentColor" stroke-width="3.5" stroke-linecap="round"/><path d="m21 40 10-11 7 5 11-14" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/></svg>'
const variants=[
 {id:'01-orbit',title:'经典环轨',description:'三条细环与流动光点，轻盈、清晰。',html:'<div class="world classic"><div class="ring ring-a"><i></i></div><div class="ring ring-b"><i></i></div><div class="ring ring-c"><i></i></div><div class="counter"><div class="sphere">'+mark+'</div></div></div>'},
 {id:'02-saturn',title:'光环星核',description:'更大的球核与单条明亮星环，舒展、稳重。',html:'<div class="world saturn"><div class="saturn-ring"><i></i><b></b></div><div class="counter"><div class="sphere">'+mark+'</div></div></div>'},
 {id:'03-gyroscope',title:'双环陀螺',description:'两条有厚度的环体交错旋转，立体感更强。',html:'<div class="world gyro"><div class="gimbal gimbal-a"><i></i></div><div class="gimbal gimbal-b"><i></i></div><div class="counter"><div class="sphere">'+mark+'</div></div></div>'}
]
const css=`
*{box-sizing:border-box}html,body{margin:0;width:100%;height:100%;overflow:hidden;background:#0c1e36}
.stage{width:560px;height:400px;position:relative;perspective:1050px;overflow:hidden}
.world{position:absolute;left:100px;top:30px;width:360px;height:320px;transform-style:preserve-3d}
.shadow{position:absolute;width:210px;height:20px;left:175px;bottom:32px;border-radius:50%;background:#07162a}
.ring,.saturn-ring,.gimbal{position:absolute;left:35px;top:15px;width:290px;height:290px;border-radius:50%;transform-style:preserve-3d}
.ring{border:2px solid #3bc6a2}
.ring i,.saturn-ring i,.gimbal i{position:absolute;left:50%;top:-6px;width:11px;height:11px;border-radius:50%;background:#93ffda;box-shadow:0 0 0 4px #4ce8ad18}
.ring-b i,.gimbal-b i{background:#8bd4ff}
.classic{transform:rotateX(62deg) rotateZ(-25deg);animation:camera 6s ease-in-out infinite}
.ring-a{animation:around-a 6s linear infinite}
.ring-b{border-color:#419cce;transform:rotateY(56deg);animation:around-b 6s linear infinite reverse}
.ring-c{border-color:#25706f;transform:rotateX(52deg);animation:around-c 6s linear infinite}
.counter{position:absolute;left:125px;top:105px;width:110px;height:110px;transform-style:preserve-3d;transform:rotateZ(25deg) rotateX(-62deg) translateZ(12px)}
.sphere{position:absolute;inset:0;display:grid;place-items:center;border-radius:50%;background:radial-gradient(circle at 30% 25%,#b9ffe5 0%,#37dba7 23%,#06836c 60%,#043947 100%);box-shadow:inset -6px -7px 13px #032c3b55;color:#e6fff5}
.sphere svg{width:66px;height:66px}
.saturn{transform:rotateX(64deg) rotateZ(-20deg);animation:saturn-camera 6s ease-in-out infinite}
.saturn-ring{border:7px solid #27c69d;box-shadow:0 0 0 1px #7deccd,inset 0 0 0 1px #7deccd;animation:saturn-turn 6s linear infinite}
.saturn-ring:before{content:'';position:absolute;inset:-17px;border:1px solid #285f72;border-radius:50%}
.saturn-ring i{width:13px;height:13px;top:-10px;background:#c4ffeb}
.saturn-ring b{position:absolute;right:50%;bottom:-8px;width:9px;height:9px;background:#4aa9e7;border-radius:50%}
.saturn .counter{left:112px;top:92px;width:136px;height:136px;transform:rotateZ(20deg) rotateX(-64deg) translateZ(8px)}
.saturn .sphere{background:radial-gradient(circle at 30% 25%,#b4ffe7,#30cda6 25%,#0a7880 62%,#06344f 100%)}
.saturn .sphere svg{width:78px;height:78px}
.gyro{transform:rotateX(45deg) rotateZ(-20deg);animation:gyro-camera 6s ease-in-out infinite}
.gimbal{left:45px;top:25px;width:270px;height:270px;border:7px solid #55e4bd;box-shadow:0 0 0 1px #c0ffea,inset 0 0 0 1px #1d826e}
.gimbal-a{animation:gimbal-a 6s linear infinite}
.gimbal-b{left:62px;top:42px;width:236px;height:236px;border:5px solid #4eafd9;box-shadow:0 0 0 1px #9fdfff,inset 0 0 0 1px #23688c;animation:gimbal-b 6s linear infinite}
.gyro .counter{left:138px;top:118px;width:84px;height:84px;transform:rotateZ(20deg) rotateX(-45deg) translateZ(20px)}
.gyro .sphere svg{width:54px;height:54px}
@keyframes camera{0%,100%{transform:translateY(0) rotateX(62deg) rotateZ(-25deg)}50%{transform:translateY(-7px) rotateX(66deg) rotateZ(-21deg)}}
@keyframes around-a{to{transform:rotateZ(360deg)}}
@keyframes around-b{to{transform:rotateY(56deg) rotateZ(360deg)}}
@keyframes around-c{to{transform:rotateX(52deg) rotateZ(360deg)}}
@keyframes saturn-camera{0%,100%{transform:translateY(0) rotateX(64deg) rotateZ(-20deg)}50%{transform:translateY(-9px) rotateX(57deg) rotateZ(-15deg)}}
@keyframes saturn-turn{to{transform:rotateZ(360deg)}}
@keyframes gyro-camera{0%,100%{transform:translateY(0) rotateX(45deg) rotateZ(-20deg)}50%{transform:translateY(-7px) rotateX(49deg) rotateZ(-16deg)}}
@keyframes gimbal-a{from{transform:rotateY(35deg) rotateZ(0)}to{transform:rotateY(395deg) rotateZ(360deg)}}
@keyframes gimbal-b{from{transform:rotateX(65deg) rotateZ(0)}to{transform:rotateX(425deg) rotateZ(-360deg)}}
@media(prefers-reduced-motion:reduce){*{animation:none!important}}
`
for(const v of variants){
 fs.writeFileSync(dir+'/'+v.id+'.html','<!doctype html><html lang="zh-CN"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>'+v.title+' · 动效预览</title><style>'+css+'</style><body><div class="stage" aria-label="'+v.title+'"><div class="shadow"></div>'+v.html+'</div></body></html>')
}
fs.writeFileSync(dir+'/index.html',`<!doctype html><html lang="zh-CN"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>登录轨道 · GIF 对比</title><style>*{box-sizing:border-box}body{margin:0;padding:40px 5vw;background:#f5f8f7;color:#183a41;font:14px/1.8 "Aptos","Microsoft YaHei",sans-serif}h1{font-size:30px;font-weight:500}p{color:#60776e}.grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:20px;margin:30px 0}.option{background:#fff;border:1px solid #dbe7e2;border-radius:12px;overflow:hidden}.option img{display:block;width:100%;height:auto;background:#0c1e36}.copy{padding:20px}h2{font-size:20px;font-weight:500;margin:0 0 8px}a{color:#087b65}.copy p{margin:0 0 12px}@media(max-width:900px){.grid{grid-template-columns:1fr}body{padding:28px 20px}}</style><h1>三个轨道动效，直接对比。</h1><p>均为自动循环 GIF，使用同一背景和配色。先选择运动与形体，再应用到登录页；手机端仍不使用 3D。</p><div class="grid">${variants.map((v,i)=>'<article class="option"><img src="./'+v.id+'.gif" alt="'+v.title+'自动循环动画"><div class="copy"><h2>'+String.fromCharCode(65+i)+' · '+v.title+'</h2><p>'+v.description+'</p><a href="./'+v.id+'.gif">查看 GIF</a> · <a href="./'+v.id+'.html">查看实时效果</a></div></article>').join('')}</div><p>当前主登录方案保持不变。GIF 为真实 CSS 3D 帧导出，无需鼠标操作。</p></html>`)
fs.writeFileSync(dir+'/README.md','# 登录轨道 GIF 对比\n\n打开 [对比页](index.html)，或直接查看 A [经典环轨](01-orbit.gif)、B [光环星核](02-saturn.gif)、C [双环陀螺](03-gyroscope.gif)。三版沿用相同背景与配色，区别在形体和自动运动。\n\n每版提供独立 HTML 与 6 秒循环 GIF，560×400px、15fps。GIF 从无界面浏览器的真实 CSS 3D 逐帧导出；不代表真实采集数据。主登录方案未替换，手机端保持无 3D。\n\n修改 generate.cjs 可重建 HTML；GIF 需要用无界面浏览器重新捕获并编码，不会自动刷新。\n')
console.log('Created three motion studies and comparison page.')
