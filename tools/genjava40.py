import json
lv=json.load(open('/downloads/tawam/tools/levels40.json'))
kmap={'s':0,'u':1,'v':2,'b':3}
def f(x): return f"{x:.4f}f"
out=[]
out.append("package app.novyra.tawam;\n\n/** 40 generated-and-validated levels, 4 worlds of 10. See tools/gen40.py. */\nfinal class Levels {\n")
out.append("    static final int PER_WORLD = 10;\n")
out.append('    static final String[] WORLD_NAMES = {"\\u0628\\u062f\\u0627\\u064a\\u0629", "\\u062d\\u0631\\u0643\\u0629", "\\u0628\\u0648\\u0627\\u0628\\u0627\\u062a", "\\u0634\\u062f"};\n')
out.append('    static final String[] WORLD_NOTES = {\n'
           '        "\\u062c\\u062f\\u0631\\u0627\\u0646 \\u062b\\u0627\\u0628\\u062a\\u0629",\n'
           '        "\\u0642\\u0636\\u0628\\u0627\\u0646 \\u062a\\u062a\\u062d\\u0631\\u0643",\n'
           '        "\\u0628\\u0648\\u0627\\u0628\\u0627\\u062a \\u062a\\u062e\\u062a\\u0641\\u064a",\n'
           '        "\\u0643\\u0644 \\u0634\\u064a\\u0621 \\u0645\\u0639\\u0627" };\n')
out.append("    static final class Ob {\n        float u,v,w,h,amp,period,phase; int kind; // 0 static, 1 osc-u, 2 osc-v, 3 blink\n        Ob(float u,float v,float w,float h,int kind,float amp,float period,float phase){\n            this.u=u; this.v=v; this.w=w; this.h=h; this.kind=kind; this.amp=amp; this.period=period; this.phase=phase;\n        }\n    }\n")
out.append("    static final class Lv {\n        float doorU, doorHalf; Ob[] a, b;\n        Lv(float doorU,float doorHalf,Ob[] a,Ob[] b){ this.doorU=doorU; this.doorHalf=doorHalf; this.a=a; this.b=b; }\n    }\n")
out.append("    static int worldOf(int i) { return i / PER_WORLD; }\n")
out.append("    static final Lv[] ALL = {\n")
for L in lv:
    A=[o for o in L['obs']]
    # split obstacles by side: generator emitted A walls at u>0.5 side, B walls at u<0.5 side; store side in 'side'
    a=[];b=[]
    for o in L['obs']:
        side=o.get('side','A')
        s=(f"new Ob({f(o['u'])},{f(o['v'])},{f(o['w'])},{f(o['h'])},{kmap[o['kind']]},{f(o['amp'])},{f(o['per'])},{f(o['ph'])})")
        (a if side=='A' else b).append(s)
    out.append(f"        new Lv({f(L['doorU'])},{f(L['doorHalf'])}, new Ob[]{{{', '.join(a)}}}, new Ob[]{{{', '.join(b)}}}),\n")
out.append("    };\n}\n")
open('/downloads/tawam/app/src/app/novyra/tawam/Levels.java','w').write(''.join(out))
print("wrote Levels.java with", len(lv), "levels")
print("sides present?", any('side' in o for L in lv for o in L['obs']))
