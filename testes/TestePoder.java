import br.aquiaindacresce.poder.*;import java.util.*;
public class TestePoder{public static void main(String[] x){
 Map<Mundo.Tipo,Integer> c=new TreeMap<>();int quebras=0;double fs=0;int mundos=200,dias=100;int[] perdeu={0};
 for(int s=0;s<mundos;s++){Random a=new Random(s);Mundo m=Mundo.inicial();m.fama("u").nome="Eu";m.fama("u").mudar(30,0);Reino meu=m.fundar("u",1000,70,1000);if(meu==null)throw new AssertionError("fundar");meu.forca=10;meu.comida=300;
  Set<String> tr=new HashSet<>();for(int d=0;d<dias;d++){for(var n:m.dia(a,Set.of())){c.merge(n.tipo(),1,Integer::sum);if(n.tipo()==Mundo.Tipo.TRAICAO)tr.add(n.reino()+n.outro());if(n.tipo()==Mundo.Tipo.ALIANCA&&n.texto().contains("firmaram")&&(tr.contains(n.reino()+n.outro())||tr.contains(n.outro()+n.reino())))quebras++;}
   for(var r:m.reinos.values())if(r.forca<0||r.comida<0||r.rei.isEmpty())throw new AssertionError("estado ruim");
   if(d==50){var l=m.salvar();m=Mundo.ler(l);if(!l.equals(m.salvar()))throw new AssertionError("salvar/ler difere");}}
  for(var r:m.reinos.values())fs+=r.forca;if(!m.reinos.get("R1").dono.equals("u"))perdeu[0]++;}
 System.out.println("por mundo em "+dias+" dias: ");c.forEach((k,v)->System.out.printf("  %s %.1f%n",k,v/(double)mundos));System.out.println("aliancas refeitas apos traicao: "+quebras+" | forca media "+fs/mundos/6+" | reino abandonado do jogador caiu em "+perdeu[0]*100/mundos+"% dos mundos");
 Mundo m=Mundo.inicial();m.fama("u").nome="Eu";if(m.hostil("A","u")||!m.hostil("N","u"))throw new AssertionError("hostil");if(m.recusaAlianca("A","u")==null)throw new AssertionError("fraco");m.fama("u").mudar(60,0);if(m.recusaAlianca("A","u")!=null||m.hostil("N","u"))throw new AssertionError("forte");
 m.aliar("A","@u");var n=m.conquistar("A","u");System.out.println(n.texto());if(n.tipo()!=Mundo.Tipo.TRAICAO||!m.reinoDe("u").id.equals("A"))throw new AssertionError();
 m.fama("v").nome="Outro";System.out.println(m.reiJogadorMorreu("u","v",null,new Random(1)).get(0).texto());if(!m.reinos.get("A").dono.equals("v")||m.aliar("@u","@v"))throw new AssertionError();
 System.out.println(m.reiJogadorMorreu("v",null,null,new Random(1)).get(0).texto());
 for(Ideologia i:Ideologia.values())for(boolean come:new boolean[]{true,false}){int soma=0;for(int s=0;s<500;s++){Random a=new Random(s);Lealdade l=new Lealdade(30,20+a.nextInt(50),0);Fama f=new Fama();f.mudar(40,20);int d=0;while(d<200&&!l.trai(i,a.nextDouble())){l.dia(come,i,f);d++;}soma+=d;}System.out.println(i.nome+(come?" alimentado":" com fome")+": trai em media apos "+soma/500+" dias (200 = nunca)");}
}}
