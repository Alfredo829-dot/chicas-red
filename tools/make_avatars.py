#!/usr/bin/env python3
"""Genera SOLO los avatares que faltan en app/assets/avatars/<id>.jpg.

- Si AVATARS_FINAL apunta a una carpeta con fotos aprobadas, copia las conocidas que falten.
- Para el resto hace placeholders (círculo de color + inicial).
- Nunca sobrescribe un avatar existente salvo con --force.
Requiere Pillow: pip install pillow
"""
import json, os, sys
from PIL import Image, ImageDraw, ImageFont

FORCE = '--force' in sys.argv
FINAL = os.environ.get('AVATARS_FINAL', '')
APROBADAS = {'brisa':'brisa.jpg','mora':'mora.jpg','nieve':'nieve.jpg','rosa':'rosa.jpg','kira':'kira.jpg','mili-bestial':'mili-bestial.jpg'}
P = json.load(open('app/assets/personas.json', encoding='utf-8'))['personas']
os.makedirs('app/assets/avatars', exist_ok=True)
try:
    fnt = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 300)
except Exception:
    fnt = ImageFont.load_default()
for p in P:
    out = 'app/assets/avatars/%s.jpg' % p['id']
    if os.path.exists(out) and not FORCE:
        print(p['id'], 'ya existe, no se toca'); continue
    src = os.path.join(FINAL, APROBADAS[p['id']]) if FINAL and p['id'] in APROBADAS else ''
    if src and os.path.exists(src):
        im = Image.open(src).convert('RGB'); im.thumbnail((1080, 1440), Image.LANCZOS); im.save(out, quality=86); print(p['id'], 'foto', im.size)
    else:
        c = p['color'].lstrip('#'); rgb = tuple(int(c[i:i+2], 16) for i in (0, 2, 4))
        im = Image.new('RGB', (720, 720), (14, 10, 24)); d = ImageDraw.Draw(im)
        d.ellipse((40, 40, 680, 680), fill=rgb); d.text((360, 350), p['nombre'][0], fill='white', font=fnt, anchor='mm')
        im.save(out, quality=90); print(p['id'], 'placeholder')
