# 原型插画资源

## login-observatory.png

- 用途：登录页桌面品牌区的多站点观测台。
- 来源：使用内置 image_gen 工具，依据用户选定的构图提取并整理透明素材。
- 格式：1536×1024 RGBA PNG，含透明通道，不包含真实日志、账号或统计数据。
- 消费方：login.html 的 picture；仅桌面选择此资源，手机使用内联空白占位，不下载观测台图片。
- 动效：保留图片材质，使用同坐标 SVG 叠加来源连线高光、趋势线光标、状态灯呼吸；整体轻微悬浮。不是实时业务数据或动态三维模型。
- 原型分发：需同时携带 assets 目录，无需构建或网络字体。

### 本次生成提示

以下为素材处理提示，不是界面文案：

> Use case: background-extraction / precise-object-edit. Edit target: the supplied selected NginxLens login brand-panel image. Extract ONLY the lower-half 3D multi-site observation desk illustration as a clean high-resolution transparent-background asset, landscape 3:2 composition. Preserve the selected illustration's proportions, camera angle, graphite/navy materials and silver edges: one large analytics screen in front on the right, two smaller site screens offset behind it on the left, and three small rectangular log-source endpoints below connected by narrow blue routes to the main screen's lower-left corner. Keep the precise emerald trend inside the large screen and its slim right-side status column. Preserve realistic studio lighting and restrained depth; this is a mature enterprise software visualization, not cartoon plastic. Remove the surrounding navy page background, brand logo, headline, description, footer text and all white outer borders. Remove all garbled tiny text inside the screens and replace it with simple unreadable neutral line details; do not introduce any readable text, letters or numbers. Keep complete object edges and all three source endpoints fully inside the frame with 5% padding. Remove any colored surrounding floor or full-image rectangular shadow; only subtle natural contact shadows attached to the objects are allowed. Output genuine alpha transparency; no checkerboard pattern rendered into the image. This asset will be placed onto the existing navy login background and animated with separate vector signal overlays, so do not change the chosen design or add new elements.
