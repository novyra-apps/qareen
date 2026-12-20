import re, math
from PIL import Image, ImageDraw
src=open('/downloads/tawam/app/src/app/novyra/tawam/Levels.java').read()
lv=[]
for m in re.finditer(r'new Lv\(([\d.]+)f,([\d.]+)f, new Ob\[\]\{(.*?)\}, new Ob\[\]\{(.*?)\}\)', src):
    doorU=float(m.group(1)); dh=float(m.group(2))
    def parse(block):
        out=[]
        for o in re.finditer(r'new Ob\(([-\d.]+)f,([-\d.]+)f,([-\d.]+)f,([-\d.]+)f,(\d),([-\d.]+)f,([-\d.]+)f,([-\d.]+)f\)', block):
            out.append(dict(u=float(o.group(1)),v=float(o.group(2)),w=float(o.group(3)),h=float(o.group(4)),
                            kind=int(o.group(5)),amp=float(o.group(6)),per=float(o.group(7)),ph=float(o.group(8))))
        return out
    lv.append(dict(doorU=doorU,dh=dh,A=parse(m.group(3)),B=parse(m.group(4))))
print("levels parsed:",len(lv))
W,H=1080,2340
topPad=H*0.085; fieldH=H-topPad; halfW=W/2; axis=W/2; r=W*0.026
BG=(10,12,17); COL_A=(37,227,211); COL_B=(255,61,139)
def yOf(v): return topPad+(1-v)*fieldH
def render(idx,t,u,v,path):
    img=Image.new('RGB',(W,H),BG); d=ImageDraw.Draw(img,'RGBA'); L=lv[idx]
    d.line([axis,topPad,axis,H], fill=(255,255,255,18), width=2)
    din,dout=L['doorU']-L['dh'],L['doorU']+L['dh']
    ax1,ax2=axis+din*halfW,axis+dout*halfW; bx1,bx2=axis-dout*halfW,axis-din*halfW
    for seg in [(0,bx1),(bx2,ax1),(ax2,W)]:
        d.line([seg[0],topPad,seg[1],topPad], fill=(255,255,255,85), width=3)
    for x,col in ((axis+L['doorU']*halfW,COL_A),(axis-L['doorU']*halfW,COL_B)):
        near=abs(u-L['doorU'])<=L['dh']; base=0x8A if near else 0x40
        h=fieldH*0.13; bands=7; bh=h/bands
        for i in range(bands):
            f=1-i/bands; a=int(base*f*f)
            d.rectangle([x-L['dh']*halfW, topPad+i*bh, x+L['dh']*halfW, topPad+(i+1)*bh], fill=col+(a,))
        d.line([x-L['dh']*halfW,topPad,x+L['dh']*halfW,topPad], fill=col+((0xDD if near else 0x77),), width=4 if near else 3)
    for obs,side in ((L['A'],1),(L['B'],-1)):
        for o in obs:
            ou,ov=o['u'],o['v']; opened=False
            if o['kind']==1: ou+=o['amp']*math.sin(2*math.pi*t/o['per']+o['ph'])
            elif o['kind']==2: ov+=o['amp']*math.sin(2*math.pi*t/o['per']+o['ph'])
            elif o['kind']==3: opened=math.sin(2*math.pi*t/o['per']+o['ph'])<=0
            cx=axis+side*ou*halfW; cy=yOf(ov); hw=o['w']*halfW/2; hh=o['h']*fieldH/2
            box=[cx-hw,cy-hh,cx+hw,cy+hh]; rad=min(hw,hh)*0.55
            if opened: d.rounded_rectangle(box,radius=rad,outline=(255,111,165,48),width=2)
            else: d.rounded_rectangle(box,radius=rad,fill=(27,34,48,255),outline=(59,74,99,255),width=3)
    for x,col in ((axis+u*halfW,COL_A),(axis-u*halfW,COL_B)):
        g=Image.new('RGBA',(W,H),(0,0,0,0)); gd=ImageDraw.Draw(g)
        for i in range(18,0,-1):
            f=i/18; rr=r*3.0*f; a=int(120*(1-f)**1.7)
            gd.ellipse([x-rr,yOf(v)-rr,x+rr,yOf(v)+rr], fill=col+(a,))
        img=Image.alpha_composite(img.convert('RGBA'),g).convert('RGB'); d=ImageDraw.Draw(img,'RGBA')
        d.ellipse([x-r,yOf(v)-r,x+r,yOf(v)+r], fill=col+(255,))
        d.ellipse([x-r*0.62,yOf(v)-r*0.64,x-r*0.0,yOf(v)-r*0.02], fill=(255,255,255,70))
    img.save(path)
render(0,0.0,0.5,0.055,'/downloads/tawam/prev_L1_start.png')
render(4,0.0,0.30,0.20,'/downloads/tawam/prev_L5.png')
render(7,1.5,0.50,0.50,'/downloads/tawam/prev_L8_blink.png')
render(11,0.6,0.26,0.44,'/downloads/tawam/prev_L12.png')
print("rendered")
