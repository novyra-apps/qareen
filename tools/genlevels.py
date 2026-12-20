import numpy as np, heapq, math

W=1080.0; H=2340.0; topPad=0.085*H; fieldH=H-topPad; halfW=W/2.0; R=0.026*W

def ob(u,v,w,h,kind='s',amp=0.0,per=1.0,ph=0.0):
    return dict(u=u,v=v,w=w,h=h,kind=kind,amp=amp,per=per,ph=ph)

def L(doorU, doorHalf, A, B):
    return dict(doorU=doorU,doorHalf=doorHalf,A=A,B=B)

levels=[
 L(0.15,0.10,[ob(0.525,0.45,0.45,0.10)],[]),
 L(0.42,0.10,[ob(0.21,0.38,0.42,0.08)],[ob(0.79,0.64,0.42,0.08)]),
 L(0.60,0.10,[ob(0.775,0.32,0.45,0.08), ob(0.24,0.59,0.48,0.08)],
              [ob(0.13,0.32,0.26,0.08), ob(0.86,0.59,0.28,0.08)]),
 L(0.30,0.10,[ob(0.31,0.40,0.62,0.08), ob(0.775,0.74,0.45,0.08)],
              [ob(0.69,0.58,0.62,0.08)]),
 L(0.24,0.10,[ob(0.75,0.275,0.50,0.07), ob(0.28,0.455,0.56,0.07), ob(0.67,0.635,0.66,0.07)],
              [ob(0.10,0.275,0.20,0.07), ob(0.92,0.455,0.16,0.07), ob(0.07,0.635,0.14,0.07)]),
 L(0.45,0.10,[ob(0.775,0.335,0.45,0.07)],
              [ob(0.35,0.55,0.50,0.05,'v',0.10,2.0,0.0), ob(0.175,0.785,0.35,0.07)]),
 L(0.72,0.10,[ob(0.19,0.45,0.38,0.05,'v',0.09,1.8,0.0), ob(0.71,0.33,0.58,0.06)],
              [ob(0.82,0.62,0.36,0.05,'v',0.09,1.8,math.pi), ob(0.30,0.785,0.60,0.06)]),
 L(0.50,0.12,[ob(0.50,0.435,1.00,0.07,'b',0.0,2.2,0.0), ob(0.75,0.25,0.50,0.06)],
              [ob(0.50,0.655,1.00,0.07,'b',0.0,2.2,math.pi), ob(0.25,0.83,0.50,0.06)]),
 L(0.60,0.10,[ob(0.89,0.54,0.22,0.68), ob(0.50,0.52,0.18,0.05,'v',0.09,1.7,0.0)],
              [ob(0.11,0.54,0.22,0.68), ob(0.225,0.78,0.45,0.06)]),
 L(0.30,0.09,[ob(0.25,0.295,0.50,0.07), ob(0.68,0.475,0.52,0.07), ob(0.76,0.815,0.48,0.07)],
              [ob(0.89,0.295,0.22,0.07), ob(0.08,0.475,0.16,0.07), ob(0.55,0.66,0.50,0.05,'v',0.08,1.7,0.0)]),
 L(0.27,0.09,[ob(0.675,0.275,0.65,0.07), ob(0.27,0.55,0.10,0.10,'u',0.30,1.4,0.0), ob(0.60,0.78,0.40,0.07)],
              [ob(0.06,0.275,0.12,0.07), ob(0.30,0.72,0.45,0.05,'v',0.10,1.5,1.0)]),
 L(0.26,0.075,[ob(0.26,0.23,0.52,0.07), ob(0.49,0.36,0.42,0.05,'v',0.07,1.3,0.0),
               ob(0.04,0.49,0.08,0.07), ob(0.70,0.83,0.60,0.07)],
              [ob(0.93,0.23,0.14,0.07), ob(0.34,0.49,0.62,0.07), ob(0.40,0.66,0.50,0.05,'v',0.09,1.1,0.5),
               ob(0.075,0.83,0.15,0.07)]),
]

UG=np.arange(0.0,1.0001,0.01); VG=np.arange(0.0,1.0001,0.01)
UU,VV=np.meshgrid(UG,VG,indexing='ij')
def pos(o,t):
    u,v=o['u'],o['v']
    if o['kind']=='u': u+=o['amp']*math.sin(2*math.pi*t/o['per']+o['ph'])
    if o['kind']=='v': v+=o['amp']*math.sin(2*math.pi*t/o['per']+o['ph'])
    return u,v
def field(obs,t):
    F=np.full(UU.shape,1e9)
    for o in obs:
        if o['kind']=='b' and math.sin(2*math.pi*t/o['per']+o['ph'])<=0: continue
        ou,ov=pos(o,t)
        dx=np.abs(UU-ou)*halfW-o['w']*halfW/2
        dy=np.abs(VV-ov)*fieldH-o['h']*fieldH/2
        d=np.hypot(np.maximum(dx,0),np.maximum(dy,0))
        inside=(dx<0)&(dy<0)
        d=np.where(inside,-np.minimum(-dx,-dy),d)
        F=np.minimum(F,d)
    return F
def maximin(F,start,goal_mask):
    ni,nj=F.shape
    best=np.full(F.shape,-1.0)
    si,sj=start
    best[si,sj]=F[si,sj]
    pq=[(-best[si,sj],si,sj)]
    while pq:
        nb,i,j=heapq.heappop(pq); nb=-nb
        if nb<best[i,j]-1e-9: continue
        if goal_mask[i,j]: return nb,i,j
        for di,dj in ((1,0),(-1,0),(0,1),(0,-1),(1,1),(1,-1),(-1,1),(-1,-1)):
            a,b=i+di,j+dj
            if 0<=a<ni and 0<=b<nj:
                val=min(nb,F[a,b])
                if val>best[a,b]:
                    best[a,b]=val; heapq.heappush(pq,(-val,a,b))
    return -1,0,0
def idx(u): return int(round(u/0.01))

ok=True
for n,lv in enumerate(levels,1):
    obs=[o for o in (lv['A']+lv['B']) if o['kind']!='b']
    phases=[0.0]
    for o in obs:
        if o['kind'] in 'uv':
            phases += [o['per']*k/6.0 for k in range(6)]
    vals=[]
    for t in phases:
        F=field(obs,t)
        gm=np.zeros(F.shape,bool)
        for i in range(F.shape[0]):
            if abs(UG[i]-lv['doorU'])<=lv['doorHalf']:
                gm[i,-1]=True; gm[i,-2]=True
        b,bi,bj=maximin(F,(idx(0.5),idx(0.06)),gm)
        vals.append(b)
    vals.sort()
    best=vals[-1]; med=vals[len(vals)//2]; worst=vals[0]
    good = best>R*1.12 and med>R*0.62
    ok=ok and good
    print(f"L{n:2d} best={best:6.1f} median={med:6.1f} worst={worst:6.1f} need_best>{R*1.12:.1f} need_med>{R*0.62:.1f} {'OK' if good else 'FIX'}")
print("ALL OK" if ok else "SOME TOO TIGHT")

def fnum(x): return f"{x:.4f}f"
o=[]
o.append("package app.novyra.tawam;\n\nfinal class Levels {\n")
o.append("    static final class Ob {\n        float u,v,w,h,amp,period,phase; int kind; // 0 static, 1 osc-u, 2 osc-v, 3 blink\n        Ob(float u,float v,float w,float h,int kind,float amp,float period,float phase){\n            this.u=u; this.v=v; this.w=w; this.h=h; this.kind=kind; this.amp=amp; this.period=period; this.phase=phase;\n        }\n    }\n")
o.append("    static final class Lv {\n        float doorU, doorHalf; Ob[] a, b;\n        Lv(float doorU,float doorHalf,Ob[] a,Ob[] b){ this.doorU=doorU; this.doorHalf=doorHalf; this.a=a; this.b=b; }\n    }\n")
o.append("    static final Lv[] ALL = {\n")
kmap={'s':0,'u':1,'v':2,'b':3}
for lv in levels:
    def arr(lst):
        items=[f"new Ob({fnum(x['u'])},{fnum(x['v'])},{fnum(x['w'])},{fnum(x['h'])},{kmap[x['kind']]},{fnum(x['amp'])},{fnum(x['per'])},{fnum(x['ph'])})" for x in lst]
        return "new Ob[]{"+", ".join(items)+"}"
    o.append(f"        new Lv({fnum(lv['doorU'])},{fnum(lv['doorHalf'])}, {arr(lv['A'])}, {arr(lv['B'])}),\n")
o.append("    };\n}\n")
open('/downloads/tawam/app/src/app/novyra/tawam/Levels.java','w').write(''.join(o))
print("wrote Levels.java")
