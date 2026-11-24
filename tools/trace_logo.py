import json
from PIL import Image, ImageDraw

src = Image.open('tools/logo.png').convert('L')
w, h = src.size
px = src.load()
ink = [[px[x, y] < 128 for x in range(w)] for y in range(h)]
xs = [x for y in range(h) for x in range(w) if ink[y][x]]
ys = [y for y in range(h) for x in range(w) if ink[y][x]]
x0, x1, y0, y1 = min(xs), max(xs) + 1, min(ys), max(ys) + 1
print('bbox', x0, y0, x1, y1, 'size', x1 - x0, y1 - y0)

def solid(x, y):
    if x < x0 or x >= x1 or y < y0 or y >= y1:
        return False
    return ink[y][x]

edges = []
for y in range(y0, y1):
    for x in range(x0, x1):
        if not ink[y][x]:
            continue
        if not solid(x, y - 1):
            edges.append(((x, y), (x + 1, y)))
        if not solid(x + 1, y):
            edges.append(((x + 1, y), (x + 1, y + 1)))
        if not solid(x, y + 1):
            edges.append(((x + 1, y + 1), (x, y + 1)))
        if not solid(x - 1, y):
            edges.append(((x, y + 1), (x, y)))

from collections import defaultdict
outgoing = defaultdict(list)
for a, b in edges:
    outgoing[a].append(b)

loops = []
used = set()
for a, b in edges:
    if (a, b) in used:
        continue
    loop = [a]
    cur = (a, b)
    start = a
    while True:
        used.add(cur)
        loop.append(cur[1])
        nxt_start = cur[1]
        if nxt_start == start:
            break
        cand = None
        for nb in outgoing[nxt_start]:
            if (nxt_start, nb) not in used:
                cand = nb
                break
        if cand is None:
            break
        cur = (nxt_start, cand)
    if len(loop) > 3:
        loops.append(loop[:-1])
print('contours', len(loops), 'pts', sum(len(l) for l in loops))

def rdp(points, eps):
    if len(points) < 3:
        return points
    import math
    def perp(p, a, b):
        if a == b:
            return math.dist(p, a)
        ax, ay = a; bx, by = b; px_, py_ = p
        dx, dy = bx - ax, by - ay
        t = ((px_ - ax) * dx + (py_ - ay) * dy) / (dx * dx + dy * dy)
        t = max(0.0, min(1.0, t))
        return math.dist(p, (ax + t * dx, ay + t * dy))
    def rec(pts):
        if len(pts) < 3:
            return pts
        a, b = pts[0], pts[-1]
        dmax, idx = 0.0, 0
        for i in range(1, len(pts) - 1):
            d = perp(pts[i], a, b)
            if d > dmax:
                dmax, idx = d, i
        if dmax <= eps:
            return [a, b]
        left = rec(pts[:idx + 1])
        right = rec(pts[idx:])
        return left[:-1] + right
    return rec(points)

simplified = [rdp(l, 0.9) for l in loops]
print('simplified pts', sum(len(l) for l in simplified))

# preview
prev = Image.new('L', (x1 - x0, y1 - y0), 255)
d = ImageDraw.Draw(prev)
for l in simplified:
    d.line([(x - x0, y - y0) for (x, y) in l] + [(l[0][0] - x0, l[0][1] - y0)], fill=0, width=1)
prev.resize(((x1 - x0) * 2, (y1 - y0) * 2), Image.NEAREST).save('tools/logo_outline.png')

json.dump({'bbox': [x0, y0, x1, y1], 'loops': simplified}, open('tools/logo_paths.json', 'w'))
