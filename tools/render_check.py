import json
from PIL import Image, ImageDraw

data = json.load(open('tools/logo_paths.json'))
loops = data['loops']
x0, y0, x1, y1 = data['bbox']
W, H = x1 - x0, y1 - y0
scale = 4
canvas = Image.new('1', (W * scale, H * scale), 0)
for loop in loops:
    mask = Image.new('1', (W * scale, H * scale), 0)
    d = ImageDraw.Draw(mask)
    d.polygon([((x - x0) * scale, (y - y0) * scale) for (x, y) in loop], fill=1)
    canvas = Image.eval(canvas, lambda v: v)  # noop
    # XOR accumulate
    canvas = Image.composite(Image.new('1', canvas.size, 1), canvas, mask)
out = Image.new('RGB', canvas.size, 'white')
black = Image.new('RGB', canvas.size, 'black')
out.paste(black, (0, 0), canvas)
out.save('tools/logo_filled.png')
print('ok', out.size)
