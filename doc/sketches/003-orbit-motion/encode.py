"""将无界面浏览器捕获的帧编码为统一调色板循环 GIF。"""
from pathlib import Path
import os
from PIL import Image

root = Path(__file__).resolve().parent
frames_root = Path(os.environ["TEMP"]) / "nginxlens-orbit-gif"
for name in ("01-orbit", "02-saturn", "03-gyroscope"):
    frames = [Image.open(p).convert("RGB") for p in sorted((frames_root / name).glob("*.png"))]
    if len(frames) != 90:
        raise RuntimeError(f"{name}: expected 90 frames, got {len(frames)}")
    # 从整个循环抽样，避免逐帧调色造成闪烁。
    atlas = Image.new("RGB", (560 * 5, 400 * 3))
    for i, index in enumerate(range(0, 90, 6)):
        atlas.paste(frames[index], ((i % 5) * 560, (i // 5) * 400))
    palette = atlas.quantize(colors=256, method=Image.Quantize.MEDIANCUT)
    indexed = [frame.quantize(palette=palette, dither=Image.Dither.NONE) for frame in frames]
    duration = [70, 60, 70] * 30
    target = root / f"{name}.gif"
    indexed[0].save(target, save_all=True, append_images=indexed[1:], duration=duration, loop=0, disposal=1, optimize=False)
    with Image.open(target) as result:
        elapsed = sum(result.seek(i) or result.info.get("duration", 0) for i in range(result.n_frames))
        print(f"{target.name}: {result.n_frames} frames, {elapsed} ms, {target.stat().st_size} bytes")
