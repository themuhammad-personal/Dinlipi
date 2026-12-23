#!/usr/bin/env python3
"""WOFF2 -> TTF/OTF for the Android app. Glyph outlines, metrics and layout
tables are copied bit-for-bit; only the WOFF2 container is removed.
Usage: python3 tools/android/convert_fonts.py [path/to/figtree-latin-wght-normal.woff2]"""
import sys, glob, os
from fontTools.ttLib import TTFont
from fontTools import subset

OUT = 'android/app/src/main/assets/fonts'
os.makedirs(OUT, exist_ok=True)

def convert(src, name):
    font = TTFont(src)
    font.flavor = None
    ext = 'otf' if 'CFF ' in font or 'CFF2' in font else 'ttf'
    path = f'{OUT}/{name}.{ext}'
    font.save(path)
    print(f'{os.path.basename(src):45s} -> {name}.{ext:4s} glyphs={len(font.getGlyphOrder()):5d} upm={font["head"].unitsPerEm} axes={"fvar" in font}')
    return path

for src in sorted(glob.glob('src/type/*.woff2')):
    base = os.path.basename(src)[:-6]
    name = base.rsplit('-', 1)[0] if base.rsplit('-', 1)[-1].isdigit() else base
    index = base.rsplit('-', 1)[-1] if base.rsplit('-', 1)[-1].isdigit() else ''
    convert(src, (name + ('_' + index if index else '')).replace('-', '_'))
if len(sys.argv) > 1:
    convert(sys.argv[1], 'figtree_variable')

# index.css: 'Dinlipi Numerals' is unicode-range U+09E6-09EF of Tiro Bangla
# (weights 100-500) and Noto Serif Bengali (501-900). Android has no
# unicode-range, so cut the same ten digits into their own font files.
def numerals(src, name):
    options = subset.Options(layout_features=['*'], name_IDs=['*'], notdef_outline=True, glyph_names=True)
    font = TTFont(src)
    cutter = subset.Subsetter(options)
    cutter.populate(unicodes=range(0x09E6, 0x09F0))
    cutter.subset(font)
    font.flavor = None
    font.save(f'{OUT}/{name}.ttf')
    print(f'{name}.ttf glyphs={len(font.getGlyphOrder())}')
numerals('src/type/tiro-bangla-1.woff2', 'dinlipi_numerals_regular')
numerals('src/type/noto-serif-bengali-17.woff2', 'dinlipi_numerals_bold')
