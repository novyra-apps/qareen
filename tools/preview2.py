import math, re, json
from PIL import Image, ImageDraw, ImageFont

W,H=1080,2340
BG=(9,11,16); CARD=(18,23,34); CARD2=(26,33,48); LINE=(42,52,68); TXT=(242,245,250); DIM=(140,151,168)
TH_A=[(37,227,211),(255,159,69),(123,232,107),(127,216,255),(255,90,60),(255,209,102)]
TH_B=[(255,61,139),(166,107,255),(33,199,199),(234,246,255),(255,201,60),(244,241,234)]
THN=["نيون","غروب","غابة","جليد","نار","ذهب"]
FONT="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
FONTB="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
def F(sz, bold=False): return ImageFont.truetype(FONTB if bold else FONT, int(sz))
def ar(n):
    return str(n).translate(str.maketrans("0123456789","٠١٢٣٤٥٦٧٨٩"))
m=W*0.07; bw=W-2*m
R={}
R['continue']=(m,H*0.500,m+bw,H*0.585); R['levels']=(m,H*0.610,m+bw,H*0.685); R['settings']=(m,H*0.710,m+bw,H*0.785)
R['back']=(W-m-W*0.20,H*0.040,W-m,H*0.092)
tw=(bw-3*W*0.02)/4
R['tabs']=[(m+i*(tw+W*0.02),H*0.125,m+i*(tw+W*0.02)+tw,H*0.180) for i in range(4)]
cw=(bw-4*W*0.022)/5; ch=H*0.118
R['cells']=[(m+(i%5)*(cw+W*0.022), H*0.255+(i//5)*(ch+H*0.045), m+(i%5)*(cw+W*0.022)+cw, H*0.255+(i//5)*(ch+H*0.045)+ch) for i in range(10)]
R['sound']=(W-m-W*0.20,H*0.175,W-m,H*0.235); R['hapt']=(W-m-W*0.20,H*0.265,W-m,H*0.325)
sw=(bw-2*W*0.025)/3
R['sw']=[(m+(i%3)*(sw+W*0.025), H*0.430+(i//3)*H*0.105, m+(i%3)*(sw+W*0.025)+sw, H*0.430+(i//3)*H*0.105+H*0.085) for i in range(6)]
R['reset']=(m+bw*0.2,H*0.760,m+bw*0.8,H*0.815)
R['pause']=(W-m-W*0.085,H*0.018,W-m,H*0.068)

def rr(d,r,rad,fill=None,outline=None,w=3):
    w=int(w); rad=float(rad)
    d.rounded_rectangle([int(v) for v in r],radius=rad,fill=fill,outline=outline,width=w)
def txt(d,s,xy,size,color,anchor='mm',bold=False):
    d.text(xy,s,font=F(size,bold),fill=color,anchor=anchor,direction='rtl',language='ar')

def menu():
    img=Image.new('RGB',(W,H),BG); d=ImageDraw.Draw(img,'RGBA')
    for i in range(20,0,-1):
        f=i/20; rr2=60*3*f
        d.ellipse([W/2+0.35*540-rr2,H*0.30-rr2,W/2+0.35*540+rr2,H*0.30+rr2],fill=TH_A[0]+(int(70*(1-f)**1.6),))
        d.ellipse([W/2-0.35*540-rr2,H*0.30-rr2,W/2-0.35*540+rr2,H*0.30+rr2],fill=TH_B[0]+(int(70*(1-f)**1.6),))
    d.ellipse([W/2+0.35*540-28,H*0.30-28,W/2+0.35*540+28,H*0.30+28],fill=TH_A[0])
    d.ellipse([W/2-0.35*540-28,H*0.30-28,W/2-0.35*540+28,H*0.30+28],fill=TH_B[0])
    txt(d,"توأم",(W/2,H*0.135),W*0.145,TXT,'ms',True)
    txt(d,"شخصيتان بإصبع واحد",(W/2,H*0.175),W*0.040,DIM,'ms')
    rr(d,R['continue'],R['continue'][3]-R['continue'][1] if False else (R['continue'][3]-R['continue'][1])*0.32,TH_A[0])
    txt(d,"تابع — ٥",(W/2,(R['continue'][1]+R['continue'][3])/2),(R['continue'][3]-R['continue'][1])*0.36,(7,16,15),'mm',True)
    rr(d,R['levels'],(R['levels'][3]-R['levels'][1])*0.32,CARD,LINE,3)
    txt(d,"المراحل",(W/2,(R['levels'][1]+R['levels'][3])/2),(R['levels'][3]-R['levels'][1])*0.34,TXT)
    rr(d,R['settings'],(R['settings'][3]-R['settings'][1])*0.32,CARD,LINE,3)
    txt(d,"الإعدادات",(W/2,(R['settings'][1]+R['settings'][3])/2),(R['settings'][3]-R['settings'][1])*0.34,TXT)
    txt(d,"أكملت ٤ من ٤٠",(W/2,H*0.845),W*0.034,DIM,'ms')
    return img

def levels():
    img=Image.new('RGB',(W,H),BG); d=ImageDraw.Draw(img,'RGBA')
    txt(d,"المراحل",(W*0.07,H*0.075),W*0.062,TXT,'ls')
    rr(d,R['back'],(R['back'][3]-R['back'][1])*0.32,CARD,LINE,2.5)
    txt(d,"رجوع",((R['back'][0]+R['back'][2])/2,(R['back'][1]+R['back'][3])/2),(R['back'][3]-R['back'][1])*0.34,TXT)
    names=["بداية","حركة","بوابات","شد"]
    for i,r in enumerate(R['tabs']):
        act=i==0; unl=i==0
        rr(d,r,(r[3]-r[1])*0.34,(13,150,140) if act else CARD,None if act else LINE,2)
        txt(d,ar(i+1)+" "+names[i],((r[0]+r[2])/2,(r[1]+r[3])/2),(r[3]-r[1])*0.34,(7,16,15) if act else (TXT if unl else DIM))
    txt(d,"جدران ثابتة",(W/2,H*0.213),W*0.034,DIM,'ms')
    cleared={0,1,2}
    for i,r in enumerate(R['cells']):
        if i in cleared:
            rr(d,r,(r[3]-r[1])*0.26,(20,60,60),(14,120,115),2)
            txt(d,ar(i+1),((r[0]+r[2])/2,(r[1]+r[3])/2),(r[3]-r[1])*0.34,TH_A[0])
        elif i<6:
            rr(d,r,(r[3]-r[1])*0.26,CARD,LINE,2.5)
            txt(d,ar(i+1),((r[0]+r[2])/2,(r[1]+r[3])/2),(r[3]-r[1])*0.34,TXT)
        else:
            rr(d,r,(r[3]-r[1])*0.26,(13,17,25),(27,34,48),2)
            cx,cy=(r[0]+r[2])/2,(r[1]+r[3])/2; s=r[3]-r[1]
            d.rounded_rectangle([cx-s*0.10,cy-s*0.02,cx+s*0.10,cy+s*0.12],radius=s*0.03,fill=(68,80,106))
            d.arc([cx-s*0.07,cy-s*0.14,cx+s*0.07,cy+s*0.0],180,360,fill=(68,80,106),width=max(2,int(s*0.025)))
    txt(d,"العالم ١ من ٤",(W/2,H*0.600),W*0.034,DIM,'ms')
    txt(d,"أكملت ٣ من ٤٠",(W/2,H*0.900),W*0.034,(90,100,120),'ms')
    return img

def settings():
    img=Image.new('RGB',(W,H),BG); d=ImageDraw.Draw(img,'RGBA')
    txt(d,"الإعدادات",(W*0.07,H*0.075),W*0.062,TXT,'ls')
    rr(d,R['back'],(R['back'][3]-R['back'][1])*0.32,CARD,LINE,2.5)
    txt(d,"رجوع",((R['back'][0]+R['back'][2])/2,(R['back'][1]+R['back'][3])/2),(R['back'][3]-R['back'][1])*0.34,TXT)
    txt(d,"الصوت",(W*0.07,H*0.212),W*0.044,TXT,'ls')
    txt(d,"الاهتزاز",(W*0.07,H*0.302),W*0.044,TXT,'ls')
    for key,on in (('sound',True),('hapt',True)):
        r=R[key]; h=r[3]-r[1]
        rr(d,r,h*0.5,(13,150,140),TH_A[0],2.5)
        kx=r[2]-h*0.5
        d.ellipse([kx-h*0.34,r[1]+h*0.16,kx+h*0.34,r[3]-h*0.16],fill=TH_A[0])
    txt(d,"الألوان",(W*0.07,H*0.395),W*0.044,TXT,'ls')
    for i,r in enumerate(R['sw']):
        unl=i<3; sel=i==0
        rr(d,r,(r[3]-r[1])*0.28,CARD2 if sel else CARD,TH_A[i] if sel else LINE,3.5 if sel else 2)
        cy=r[1]+(r[3]-r[1])*0.34
        d.ellipse([r[0]+r[2]*0.22-r[0]*0.22-16,cy-16,r[0]+r[2]*0.22-r[0]*0.22+16,cy+16],fill=TH_A[i] if unl else (42,51,70))
        d.ellipse([r[0]+r[2]*0.52-r[0]*0.52-16,cy-16,r[0]+r[2]*0.52-r[0]*0.52+16,cy+16],fill=TH_B[i] if unl else (42,51,70))
        txt(d,THN[i] if unl else "أكمل ٢٠",(r[0]+r[2]*0.52-r[0]*0.52,r[3]-(r[3]-r[1])*0.13),(r[3]-r[1])*0.22,TXT if unl else DIM)
    rr(d,R['reset'],(R['reset'][3]-R['reset'][1])*0.32,None,(255,90,110),2.5)
    txt(d,"تصفير التقدم",((R['reset'][0]+R['reset'][2])/2,(R['reset'][1]+R['reset'][3])/2),(R['reset'][3]-R['reset'][1])*0.34,(255,90,110))
    txt(d,"توأم ٠٫٢",(W/2,H*0.93),W*0.030,(57,67,90),'ms')
    return img

# ---- play field from real level data ----
src=open('/downloads/tawam/app/src/app/novyra/tawam/Levels.java').read()
lv=[]
for mm in re.finditer(r'new Lv\(([\d.]+)f,([\d.]+)f, new Ob\[\]\{(.*?)\}, new Ob\[\]\{(.*?)\}\)', src):
    def parse(b):
        return [dict(u=float(o.group(1)),v=float(o.group(2)),w=float(o.group(3)),h=float(o.group(4)),kind=int(o.group(5)),
                     amp=float(o.group(6)),per=float(o.group(7)),ph=float(o.group(8)))
                for o in re.finditer(r'new Ob\(([-\d.]+)f,([-\d.]+)f,([-\d.]+)f,([-\d.]+)f,(\d),([-\d.]+)f,([-\d.]+)f,([-\d.]+)f\)', b)]
    lv.append(dict(doorU=float(mm.group(1)),dh=float(mm.group(2)),A=parse(mm.group(3)),B=parse(mm.group(4))))

def play(idx=23, t=0.0, u=0.42, v=0.55, theme=0):
    topPad=H*0.085; fieldH=H-topPad; halfW=W/2; axis=W/2; r=W*0.026
    A=TH_A[theme]; B=TH_B[theme]
    img=Image.new('RGB',(W,H),BG); d=ImageDraw.Draw(img,'RGBA')
    L=lv[idx]
    d.line([axis,topPad,axis,H],fill=(255,255,255,18),width=2)
    din,dout=L['doorU']-L['dh'],L['doorU']+L['dh']
    ax1,ax2=axis+din*halfW,axis+dout*halfW; bx1,bx2=axis-dout*halfW,axis-din*halfW
    for seg in [(0,bx1),(bx2,ax1),(ax2,W)]:
        d.line([seg[0],topPad,seg[1],topPad],fill=(255,255,255,85),width=3)
    for x,col in ((axis+L['doorU']*halfW,A),(axis-L['doorU']*halfW,B)):
        near=abs(u-L['doorU'])<=L['dh']; base=0x8A if near else 0x40
        h=fieldH*0.13; bands=7; bh=h/bands
        for i in range(bands):
            f=1-i/bands
            d.rectangle([x-L['dh']*halfW,topPad+i*bh,x+L['dh']*halfW,topPad+(i+1)*bh],fill=col+(int(base*f*f),))
        d.line([x-L['dh']*halfW,topPad,x+L['dh']*halfW,topPad],fill=col+((0xDD if near else 0x77),),width=4 if near else 3)
    for obs,side in ((L['A'],1),(L['B'],-1)):
        for o in obs:
            ou,ov=o['u'],o['v']; opened=False
            if o['kind']==1: ou+=o['amp']*math.sin(2*math.pi*t/o['per']+o['ph'])
            elif o['kind']==2: ov+=o['amp']*math.sin(2*math.pi*t/o['per']+o['ph'])
            elif o['kind']==3: opened=math.sin(2*math.pi*t/o['per']+o['ph'])<=0.30
            cx=axis+side*ou*halfW; cy=topPad+(1-ov)*fieldH
            hw=o['w']*halfW/2; hh=o['h']*fieldH/2
            box=[cx-hw,cy-hh,cx+hw,cy+hh]; rad=min(hw,hh)*0.55
            if opened: d.rounded_rectangle(box,radius=rad,outline=(255,111,165,48),width=2)
            else: d.rounded_rectangle(box,radius=rad,fill=(27,34,48,255),outline=(59,74,99,255),width=3)
    for x,col in ((axis+u*halfW,A),(axis-u*halfW,B)):
        g=Image.new('RGBA',(W,H),(0,0,0,0)); gd=ImageDraw.Draw(g)
        for i in range(18,0,-1):
            f=i/18; rr3=r*3*f
            gd.ellipse([x-rr3,topPad+(1-v)*fieldH-rr3,x+rr3,topPad+(1-v)*fieldH+rr3],fill=col+(int(120*(1-f)**1.7),))
        img=Image.alpha_composite(img.convert('RGBA'),g).convert('RGB'); d=ImageDraw.Draw(img,'RGBA')
        d.ellipse([x-r,topPad+(1-v)*fieldH-r,x+r,topPad+(1-v)*fieldH+r],fill=col+(255,))
        d.ellipse([x-r*0.62,topPad+(1-v)*fieldH-r*0.64,x-r*0.0,topPad+(1-v)*fieldH-r*0.02],fill=(255,255,255,70))
    txt(d,"٣ من ١٠",(axis,topPad*0.46),W*0.040,(204,210,220),'ms')
    txt(d,"بوابات",(axis,topPad*0.80),W*0.030,(119,119,119),'ms')
    rr(d,R['pause'],(R['pause'][3]-R['pause'][1])*0.32,(0,0,0,40),(255,255,255,60),2)
    bx=(R['pause'][0]+R['pause'][2])/2; by=(R['pause'][1]+R['pause'][3])/2
    bh=R['pause'][3]-R['pause'][1]
    d.rectangle([bx-bh*0.22,by-bh*0.17,bx-bh*0.07,by+bh*0.17],fill=(230,230,230))
    d.rectangle([bx+bh*0.07,by-bh*0.17,bx+bh*0.22,by+bh*0.17],fill=(230,230,230))
    return img

ims=[menu(),levels(),settings(),play()]
w=int(W*0.40); h=int(H*0.40)
sheet=Image.new('RGB',(w*4+30,h),(25,25,25))
for i,im in enumerate(ims): sheet.paste(im.resize((w,h)),(i*(w+10),0))
sheet.save('/downloads/tawam/ui_sheet.png'); print('ok', sheet.size)
