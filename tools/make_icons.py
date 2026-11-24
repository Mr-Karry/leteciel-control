import json, os
from PIL import Image

data = json.load(open('tools/logo_paths.json'))
loops = data['loops']
x0, y0, x1, y1 = data['bbox']
W, H = x1 - x0, y1 - y0

VIEW = 108.0
TARGET_W = 58.0
scale = TARGET_W / W
cx = VIEW / 2.0
cy = VIEW / 2.0
tx = cx - (x0 + x1) / 2.0 * scale
ty = cy - (y0 + y1) / 2.0 * scale

def fmt(v):
    return ('%.2f' % v).rstrip('0').rstrip('.')

paths = []
for loop in loops:
    pts = [(x * scale + tx, y * scale + ty) for (x, y) in loop]
    d = 'M' + fmt(pts[0][0]) + ',' + fmt(pts[0][1])
    for (x, y) in pts[1:]:
        d += 'L' + fmt(x) + ',' + fmt(y)
    d += 'Z'
    paths.append(d)

path_data = ''.join(paths)
print('path chars', len(path_data))

def vector(fill):
    return f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="{fill}"
        android:fillType="evenOdd"
        android:pathData="{path_data}" />
</vector>
'''

open('app/src/main/res/drawable/ic_launcher_foreground.xml', 'w', encoding='utf-8', newline='\n').write(vector('#FF000000'))
open('app/src/main/res/drawable/ic_launcher_monochrome.xml', 'w', encoding='utf-8', newline='\n').write(vector('#FFFFFFFF'))

adaptive = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
'''
adaptive33 = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
'''
for name in ('ic_launcher', 'ic_launcher_round'):
    open(f'app/src/main/res/mipmap-anydpi-v26/{name}.xml', 'w', encoding='utf-8', newline='\n').write(adaptive)
os.makedirs('app/src/main/res/mipmap-anydpi-v33', exist_ok=True)
for name in ('ic_launcher', 'ic_launcher_round'):
    open(f'app/src/main/res/mipmap-anydpi-v33/{name}.xml', 'w', encoding='utf-8', newline='\n').write(adaptive33)

# legacy square PNGs for API 24/25
src = Image.open('tools/logo.png').convert('RGB')
crop = src.crop((x0, y0, x1, y1))
pad_ratio = 0.10
for dpi, size in (('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)):
    canvas = Image.new('RGB', (size, size), 'white')
    inner_w = int(size * (1 - 2 * pad_ratio))
    inner_h = max(1, round(inner_w * H / W))
    img = crop.resize((inner_w, inner_h), Image.LANCZOS)
    canvas.paste(img, ((size - inner_w) // 2, (size - inner_h) // 2))
    outdir = f'app/src/main/res/mipmap-{dpi}'
    os.makedirs(outdir, exist_ok=True)
    canvas.save(f'{outdir}/ic_launcher.png')
    canvas.save(f'{outdir}/ic_launcher_round.png')
print('icons written')
