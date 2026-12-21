package app.novyra.tawam;
public class Dbg {
    public static void main(String[] a){
        int cleared=0;
        for (int l=0;l<6;l++){
            Sim s=new Sim(); s.layout(1080,2340); s.level=l; s.respawn();
            Levels.Lv L=Levels.ALL[l];
            float[][] p1=L.hasKey()?Test.route(s,Sim.START_U,Sim.START_V,true,false):null;
            float[][] p2=(L.hasKey()?(p1!=null):true)?Test.route(s,L.hasKey()?L.keyU:Sim.START_U,L.hasKey()?L.keyV:Sim.START_V,false,L.hasKey()):null;
            float[][] path;
            if(L.hasKey()){ if(p1==null||p2==null){System.out.println("L"+(l+1)+" PLAN NULL");continue;}
                path=new float[p1.length+p2.length-1][]; System.arraycopy(p1,0,path,0,p1.length); System.arraycopy(p2,1,path,p1.length,p2.length-1);}
            else path=Test.route(s,Sim.START_U,Sim.START_V,false,false);
            if(path==null){System.out.println("L"+(l+1)+" PLAN NULL");continue;}
            Sim r=new Sim(); r.layout(1080,2340); r.level=l; r.respawn();
            int k=0; boolean ok=false; float dv=-1; int ds=-1;
            for(int step=0;step<60*45;step++){
                int kt=Math.min(path.length-1,(int)(step/(Test.DT*60f))+1);
                int kc=Test.carrot(path,r,r.halfW,r.fieldH,1080*0.045f);
                k=Math.min(kt,kc);
                r.tu=path[k][0]; r.tv=path[k][1];
                r.step(1f/60f);
                if(r.state==Sim.DIE){dv=r.v;ds=step;break;}
                if(r.state==Sim.CLEAR){ok=true;break;}
            }
            if(ok)cleared++;
            else System.out.println("L"+(l+1)+" died v="+String.format("%.2f",dv)+" step="+ds+" pathlen="+path.length+" chaseV="+String.format("%.2f",r.chaseV)+" hasKey="+r.hasKey);
        }
        System.out.println("cleared "+cleared);
    }
}
