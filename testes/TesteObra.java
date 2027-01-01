import br.aquiaindacresce.mundo.*;import br.aquiaindacresce.obras.*;import java.awt.image.BufferedImage;import java.io.File;import java.util.*;import javax.imageio.ImageIO;
public class TesteObra{static Map<Long,Pedaco> m=new HashMap<>();static Pedaco p(int x,int z){return m.computeIfAbsent(((long)(x>>4)<<32)^((z>>4)&0xffffffffL),k->Gerador.gerar(x>>4,z>>4));}
 static void por(Obra o){Set<String> v=new HashSet<>();int blocos=0;for(var q:Planta.desenhar(o)){Pedaco c=p(q.x(),q.z());if(q.abrir())c.por(q.x(),q.y(),q.z(),Bloco.AR);else{c.por(q.x(),q.y(),q.z(),q.bloco());blocos++;v.add(q.x()+","+q.y()+","+q.z());}}
  int esc=0,sem=0;for(var q:Planta.desenhar(o))if(q.bloco()==Bloco.ESCADA){esc++;if(p(q.x(),q.z()-1).ler(q.x(),q.y(),q.z()-1)==Bloco.AR)sem++;}
  System.out.printf("%s%s: %d blocos, custo %d, %.0f min com 1, %.0f min com 5 | escadas %d sem apoio %d%n",o.nome(),o.tamanho>0?" "+o.tamanho:"",blocos,Planta.custo(o),blocos*1.2/60,blocos*1.2/300,esc,sem);}
 static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 static void terreno(){var w=br.aquiaindacresce.poder.Mundo.inicial();int n=0,cheio=0,nada=0;Map<String,Integer> por=new TreeMap<>();Random q=new Random(5);
  for(int k=0;k<4000;k++){int x=q.nextInt(5600)-2800,z=q.nextInt(4400)-2200;if(Ilha.zona(x,z)==Zona.MAR)continue;var l=Terreno.limite(x,z);n++;if(l.raio()==Terreno.MAXIMO){cheio++;ok(l.motivo().isEmpty(),"motivo");}else ok(!l.motivo().isEmpty(),"sem motivo");if(l.raio()<Terreno.MINIMO)nada++;
   int r=l.raio()+Terreno.BORDA;if(l.raio()>0)for(var g:Lugares.aoRedor(x,z,140)){double d=Math.hypot(Math.max(0,Math.abs(g.x()-x)-r),Math.max(0,Math.abs(g.z()-z)-r));ok(d>=g.tipo().raio,"invade "+g.nome());}}
  System.out.println("terreno: "+n+" pontos, inteiro em "+100*cheio/n+"%, pequeno demais em "+100*nada/n+"%");
  var r=w.fundar("u",1000,70,1000);r.plano=20;Set<Long> v=new HashSet<>();for(int i=0;i<Terreno.colunas(r);i++){int[] c=Terreno.coluna(r,i);ok(Math.max(Math.abs(c[0]-1000),Math.abs(c[1]-1000))<=28,"fora");v.add(((long)c[0]<<32)^c[1]);}ok(v.size()==57*57,"colunas repetidas: "+v.size());
  ok(Terreno.altura(r,1020,1000)==69&&Terreno.altura(r,1029,1000)==Ilha.altura(1029,1000)&&Terreno.pendente(r),"altura");
  Obra m=new Obra("R1",Projeto.MURALHA,1,16,1000,70,1000);m.plano=true;int min=99,max=0;for(var p:Planta.desenhar(m))if(!p.abrir())min=Math.min(min,p.y());ok(min==70||min==69,"muralha enterrada: "+min);
  Obra c=new Obra("R1",Projeto.CASA,0,0,1010,69,1010);c.plano=true;for(var p:Planta.desenhar(c))ok(p.abrir()||p.y()>=69,"casa enterrada");ok(Obra.ler(c.salvar().split("\t")).plano,"salvar plano");
  ok(Terreno.recusa(r,1010,1010,69)==null&&Terreno.recusa(r,1020,1000,69)!=null&&Terreno.recusa(r,1010,1010,72)!=null,"lugar da obra");}
 static void industria(){for(Projeto t:Projeto.values())if(t.predio!=null){Set<String> antes=new HashSet<>();for(int n=0;n<3;n++){Obra o=new Obra("R1",t,n,0,1000,70,1000);o.plano=true;Map<String,Bloco> v=new HashMap<>();int alto=0;for(var q:Planta.desenhar(o))if(!q.abrir()){ok(v.put(q.x()+","+q.y()+","+q.z(),q.bloco())==null,t+" repete");ok(Math.abs(q.x()-1000)<=4&&Math.abs(q.z()-1000)<=4&&q.y()>=70,t+" fora");alto=Math.max(alto,q.y()-70);}
   ok(alto<=Industria.altura(n),t+" alto "+alto);ok(v.keySet().containsAll(antes),t+" "+n+" perde bloco ao crescer");ok(v.size()>antes.size()||n==0,t+" nao cresce");antes=new HashSet<>(v.keySet());
   for(var p:Industria.postos(t.predio)){Bloco b=v.get((1000+p.x())+",71,"+(1000+p.z())),c=v.get((1000+p.x())+",72,"+(1000+p.z()));ok((b==null||b==Bloco.TRILHO_Z||b==Bloco.TRIGO)&&c==null,t+" "+n+" posto tapado "+p+" "+b+" "+c);}
   System.out.println(o.nome()+" custo "+Planta.custo(o)+" altura "+alto);}}}
 public static void main(String[] a)throws Exception{industria();terreno();int cx=1200,cz=700,y=Ilha.altura(cx,cz)+1;
  for(int n=0;n<3;n++)for(int t:new int[]{16,26,38}){Obra o=new Obra("R1",Projeto.MURALHA,n,t,cx,y,cz);int c=Planta.custo(o);System.out.println(o.nome()+" "+t+" custo "+c);}
  por(new Obra("R1",Projeto.MURALHA,1,26,cx,y,cz));Projeto[] ps={Projeto.TORRE,Projeto.CASA,Projeto.HORTA,Projeto.PRISAO,Projeto.CAMPO,Projeto.CASA};int[][] l={{-14,-14},{0,-15},{14,-13},{-14,12},{14,12},{0,14}};
  for(int i=0;i<6;i++){int x=cx+l[i][0],z=cz+l[i][1];por(new Obra("R1",ps[i],i==5?2:0,0,x,Ilha.altura(x,z),z));}p(cx,cz).por(cx,y,cz,Bloco.TRONO);
  Obra o=new Obra("R1",Projeto.CASA,1,0,5,6,7);o.feito=9;o.pagos=3;if(!Obra.ler(o.salvar().split("\t")).salvar().equals(o.salvar()))throw new AssertionError();
  int r=34,N=2*r,e=8,W=N*e*2+20,H=N*e+260;BufferedImage im=new BufferedImage(W,H,1);for(int i=0;i<W;i++)for(int j=0;j<H;j++)im.setRGB(i,j,0xC79A6A);
  for(int i=0;i<N;i++)for(int j=0;j<N;j++){int x=cx-r+i,z=cz-r+j;Pedaco c=p(x,z);int t=c.topo(x,z);for(int yy=y-8;yy<=t;yy++){Bloco b=c.ler(x,yy,z);if(b==Bloco.AR)continue;int sx=(i-j+N)*e+10,sy=(i+j)*e/2+(y+22-yy)*e;
   for(int u=0;u<2*e;u++)for(int v=0;v<2*e;v++){int k=(u<e?u:2*e-1-u)/2;boolean cima=v<e&&Math.abs(v-e/2)<=k;if(!cima&&(v<e/2||v>e/2+k+e))continue;if(sx+u<0||sx+u>=W||sy+v<0||sy+v>=H)continue;double f=cima?1.1:u<e?.8:.6;int q=b.cor;im.setRGB(sx+u,sy+v,(int)Math.min(255,(q>>16&255)*f)<<16|(int)Math.min(255,(q>>8&255)*f)<<8|(int)Math.min(255,(q&255)*f));}}}
  ImageIO.write(im,"png",new File("/tmp/obra.png"));}}
