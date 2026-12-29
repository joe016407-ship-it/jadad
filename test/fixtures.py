"""Builds image/video fixtures. usage: fixtures.py OUTDIR"""
import sys, subprocess, os
from PIL import Image, ImageDraw
out = sys.argv[1]; os.makedirs(out, exist_ok=True)
pal = [0,0,0, 255,0,0, 0,255,0, 0,0,255] + [0]*756
def frame(box, idx):
    im = Image.new('P', (32, 32), 0); im.putpalette(pal); ImageDraw.Draw(im).rectangle(box, fill=idx); return im
def rgba(boxes):
    im = Image.new('RGBA', (32, 32), (0,0,0,0)); d = ImageDraw.Draw(im)
    for b, c in boxes: d.rectangle(b, fill=c)
    return im
R,G,B = (255,0,0,255),(0,255,0,255),(0,0,255,255)
a,b,c = (0,0,15,15),(8,8,23,23),(16,16,31,31)
want = {'keep': (1, [[(a,R)], [(a,R),(b,G)], [(a,R),(b,G),(c,B)]]),
        'background': (2, [[(a,R)], [(b,G)], [(c,B)]]),
        'previous': (3, [[(a,R)], [(a,R),(b,G)], [(a,R),(c,B)]])}
for name, (disp, expected) in want.items():
    frames = [frame(a,1), frame(b,2), frame(c,3)]
    d = [1, 3, 1] if name == 'previous' else disp
    frames[0].save(f'{out}/{name}.gif', save_all=True, append_images=frames[1:], duration=[100,200,300], disposal=d, transparency=0, loop=0, optimize=False)
    for i, e in enumerate(expected): rgba(e).save(f'{out}/{name}_{i}.png')
Image.new('RGB', (400, 200), (10,20,30)).save(f'{out}/big.png')
Image.new('RGB', (40, 20), (10,20,30)).save(f'{out}/photo.jpg')
open(f'{out}/corrupt.png','wb').write(b'\x89PNG\r\n\x1a\nnope')
open(f'{out}/truncated.gif','wb').write(open(f'{out}/keep.gif','rb').read()[:30])
open(f'{out}/corrupt.mp4','wb').write(b'not a video')
for f in ('clip.mp4','clip.webm'):
    subprocess.run(['ffmpeg','-v','error','-y','-f','lavfi','-i','testsrc=size=160x90:rate=30:duration=1','-pix_fmt','yuv420p',f'{out}/{f}'], check=True)
