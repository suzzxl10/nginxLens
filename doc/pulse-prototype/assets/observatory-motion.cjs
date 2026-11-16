// 选定观测台构图的本地素材与动效层，供主登录原型使用。
module.exports={
css:`
.brand-copy{padding-top:24px}
.brand-copy h1{font-size:clamp(32px,2.8vw,42px);margin-bottom:20px}
.brand-copy>p{line-height:1.8}
.scene-3d{position:relative;width:100%;max-width:540px;aspect-ratio:3/2;margin:16px auto 6px;perspective:1200px;pointer-events:none}
.scene-world{position:absolute;inset:0;transform-style:preserve-3d;transform:rotateY(var(--scene-y,0deg)) rotateX(var(--scene-x,0deg))}
.observatory-float{position:absolute;inset:0;animation:observatory-float 9s ease-in-out infinite;transform-origin:center}
.observatory-picture,.observatory-image{display:block;width:100%;height:100%}
.observatory-image{object-fit:contain}
.light-overlay{display:block;position:absolute;inset:0;width:100%;height:100%;overflow:visible}
.source-flow{fill:none;stroke:#a2f4ff;stroke-width:4.5;stroke-linecap:round;stroke-dasharray:24 850;animation:source-delivery 4.8s linear infinite}
.source-flow--two{animation-delay:-1.6s}.source-flow--three{animation-delay:-3.2s}
.chart-tracer{fill:none;stroke:#c4ffe9;stroke-width:4.5;stroke-linecap:round;stroke-dasharray:38 750;animation:chart-update 6s linear infinite}
.hub-pulse{transform-box:fill-box;transform-origin:center;animation:hub-pulse 3s ease-in-out infinite}
.status-pulse{fill:none;stroke-width:2;transform-box:fill-box;transform-origin:center;animation:status-breathe 3.6s ease-in-out infinite}
.status-pulse--two{animation-delay:-1.2s}.status-pulse--three{animation-delay:-2.4s}
.scene-3d.motion-paused,.scene-3d.motion-paused *{animation-play-state:paused!important}
.scene-controls{text-align:center;margin-top:0}
.motion-toggle{min-height:36px;padding:6px 13px;background:transparent;border:1px solid #31556d;border-radius:7px;color:#b5ddd4;font-size:11px}
.motion-toggle:hover{background:#163a50}.motion-toggle:disabled{opacity:.65;cursor:default}
@keyframes source-delivery{from{stroke-dashoffset:874}to{stroke-dashoffset:0}}
@keyframes chart-update{from{stroke-dashoffset:788}to{stroke-dashoffset:0}}
@keyframes hub-pulse{0%,100%{opacity:.25;transform:scale(.65)}50%{opacity:.85;transform:scale(1.1)}}
@keyframes status-breathe{0%,100%{opacity:.1;transform:scale(.8)}50%{opacity:.7;transform:scale(1.3)}}
@keyframes observatory-float{0%,100%{transform:translateY(0)}50%{transform:translateY(-5px)}}
@media(min-width:1500px){.scene-3d{max-width:590px}}
@media(min-width:761px) and (max-height:900px){.brand-copy{padding-top:16px;padding-bottom:8px}.scene-3d{max-width:465px;margin-top:10px}.brand-copy h1{font-size:clamp(31px,2.6vw,39px)}}
@media(min-width:761px) and (max-width:1050px){.scene-3d{width:calc(100% + 28px);max-width:none;margin-left:-14px}.brand-copy{padding-top:24px}.brand-copy h1{font-size:31px}}
@media(prefers-reduced-motion:reduce){.scene-world{transform:none}.light-overlay{display:none}}
`,
html:`<div class="scene-3d" aria-hidden="true">
    <div class="scene-world">
     <div class="observatory-float">
      <picture class="observatory-picture">
       <source media="(min-width:761px)" srcset="./assets/login-observatory.png">
       <img class="observatory-image" src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7" alt="" width="1536" height="1024" decoding="async">
      </picture>
      <svg class="light-overlay" viewBox="0 0 1536 1024" fill="none">
       <path class="source-flow" d="M215 786 C250 750 400 748 540 742 C720 734 820 734 867 704"/>
       <path class="source-flow source-flow--two" d="M430 816 C466 780 650 764 748 747 C817 734 860 727 867 704"/>
       <path class="source-flow source-flow--three" d="M647 844 C682 807 800 790 840 754 C862 736 869 715 867 704"/>
       <circle class="hub-pulse" cx="867" cy="704" r="13" fill="#a7f4ff"/>
       <path class="chart-tracer" d="M647 528 C670 517 684 495 697 505 S710 514 722 493 S738 500 751 484 S776 450 790 460 S816 476 831 454 S861 424 880 449 S906 446 925 427 S948 396 972 400 S1007 421 1025 415 S1054 401 1074 369 S1120 312 1146 300"/>
       <circle class="status-pulse" cx="1348" cy="332" r="15" stroke="#52ffc1"/>
       <circle class="status-pulse status-pulse--two" cx="1348" cy="455" r="15" stroke="#52ffc1"/>
       <circle class="status-pulse status-pulse--three" cx="1348" cy="517" r="15" stroke="#ffd154"/>
      </svg>
     </div>
    </div>
   </div>`
}
