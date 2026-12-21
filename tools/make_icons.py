# -*- coding: utf-8 -*-
"""生成「流光音乐」启动图标（PIL 绘制，无外部素材）"""
from PIL import Image, ImageDraw, ImageFilter
import math, os, sys

ROOT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res")

def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))

def gradient_bg(size):
    # 紫 -> 蓝 -> 青 的斜向流光渐变
    img = Image.new("RGB", (size, size))
    px = img.load()
    c1, c2, c3 = (108, 76, 255), (58, 120, 255), (0, 196, 224)
    for y in range(size):
        for x in range(size):
            t = (x / size * 0.55 + y / size * 0.45)
            if t < 0.5:
                c = lerp(c1, c2, t / 0.5)
            else:
                c = lerp(c2, c3, (t - 0.5) / 0.5)
            # 左上角柔光
            d = math.hypot(x - size * 0.22, y - size * 0.18) / (size * 0.8)
            g = max(0.0, 1 - d) ** 2 * 0.35
            px[x, y] = lerp(c, (255, 255, 255), g)
    return img

def draw_glyph(draw, cx, cy, unit, color=(255, 255, 255, 255)):
    """四根圆角声波柱 + 右侧播放三角，全部居中于 (cx, cy)，unit 为整体宽度基准"""
    # 声波柱: (相对x, 高度比例)
    bars = [(-0.30, 0.34), (-0.135, 0.62), (0.03, 0.86), (0.195, 0.50)]
    w = 0.095 * unit
    hmax = 0.86 * unit
    for i, (bx, hf) in enumerate(bars):
        x = cx + bx * unit
        h = hmax * hf
        box = [x - w / 2, cy - h / 2, x + w / 2, cy + h / 2]
        draw.rounded_rectangle(box, radius=w / 2, fill=color)
    # 播放三角
    r = 0.13 * unit
    tx = cx + 0.36 * unit
    ty = cy
    tri = [(tx - r * 0.75, ty - r), (tx - r * 0.75, ty + r), (tx + r * 0.95, ty)]
    draw.polygon(tri, fill=color)

def rounded_mask(size, radius):
    m = Image.new("L", (size * 4, size * 4), 0)
    d = ImageDraw.Draw(m)
    d.rounded_rectangle([0, 0, size * 4 - 1, size * 4 - 1], radius=radius * 4, fill=255)
    return m.resize((size, size), Image.LANCZOS)

def make_legacy(size, out):
    ss = 4
    big = gradient_bg(size * ss).convert("RGBA")
    # 装饰性光斑
    blob = Image.new("RGBA", (size * ss, size * ss), (0, 0, 0, 0))
    bd = ImageDraw.Draw(blob)
    bd.ellipse([size * ss * 0.55, -size * ss * 0.25, size * ss * 1.45, size * ss * 0.65], fill=(255, 120, 220, 90))
    bd.ellipse([-size * ss * 0.25, size * ss * 0.6, size * ss * 0.5, size * ss * 1.35], fill=(0, 240, 255, 80))
    blob = blob.filter(ImageFilter.GaussianBlur(size * ss * 0.08))
    big = Image.alpha_composite(big, blob)
    d = ImageDraw.Draw(big)
    draw_glyph(d, size * ss * 0.5, size * ss * 0.5, size * ss * 0.62)
    big = big.resize((size, size), Image.LANCZOS)
    mask = rounded_mask(size, size * 0.225)
    big.putalpha(mask)
    big.save(out, "PNG")

def make_foreground(size, out):
    ss = 4
    S = size * ss
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw_glyph(d, S * 0.5, S * 0.5, S * 0.40)
    img = img.resize((size, size), Image.LANCZOS)
    img.save(out, "PNG")

def make_monochrome(size, out):
    ss = 4
    S = size * ss
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw_glyph(d, S * 0.5, S * 0.5, S * 0.40)
    img = img.resize((size, size), Image.LANCZOS)
    img.save(out, "PNG")

DENS = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
for d, k in DENS.items():
    folder = os.path.join(ROOT, "mipmap-" + d)
    os.makedirs(folder, exist_ok=True)
    make_legacy(int(48 * k), os.path.join(folder, "ic_launcher.png"))
    make_legacy(int(48 * k), os.path.join(folder, "ic_launcher_round.png"))
    make_foreground(int(108 * k), os.path.join(folder, "ic_launcher_foreground.png"))
    make_monochrome(int(108 * k), os.path.join(folder, "ic_launcher_monochrome.png"))
print("icons ok")