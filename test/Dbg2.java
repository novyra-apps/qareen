package app.novyra.tawam;
public class Dbg2 {
    public static void main(String[] a){
        for (int lvl : new int[]{1}) {
            Sim s=new Sim(); s.layout(1080,2340); s.level=lvl; s.respawn();
            float[][] path = Test.route(s);
            if (path==null) { System.out.println("no route"); return; }
            System.out.println("waypoints="+path.length);
            for (int i=0;i<path.length;i++) System.out.printf("  %d: u=%.3f v=%.3f%n", i, path[i][0], path[i][1]);
            Sim f=new Sim(); f.layout(1080,2340); f.level=lvl; f.respawn();
            int k=0;
            for(int step=0; step<60*10; step++){
                float[] wp=path[Math.min(k,path.length-1)];
                f.tu=wp[0]; f.tv=wp[1];
                f.step(1f/60f);
                if (f.state==Sim.DIE) { System.out.printf("DIED at step %d u=%.3f v=%.3f wp=%d (%.3f,%.3f) time=%.2f%n", step, f.u,f.v,k,wp[0],wp[1],f.time); break; }
                if (f.state==Sim.CLEAR) { System.out.println("CLEAR at step "+step); break; }
                float du=f.u-wp[0], dv=f.v-wp[1];
                if (du*du*4f+dv*dv<0.0004f && k<path.length-1) k++;
            }
        }
    }
}
