"""Extract the original red/chrome SM emblem, excluding checkerboard and wordmark."""
from pathlib import Path
from PIL import Image
import numpy as np
import cv2

src = Path("app/src/main/assets/sam_motos_logo.png")
im = Image.open(src).convert("RGB")
w, h = im.size
im = im.crop((0, 0, w, int(h * 0.725)))
pixels = np.asarray(im)
# Trace the continuous dark outline of the official SM emblem. This avoids
# deleting silver highlights, unlike a plain white/gray color key.
outline = (np.min(pixels, axis=2) < 180).astype(np.uint8) * 255
contours, _ = cv2.findContours(outline, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
alpha = np.zeros(outline.shape, dtype=np.uint8)
for contour in contours:
    if cv2.contourArea(contour) > 700:
        cv2.drawContours(alpha, [contour], -1, 255, -1)
# The opening in the upper red S contains a white checkerboard inherited
# from the uploaded source. It must be transparent, not painted red or white.
# Limit the cleanup to the inner upper-S opening so chrome highlights survive.
height, width = alpha.shape
x0, x1 = int(width * 0.465), int(width * 0.565)
y0, y1 = int(height * 0.11), int(height * 0.38)
region = pixels[y0:y1, x0:x1].astype(np.int16)
neutral = (region.max(axis=2) - region.min(axis=2)) < 15
checkerboard = neutral & (region.mean(axis=2) > 185)
alpha[y0:y1, x0:x1][checkerboard] = 0
result = Image.fromarray(np.dstack((pixels, alpha)), "RGBA")
result.thumbnail((640, 480), Image.Resampling.LANCZOS)
result.save(src, "PNG", optimize=True)
print("Official SM emblem ready:", result.size, src.stat().st_size, "bytes")
