"""统一调色板编码金属材质动图，保留高光变化。"""
from pathlib import Path
import os
from PIL import Image

root = Path(__file__).resolve().parent
frames_root = Path(os.environ["TEMP"]) / "nginxlens-metal-gif"
for name in ("01-titanium", "02-black-titanium", "03-silver-links"):
    frames = [Image.open(p).convert("RGB") for p in sorted((frames_root / name).glob("*.png"))]
    if len(frames) != 72:
        raise RuntimeError(f"{name}: expected 72 frames, got {len(frames)}")
    atlas = Image.new("RGB", (560 * 4, 400 * 3))
    for i, index in enumerate(range(0, 72, 6)):
        atlas.paste(frames[index], ((i % 4) * 560, (i // 4) * 400))
    palette = atlas.quantize(colors=256, method=Image.Quantize.MEDIANCUT)
    indexed = [frame.quantize(palette=palette, dither=Image.Dither.NONE) for frame in frames]
    target = root / f"{name}.gif"
    indexed[0].save(target, save_all=True, append_images=indexed[1:], duration=[80, 80, 90] * 24, loop=0, disposal=1, optimize=False)
    with Image.open(target) as result:
        duration = sum(result.seek(i) or result.info.get("duration", 0) for i in range(result.n_frames))
        print(f"{target.name}: {result.n_frames} frames, {duration} ms, {target.stat().st_size} bytes")
