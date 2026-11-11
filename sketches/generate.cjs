const fs = require('fs')
const path = require('path')
const source = fs.readFileSync('docs/pulse-prototype/index.html', 'utf8')
const common = `
/* 设计探索：保留已有原型流程与演示数据。 */
.metric-spark{display:none!important}
.overlay,.intake-overlay,.wizard-overlay,.server-detail{backdrop-filter:none}
.sketch-label{position:fixed;right:20px;bottom:16px;z-index:600;display:flex;gap:12px;align-items:center;padding:9px 13px;background:#fff;color:#51626b;border:1px solid #dfe5e8;border-radius:8px;box-shadow:0 4px 18px #12263010;font-size:11px}
.sketch-label a{color:#087f80;text-decoration:none}
@media(max-width:600px){.sketch-label{position:static;border:0;border-radius:0;justify-content:center;font-size:10px}}
`
const variants = [
  {
    dir: '001-framework-calm', title: '稳重工作台', reference: 'IBM 的网格纪律与现有框架',
    stance: '延续侧栏工作台，让指标成为一条整体信息带，减少分散卡片。',
    strength: '与已有框架衔接自然，管理与分析切换成本低。', weakness: '视觉探索幅度较小。',
    css: `
    .content{max-width:1520px;padding:42px 42px 50px}
    #overview .stats{gap:0;background:#fff;border:1px solid #e0e8eb;border-radius:12px;overflow:hidden}
    #overview .stats .card{border:0;border-right:1px solid #e7edef;border-radius:0;box-shadow:none;background:transparent;min-height:150px;padding:26px}
    #overview .stats .card:last-child{border-right:0}
    #overview .stats .card:first-child{background:#fff;border:0;border-right:1px solid #e7edef}
    #overview .stats .card:first-child .value{color:#1c3b48}
    #overview .stats .card:first-child .sub{color:#738892}
    #overview .stats .card:first-child .tiny{color:#358c73}
    #overview .stats .value{font-size:33px;font-weight:500}
    #overview .grid{grid-template-columns:minmax(0,2fr) minmax(270px,1fr);gap:20px}
    #overview .chart{height:260px}
    #overview .card{box-shadow:none;border-radius:10px}
    .nav.active:before{display:none}
    @media(max-width:850px){#overview .grid{grid-template-columns:1fr}#overview .stats .card:nth-child(2){border-right:0}#overview .stats .card:nth-child(-n+2){border-bottom:1px solid #e7edef}}
    @media(max-width:600px){.content{padding:28px 18px}#overview .stats .card{padding:20px;min-height:132px}#overview .stats .value{font-size:27px}}
    `
  },
  {
    dir: '001-open-analysis', title: '舒展分析台', reference: 'Vercel 的克制留白与细线结构',
    stance: '以趋势为中心的开放画布，左侧窄导航、无卡片指标及底部横向路径排行。',
    strength: '空间舒展，主趋势突出，符合大气、清晰的目标。', weakness: '侧栏收窄后更依赖图标识别；需评估与现有框架布局的衔接。',
    css: `
    body{background:#fff}
    .app>aside{width:76px;background:#f8faf9;border-right:1px solid #e7edea;padding:28px 12px}
    .brand{padding:0;justify-content:center}.brand-text,aside>.label,.nav b,.sidefoot{display:none}
    #navigation{margin-top:28px}.nav{text-align:center;padding:12px 8px;margin:6px 0;color:#657b74}
    .nav span{width:auto;color:#778d85}.nav:hover{background:#edf3ef;color:#214637}.nav.active{background:#e3eee7;color:#23583d}.nav.active span{color:#23583d}.nav.active:before{display:none}
    #navigation .label{height:1px;padding:0;margin:24px 5px;background:#e0e8e3;font-size:0}
    .system-group>summary{font-size:0;justify-content:center;padding:12px 8px}
    .system-group>summary .ux-icon{color:#778d85}.system-group>summary .ux-chevron{display:none}
    .system-subgroup{margin:0;border:0}.system-subgroup>summary{font-size:0;padding:12px 8px;justify-content:center}.system-subgroup>summary .ux-chevron{display:none}
    .system-subgroup .nav{padding:10px 8px}.system-subgroup .nav span{display:inline-block}
    main>header{height:70px;border-bottom:1px solid #eef1ef;padding:0 56px}
    .content{max-width:1440px;padding:48px 56px 56px}
    #overview .heading h1{font-size:36px;font-weight:500;letter-spacing:-1.2px}
    #overview .eyebrow{display:none}
    #overview .notice{border:0;background:#f6f9f6;border-radius:6px;margin:24px 0 6px}
    #overview .stats{gap:0;border-bottom:1px solid #e6ece8;margin:0 0 28px}
    #overview .stats .card,#overview .stats .card:first-child{background:transparent;border:0;border-radius:0;box-shadow:none;padding:27px 16px 27px 0;min-height:153px}
    #overview .stats .card:first-child .value{color:#1c352b}#overview .stats .card:first-child .sub{color:#738892}#overview .stats .card:first-child .tiny{color:#358c73}
    #overview .stats .value{font-size:38px;font-weight:400;letter-spacing:-1.5px}
    #overview .grid{grid-template-columns:1fr;margin:0;gap:30px}
    #overview .grid>.card{border:0;padding:0;border-radius:0;box-shadow:none}
    #overview .chart{height:290px;margin-top:30px}
    #overview .grid>.card:nth-child(2){display:grid;grid-template-columns:repeat(4,1fr);column-gap:28px;border-top:1px solid #e6ece8;padding-top:26px}
    #overview .grid>.card:nth-child(2) .cardhead{grid-column:1/-1;margin-bottom:8px}
    #overview .grid>.card:nth-child(2) .row{display:flex;align-items:flex-start;flex-direction:column;gap:8px;border:0;font-size:12px;padding:14px 0}
    #overview .grid>.card:nth-child(2) .row b{font-size:24px;font-weight:400}
    #overview>.card.section{border:0;border-top:1px solid #e6ece8;border-radius:0;box-shadow:none;padding:26px 0 0}
    #overview .collection-summary{margin-top:25px}
    @media(max-width:1150px){.content{padding:34px 34px 50px}main>header{padding:0 34px}}
    @media(max-width:850px){#overview .stats .card{min-height:130px}#overview .stats .value{font-size:30px}#overview .grid>.card:nth-child(2){grid-template-columns:repeat(2,1fr)}}
    @media(max-width:600px){.app>aside{width:232px;background:#f5f8f5;padding:24px 16px}.app>aside .brand-text{color:#284a3a}.app>aside .system-group>summary{font-size:13px}.content{padding:28px 20px}.app>aside .nav b{color:#4b6357}main>header{padding:0 20px}#overview .heading h1{font-size:29px}#overview .stats .card{padding:20px 6px 20px 0}#overview .chart{height:190px}}
    `
  },
  {
    dir: '001-night-monitor', title: '深色监控台', reference: 'Linear 的明度层级与紧凑操作布局',
    stance: '常驻深色监控画面，关键趋势占主视野，采集状态固定在右侧。',
    strength: '信息集中，适合长时间监控和快速排查。', weakness: '较严肃，明暗适配需要额外维护。',
    css: `
    body{background:#0f1317;color:#d9e2e7}
    .app>aside{width:208px;background:#10171d;border-right:1px solid #26323b}
    main>header{height:58px;background:#10171d;border-color:#26323b;color:#cbd7dc}
    main>header .badge{background:#19332c;color:#9ccbb7}
    .content{max-width:1660px;padding:30px 30px 50px}
    #overview .heading{min-height:50px;margin-bottom:18px}#overview .heading h1{color:#e1e9ed;font-size:27px;font-weight:500}
    #overview .heading p{color:#7f929c}#overview .eyebrow{display:none}
    #overview .controls select,#overview .controls button{background:#171f26;color:#becbd1;border-color:#33404b}
    #overview .controls .selected{background:#24443f;color:#b8e9d6;border-color:#35645a}
    #overview .notice{background:#182a27;border-color:#28453c;color:#9abdad}
    #overview .notice .link{color:#8fcab6}
    #overview{display:grid;grid-template-columns:minmax(0,1fr) 285px;gap:18px}
    #overview>.heading,#overview>.notice,#overview>.stats{grid-column:1/-1}
    #overview>.notice{margin:0}
    #overview .stats{gap:0;border:1px solid #2a353f;background:#151c23;border-radius:8px}
    #overview .stats .card,#overview .stats .card:first-child{background:transparent;border:0;border-right:1px solid #2a353f;min-height:128px;border-radius:0;box-shadow:none;padding:20px 24px}
    #overview .stats .card:last-child{border-right:0}
    #overview .stats .value,#overview .stats .card:first-child .value{color:#e2eceb;font-size:31px}
    #overview .stats .sub,#overview .stats .card:first-child .sub{color:#94a6b0}
    #overview .stats .tiny{color:#7c9a92}
    #overview .grid{grid-column:1;grid-row:4;grid-template-columns:1fr;gap:18px;margin:0}
    #overview .card{background:#151c23;border-color:#2a353f;border-radius:8px;box-shadow:none}
    #overview .card h2{color:#d6e4e7}#overview .sub{color:#8196a1}
    #overview .chart{height:285px}
    #overview .chart path[stroke="#edf1ed"]{stroke:#2b3942}
    #overview .row{border-color:#28343d;color:#93aab4}#overview .row b{color:#d8e4e9}
    #overview>.card.section{grid-column:2;grid-row:4;margin:0}
    #overview .collection-summary{grid-template-columns:1fr;gap:35px;margin-top:34px}
    #overview .collection-summary b{color:#c6dbd5;font-size:14px}
    #overview .collection-summary small{color:#7f969e;line-height:1.7}
    #overview .collection-summary>div{padding-left:0;padding-top:32px}
    #overview .collection-summary .ux-icon{top:0}
    #overview .grid>.card:nth-child(2){padding:20px 25px}
    #overview .grid>.card:nth-child(2) .row{padding:12px 0}
    .demo{color:#637681}
    .page:not(#overview){background:#f4f7f8;color:#1d3541;padding:24px;border-radius:12px}
    .sketch-label{background:#1b252d;color:#acbdc6;border-color:#36464f}.sketch-label a{color:#a0d8c6}
    @media(max-width:1150px){#overview{grid-template-columns:1fr}#overview .grid{grid-column:1;grid-row:auto}#overview>.card.section{grid-column:1;grid-row:auto}#overview .collection-summary{grid-template-columns:repeat(3,1fr)}}
    @media(max-width:850px){.app>aside{width:72px}#overview .stats .card:nth-child(2){border-right:0}#overview .stats .card:nth-child(-n+2){border-bottom:1px solid #2a353f}}
    @media(max-width:600px){.app>aside{width:232px}.content{padding:25px 18px}#overview .collection-summary{grid-template-columns:1fr}#overview .stats .card{padding:18px}#overview .chart{height:190px}.page:not(#overview){padding:14px}}
    `
  }
]
for (const v of variants) {
  const dir=path.join('sketches',v.dir)
  fs.mkdirSync(dir,{recursive:true})
  const artifact=source.replace('</body></html>', '<style>'+common+v.css+'</style><div class="sketch-label"><span>设计方向 · '+v.title+'</span><a href="../index.html">对比方案</a></div><script>document.querySelectorAll("[data-page]").forEach(b=>b.title=b.getAttribute("aria-label")||b.textContent.trim())</script></body></html>')
  fs.writeFileSync(path.join(dir,'index.html'),artifact)
  fs.writeFileSync(path.join(dir,'README.md'),'# '+v.title+'\n\n'+v.stance+'\n\n参考：'+v.reference+'。仅提炼设计原则，不复刻品牌界面。\n\n优势：'+v.strength+'\n\n取舍：'+v.weakness+'\n\n保留完整原型页面和演示交互；本轮差异集中于概览布局。数据均为虚构，系统管理代码未修改。\n')
}
fs.writeFileSync('sketches/index.html',`<!doctype html><html lang="zh-CN"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>流镜 · 设计方向对比</title><style>*{box-sizing:border-box}body{margin:0;padding:64px 6vw;background:#f3f6f5;color:#233a35;font:14px/1.7 "Aptos","Microsoft YaHei",sans-serif}small{color:#63877b;letter-spacing:2px}h1{font-size:36px;font-weight:500;margin:12px 0}p{color:#74867e}.options{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:22px;margin:38px 0}.option{display:block;text-decoration:none;color:inherit;background:white;border:1px solid #dfe7e3;border-radius:12px;overflow:hidden;transition:transform .2s}.option:hover{transform:translateY(-4px)}.option img{display:block;width:100%;aspect-ratio:1.3;object-fit:cover;object-position:top;background:#e9efec}.copy{padding:24px}h2{font-size:21px;font-weight:500;margin:0 0 8px}.tag{display:inline-block;padding:3px 9px;font-size:11px;background:#e5f1e9;border-radius:20px;color:#4e7e62}table{width:100%;border-collapse:collapse;background:#fff}th,td{text-align:left;padding:14px 18px;border-bottom:1px solid #e6ede9;font-size:13px}th{color:#71877c;font-weight:500}a{color:#347b61}button:focus-visible,a:focus-visible{outline:2px solid #347b61;outline-offset:4px}@media(max-width:850px){body{padding:35px 20px}.options{grid-template-columns:1fr}.option img{aspect-ratio:1.8}h1{font-size:29px}.table{overflow:auto}}</style><small>NGINXLENS / DESIGN EXPLORATION</small><h1>先选对布局，再打磨细节。</h1><p>同一份业务内容，三种信息编排。可点击预览，体验完整原型流程。</p><div class="options">${variants.map((v,i)=>'<a class="option" href="./'+v.dir+'/index.html"><img src="./'+v.dir+'/preview.png" alt="'+v.title+'概览预览"><div class="copy"><span class="tag">'+(i===1?'推荐方向':'方案 '+String.fromCharCode(65+i))+'</span><h2>'+v.title+'</h2><p>'+v.stance+'</p></div></a>').join('')}</div><div class="table"><table><thead><tr><th>方向</th><th>布局特征</th><th>适用场景</th></tr></thead><tbody><tr><td>稳重工作台</td><td>侧栏、整体指标带、双列内容</td><td>与现有框架融合</td></tr><tr><td>舒展分析台</td><td>窄导航、开放指标、大幅趋势、横向排行</td><td>突出大气与清晰，推荐</td></tr><tr><td>深色监控台</td><td>紧凑指标、主趋势与右侧状态</td><td>常驻监控与排查</td></tr></tbody></table></div><p>参考 Vercel、Linear、IBM 的通用设计原则；原有原型保留在 <a href="../docs/pulse-prototype/index.html">这里</a>。示例数据不代表真实业务。</p></html>`)
console.log('Created 3 standalone variants and comparison board.')
