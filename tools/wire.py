from PIL import Image, ImageDraw, ImageFont
W,H=1080,2340
f=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 34)
fs=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 26)
fb=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 90)
def rects():
    m=W*0.07; bw=W-2*m
    d={}
    d['continue']=(m,H*0.500,m+bw,H*0.585)
    d['levelsbtn']=(m,H*0.610,m+bw,H*0.685)
    d['settingsbtn']=(m,H*0.710,m+bw,H*0.785)
    d['back']=(W-m-W*0.20,H*0.040,W-m,H*0.092)
    tw=(bw-3*W*0.02)/4
    d['tabs']=[(m+i*(tw+W*0.02),H*0.125,m+i*(tw+W*0.02)+tw,H*0.180) for i in range(4)]
    cw=(bw-4*W*0.022)/5; ch=H*0.135
    d['cells']=[(m+(i%5)*(cw+W*0.022), H*0.230+(i//5)*(ch+H*0.040), m+(i%5)*(cw+W*0.022)+cw, H*0.230+(i//5)*(ch+H*0.040)+ch) for i in range(10)]
    d['sound']=(W-m-W*0.20,H*0.175,W-m,H*0.235)
    d['hapt']=(W-m-W*0.20,H*0.265,W-m,H*0.325)
    sw=(bw-2*W*0.025)/3
    d['sw']=[(m+(i%3)*(sw+W*0.025), H*0.430+(i//3)*H*0.105, m+(i%3)*(sw+W*0.025)+sw, H*0.430+(i//3)*H*0.105+H*0.085) for i in range(6)]
    d['reset']=(m+bw*0.2,H*0.760,m+bw*0.8,H*0.815)
    d['pause']=(W-m-W*0.085,H*0.018,W-m,H*0.068)
    return d
d=rects()
def screen(kind):
    img=Image.new('RGB',(W,H),(9,11,16)); g=ImageDraw.Draw(img,'RGBA')
    def bx(r,fill=(18,23,34,255),outline=(42,52,68,255),label=None,ls=34):
        g.rounded_rectangle(r,radius=(r[3]-r[1])*0.3,fill=fill,outline=outline,width=3)
        if label: g.text(((r[0]+r[2])/2,(r[1]+r[3])/2),label,font=f,anchor='mm',fill=(240,245,250))
    if kind=='menu':
        g.text((W/2,H*0.135),"TAWAM",font=fb,anchor='ms',fill=(255,255,255))
        g.text((W/2,H*0.175),"two characters, one thumb",font=fs,anchor='ms',fill=(140,151,168))
        g.ellipse([W/2+0.35*540-30,H*0.30-30,W/2+0.35*540+30,H*0.30+30],fill=(37,227,211))
        g.ellipse([W/2-0.35*540-30,H*0.30-30,W/2-0.35*540+30,H*0.30+30],fill=(255,61,139))
        bx(d['continue'],fill=(37,227,211,255),label='CONTINUE')
        bx(d['levelsbtn'],label='LEVELS')
        bx(d['settingsbtn'],label='SETTINGS')
        g.text((W/2,H*0.845),"cleared 0 of 40",font=fs,anchor='ms',fill=(140,151,168))
    if kind=='levels':
        g.text((W*0.07,H*0.075),"LEVELS",font=f,anchor='ls',fill=(255,255,255))
        bx(d['back'],label='BACK',ls=28)
        for i,r in enumerate(d['tabs']):
            bx(r,fill=(37,227,211,255) if i==0 else (18,23,34,255),label=str(i+1),ls=30)
        g.text((W/2,H*0.208),"world note",font=fs,anchor='ms',fill=(140,151,168))
        for i,r in enumerate(d['cells']):
            bx(r,label=str(i+1),ls=60)
        g.text((W/2,H*0.605),"world 1 of 4",font=fs,anchor='ms',fill=(140,151,168))
    if kind=='settings':
        g.text((W*0.07,H*0.075),"SETTINGS",font=f,anchor='ls',fill=(255,255,255))
        bx(d['back'],label='BACK',ls=28)
        g.text((W*0.07,H*0.212),"Sound",font=f,anchor='ls',fill=(255,255,255))
        bx(d['sound'],label='on',ls=28)
        g.text((W*0.07,H*0.302),"Haptics",font=f,anchor='ls',fill=(255,255,255))
        bx(d['hapt'],label='on',ls=28)
        g.text((W*0.07,H*0.395),"Colours",font=f,anchor='ls',fill=(255,255,255))
        for i,r in enumerate(d['sw']): bx(r,label='theme '+str(i+1),ls=26)
        bx(d['reset'],fill=(40,20,28,255),outline=(255,90,110,255),label='RESET',ls=28)
    if kind=='play':
        g.line([W/2,199,W/2,H],fill=(255,255,255,25),width=2)
        g.text((W/2,199*0.46),"3 / 10",font=fs,anchor='ms',fill=(230,235,245))
        g.text((W/2,199*0.80),"start",font=fs,anchor='ms',fill=(120,130,150))
        bx(d['pause'],fill=(10,12,18,120),label='II',ls=26)
        g.ellipse([W/2+0.3*540-30,199+0.5*2141-30,W/2+0.3*540+30,199+0.5*2141+30],fill=(37,227,211))
        g.ellipse([W/2-0.3*540-30,199+0.5*2141-30,W/2-0.3*540+30,199+0.5*2141+30],fill=(255,61,139))
        g.text((W/2,H*0.925),"drag hint",font=fs,anchor='ms',fill=(140,151,168))
    return img
ims=[screen(k) for k in ['menu','levels','settings','play']]
w=int(W*0.40); h=int(H*0.40)
sheet=Image.new('RGB',(w*4+30,h),(25,25,25))
for i,im in enumerate(ims): sheet.paste(im.resize((w,h)),(i*(w+10),0))
sheet.save('/downloads/tawam/wire_sheet.png'); print(sheet.size)
