"""Draws the app's own icon in layout C, at the five launcher densities.

The alias tiles are vectors the launcher draws; this is the single PNG the manifest names as the
app's round icon, so it has to be the same design or the two disagree on the home screen. Run from
the project root:  python3 tools/app_icon_c.py
"""
from PIL import Image, ImageDraw, ImageFont

PLEX = 'app/src/main/res/font/plex_ar_bold.ttf'
INTER = 'app/src/main/res/font/inter_bold.ttf'
RED = (255, 59, 48)
INK = (0, 0, 0)
LETTER = 'س'
NUMBER = '23'

LETTER_SIZE = 0.1485      # of the tile, one size for the seven letters
LETTER_TOP = 0.042
NUM_TOP = 0.318
NUM_HEIGHT = 0.406

SIZES = {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}


def tile(size):
    img = Image.new('RGB', (size, size), (255, 255, 255))
    d = ImageDraw.Draw(img)
    font = ImageFont.truetype(PLEX, max(1, round(size * LETTER_SIZE)))
    # The same baseline the vector tiles use: the tallest ink in the set starts at LETTER_TOP.
    probe = ImageDraw.Draw(Image.new('RGB', (8, 8)))
    baseline = size // 2
    tops = []
    for ch in 'سح نثرخج'.replace(' ', ''):
        tops.append(probe.textbbox((size / 2, baseline), ch, font=font, anchor='ms')[1])
    baseline += int(LETTER_TOP * size) - min(tops)
    d.text((size / 2, baseline), LETTER, font=font, fill=RED, anchor='ms')

    num_font_size = 1
    while True:
        b = ImageFont.truetype(INTER, num_font_size).getbbox(NUMBER)
        if (b[3] - b[1]) >= NUM_HEIGHT * size:
            break
        num_font_size += 1
    num_font = ImageFont.truetype(INTER, num_font_size)
    b = num_font.getbbox(NUMBER)
    d.text(((size - (b[2] - b[0])) / 2 - b[0], int(NUM_TOP * size) - b[1]), NUMBER, font=num_font, fill=INK)

    mask = Image.new('L', (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, size - 1, size - 1], radius=int(0.1875 * size), fill=255)
    out = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    return out


for density, size in SIZES.items():
    path = 'app/src/main/res/mipmap-%s/ic_app_icon.png' % density
    tile(size).save(path)
    print('wrote', path, size)
