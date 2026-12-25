"""Reproducible CostLu launcher art: limestone paper + Playfair 'CL'."""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import numpy as np
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
FONT = "/root/timefan-tools/fonts/PlayfairDisplay-Black.ttf"
RES = ROOT / "app/src/main/res"
INK = (16, 16, 14, 255)


def paper(size, rounded=False, circular=False):
    yy, xx = np.mgrid[0:size, 0:size]
    t = np.clip((xx * 0.35 + yy * 0.65) / (size - 1), 0, 1)
    a = np.array([248, 246, 239])
    b = np.array([235, 232, 223])
    im = Image.fromarray(
        (a[None, None, :] * (1 - t[..., None]) + b[None, None, :] * t[..., None]).astype(np.uint8),
        "RGB",
    ).convert("RGBA")

    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse(
        (-size * 0.22, -size * 0.26, size * 0.46, size * 0.42),
        fill=(255, 255, 255, 80),
    )
    glow = glow.filter(ImageFilter.GaussianBlur(size * 0.12))
    im = Image.alpha_composite(im, glow)

    rng = np.random.default_rng(5)
    alpha = rng.integers(0, 4, (size, size)).astype(np.uint8)
    noise = np.zeros((size, size, 4), dtype=np.uint8)
    noise[:, :, 3] = alpha
    im = Image.alpha_composite(im, Image.fromarray(noise, "RGBA"))

    if rounded or circular:
        mask = Image.new("L", (size, size), 0)
        md = ImageDraw.Draw(mask)
        if circular:
            md.ellipse((0, 0, size - 1, size - 1), fill=255)
        else:
            md.rounded_rectangle((0, 0, size - 1, size - 1), radius=int(size * 0.225), fill=255)
        im.putalpha(mask)
    return im


def monogram(size, font_size, tracking):
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    font = ImageFont.truetype(FONT, font_size)
    text = "CL"
    widths = [d.textlength(ch, font=font) for ch in text]
    boxes = []
    x = 0
    for ch, w in zip(text, widths):
        boxes.append(d.textbbox((x, 0), ch, font=font, anchor="ls"))
        x += w + tracking
    left = min(b[0] for b in boxes)
    right = max(b[2] for b in boxes)
    top = min(b[1] for b in boxes)
    bottom = max(b[3] for b in boxes)
    x = (size - (right - left)) / 2 - left
    # Optical centre: serif caps sit a touch above the geometric centre.
    y = (size - (bottom - top)) / 2 - top + size * 0.004
    for ch, w in zip(text, widths):
        d.text((x, y), ch, font=font, fill=INK, anchor="ls")
        x += w + tracking
    return layer


def main():
    docs = ROOT / "docs"
    docs.mkdir(exist_ok=True)

    # Legacy icon: 512 master, then launcher densities.
    master_sq = paper(512, rounded=True)
    master_sq.alpha_composite(monogram(512, 245, -18))
    master_sq.convert("RGB").save(docs / "icon-preview.png")

    master_round = paper(512, circular=True)
    master_round.alpha_composite(monogram(512, 245, -18))

    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for density, px in densities.items():
        folder = RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        master_sq.resize((px, px), Image.LANCZOS).save(folder / "ic_launcher.png")
        master_round.resize((px, px), Image.LANCZOS).save(folder / "ic_launcher_round.png")

    # Adaptive layers: 432 px, art inside the 66/108 safe circle.
    bg = paper(432)
    bg.convert("RGB").save(RES / "drawable-nodpi/ic_launcher_background.png")
    fg = monogram(432, 208, -15)
    fg.save(RES / "drawable-nodpi/ic_launcher_foreground.png")
    fg.save(RES / "drawable-nodpi/ic_launcher_monochrome.png")

    # A quick visual proof with the adaptive circular mask.
    proof = paper(432, circular=True)
    proof.alpha_composite(monogram(432, 208, -15))
    proof.resize((216, 216), Image.LANCZOS).save(docs / "icon-adaptive.png")
    print("launcher art written")


if __name__ == "__main__":
    main()