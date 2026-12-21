"""Emit Levels.java from tools/levels50.json."""
import json
KIND={'s':0,'u':1,'v':2,'b':3,'r':4,'k':5,'c':6}
d=json.load(open('/downloads/tawam/tools/levels50.json'))
def obs(arr):
    return ",".join("new Ob(%.4ff,%.4ff,%.4ff,%.4ff,%d,%.4ff,%.4ff,%.4ff)"%(
        o['u'],o['v'],o['w'],o['h'],KIND[o['kind']],o['amp'],o['per'],o['ph']) for o in arr)
names=["بداية","حركة","بوابات","شد","دوّار"]
notes=["جدران ثابتة","قضبان تتحرك","بوابات تختفي","كل شيء معا","شفرة وشد"]
def esc(s): return "".join("\\u%04x"%ord(c) for c in s)
out=[]
out.append("package app.novyra.tawam;\n")
out.append("/** Generated from tools/levels50.json by tools/genjava50.py. Do not edit by hand. */")
out.append("final class Levels {")
out.append("    static final int PER_WORLD = 10;")
out.append("    static final float LVH = 3.0f;")
out.append("    static final String[] WORLD_NAMES = {%s};"%",".join('"%s"'%esc(n) for n in names))
out.append("    static final String[] WORLD_NOTES = {%s};"%",".join('"%s"'%esc(n) for n in notes))
out.append("""    static final class Ob {
        float u,v,w,h,amp,period,phase; int kind; // 0 static, 1 osc-u, 2 osc-v, 3 blink, 4 spinner, 5 key barrier, 6 chase floor
        Ob(float u,float v,float w,float h,int kind,float amp,float period,float phase){
            this.u=u; this.v=v; this.w=w; this.h=h; this.kind=kind; this.amp=amp; this.period=period; this.phase=phase;
        }
    }
    static final class Lv {
        float doorU, doorHalf, par, keyU, keyV, chase;
        float[] shU, shV;
        Ob[] a, b;
        Lv(float doorU,float doorHalf,float par,float keyU,float keyV,float chase,float[] shU,float[] shV,Ob[] a,Ob[] b){
            this.doorU=doorU; this.doorHalf=doorHalf; this.par=par; this.keyU=keyU; this.keyV=keyV; this.chase=chase;
            this.shU=shU; this.shV=shV; this.a=a; this.b=b;
        }
        boolean hasKey(){ return keyU >= 0f; }
    }""")
out.append("    static int worldOf(int i) { return i / PER_WORLD; }")
out.append("    static final Lv[] ALL = buildAll();")
out.append("    private static Lv[] buildAll(){ Lv[] a=new Lv[%d];"%len(d))
for i in range(len(d)):
    out.append("        a[%d]=lv%d();"%(i,i))
out.append("        return a; }")
for idx,lv in enumerate(d):
    A=[o for o in lv['obs'] if o['side']=='A']
    B=[o for o in lv['obs'] if o['side']=='B']
    ku=lv['keyU'] if lv['keyU'] is not None else -1.0
    kv=lv['keyV'] if lv['keyV'] is not None else -1.0
    sh=lv['shards']
    shu="new float[]{%s}"%",".join("%.4ff"%s[0] for s in sh)
    shv="new float[]{%s}"%",".join("%.4ff"%s[1] for s in sh)
    out.append("    private static Lv lv%d(){ return new Lv(%.4ff,%.4ff,%.4ff,%.4ff,%.4ff,%.4ff,%s,%s,\n            new Ob[]{%s},\n            new Ob[]{%s}); }"%(
        idx,lv['doorU'],lv['doorHalf'],lv['par'],ku,kv,lv['chase'],shu,shv,obs(A),obs(B)))
out.append("}")
open('/downloads/tawam/app/src/app/novyra/tawam/Levels.java','w').write("\n".join(out)+"\n")
print("wrote Levels.java", len(d), "levels")
