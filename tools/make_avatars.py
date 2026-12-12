#!/usr/bin/env python3
"""Copia las fotos aprobadas a app/assets/avatars/<id>.jpg y hace placeholders (círculo de color + inicial) para las que faltan."""
import json,os
from PIL import Image,ImageDraw,ImageFont
FINAL='/workspace/avatars-preview/final/'
APROBADAS={'brisa':'brisa.jpg','mora':'mora.jpg','nieve':'nieve.jpg','rosa':'rosa.jpg','kira':'kira.jpg','mili-bestial':'mili-bestial.jpg'}
P=json.load(open('app/assets/personas.json'))['personas']
os.makedirs('app/assets/avatars',exist_ok=True)
fnt=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',300)
for p in P:
    out='app/assets/avatars/%s.jpg'%p['id']
    if p['id'] in APROBADAS:
        im=Image.open(FINAL+APROBADAS[p['id']]).convert('RGB'); im.thumbnail((1080,1440),Image.LANCZOS); im.save(out,quality=86); print(p['id'],'foto',im.size)
    else:
        c=p['color'].lstrip('#'); rgb=tuple(int(c[i:i+2],16) for i in (0,2,4))
        im=Image.new('RGB',(720,720),(14,10,24)); d=ImageDraw.Draw(im)
        d.ellipse((40,40,680,680),fill=rgb); d.text((360,350),p['nombre'][0],fill='white',font=fnt,anchor='mm')
        im.save(out,quality=90); print(p['id'],'placeholder')
