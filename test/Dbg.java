package app.novyra.tawam;
public class Dbg {
    public static void main(String[] a){
        Sim s=new Sim(); s.layout(1080,2340); s.level=0; s.respawn();
        System.out.printf("vMax=%.4f r=%.2f fieldH=%.1f%n", s.vMax, s.r, s.fieldH);
        for(int i=0;i<14;i++){
            s.tu=0.15f; s.tv=Math.min(s.vMax, s.v+0.4f);
            s.step(1f/60f);
            System.out.printf("i=%d u=%.3f v=%.3f tv=%.3f st=%d ev=%d hit=%b%n",i,s.u,s.v,s.tv,s.state,s.event,s.hit());
        }
    }
}
