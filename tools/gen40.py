import numpy as np, heapq, math, random, json

W=1080.0; H=2340.0; topPad=0.085*H; fieldH=H-topPad; halfW=W/2.0; R=0.026*W

UG=np.arange(0.0,1.0001,0.01); VG=np.arange(0.0,1.0001,0.01)
UU,VV=np.meshgrid(UG,VG,indexing='ij')

def pos(o,t):
    u,v=o['u'],o['v']
    if o['kind']=='u': u+=o['amp']*math.sin(2*math.pi*t/o['per']+o['ph'])
    if o['kind']=='v': v+=o['amp']*math.sin(2*math.pi*t/o['per']+o['ph'])
    return u,v

def angle(o,t):
    return o['ph']+2*math.pi*t/o['per']

def field(obs,t):
    F=np.full(UU.shape,1e9)
    for o in obs:
        if o['kind']=='b' and math.sin(2*math.pi*t/o['per']+o['ph'])<=0.30: continue
        ou,ov=pos(o,t)
        if o['kind']=='r':
            th=angle(o,t); cs,sn=math.cos(th),math.sin(th)
            ddx=(UU-ou)*halfW; ddy=(VV-ov)*fieldH
            lx=ddx*cs+ddy*sn; ly=-ddx*sn+ddy*cs
            bl=o['w']*halfW; hh=o['h']*halfW/2
            ex=np.maximum(np.maximum(-lx,lx-bl),0.0)
            ey=np.maximum(np.abs(ly)-hh,0.0)
            d=np.hypot(ex,ey)
            inside=(lx>0)&(lx<bl)&(np.abs(ly)<hh)
            d=np.where(inside,-np.minimum(np.minimum(lx,bl-lx),hh-np.abs(ly)),d)
            F=np.minimum(F,d)
            continue
        else:
            ex=np.abs(UU-ou)*halfW-o['w']*halfW/2
            ey=np.abs(VV-ov)*fieldH-o['h']*fieldH/2
        d=np.hypot(np.maximum(ex,0),np.maximum(ey,0))
        inside=(ex<0)&(ey<0)
        d=np.where(inside,-np.minimum(-ex,-ey),d)
        F=np.minimum(F,d)
    return F

def maximin(F,start,goal_mask):
    ni,nj=F.shape
    best=np.full(F.shape,-1.0); si,sj=start
    best[si,sj]=F[si,sj]; pq=[(-best[si,sj],si,sj)]
    while pq:
        nb,i,j=heapq.heappop(pq); nb=-nb
        if nb<best[i,j]-1e-9: continue
        if goal_mask[i,j]: return nb
        for di,dj in ((1,0),(-1,0),(0,1),(0,-1),(1,1),(1,-1),(-1,1),(-1,-1)):
            a,b=i+di,j+dj
            if 0<=a<ni and 0<=b<nj:
                val=min(nb,F[a,b])
                if val>best[a,b]:
                    best[a,b]=val; heapq.heappush(pq,(-val,a,b))
    return -1

def bottleneck(level, phases):
    obs=[o for o in level['obs'] if o['kind']!='b']
    worst=[]
    for t in phases:
        F=field(obs,t)
        gm=np.zeros(F.shape,bool)
        for i in range(F.shape[0]):
            if abs(UG[i]-level['doorU'])<=level['doorHalf']: gm[i,-1]=True; gm[i,-2]=True
        worst.append(maximin(F,(50,6),gm))
    worst.sort()
    return worst[-1], worst[len(worst)//2], worst[0]

def timed_ok(level, dt=0.05, NT=300, dwell=4, maxu=1.8, maxv=1.2):
    obs=level['obs']
    free=[]
    for t in range(NT+dwell):
        F=field(obs,t*dt)
        free.append(F>R*1.02)
    usable=[]
    for t in range(NT):
        m=free[t].copy()
        for k in range(1,dwell+1): m &= free[t+k]
        usable.append(m)
    gm=np.zeros(usable[0].shape,bool)
    for i in range(gm.shape[0]):
        if abs(UG[i]-level['doorU'])<=level['doorHalf']: gm[i,-1]=True; gm[i,-2]=True
    du=max(1,int(round(maxu*dt/0.01))); dv=max(1,int(round(maxv*dt/0.01)))
    Rm=np.zeros(usable[0].shape,bool); Rm[50,6]=True
    if not usable[0][50,6]: return None
    for t in range(NT):
        if (Rm & gm).any(): return round((t+1)*dt,2)
        if t+1>=NT: break
        D=Rm.copy()
        for a in range(1,du+1):
            D[a:,:] |= Rm[:-a,:]; D[:-a,:] |= Rm[a:,:]
        R2=D.copy()
        for b in range(1,dv+1):
            D[:,b:] |= R2[:,:-b]; D[:,:-b] |= R2[:,b:]
        Rm = D & usable[t+1]
        if not Rm.any(): return None
    return round((NT+1)*dt,2) if (Rm & gm).any() else None

def phases_for(obs):
    ph=[0.0]
    for o in obs:
        if o['kind'] in 'uv': ph += [o['per']*k/5.0 for k in range(5)]
    return ph

def ob(u,v,w,h,kind='s',amp=0.0,per=1.0,ph=0.0,side='A'):
    return dict(u=u,v=v,w=w,h=h,kind=kind,amp=amp,per=per,ph=ph,side=side)

def make(ch, target_w, nbands, rng, allow_movers, allow_gates, allow_sweep, allow_spin=False):
    obs=[]; bands=[]
    v=0.20; prev=0.5
    for k in range(nbands):
        w=min(0.62,max(0.10,target_w*rng.uniform(0.92,1.08)))
        mid=min(1-w/2-0.02, max(w/2+0.02, prev+rng.uniform(-0.42,0.42)))
        lo,hi=mid-w/2,mid+w/2
        mode=rng.choice(['A','B','both','both'] if ch>0 else ['A','B','both'])
        h=0.07
        if mode in ('A','both') and hi<0.985:
            obs.append(ob((hi+1)/2, v+h/2, 1-hi, h, side='A'))
        if mode in ('B','both') and lo>0.015:
            obs.append(ob(lo/2, v+h/2, lo, h, side='B'))
        bands.append((lo,hi))
        prev=mid
        v+=h+rng.uniform(0.09,0.15)
        if v>0.86: break
    # optional mover in the middle of the climb
    if allow_movers and len(bands)>2:
        k=rng.randrange(1,len(bands)-1)
        lo,hi=bands[k]
        vv=(0.20+0.07/2)+0  # placeholder
        # place a vertical bobbing bar between band k and k+1
        bandv=0.20+ (0.07+0.12)*k + 0.07
        barw=rng.uniform(0.30,0.46)
        baru=rng.uniform(barw/2+0.02, 1-barw/2-0.02)
        side=rng.choice(['A','B'])
        obs.append(ob(baru, bandv, barw, 0.05, 'v', rng.uniform(0.06,0.10), rng.uniform(1.5,2.4), rng.uniform(0,6.28), side=side))
    if allow_sweep and len(bands)>3:
        bandv=0.20+(0.07+0.12)*2+0.12
        sw=rng.uniform(0.12,0.18)
        obs.append(ob(rng.uniform(0.3,0.7), bandv, sw, 0.05, 'u', rng.uniform(0.16,0.22), rng.uniform(1.8,2.4), rng.uniform(0,6.28), side=rng.choice(['A','B'])))
    if allow_spin and len(bands)>=3:
        for k in (1, len(bands)-1):
            if k>=len(bands): continue
            lo,hi=bands[k]
            bandv=min(0.72, 0.20+(0.07+0.12)*k+0.09)
            pivot=lo-0.02 if k%2 else hi+0.02
            obs.append(ob(min(0.95,max(0.05,pivot)), bandv, rng.uniform(0.42,0.60), 0.045, 'r', 0.0,
                          rng.uniform(2.2,3.4), rng.uniform(0,6.28), side=rng.choice(['A','B'])))
    if allow_gates and len(bands)>=3:
        gv=0.20+(0.07+0.12)*1+0.10
        gp=rng.uniform(2.2,3.2); gph=rng.uniform(0,6.28)
        obs.append(ob(0.5, gv, 1.0, 0.06, 'b', 0.0, gp, gph, side='A'))
        obs.append(ob(0.5, gv, 1.0, 0.06, 'b', 0.0, gp, gph, side='B'))
        if rng.random()<0.6:
            gv2=gv+0.30
            gp2=rng.uniform(2.2,3.2); gph2=rng.uniform(0,6.28)
            obs.append(ob(0.5, gv2, 1.0, 0.06, 'b', 0.0, gp2, gph2, side='A'))
            obs.append(ob(0.5, gv2, 1.0, 0.06, 'b', 0.0, gp2, gph2, side='B'))
    doorU=min(0.86,max(0.14,bands[-1][0]+ (bands[-1][1]-bands[-1][0])*rng.uniform(0.35,0.65)))
    return dict(doorU=doorU, doorHalf=0.10 if ch<2 else 0.09, obs=obs)

def build():
    rng=random.Random(20261220)
    out=[]
    for ch in range(5):
        for k in range(10):
            li=ch*10+k
            frac=li/49.0
            target=0.36-0.19*frac           # window width 0.36 -> 0.17
            nbands=2+int(round(4.6*frac))   # 2 -> 7
            best=None
            for attempt in range(140):
                lv=make(ch,target,nbands,rng, allow_movers=(ch>=1), allow_gates=(ch>=2), allow_sweep=(ch>=3), allow_spin=(ch>=4))
                b,med,worst=bottleneck(lv, phases_for(lv['obs']))
                want=96-46*min(1.0,frac*49/39.0)
                ft=timed_ok(lv)
                if b>=48 and med>=42 and abs(b-want)<12 and ft:
                    best=(lv,b,med,worst); break
                if b>=48 and med>=42 and (best is None or abs(b-want)<abs(best[1]-want)) and ft:
                    best=(lv,b,med,worst)
            if best is None:
                print("FAILED to build level",li+1); return None
            lv,b,med,worst=best
            par=timed_ok(lv, maxu=1.4, maxv=0.9)
            lv['par']=float(par if par else 8.0)
            out.append(lv)
            print(f"L{li+1:2d} ch{ch+1} bands={nbands} best={b:5.1f} med={med:5.1f} par={lv['par']:5.2f}")
    return out

levels=build()
if levels:
    json.dump(levels, open('/downloads/tawam/tools/levels40.json','w'))
    print("saved", len(levels))
