#!/usr/bin/env python3
"""
Skewer's pictures, compared with their saved references (app/src/skewer/pictures): what changed, what is new, what is gone.

  collect <test results> <folder>     take the pictures out of the tests' output (its SHOT lines)
  compare <pictures> <references>     name every picture that changed, with its number of changed pixels, is new or is gone (PICTURES and PICTURE lines)
  update <pictures> <references>      make these pictures the new references, after looking at each change

It never fails a build: a change can be meant. Needs Pillow for the comparison.
"""
import base64, glob, os, re, shutil, sys

NOISE = 8  # a pixel counts as changed when a color channel moved by more than this; two runs of the same code give the same pictures, less is only how it was drawn


def pictures(folder): return {f for f in os.listdir(folder) if f.endswith('.jpg')} if os.path.isdir(folder) else set()


def collect(results, folder):
    os.makedirs(folder, exist_ok=True)
    parts = {}
    for path in glob.glob(os.path.join(results, '**', '*.xml'), recursive=True):
        for name, i, data in re.findall(r'SHOT ([a-z0-9-]+) (\d+) ([A-Za-z0-9+/=]+)', open(path, errors='ignore').read()): parts.setdefault(name, {})[int(i)] = data
    for name, p in parts.items(): open(os.path.join(folder, name + '.jpg'), 'wb').write(base64.b64decode(''.join(p[i] for i in sorted(p))))
    print(f'{len(parts)} pictures')


def compare(new, old):
    from PIL import Image, ImageChops
    a, b, changed, noise = pictures(new), pictures(old), [], 0
    for f in sorted(a & b):
        x, y = (open(os.path.join(d, f), 'rb').read() for d in (new, old))
        if x == y: continue
        x, y = (Image.open(os.path.join(d, f)).convert('RGB') for d in (new, old))
        if x.size != y.size: changed.append((f, x.width * x.height, 1.0, f'size {y.width}x{y.height} is now {x.width}x{x.height}')); continue
        moved = None
        for band in ImageChops.difference(x, y).split():
            band = band.point(lambda v: 255 if v > NOISE else 0)
            moved = band if moved is None else ImageChops.lighter(moved, band)
        n = moved.histogram()[255]
        if n == 0: noise += 1
        else: changed.append((f, n, n / (x.width * x.height), 'at ' + ','.join(map(str, moved.getbbox()))))
    fresh, gone = sorted(a - b), sorted(b - a)
    lines = [f'PICTURES: {len(changed)} changed, {len(fresh)} new, {len(gone)} gone, {len(a & b) - len(changed)} unchanged ({noise} of them with drawing noise only)']
    lines += [f'PICTURE changed {f} {n} pixels ({s * 100:.2f}%) {w}' for f, n, s, w in changed] + [f'PICTURE new {f}' for f in fresh] + [f'PICTURE gone {f}' for f in gone]
    print('\n'.join(lines))
    summary = os.environ.get('GITHUB_STEP_SUMMARY')
    if summary:
        with open(summary, 'a') as s: s.write("### Skewer's pictures\n\n```\n" + '\n'.join(lines) + '\n```\n')


def update(new, old):
    os.makedirs(old, exist_ok=True)
    for f in pictures(old) - pictures(new): os.remove(os.path.join(old, f))
    for f in pictures(new): shutil.copy(os.path.join(new, f), os.path.join(old, f))


if __name__ == '__main__':
    commands = {'collect': collect, 'compare': compare, 'update': update}
    if len(sys.argv) != 4 or sys.argv[1] not in commands: sys.exit(__doc__)
    commands[sys.argv[1]](*sys.argv[2:])
