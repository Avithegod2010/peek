"""Regenerate the two Fastlane images from assets already in this repository.

No network access, no downloads and no new artwork: the launcher PNG is a
rasterisation of app/src/main/res/mipmap-anydpi/ic_launcher.xml, and the feature
graphic combines that icon with the proposed title/tagline text.

Requires Pillow:  python fastlane/generate_assets.py
"""

from __future__ import annotations

import re
import xml.etree.ElementTree as ET
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
ANDROID_NS = "{http://schemas.android.com/apk/res/android}"
VECTOR = ROOT / "app/src/main/res/mipmap-anydpi/ic_launcher.xml"
IMAGES = ROOT / "fastlane/metadata/android/en-US/images"
TOKEN = re.compile(r"[MmLlCcSsQqTtAaHhVvZz]|-?\d*\.?\d+(?:[eE]-?\d+)?")


def cubic(p0, p1, p2, p3, steps=32):
    """Flatten one cubic Bezier into sampled points (endpoint included)."""
    out = []
    for i in range(1, steps + 1):
        t = i / steps
        u = 1 - t
        x = u**3 * p0[0] + 3 * u * u * t * p1[0] + 3 * u * t * t * p2[0] + t**3 * p3[0]
        y = u**3 * p0[1] + 3 * u * u * t * p1[1] + 3 * u * t * t * p2[1] + t**3 * p3[1]
        out.append((x, y))
    return out


def subpaths(path_data: str) -> list[list[tuple[float, float]]]:
    """Flatten the small subset of SVG path syntax used by the launcher vector."""
    tokens = TOKEN.findall(path_data)
    result: list[list[tuple[float, float]]] = []
    current: list[tuple[float, float]] = []
    pos = start = (0.0, 0.0)
    last_ctrl = None
    cmd = None
    i = 0

    def num() -> float:
        nonlocal i
        value = float(tokens[i])
        i += 1
        return value

    while i < len(tokens):
        token = tokens[i]
        if token.isalpha():
            cmd = token
            i += 1
            if cmd in "Zz":
                if current:
                    current.append(start)
                    result.append(current)
                    current = []
                pos = start
                last_ctrl = None
                continue
        if cmd in "Mm":
            x, y = num(), num()
            if cmd == "m":
                x, y = x + pos[0], y + pos[1]
            if current:
                result.append(current)
            current = [(x, y)]
            pos = start = (x, y)
            last_ctrl = None
            cmd = "l" if cmd == "m" else "L"  # implicit LineTo after MoveTo
            continue
        if cmd in "Ll":
            x, y = num(), num()
            if cmd == "l":
                x, y = x + pos[0], y + pos[1]
            current.append((x, y))
            pos = (x, y)
            last_ctrl = None
            continue
        if cmd in "Hh":
            x = num()
            x = x + pos[0] if cmd == "h" else x
            current.append((x, pos[1]))
            pos = (x, pos[1])
            last_ctrl = None
            continue
        if cmd in "Vv":
            y = num()
            y = y + pos[1] if cmd == "v" else y
            current.append((pos[0], y))
            pos = (pos[0], y)
            last_ctrl = None
            continue
        if cmd in "Cc":
            c1, c2, end = (num(), num()), (num(), num()), (num(), num())
            if cmd == "c":
                c1 = (c1[0] + pos[0], c1[1] + pos[1])
                c2 = (c2[0] + pos[0], c2[1] + pos[1])
                end = (end[0] + pos[0], end[1] + pos[1])
            current.extend(cubic(pos, c1, c2, end))
            pos, last_ctrl = end, c2
            continue
        if cmd in "Ss":
            c2, end = (num(), num()), (num(), num())
            if cmd == "s":
                c2 = (c2[0] + pos[0], c2[1] + pos[1])
                end = (end[0] + pos[0], end[1] + pos[1])
            c1 = (2 * pos[0] - last_ctrl[0], 2 * pos[1] - last_ctrl[1]) if last_ctrl else pos
            current.extend(cubic(pos, c1, c2, end))
            pos, last_ctrl = end, c2
            continue
        raise ValueError(f"Unsupported path command: {token!r}")
    if current:
        result.append(current)
    return result


def launcher_icon(size: int) -> Image.Image:
    """Rasterise the adaptive icon vector at `size` pixels, supersampled 4x."""
    root = ET.parse(VECTOR).getroot()
    viewport = float(root.get("viewportWidth", "108"))
    parents = {child: parent for parent in root.iter() for child in parent}
    ss = size * 4
    factor = ss / viewport
    image = Image.new("RGB", (ss, ss), "#FFFFFF")

    for path in root.iter("path"):
        group = parents.get(path)
        scale = float(group.get(ANDROID_NS + "scaleX", "1")) if group is not None else 1.0
        tx = float(group.get(ANDROID_NS + "translateX", "0")) if group is not None else 0.0
        ty = float(group.get(ANDROID_NS + "translateY", "0")) if group is not None else 0.0
        fill = path.get(ANDROID_NS + "fillColor", "#FFFFFF")
        data = path.get(ANDROID_NS + "pathData")

        mask = None
        for points in subpaths(data):
            layer = Image.new("L", (ss, ss), 0)
            draw = ImageDraw.Draw(layer)
            pixels = [
                ((tx + scale * x) * factor, (ty + scale * y) * factor)
                for x, y in points
            ]
            draw.polygon(pixels, fill=255)
            # Nested subpaths are wound in alternating directions: the eye ring
            # is a hole and the pupil is filled again. XOR reproduces that rule.
            mask = layer if mask is None else ImageChops.difference(mask, layer)
        image = Image.composite(Image.new("RGB", (ss, ss), fill), image, mask)

    return image.resize((size, size), Image.Resampling.LANCZOS)


def font(available: list[str], size: int) -> ImageFont.FreeTypeFont:
    for candidate in available:
        if Path(candidate).exists():
            return ImageFont.truetype(candidate, size)
    return ImageFont.load_default()


def feature_graphic(icon: Image.Image) -> Image.Image:
    width, height = 1024, 500
    canvas = Image.new("RGB", (width, height), "#101015")
    draw = ImageDraw.Draw(canvas)

    badge = icon.resize((320, 320), Image.Resampling.LANCZOS)
    canvas.paste(badge, (64, (height - 320) // 2))

    draw.rounded_rectangle((432, 138, 438, 340), radius=3, fill="#7E6BE0")

    bold = font([r"C:\Windows\Fonts\segoeuib.ttf", r"C:\Windows\Fonts\arialbd.ttf"], 116)
    regular = font([r"C:\Windows\Fonts\segoeui.ttf", r"C:\Windows\Fonts\arial.ttf"], 42)
    draw.text((470, 126), "Peek", font=bold, fill="#FFFFFF")
    draw.text((474, 258), "More of what matters.", font=regular, fill="#E8E6F5")
    draw.text((474, 316), "Less of what doesn't.", font=regular, fill="#E8E6F5")
    return canvas


def main() -> None:
    IMAGES.mkdir(parents=True, exist_ok=True)
    icon = launcher_icon(512)
    icon.save(IMAGES / "icon.png", optimize=True)
    feature_graphic(icon).save(IMAGES / "featureGraphic.png", optimize=True)
    print(f"wrote {IMAGES / 'icon.png'} ({icon.size[0]}x{icon.size[1]})")
    print(f"wrote {IMAGES / 'featureGraphic.png'} (1024x500)")


if __name__ == "__main__":
    main()
