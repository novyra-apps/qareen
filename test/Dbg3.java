package app.novyra.tawam;
public class Dbg3 {
    public static void main(String[] a){
        int lvl=Integer.parseInt(a[0]);
        Sim s=new Sim(); s.layout(1080,2340); s.level=lvl; s.respawn();
        Levels.Lv L=Levels.ALL[lvl];
        System.out.println("level "+(lvl+1)+" door="+L.doorU);
        for(Levels.Ob o: L.a) System.out.printf("  A kind=%d u=%.2f v=%.2f w=%.2f h=%.2f amp=%.2f per=%.2f ph=%.2f%n",o.kind,o.u,o.v,o.w,o.h,o.amp,o.period,o.phase);
        for(Levels.Ob o: L.b) System.out.printf("  B kind=%d u=%.2f v=%.2f w=%.2f h=%.2f amp=%.2f per=%.2f ph=%.2f%n",o.kind,o.u,o.v,o.w,o.h,o.amp,o.period,o.phase);
        float[][] path=Test.route(s);
        if(path==null){System.out.println("NO ROUTE");return;}
        System.out.println("path "+path.length+" wp");
        Sim f=new Sim(); f.layout(1080,2340); f.level=lvl; f.respawn();
        int k=0;
        for(int step=0; step<60*25; step++){
            int kt=Math.min(path.length-1,(int)(step/(Test.DT*60f)));
            int kNear=k; float bd=1e9f;
            for(int q=Math.max(0,k-2); q<Math.min(path.length,k+10); q++){
                float du=f.u-path[q][0], dv=f.v-path[q][1];
                float d2=du*du*4f+dv*dv;
                if(d2<bd){bd=d2;kNear=q;}
            }
            k=Math.min(kt,Math.min(path.length-1,kNear+2));
            f.tu=path[k][0]; f.tv=path[k][1];
            f.step(1f/60f);
            if(f.state==Sim.DIE){ System.out.printf("DIED step=%d t=%.2f u=%.3f v=%.3f k=%d wp=(%.3f,%.3f)%n",step,f.time,f.u,f.v,k,path[k][0],path[k][1]); return; }
            if(f.state==Sim.CLEAR){ System.out.println("CLEAR at step "+step); return; }
        }
        System.out.printf("timed out at u=%.3f v=%.3f k=%d/%d%n",f.u,f.v,k,path.length);
    }
}
