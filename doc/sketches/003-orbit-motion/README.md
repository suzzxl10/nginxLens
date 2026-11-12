# 登录轨道 GIF 对比

打开 [对比页](index.html)，或直接查看 A [经典环轨](01-orbit.gif)、B [光环星核](02-saturn.gif)、C [双环陀螺](03-gyroscope.gif)。三版沿用相同背景与配色，区别在形体和自动运动。

每版提供独立 HTML 与 6 秒循环 GIF，560×400px、15fps。GIF 从无界面浏览器的真实 CSS 3D 逐帧导出；不代表真实采集数据。主登录方案未替换，手机端保持无 3D。

修改 generate.cjs 可重建 HTML；GIF 需要用无界面浏览器重新捕获并编码，不会自动刷新。

已验证三份 GIF 均为 90 个不同帧、总时长 6000ms、无限循环，物体未超出画布。比较的是轨道、球核与环体的运动，不改变登录表单或手机端策略。

重建时在仓库根目录执行 node doc/sketches/003-orbit-motion/generate.cjs，然后运行 capture.cjs 和 encode.py。捕获脚本只连接已启动的隔离无界面浏览器（本机调试端口 9335），不启动可见窗口；PNG 临时帧位于系统临时目录 nginxlens-orbit-gif 下。编码使用本机 Pillow，HTML 本身无依赖。
