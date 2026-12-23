"""Generate N3Deck launcher icons (legacy PNGs + adaptive foreground layers)."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import math

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app" / "src" / "main" / "res"
TEAL = (89, 225, 208)
AMBER = (255, 180, 92)
CORAL = (255, 122, 89)
NAVY = (11, 16, 24)
FONT = r"C:\Windows\Fonts\bahnschrift.ttf"
if not Path(FONT).exists():
    FONT = r"C:\Windows\Fonts\segoeuib.ttf"


def vertical_gradient(size, top, bottom):
    w, h = size
    grad = Image.new("RGB", (1, h))
    for y in range(h):
        t = y / max(1, h - 1)
        grad.putpixel((0, y), tuple(int(top[i] * (1 - t) + bottom[i] * t) for i in range(3)))
    return grad.resize((w, h))


def draw_content(layer_size, scale):
    """Return an RGBA layer with the N3 monogram and two orbit accents."""
    layer = Image.new("RGBA", (layer_size, layer_size), (0, 0, 0, 0))
    # Gradient ink for the monogram.
    text_mask = Image.new("L", (layer_size, layer_size), 0)
    md = ImageDraw.Draw(text_mask)
    font = ImageFont.truetype(FONT, int(scale * 0.50))
    # Tight ink bounds and optical centering.
    box = md.textbbox((0, 0), "N3", font=font, stroke_width=int(scale * 0.005))
    tw, th = box[2] - box[0], box[3] - box[1]
    tx = (layer_size - tw) / 2 - box[0]
    ty = (layer_size - th) / 2 - box[1] + scale * 0.006
    md.text((tx, ty), "N3", font=font, fill=255, stroke_width=int(scale * 0.004), stroke_fill=255)
    ink = vertical_gradient((layer_size, layer_size), (140, 250, 238), (255, 190, 106))
    # Soft glow behind lettering.
    glow = text_mask.filter(ImageFilter.GaussianBlur(scale * 0.025))
    teal_glow = Image.new("RGBA", (layer_size, layer_size), (40, 220, 205, 0))
    teal_glow.putalpha(glow.point(lambda v: int(v * 0.42)))
    layer = Image.alpha_composite(layer, teal_glow)
    layer.paste(ink, (0, 0), text_mask)
    # Fine highlight running through the upper part of the monogram.
    gloss_mask = Image.new("L", (layer_size, layer_size), 0)
    gd = ImageDraw.Draw(gloss_mask)
    gd.rectangle((0, int(layer_size * 0.30), layer_size, int(layer_size * 0.39)), fill=40)
    gloss_mask = Image.composite(gloss_mask, Image.new("L", (layer_size, layer_size), 0), text_mask)
    gloss_mask = gloss_mask.filter(ImageFilter.GaussianBlur(scale * 0.004))
    layer.paste(Image.new("RGBA", (layer_size, layer_size), (255, 255, 255, 255)), (0, 0), gloss_mask)

    d = ImageDraw.Draw(layer)

    def rounded_rect(xy, radius, fill):
        d.rounded_rectangle(xy, radius=radius, fill=fill)

    def accent_circle(cx, cy, r, color, alpha=255):
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=color + (alpha,))

    # Small coral "signal" dot above the 3, and a teal ring below-left.
    accent_circle(layer_size * 0.735, layer_size * 0.305, scale * 0.019, CORAL, 255)
    accent_circle(layer_size * 0.735, layer_size * 0.305, scale * 0.037, CORAL, 50)
    d.ellipse((layer_size * 0.195, layer_size * 0.69, layer_size * 0.26, layer_size * 0.755),
              outline=TEAL + (220,), width=max(2, int(scale * 0.018)))
    return layer


def make_legacy(size):
    # Work at 4x and downsample for crisp anti-aliasing.
    s = size * 4
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    # Rounded-square backdrop with a deep navy gradient.
    bg = vertical_gradient((s, s), (24, 40, 58), (7, 11, 18)).convert("RGBA")
    # Teal radial wash in the top-left.
    wash = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    wd = ImageDraw.Draw(wash)
    for r in range(int(s * 0.78), 0, -max(1, s // 100)):
        t = 1 - r / (s * 0.78)
        wd.ellipse((s * 0.06 - r, s * 0.02 - r, s * 0.06 + r, s * 0.02 + r), fill=(34, 211, 199, int(t ** 2 * 70)))
    bg = Image.alpha_composite(bg, wash)
    # Warm corner light.
    warm = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    wd = ImageDraw.Draw(warm)
    for r in range(int(s * 0.55), 0, -max(1, s // 100)):
        t = 1 - r / (s * 0.55)
        wd.ellipse((s * 0.96 - r, s * 0.98 - r, s * 0.96 + r, s * 0.98 + r), fill=(255, 138, 76, int(t ** 2 * 60)))
    bg = Image.alpha_composite(bg, warm)
    mask = Image.new("L", (s, s), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, s - 1, s - 1), radius=int(s * 0.235), fill=255)
    img.paste(bg, (0, 0), mask)
    # Inner bevel line.
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((2, 2, s - 3, s - 3), radius=int(s * 0.235), outline=(255, 255, 255, 34), width=max(2, s // 160))
    content = draw_content(s, s)
    img = Image.alpha_composite(img, content)
    return img.resize((size, size), Image.LANCZOS)


def make_foreground(size):
    s = size * 4
    layer = draw_content(s, s * 1.06)
    return layer.resize((size, size), Image.LANCZOS)


def main():
    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for name, px in densities.items():
        out = RES / f"mipmap-{name}"
        out.mkdir(parents=True, exist_ok=True)
        legacy = make_legacy(px)
        legacy.save(out / "ic_launcher.png")
        # Round icon: same art, launcher mask handles shape on modern Android.
        legacy.save(out / "ic_launcher_round.png")
        fg_px = int(round(108 * px / 48))
        make_foreground(fg_px).save(out / "ic_launcher_foreground.png")
        print(f"{name}: legacy={px}px foreground={fg_px}px")

    adaptive = RES / "mipmap-anydpi-v26"
    adaptive.mkdir(parents=True, exist_ok=True)
    adaptive_xml = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        '    <background android:drawable="@drawable/ic_launcher_background" />\n'
        '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
        '</adaptive-icon>\n'
    )
    (adaptive / "ic_launcher.xml").write_text(adaptive_xml, encoding="utf-8")
    (RES / "drawable" / "ic_launcher_background.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">\n'
        '    <gradient android:angle="315" android:startColor="#172A3A" android:endColor="#070B12" android:type="linear" />\n'
        '</shape>\n', encoding="utf-8")


if __name__ == "__main__":
    main()
