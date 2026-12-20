package app.novyra.tawam;
public class Dbg4 {
    public static void main(String[] a){
        int lvl=Integer.parseInt(a[0]);
        Sim s=new Sim(); s.layout(1080,2340); s.level=lvl; s.respawn();
        Levels.Lv L=Levels.ALL[lvl];
        System.out.println("door="+L.doorU+" half="+L.doorHalf);
        for(Levels.Ob o: L.a) System.out.printf("  A u=%.3f v=%.3f w=%.3f h=%.3f%n",o.u,o.v,o.w,o.h);
        for(Levels.Ob o: L.b) System.out.printf("  B u=%.3f v=%.3f w=%.3f h=%.3f%n",o.u,o.v,o.w,o.h);
        float[][] path=Test.route(s);
        System.out.println("path="+(path==null?"null":path.length));
        if(path!=null) for(int i=0;i<path.length;i++) System.out.printf("  %d (%.3f,%.3f)%n",i,path[i][0],path[i][1]);
        Sim p=new Sim(); p.layout(1080,2340); p.level=lvl; p.respawn(); p.time=0;
        if(path!=null) for(int i=0;i<path.length;i++){ p.u=path[i][0]; p.v=path[i][1];
            if(p.hit()) System.out.printf("  PATH POINT %d COLLIDES (%.3f,%.3f)%n",i,p.u,p.v);
        }
    }
}
