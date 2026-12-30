import br.aquiaindacresce.mundo.*;
import java.awt.image.BufferedImage; import java.io.File; import java.util.*; import java.util.stream.*; import javax.imageio.ImageIO;
public class Teste {
  static final int X0=-3100,Z0=-2450,X1=3200,Z1=2400;
  static int tom(int c,double f){int r=(int)Math.min(255,(c>>16&255)*f),g=(int)Math.min(255,(c>>8&255)*f),b=(int)Math.min(255,(c&255)*f);return r<<16|g<<8|b;}
  public static void main(String[] a) throws Exception {
    if(a[0].equals("mapa")){int s=4,w=(X1-X0)/s,h=(Z1-Z0)/s; int cx0=X0>>4,cx1=X1>>4,cz0=Z0>>4,cz1=Z1>>4;
      BufferedImage im=new BufferedImage(w,h,1); long t=System.nanoTime(); int[] mx={0};
      IntStream.rangeClosed(cz0,cz1).parallel().forEach(cz->{for(int cx=cx0;cx<=cx1;cx++){Pedaco p=Gerador.gerar(cx,cz);
        for(int x=p.x0;x<p.x0+16;x+=s)for(int z=p.z0;z<p.z0+16;z+=s){int i=(x-X0)/s,j=(z-Z0)/s;if(i<0||j<0||i>=w||j>=h)continue;
          int y=p.topo(x,z);Bloco b=p.ler(x,y,z);int dy=(x>p.x0)?y-p.topo(x-1,z):0;double f=b==Bloco.AGUA?1:Math.max(.6,Math.min(1.5,.75+(y-60)*.006+dy*.05));
          im.setRGB(i,j,tom(b.cor,f));}}});
      double ms=(System.nanoTime()-t)/1e6; int n=(cx1-cx0+1)*(cz1-cz0+1); System.out.printf("%d chunks, %.2f ms/chunk (2 nucleos)%n",n,ms/n*2); ImageIO.write(im,"png",new File(a[1]));}
    else if(a[0].equals("vista")){int cx=Integer.parseInt(a[1]),cz=Integer.parseInt(a[2]),r=Integer.parseInt(a[3]);int N=2*r;Map<Long,Pedaco> m=new HashMap<>();
      int e=Math.max(2,Math.min(5,900/N));int W=N*e*2+40,H=N*e+130*e; BufferedImage im=new BufferedImage(W,H,1);for(int i=0;i<W;i++)for(int j=0;j<H;j++)im.setRGB(i,j,0xC79A6A);
      int base=Ilha.altura(cx,cz);
      for(int i=0;i<N;i++)for(int j=0;j<N;j++){int x=cx-r+i,z=cz-r+j;Pedaco p=m.computeIfAbsent(((long)(x>>4)<<32)^((z>>4)&0xffffffffL),k->Gerador.gerar(x>>4,z>>4));
        int t=p.topo(x,z);for(int y=Math.max(40,Math.min(base-14,t));y<=t;y++){Bloco b=p.ler(x,y,z);if(b==Bloco.AR)continue;
          int sx=(i-j+N)*e+20,sy=(i+j)*e/2+(base+75-y)*e;
          for(int u=0;u<2*e;u++)for(int v=0;v<e+e;v++){int k=(u<e?u:2*e-1-u)/2;int top=e/2-k,yy=sy+v;boolean cima=v<e&&Math.abs(v-e/2)<=k;if(!cima&&(v<e/2||v>e/2+k+e))continue;
            if(sx+u<0||sx+u>=W||yy<0||yy>=H)continue;im.setRGB(sx+u,yy,tom(b.cor,cima?1.1:u<e?.8:.6));}}}
      ImageIO.write(im,"png",new File(a[4]));}
    else {int s=6,w=(X1-X0)/s,h=(Z1-Z0)/s;boolean[] ok=new boolean[w*h];
      IntStream.range(0,w*h).parallel().forEach(k->{int x=X0+k%w*s,z=Z0+k/w*s;ok[k]=Ilha.profundidadeMortal(x,71,z)==0;});
      String[] nomes={"nenhuma","Pedagio do Norte","Pedagio do Sul","Garganta","Portao das Cinzas"};
      for(int b=0;b<=4;b++){boolean[] v=ok.clone(); if(b>0){var g=Ilha.PASSAGENS.get(b-1);for(int k=0;k<w*h;k++){int x=X0+k%w*s,z=Z0+k/w*s;double mxx=(g.x0()+g.x1())/2.,mz=(g.z0()+g.z1())/2.;boolean ns=g.z1()-g.z0()>g.x1()-g.x0();if((ns?Math.abs(z-mz):Math.abs(x-mxx))<12&&(ns?Math.abs(x-mxx):Math.abs(z-mz))<70)v[k]=false;}}
        boolean[] vis=new boolean[w*h];ArrayDeque<Integer> q=new ArrayDeque<>();int st=(Ilha.INICIO_Z-Z0)/s*w+(Ilha.INICIO_X-X0)/s;q.add(st);vis[st]=true;while(!q.isEmpty()){int k=q.poll();int i=k%w,j=k/w;int[][] d={{1,0},{-1,0},{0,1},{0,-1}};for(int[] o:d){int ii=i+o[0],jj=j+o[1];if(ii<0||jj<0||ii>=w||jj>=h)continue;int kk=jj*w+ii;if(v[kk]&&!vis[kk]){vis[kk]=true;q.add(kk);}}}
        StringBuilder sb=new StringBuilder("bloqueada "+nomes[b]+": alcanca");for(var l:Ilha.SITIOS)if(l.tipo()==Ilha.Tipo.REINO){int k=(l.z()-Z0)/s*w+(l.x()-X0)/s;sb.append(" "+l.zona()+"="+vis[k]);}System.out.println(sb);}
      System.out.println("inicio y="+Ilha.altura(Ilha.INICIO_X,Ilha.INICIO_Z)+" costa="+(int)Ilha.costa(Ilha.INICIO_X,Ilha.INICIO_Z));
      for(var f:Ilha.FOGUEIRAS)System.out.println(f.nome()+" zona="+Ilha.zona(f.x(),f.z())+"("+f.zona()+") y="+Ilha.alturaFogueira(f)+" costa="+(int)Ilha.costa(f.x(),f.z()));
      for(var l:Ilha.SITIOS)System.out.println(l.nome()+" "+Ilha.zona(l.x(),l.z())+"("+l.zona()+") y="+Ilha.alturaSitio(l)+" costa="+(int)Ilha.costa(l.x(),l.z())+" raio="+l.raio());
      int mr=0;double pior=0;for(int[] e:Ilha.ESTRADAS)for(int i=0;i+3<e.length;i+=2){double L=Math.hypot(e[i+2]-e[i],e[i+3]-e[i+1]);int ant=-1;for(int t=0;t<=L;t++){int x=(int)Math.round(e[i]+(e[i+2]-e[i])*t/L),z=(int)Math.round(e[i+1]+(e[i+3]-e[i+1])*t/L);int y=Ilha.altura(x,z);if(!Ilha.naPonte(x,z)&&Ilha.costa(x,z)<0){pior=Math.min(pior,Ilha.costa(x,z));}if(ant>=0&&Math.abs(y-ant)>1&&!Ilha.naPonte(x,z))mr++;ant=y;}}
      System.out.println("degraus>1 na estrada="+mr+" estrada no mar pior="+pior);}
  }}
