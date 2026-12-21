"""Tawam level generator v2 - template levels, solvable by construction, verified by timed BFS.

World layout: 3 stacked rooms (field height LVH=3.0). Each room has gate rows: horizontal walls whose
open window is computed in BOTH characters' frames, so a gate is passable by the pair by design.
Hazards (moving bars, blinking full walls, spinners) sit between gates; a key opens a full-width
barrier in the middle room; 3 shards sit in risky spots.
"""
import numpy as np, math, random, json, sys

W=1080.0; H=2340.0; topPad=0.085*H; fieldH=H-topPad; halfW=W/2.0; R=0.026*W
LVH=3.0
DU=0.02; DV=0.03
UG=np.arange(0.0,1.0001,DU); VG=np.arange(0.0,LVH+0.0001,DV)
UU,VV=np.meshgrid(UG,VG,indexing='ij')

def pos(o,t):
    u,v=o['u'],o['v']
    if o['kind']=='c': return u, v+o['amp']*t
    if o['kind']=='u': u+=o['amp']*math.sin(2*math.pi*t/o['per']+o['ph'])
    if o['kind']=='v': v+=o['amp']*math.sin(2*math.pi*t/o['per']+o['ph'])
    return u,v
def angle(o,t): return o['ph']+2*math.pi*t/o['per']

def field(obs,t):
    F=np.full(UU.shape,1e9)
    for o in obs:
        if o['kind'] in ('b','k') and o.get('gate',False) and math.sin(2*math.pi*t/o['per']+o['ph'])<=0.30: continue
        ou,ov=pos(o,t)
        if o['kind']=='r':
            th=angle(o,t); cs,sn=math.cos(th),math.sin(th)
            ddx=(UU-ou)*halfW; ddy=(VV-ov)*fieldH
            lx=ddx*cs+ddy*sn; ly=-ddx*sn+ddy*cs
            bl=o['w']*halfW; hh=o['h']*halfW/2
            ex=np.maximum(np.maximum(-lx,lx-bl),0.0); ey=np.maximum(np.abs(ly)-hh,0.0)
            d=np.hypot(ex,ey)
            inside=(lx>0)&(lx<bl)&(np.abs(ly)<hh)
            d=np.where(inside,-np.minimum(np.minimum(lx,bl-lx),hh-np.abs(ly)),d)
        else:
            ex=np.abs(UU-ou)*halfW-o['w']*halfW/2
            ey=np.abs(VV-ov)*fieldH-o['h']*fieldH/2
            d=np.hypot(np.maximum(ex,0),np.maximum(ey,0))
            inside=(ex<0)&(ey<0)
            d=np.where(inside,-np.minimum(-ex,-ey),d)
        F=np.minimum(F,d)
    return F

DT=0.08; NT=210; DWELL=2

def build_usable(obs):
    free=[]
    for k in range(NT+DWELL):
        free.append(field(obs,k*DT)>R*1.02)
    out=[]
    for k in range(NT):
        m=free[k].copy()
        for q in range(1,DWELL+1): m &= free[k+q]
        out.append(m)
    return out

def reach(usable, start, goal_mask, maxu=1.4, maxv=0.9):
    du=max(1,int(round(maxu*DT/DU))); dv=max(1,int(round(maxv*DT/DV)))
    Rm=np.zeros(usable[0].shape,bool)
    si=min(max(int(round(start[0]/DU)),0),len(UG)-1)
    sj=min(max(int(round(start[1]/DV)),0),len(VG)-1)
    if not usable[0][si,sj]: return None
    Rm[si,sj]=True
    for k in range(NT-1):
        if (Rm & goal_mask).any(): return round((k+1)*DT,2)
        D=Rm.copy()
        for a in range(1,du+1):
            D[a:,:] |= Rm[:-a,:]; D[:-a,:] |= Rm[a:,:]
        R2=D.copy()
        for b in range(1,dv+1):
            D[:,b:] |= R2[:,:-b]; D[:,:-b] |= R2[:,b:]
        Rm = D & usable[k+1]
        if not Rm.any(): return None
    if (Rm & goal_mask).any(): return round(NT*DT,2)
    return None

def goal_point(u,v,tol=0.025):
    g=np.zeros(UU.shape,bool)
    for i in range(len(UG)):
        if abs(UG[i]-u)<=tol:
            for j in range(len(VG)):
                if abs(VG[j]-v)<=tol*2: g[i,j]=True
    return g

def goal_door(u,half):
    g=np.zeros(UU.shape,bool)
    for i in range(len(UG)):
        if abs(UG[i]-u)<=half: g[i,-1]=True; g[i,-2]=True
    return g

# ---------------- level template ----------------
def seg(obs, a, b, v, side, h=0.065):
    """One horizontal wall segment in that character's own player-u space."""
    if b-a<0.004: return
    obs.append(dict(u=(a+b)/2.0,v=v,w=b-a,h=h,kind='s',amp=0.0,per=1.0,ph=0.0,side=side))

def wall_world(obs,a,b,v,h=0.065):
    """One physical horizontal wall at world u in [a,b]; appears in both characters' lists."""
    if b-a<0.004: return
    seg(obs,a,b,v,'A'); seg(obs,2.0-a-b,b-a and 0 or 0,'B') if False else None
    seg(obs,(2.0-a-b)/2.0-0+0,0,v,'B') if False else None
    # char B frame: the same physical wall sits at [1-b,1-a]
    seg(obs,1.0-b,1.0-a,v,'B')

def gate(obs, v, rng, minw, prevc=0.5):
    """A gate row with two mirrored openings: the pair can only pass at u~c or u~1-c.
    c varies per row, so the thumb must shuttle between lanes."""
    hw=rng.uniform(minw/2, minw/2+0.025)
    lo,hi=hw+0.05,0.45-hw
    if prevc>0.28: lo2,hi2=lo,min(hi,0.20)
    else: lo2,hi2=max(lo,0.28),hi
    if lo2>=hi2: lo2,hi2=lo,hi
    for _ in range(40):
        c=rng.uniform(lo2,hi2)
        if abs(c-prevc)>0.12: break
    wall_world(obs,0.0,c-hw,v)
    wall_world(obs,c+hw,1.0-c-hw,v)
    wall_world(obs,1.0-c+hw,1.0,v)
    return (c-hw, c+hw), c

def bar(obs, v, rng, w=None, amp=None, per=None, kind='v'):
    w=w or rng.uniform(0.26,0.40)
    amp=amp if amp is not None else rng.uniform(0.14,0.24)
    per=per or rng.uniform(1.7,2.4)
    ph=rng.uniform(0,6.283)
    u=rng.uniform(w/2+0.03,1-w/2-0.03)
    for side in ('A','B'):
        obs.append(dict(u=u,v=v,w=w,h=0.055,kind=kind,amp=amp,per=per,ph=ph,side=side))

def blink(obs, v, rng, per=None, ph=None):
    per=per or rng.uniform(2.2,3.0)
    ph=rng.uniform(0,6.283) if ph is None else ph
    for side in ('A','B'):
        obs.append(dict(u=0.5,v=v,w=1.0,h=0.06,kind='b',amp=0.0,per=per,ph=ph,side=side,gate=True))

def spinner(obs, v, rng):
    u=rng.uniform(0.30,0.70)
    w=rng.uniform(0.34,0.48)
    per=rng.uniform(2.4,3.4)
    ph=rng.uniform(0,6.283)
    for side in ('A','B'):
        obs.append(dict(u=u,v=v,w=w,h=0.045,kind='r',amp=0.0,per=per,ph=ph,side=side))

def chase(obs, speed):
    for side in ('A','B'):
        obs.append(dict(u=0.5,v=-0.30,w=1.0,h=0.30,kind='c',amp=speed,per=1.0,ph=0.0,side=side,gate=False))

def keybar(obs, v):
    for side in ('A','B'):
        obs.append(dict(u=0.5,v=v,w=1.0,h=0.07,kind='k',amp=0.0,per=1.0,ph=0.0,side=side,gate=False))

def dist_at(o,u,v,t):
    """Clearance from one point to one obstacle at time t, same maths as field()."""
    ou,ov=pos(o,t)
    if o['kind']=='r':
        th=angle(o,t); cs,sn=math.cos(th),math.sin(th)
        ddx=(u-ou)*halfW; ddy=(v-ov)*fieldH
        lx=ddx*cs+ddy*sn; ly=-ddx*sn+ddy*cs
        bl=o['w']*halfW; hh=o['h']*halfW/2
        ex=max(max(-lx,lx-bl),0.0); ey=max(abs(ly)-hh,0.0)
        if lx>0 and lx<bl and abs(ly)<hh: return -min(min(lx,bl-lx),hh-abs(ly))
        return math.hypot(ex,ey)
    ex=abs(u-ou)*halfW-o['w']*halfW/2
    ey=abs(v-ov)*fieldH-o['h']*fieldH/2
    if ex<0 and ey<0: return -min(-ex,-ey)
    return math.hypot(max(ex,0),max(ey,0))

def clear_at(obs,u,v,ts=(0.0,0.7,1.4,2.1,2.8),clear=None):
    clear=clear or R*1.35
    for t in ts:
        for o in obs:
            if o['kind']=='b' and math.sin(2*math.pi*t/o['per']+o['ph'])<=0.30: continue
            if dist_at(o,u,v,t)<clear: return False
    return True

def make(ch, k, rng):
    frac=(ch*10+k)/49.0
    minw=[0.32,0.27,0.23,0.20,0.18][ch]
    obs=[]; windows=[]
    # ---- gate rows: 2 per room early, 3 per room later
    ngates=2 if frac<0.25 else 3
    rows=[]
    for room in range(3):
        offs=[0.30,0.72] if ngates==2 else [0.24,0.52,0.80]
        for o in offs:
            v=room+o+rng.uniform(-0.02,0.02)
            rows.append(v)
    rows.sort()
    prevc=0.5
    for idx,v in enumerate(rows):
        win,prevc=gate(obs,v,rng,minw,prevc)
        windows.append(win)
        # hazard between this gate and the next one
        if idx<len(rows)-1:
            gv=(v+rows[idx+1])/2.0
            if ch==0:
                if k>=6 and idx%3==1: bar(obs,gv,rng,amp=0.12,per=2.4)
            elif ch==1:
                if idx%2==0: bar(obs,gv,rng)
            elif ch==2:
                if idx%2==1: blink(obs,gv,rng)
                elif idx%3==0: bar(obs,gv,rng,amp=0.16)
            elif ch==3:
                if idx%3==1: spinner(obs,gv,rng)
                else: bar(obs,gv,rng)
            else:
                if idx%3==0: spinner(obs,gv,rng)
                elif idx%3==1: blink(obs,gv,rng)
                else: bar(obs,gv,rng,amp=0.20)
    # ---- key + barrier in the middle room (from level 4 on)
    keyU,keyV=None,None
    if ch>=1 or k>=3:
        barV=1.86+rng.uniform(-0.04,0.04)
        keybar(obs,barV)
        cands=[]
        for _ in range(60):
            ku=rng.choice([rng.uniform(0.10,0.30),rng.uniform(0.70,0.90)])
            kv=rng.uniform(1.30,1.70)
            if abs(kv-barV)<0.12: continue
            if clear_at(obs,ku,kv): keyU,keyV=ku,kv; break
        if keyU is None: keyU,keyV=0.5,1.55
    # ---- shards: one per room, at the edge of a gate window (risky)
    shards=[]
    for room in range(3):
        got=None
        for _ in range(40):
            w0,w1=windows[min(len(windows)-1, room*ngates)]
            if rng.random()<0.5:
                u=max(0.06,w0-rng.uniform(0.02,0.07))
            else:
                u=min(0.94,w1+rng.uniform(0.02,0.07))
            v=room+rng.uniform(0.34,0.90)
            if clear_at(obs,u,v): got=(round(u,3),round(v,3)); break
        shards.append(got if got else (round(0.5,3),round(room+0.55,3)))
    # ---- door at the very top, lined up with the last gate's window
    w0,w1=windows[-1]
    doorU=round((w0+w1)/2.0,3)
    for _ in range(20):
        if clear_at(obs,doorU,LVH-0.06) and clear_at(obs,doorU,LVH-0.16): break
        doorU=round(rng.uniform(w0,w1),3)
    return dict(doorU=doorU, doorHalf=0.085 if ch>=2 else 0.10,
                keyU=(round(keyU,3) if keyU is not None else None),
                keyV=(round(keyV,3) if keyV is not None else None),
                shards=shards, obs=obs)

def check(lv):
    """Verify: start->(key)->door is timed-reachable; returns par seconds or None."""
    obs=lv['obs']
    if lv['keyU'] is not None:
        solid=[o for o in obs if o['kind']!='k']
        u1=build_usable(obs); u2=build_usable(solid)
        gk=goal_point(lv['keyU'],lv['keyV'],0.03); gd=goal_door(lv['doorU'],lv['doorHalf'])
        t1=reach(u1,(0.5,0.06),gk)
        if t1 is None: return None
        t2=reach(u2,(lv['keyU'],lv['keyV']),gd)
        if t2 is None: return None
        return round(t1+t2,2)
    u1=build_usable(obs)
    gd=goal_door(lv['doorU'],lv['doorHalf'])
    return reach(u1,(0.5,0.06),gd)

def build(a=0,b=50,seed=99127):
    rng=random.Random(seed)
    out=[]
    for li in range(a,b):
        ch=li//10; k=li%10
        lv=None; par=None
        for attempt in range(8):
            cand=make(ch,k,rng)
            p=check(cand)
            if p is not None and 3.2<=p<=26.0:
                lv=cand; par=p; break
            if p is not None: lv,par=cand,p
        if lv is None:
            print("FAILED at level",li+1); return None
        lv['par']=par
        lv['world']=ch
        # rising floor: it reaches the top well after a good run, so a slow player is squeezed
        cs=round(3.30/max(14.0,par*2.5),4)
        chase(lv['obs'],cs)
        lv['chase']=cs
        out.append(lv)
        json.dump(out,open(f'/downloads/tawam/tools/levels50_{a}_{b}.json','w'))
        print(f"L{li+1:2d} ch{ch+1} par={par:5.2f}s gates={sum(1 for o in lv['obs'] if o['side']=='A' and o['kind']=='s')//2} obs={len(lv['obs'])}")
    return out

if __name__=='__main__':
    a=int(sys.argv[1]) if len(sys.argv)>1 else 0
    b=int(sys.argv[2]) if len(sys.argv)>2 else 50
    lv=build(a,b)
    if lv:
        json.dump(lv,open(f'/downloads/tawam/tools/levels50_{a}_{b}.json','w'))
        print("saved",len(lv))
