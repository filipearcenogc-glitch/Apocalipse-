import br.aquiaindacresce.corpo.*;import br.aquiaindacresce.corpo.Medidores.*;import br.aquiaindacresce.mundo.Zona;
public class TesteCorpo{
 static Ambiente a(Zona z,boolean noite,boolean fogo,int roupa,double filtro,double fonte){return new Ambiente(z,noite,false,false,false,fogo,false,roupa,filtro,fonte);}
 static String ate(Ambiente a,java.util.function.Predicate<Medidores> p){Medidores m=Medidores.novo();for(int s=1;s<=7200;s++){m.segundo(a,20,false);if(p.test(m))return String.format("%.1f min",s/60.0);}return "nunca";}
 public static void main(String[] x){
  System.out.println("sede acaba parado: "+ate(a(Zona.A,false,false,0,0,0),m->m.sede<=0)+" | no Nucleo: "+ate(a(Zona.NUCLEO,false,false,0,0,0),m->m.sede<=0));
  for(Zona z:new Zona[]{Zona.A,Zona.B,Zona.C,Zona.NUCLEO})for(boolean n:new boolean[]{false,true})System.out.println("congela em "+z+(n?" noite":" dia")+": sem roupa "+ate(a(z,n,false,0,0,0),m->m.calor<=0)+", casaco "+ate(a(z,n,false,3,0,0),m->m.calor<=0)+", conjunto "+ate(a(z,n,false,6,0,0),m->m.calor<=0)+", fogueira "+ate(a(z,n,true,0,0,0),m->m.calor<=0));
  System.out.println("radiacao 100 no Nucleo: sem mascara "+ate(a(Zona.NUCLEO,false,false,0,0,0),m->m.radiacao>=100)+", com mascara "+ate(a(Zona.NUCLEO,false,false,0,.8,0),m->m.radiacao>=100)+" | fundo da cratera "+ate(a(Zona.NUCLEO,false,false,0,0,1.5),m->m.radiacao>=100)+", com mascara "+ate(a(Zona.NUCLEO,false,false,0,.8,1.5),m->m.radiacao>=100));
  Medidores m=new Medidores(20,100,0);float c=0;for(int i=0;i<180;i++)c+=m.segundo(a(Zona.A,false,true,0,0,0),20,false).cura();System.out.println("cura em 3 min na fogueira: "+c);
  m=new Medidores(0,0,100);float d=0;for(int i=0;i<12;i++){var e=m.segundo(a(Zona.C,true,false,0,0,1),20,false);d+=e.danoSede()+e.danoFrio()+e.danoRadiacao();if(e.cura()>0)throw new AssertionError();}System.out.println("dano em 12s com tudo no limite: "+d+" vida maxima perdida "+m.vidaPerdida());
 }}
