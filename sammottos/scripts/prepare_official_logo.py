"""Prepare the user-uploaded SAM MOTOS emblem for the Android home screen.
Keep only the upper SM symbol; remove the checkerboard and the lettering below.
"""
from PIL import Image, ImageFilter
import numpy as np
from pathlib import Path
src = Path("app/src/main/assets/sam_motos_logo.png")
im = Image.open(src).convert("RGB")
w, h = im.size
# The original logo has the chrome SAM MOTOS wordmark in its lower quarter.
im = im.crop((0, 0, w, int(h * 0.725)))
a = np.asarray(im).astype(np.float32)
r, g, b = a[:,:,0], a[:,:,1], a[:,:,2]
# The source image's visible checkerboard consists of neutral light-grey/white squares.
neutral = (np.maximum.reduce([r,g,b])-np.minimum.reduce([r,g,b])) < 6
checker = neutral & (((r > 205) & (r < 235)) | (r > 246))
# Transparent checkerboard; preserve red paint, black outlines and chrome gradients.
alpha = np.where(checker, 0, 255).astype(np.uint8)
rgba = np.dstack([a.astype(np.uint8), alpha])
out = Image.fromarray(rgba, "RGBA")
# Scale down for fast Android WebView loading.
out.thumbnail((640, 480), Image.Resampling.LANCZOS)
out.save(src, "PNG", optimize=True)
print("Prepared official SM emblem:", out.size, src.stat().st_size, "bytes")
