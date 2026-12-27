#!/usr/bin/env python3
"""生成「小廖自用」的品牌资源（需要 Pillow 与 numpy）。

用法：python scripts/generate_brand_assets.py
输出：
  app/src/main/res/drawable-xxxhdpi/app_icon.png
  app/src/main/res/drawable-xxhdpi/iv_splash.webp
若系统没有微软雅黑，可通过环境变量 BRAND_FONT_BOLD / BRAND_FONT_REGULAR 指定字体文件。
"""

from __future__ import annotations

import os
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[1]
ICON_PATH = ROOT / "app/src/main/res/drawable-xxxhdpi/app_icon.png"
SPLASH_PATH = ROOT / "app/src/main/res/drawable-xxhdpi/iv_splash.webp"

APP_NAME = "小廖自用"
TAGLINE = "TVBox 手机版 · 个人定制"
ICON_CHAR = "廖"


def font_path_from_env(env_key: str, candidates: list[str]) -> str:
    override = os.environ.get(env_key)
    paths = [override] if override else candidates
    for value in paths:
        if value and Path(value).is_file():
            return value
    raise FileNotFoundError(f"找不到字体，请设置环境变量 {env_key}")


def gradient(size: int, colors: tuple[tuple[int, int, int], ...]) -> Image.Image:
    """左上 -> 右下的三色柔和渐变。"""
    y, x = np.mgrid[0:size, 0:size].astype(np.float32)
    t = ((x + y) / (2 * (size - 1)))[..., None]
    c1, c2, c3 = (np.array(c, dtype=np.float32) for c in colors)
    first = c1 + (c3 - c1) * np.clip(t * 2, 0, 1)
    rgb = first + (c2 - first) * t
    return Image.fromarray(np.uint8(np.clip(rgb, 0, 255)), "RGB").convert("RGBA")


def make_icon(font_bold: str) -> Image.Image:
    """512px 圆角应用图标：珊瑚橙渐变底 + 大字「廖」+ 播放徽标。"""
    final_size = 512
    scale = 4
    size = final_size * scale

    image = gradient(size, ((255, 151, 78), (213, 41, 99), (255, 101, 80)))

    # 左上柔光
    light = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(light).ellipse(
        (-size * 0.25, -size * 0.35, size * 1.15, size * 0.65),
        fill=(255, 255, 255, 24),
    )
    light = light.filter(ImageFilter.GaussianBlur(size * 0.08))
    image = Image.alpha_composite(image, light)

    # 细描边
    rim = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(rim).rounded_rectangle(
        (int(size * 0.012), int(size * 0.012), int(size * 0.988), int(size * 0.988)),
        radius=int(size * 0.218),
        outline=(255, 255, 255, 66),
        width=int(size * 0.009),
    )
    image = Image.alpha_composite(image, rim)

    # 主字：微软雅黑粗体，带轻微投影，居中略上移给播放徽标留位
    font = ImageFont.truetype(font_bold, int(size * 300 / 512))
    text_layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(text_layer)
    bbox = draw.textbbox((0, 0), ICON_CHAR, font=font)
    pos = (
        size / 2 - (bbox[0] + bbox[2]) / 2,
        size / 2 - (bbox[1] + bbox[3]) / 2 - size * 0.022,
    )
    shadow_layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(shadow_layer).text(
        (pos[0], pos[1] + size * 0.016), ICON_CHAR, font=font, fill=(66, 13, 35, 120)
    )
    shadow_layer = shadow_layer.filter(ImageFilter.GaussianBlur(size * 0.012))
    text_layer = Image.alpha_composite(text_layer, shadow_layer)
    ImageDraw.Draw(text_layer).text(pos, ICON_CHAR, font=font, fill=(255, 250, 240, 255))
    image = Image.alpha_composite(image, text_layer)

    # 右下播放徽标
    draw = ImageDraw.Draw(image)
    radius = int(size * 0.088)
    bx = by = int(size * 0.795)
    border = int(size * 0.009)
    draw.ellipse(
        (bx - radius - border, by - radius - border, bx + radius + border, by + radius + border),
        fill=(255, 250, 240, 245),
    )
    draw.ellipse(
        (bx - radius, by - radius, bx + radius, by + radius), fill=(30, 22, 52, 255)
    )
    tri = radius * 0.48
    draw.polygon(
        [
            (bx - tri * 0.65, by - tri),
            (bx - tri * 0.65, by + tri),
            (bx + tri * 0.95, by),
        ],
        fill=(255, 205, 96, 255),
    )

    # 抗锯齿圆角裁切后缩采样
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        (0, 0, size - 1, size - 1), radius=int(size * 0.225), fill=255
    )
    image.putalpha(mask)
    return image.resize((final_size, final_size), Image.LANCZOS)


def make_splash(icon: Image.Image, font_bold: str, font_regular: str) -> Image.Image:
    """1024px 透明启动图，由 bg_splash 的白底居中承载。"""
    width = 1024
    canvas = Image.new("RGBA", (width, width), (0, 0, 0, 0))

    icon_size = 360
    icon_x, icon_y = (width - icon_size) // 2, 170
    shadow = Image.new("RGBA", (width, width), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle(
        (icon_x + 10, icon_y + 26, icon_x + icon_size - 10, icon_y + icon_size + 26),
        radius=80,
        fill=(160, 50, 70, 70),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(22))
    canvas = Image.alpha_composite(canvas, shadow)
    canvas.alpha_composite(icon.resize((icon_size, icon_size), Image.LANCZOS), (icon_x, icon_y))

    draw = ImageDraw.Draw(canvas)
    title_font = ImageFont.truetype(font_bold, 112)
    bbox = draw.textbbox((0, 0), APP_NAME, font=title_font)
    draw.text(
        ((width - (bbox[2] - bbox[0])) / 2 - bbox[0], 590 - bbox[1]),
        APP_NAME,
        font=title_font,
        fill=(31, 36, 61, 255),
    )

    line_width, line_y = 48, 757
    draw.rounded_rectangle(
        ((width - line_width) // 2, line_y, (width + line_width) // 2, line_y + 6),
        radius=3,
        fill=(255, 138, 76, 255),
    )

    tagline_font = ImageFont.truetype(font_regular, 36)
    bbox = draw.textbbox((0, 0), TAGLINE, font=tagline_font)
    draw.text(
        ((width - (bbox[2] - bbox[0])) / 2 - bbox[0], 790),
        TAGLINE,
        font=tagline_font,
        fill=(122, 128, 150, 255),
    )
    return canvas


def main() -> None:
    bold = font_path_from_env(
        "BRAND_FONT_BOLD",
        [
            r"C:\Windows\Fonts\msyhbd.ttc",
            "/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc",
            "/System/Library/Fonts/PingFang.ttc",
        ],
    )
    regular = font_path_from_env(
        "BRAND_FONT_REGULAR",
        [
            r"C:\Windows\Fonts\msyh.ttc",
            "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
            "/System/Library/Fonts/PingFang.ttc",
        ],
    )
    icon = make_icon(bold)
    icon.save(ICON_PATH, optimize=True)
    splash = make_splash(icon, bold, regular)
    splash.save(SPLASH_PATH, format="WEBP", lossless=True, quality=100, method=6)
    print(f"生成 {ICON_PATH.relative_to(ROOT)} ({ICON_PATH.stat().st_size} bytes)")
    print(f"生成 {SPLASH_PATH.relative_to(ROOT)} ({SPLASH_PATH.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
