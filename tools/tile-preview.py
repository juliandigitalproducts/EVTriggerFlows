#!/usr/bin/env python3
"""Tile picker preview of the Wear OS tile (EvtfTileService), one per language.

Google's tile preview checklist: 400 x 400 px, round, solid black background, current tile design, app icon at the
top, localized. Draws the same layout as EvtfTileService.layout(): icon, app name, one "open" chip.

Usage: python3 tools/tile-preview.py   (writes wear/src/main/res/drawable{,-de}-nodpi/tile_preview_content.png)
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
SIZE = 400
SS = 4  # supersampling for smooth edges
DP = SIZE / 192  # small round watch: 192 dp across

LABELS = {  # wear_tile_open from wear/src/main/res/values{,-de}/strings.xml
    "drawable-nodpi": "Open EV Trigger Flows",
    "drawable-de-nodpi": "EV Trigger Flows öffnen",
}
FONT = "/System/Library/Fonts/Supplemental/Arial.ttf"
FONT_BOLD = "/System/Library/Fonts/Supplemental/Arial Bold.ttf"
CHIP_BG = (0xAE, 0xCB, 0xFA)  # protolayout material Colors.DEFAULT primary
CHIP_FG = (0x30, 0x31, 0x33)  # onPrimary


def px(v):
    return int(round(v * DP * SS))


def mark(draw, cx, cy, size):
    """ic_evtf_mark (white): viewport 56, see tools/icon/make-icons.py."""
    s = size / 56
    pts = [(67.4, 28.8), (42.2, 56.5), (67.4, 51.5), (42.2, 80.0)]
    pts = [(cx + (x - 26 - 28) * s, cy + (y - 26 - 28) * s) for x, y in pts]
    w = 10 * s
    draw.line(pts, fill="white", width=int(w), joint="curve")
    for x, y in pts[1:3]:
        draw.ellipse([x - w / 2, y - w / 2, x + w / 2, y + w / 2], fill="white")
    for (x, y) in (pts[0], pts[-1]):
        r = 8 * s
        draw.ellipse([x - r, y - r, x + r, y + r], fill="white")


def render(label):
    n = SIZE * SS
    img = Image.new("RGB", (n, n), "black")
    d = ImageDraw.Draw(img)
    c = n / 2
    mark(d, c, px(30), px(24))
    title = ImageFont.truetype(FONT, px(14))
    d.text((c, px(56)), "EV Trigger Flows", font=title, fill="white", anchor="mm")
    chip_w, chip_h = px(150), px(52)
    top = c - chip_h / 2 + px(8)
    d.rounded_rectangle([c - chip_w / 2, top, c + chip_w / 2, top + chip_h], radius=chip_h / 2, fill=CHIP_BG)
    size = 15
    while True:  # shrink until the label fits, like the chip's ellipsizing would never be wanted here
        f = ImageFont.truetype(FONT_BOLD, px(size))
        if d.textlength(label, font=f) <= chip_w - px(24) or size <= 10:
            break
        size -= 0.5
    d.text((c, top + chip_h / 2), label, font=f, fill=CHIP_FG, anchor="mm")
    return img.resize((SIZE, SIZE), Image.LANCZOS)


for folder, label in LABELS.items():
    out = ROOT / "wear/src/main/res" / folder / "tile_preview_content.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    render(label).save(out, optimize=True)
    print(out.relative_to(ROOT))
