import json
lv=json.load(open('/downloads/tawam/tools/levels40.json'))
kmap={'s':0,'u':1,'v':2,'b':3,'r':4}
def f(x): return f"{x:.4f}f"
o=[]
o.append("package app.novyra.tawam;\n\n/** Generated and validated levels. See tools/gen40.py. */\nfinal class Levels {\n")
o.append("    static final int PER_WORLD = 10;\n")
o.append('    static final String[] WORLD_NAMES = {"\\u0628\\u062f\\u0627\\u064a\\u0629", "\\u062d\\u0631\\u0643\\u0629", "\\u0628\\u0648\\u0627\\u0628\\u0627\\u062a", "\\u0634\\u062f", "\\u062f\\u0648\\u0651\\u0627\\u0631"}; // بداية حركة بوابات شد دوّار\n')
o.append('    static final String[] WORLD_NOTES = {\n'
         '        "\\u062c\\u062f\\u0631\\u0627\\u0646 \\u062b\\u0627\\u0628\\u062a\\u0629",\n'
         '        "\\u0642\\u0636\\u0628\\u0627\\u0646 \\u062a\\u062a\\u062d\\u0631\\u0643",\n'
         '        "\\u0628\\u0648\\u0627\\u0628\\u0627\\u062a \\u062a\\u062e\\u062a\\u0641\\u064a",\n'
         '        "\\u0643\\u0644 \\u0634\\u064a\\u0621 \\u0645\\u0639\\u0627",\n'
         '        "\\u0634\\u0641\\u0631\\u0627\\u062a \\u062a\\u062f\\u0648\\u0631" };\n')
o.append("    static final class Ob {\n        float u,v,w,h,amp,period,phase; int kind; // 0 static, 1 osc-u, 2 osc-v, 3 blink, 4 spinning blade\n        Ob(float u,float v,float w,float h,int kind,float amp,float period,float phase){\n            this.u=u; this.v=v; this.w=w; this.h=h; this.kind=kind; this.amp=amp; this.period=period; this.phase=phase;\n        }\n    }\n")
o.append("    static final class Lv {\n        float doorU, doorHalf; float par; Ob[] a, b;\n        Lv(float doorU,float doorHalf,float par,Ob[] a,Ob[] b){ this.doorU=doorU; this.doorHalf=doorHalf; this.par=par; this.a=a; this.b=b; }\n    }\n")
o.append("    static int worldOf(int i) { return i / PER_WORLD; }\n")
o.append("    static final Lv[] ALL = {\n")
for L in lv:
    a=[];b=[]
    for ob in L['obs']:
        s=(f"new Ob({f(ob['u'])},{f(ob['v'])},{f(ob['w'])},{f(ob['h'])},{kmap[ob['kind']]},{f(ob['amp'])},{f(ob['per'])},{f(ob['ph'])})")
        (a if ob.get('side','A')=='A' else b).append(s)
    o.append(f"        new Lv({f(L['doorU'])},{f(L['doorHalf'])},{f(L.get('par',3.0))}, new Ob[]{{{', '.join(a)}}}, new Ob[]{{{', '.join(b)}}}),\n")
o.append("    };\n}\n")
open('/downloads/tawam/app/src/app/novyra/tawam/Levels.java','w').write(''.join(o))
print("wrote", len(lv), "levels; worlds:", len(lv)//10)
