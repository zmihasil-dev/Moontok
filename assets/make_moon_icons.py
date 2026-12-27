from PIL import Image, ImageDraw
from pathlib import Path
import math
root=Path(__file__).resolve().parents[1]
palettes=[('violet','#13062e','#c895ff','#ffffff'),('arctic','#032736','#49f5e1','#edffff'),('rose','#470f30','#ff799e','#ffedc5'),('solar','#25140b','#ffae3c','#fffacf')]
def star(d,x,y,r,c):
    d.polygon([(x+math.cos(i*math.pi/4)*r*(.32 if i%2 else 1), y+math.sin(i*math.pi/4)*r*(.32 if i%2 else 1)) for i in range(8)],c)
def design(k,b,a,w):
    im=Image.new('RGB',(800,800),b)
    d=ImageDraw.Draw(im)
    if k==0:
        d.ellipse((145,145,655,655),a)
        d.ellipse((262,88,717,543),b)
        star(d,500,310,118,w);star(d,380,415,39,w)
    if k==1:
        d.ellipse((203,203,597,597),a)
        d.ellipse((248,230,554,532),b)
        d.polygon([(357,294),(357,471),(488,382)],w)
        d.arc((85,315,715,501),0,180,w,33)
        star(d,615,218,58,w)
    if k==2:
        for i in range(7):
            h=[90,220,375,500,290,180,90][i]
            d.rounded_rectangle((156+i*72,400-h/2,207+i*72,400+h/2),26,w if i==3 else a)
        star(d,553,185,69,w)
    if k==3:
        d.ellipse((162,162,638,638),a)
        for i in range(5): d.rectangle((120,405+i*43,680,416+i*45),b)
        d.polygon([(334,260),(334,534),(540,397)],b)
        star(d,612,202,67,w)
    if k==4:
        d.line([(164,562),(230,228),(400,433),(570,228),(636,562)],a,74,joint='curve')
        for x,y in [(164,562),(230,228),(570,228),(636,562)]: d.ellipse((x-37,y-37,x+37,y+37),a)
        star(d,400,210,76,w)
    if k==5:
        for i in range(8):
            angle=i*math.pi/4
            x,y=400+182*math.cos(angle),400+182*math.sin(angle)
            d.ellipse((x-69,y-69,x+69,y+69),a)
        d.ellipse((245,245,555,555),b);star(d,400,400,121,w)
    return im
for k in range(6):
    for name,b,a,w in palettes:
        design(k,b,a,w).resize((256,256),Image.Resampling.LANCZOS).save(root/f'icons/launcher/moon{k}{name}.png',optimize=True)
mask=design(0,'black','white','white').convert('L').resize((295,295),Image.Resampling.LANCZOS)
mono=Image.new('RGBA',(432,432),(255,255,255,0))
mono.paste((255,255,255,255),(68,68,363,363),mask)
mono.save(root/'assets/moontok/monochrome.png')
