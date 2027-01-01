package br.aquiaindacresce.poder;

import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Lugares;
import br.aquiaindacresce.obras.Obra;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * O jogo de poder da ilha: reinos, guerras, vassalos, traições e golpes. Anda um passo por dia, com ou sem jogadores por perto.
 * Ninguém é aliado de ninguém: um reino está de joelhos diante do outro ou os dois estão em guerra.
 * Jogadores entram nas relações com a chave "@uuid".
 */
public final class Mundo {
    public enum Tipo { GUERRA, JOELHO, TRAICAO, GOLPE, CONQUISTA, ATAQUE, MURALHA, FOME, NOVO, NIVEL, ERA, ENVIADO, COROA, BATALHA, RECRUTA, CARAVANA, COLOSSO }

    public record Noticia(Tipo tipo, String reino, String outro, String texto) {}

    public static final int CUSTO_MURALHA = 260;
    private static final String[] NOMES = {"Brasa", "Corvo", "Dente", "Ferrugem", "Navalha", "Cinzento", "Víbora", "Marreta", "Sombra", "Cicatriz", "Urtiga", "Chumbo",
            "Mudo", "Tocha", "Ratazana", "Fuligem", "Gancho", "Seca", "Trovão", "Arame"};
    private static final String[] TITULOS = {"Velho", "Capitão", "Dona", "Mestre", "Irmã", "General", "Doutor", "Mãe"};

    public final Map<String, Reino> reinos = new LinkedHashMap<>();
    /** Só pares com jogador: -1 é inimigo declarado. Entre reinos a guerra não precisa ser anotada. */
    private final Map<String, Integer> relacoes = new LinkedHashMap<>();
    /** Reino que serve → reino a que ele serve. Nunca há vassalo de vassalo. */
    private final Map<String, String> vassalos = new LinkedHashMap<>();
    /** Ataques marcados contra reinos de jogador: alvo → quem vem e em quantos dias. */
    private final Map<String, String> ataques = new LinkedHashMap<>();
    /** Onde cada jogador acordou na ilha: {x, z}. */
    private final Map<String, int[]> bercos = new LinkedHashMap<>();
    /** Só na memória: quem está de mãos limpas, e quem entrou armado e não ouviu o aviso (jogador → reino). */
    public final Set<String> desarmados = new HashSet<>();
    public final Map<String, String> intrusos = new LinkedHashMap<>();
    /** Reis jogadores que não estão no mundo. Ninguém começa nem termina uma marcha contra quem não pode se defender. */
    public final Set<String> ausentes = new HashSet<>();
    /** Quem já se traiu nunca mais serve ao outro. */
    public final Set<String> traidos = new HashSet<>();
    private final Map<String, Integer> respeito = new LinkedHashMap<>();
    public final Map<String, Fama> famas = new LinkedHashMap<>();
    /** Jogador → reino ao qual jurou servir. */
    public final Map<String, String> servos = new LinkedHashMap<>();
    /** Só vale enquanto apontar para o mesmo reino que {@link #servos}. */
    private final Map<String, Carreira> carreiras = new LinkedHashMap<>();
    /** Jogador → ataque que ele comanda. */
    public final Map<String, Campanha> campanhas = new LinkedHashMap<>();
    public final List<Obra> obras = new ArrayList<>();
    /** Vaga de quem morreu ou foi embora → tempo de jogo em que outro ocupa o lugar. */
    public final Map<String, Long> vagas = new LinkedHashMap<>();
    public long ultimoDia = -1;
    /** Oficial que traiu o próprio rei → reino e dia. Só naquele dia a guarda ainda obedece a ele. */
    private final Map<String, String> golpistas = new LinkedHashMap<>();
    private final Map<String, Feitos> feitos = new LinkedHashMap<>();
    /** jogador|reino → último dia em que a notícia ainda vale. */
    private final Map<String, Long> noticias = new LinkedHashMap<>();
    /** jogador → reino onde está o espião, e dia em que ele volta. */
    private final Map<String, String> espioes = new LinkedHashMap<>();
    /** jogador|reino → o que o rei jogador liberou. */
    private final Map<String, Acesso> acessos = new LinkedHashMap<>();
    /** jogador|reino → {dia, confiança ganha nesse dia, dia do último agrado}. */
    private final Map<String, long[]> ganhos = new LinkedHashMap<>();
    /** jogador|reino → {x, y, z} da casa onde o servo leal guarda as coisas dele. */
    public final Map<String, int[]> moradias = new LinkedHashMap<>();
    /** jogador → quem ele tem lá dentro. Um por vez. */
    public final Map<String, Infiltrado> infiltrados = new LinkedHashMap<>();
    /** Reino → último dia em que o portão fica destrancado por dentro. */
    private final Map<String, Long> destrancados = new LinkedHashMap<>();
    /** Reino → pedaços arrancados da muralha, "x|y|z|bloco". */
    public final Map<String, List<String>> brechas = new LinkedHashMap<>();
    private int contador;
    /** Reino da ilha → {reino de jogador onde o enviado espera, dias que ele ainda espera}. */
    private final Map<String, String[]> enviados = new LinkedHashMap<>();
    /** reino da ilha|reino de jogador → dias sem mandar ninguém, depois de um não. */
    private final Map<String, Integer> magoas = new LinkedHashMap<>();
    /** Vassalos que vieram por medo, e não por derrota ou respeito. Vão embora quando o medo passa. */
    private final Set<String> comMedo = new HashSet<>();
    /** Muralha estourada por outro reino enquanto ninguém olhava: reino, e "quem|dia". O buraco se abre quando alguém chega perto. */
    public final Map<String, String> estouros = new LinkedHashMap<>();
    /** Batalhas marcadas entre reis da ilha. */
    public final List<Encontro> encontros = new ArrayList<>();
    /** jogador → quem o caça. */
    public final Map<String, Rival> rivais = new LinkedHashMap<>();
    /** Carroças na estrada agora. */
    public final List<Caravana> caravanas = new ArrayList<>();
    /** O Colosso que anda pela ilha. Nulo enquanto nenhum saiu da cratera. */
    public Colosso colosso;
    /** Dia em que o próximo sai da cratera, e quantos já caíram. -1 enquanto nenhum foi marcado. */
    public long voltaDoColosso = -1;
    public int colossosMortos;
    /** Dia da próxima noite de terror. -1 enquanto ninguém marcou. */
    public long noiteDeTerror = -1;
    /** Jogador que domina a ilha. Vazio quando não há. */
    public String senhorDaIlha = "";
    /** Reino contra o qual os últimos livres se juntaram, e dias até chegarem. Vazio quando não há. */
    public String coalizao = "";
    public int diasDaCoalizao;
    /** Dias até poderem se juntar de novo, depois de ganharem. */
    private int folegoDaCoalizao;

    // ---------------------------------------------------------------- chegar à ilha

    /** Onde este jogador acorda. Na primeira vez escolhe a praia mais longe de quem já está na ilha. */
    public int[] berco(String uuid) {
        return bercos.computeIfAbsent(uuid, k -> {
            List<int[]> gente = new ArrayList<>(bercos.values());
            for (Reino r : reinos.values()) if (r.deJogador()) gente.add(new int[] {r.x, r.z});
            return br.aquiaindacresce.mundo.Bercos.escolher(gente);
        });
    }

    public boolean temBerco(String uuid) {
        return bercos.containsKey(uuid);
    }

    /** Jogador de um mundo antigo, que chegou pela praia de sempre. */
    public void bercoAntigo(String uuid) {
        bercos.put(uuid, new int[] {Ilha.INICIO_X, Ilha.INICIO_Z});
    }

    // ---------------------------------------------------------------- relações

    private static String par(String a, String b) {
        return a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
    }

    public static String chave(String uuid) {
        return "@" + uuid;
    }

    /** Reino a que este serve, ou nulo. */
    public Reino senhorDe(String reino) {
        return reinos.get(vassalos.getOrDefault(reino, ""));
    }

    /** Os reinos que servem a este. */
    public List<Reino> vassalosDe(String reino) {
        return reinos.values().stream().filter(r -> reino.equals(vassalos.get(r.id))).toList();
    }

    private String topo(String reino) {
        return vassalos.getOrDefault(reino, reino);
    }

    /** 1: mesma bandeira. -1: guerra. 0: um jogador sem bandeira, que ainda não escolheu lado. */
    public int relacao(String a, String b) {
        if (a.equals(b)) return 1;
        boolean ja = a.startsWith("@"), jb = b.startsWith("@");
        if (!ja && !jb) {
            Reino p = reinos.get(a), q = reinos.get(b);
            return topo(a).equals(topo(b)) || p != null && q != null && p.deJogador() && p.dono.equals(q.dono) ? 1 : -1;
        }
        int v = relacoes.getOrDefault(par(a, b), 0);
        if (v == -1 || !ja || !jb) return Math.min(v, 0);
        Set<String> x = bandeiras(a.substring(1)), y = bandeiras(b.substring(1));
        if (x.isEmpty() || y.isEmpty()) return 0;
        return x.stream().anyMatch(y::contains) ? 1 : -1;
    }

    /** Sob que reinos este jogador luta: o dele e o do rei a quem serve. */
    private Set<String> bandeiras(String uuid) {
        Set<String> l = new HashSet<>();
        for (Reino r : new Reino[] {reinoDe(uuid), servindo(uuid)}) if (r != null) l.add(topo(r.id));
        return l;
    }

    public boolean seTrairam(String a, String b) {
        return traidos.contains(par(a, b));
    }

    /** Um reino passa a servir ao outro. Os vassalos dele vão junto. Devolve false se já houve traição entre os dois. */
    public boolean ajoelhar(String quem, String senhor) {
        String t = topo(senhor);
        if (quem.equals(t) || seTrairam(quem, senhor) || seTrairam(quem, t)) return false;
        vassalos.replaceAll((v, s) -> s.equals(quem) ? t : s);
        vassalos.put(quem, t);
        ataques.entrySet().removeIf(e -> relacao(e.getKey(), e.getValue().split("\\|")[0]) == 1);
        return true;
    }

    /** Nulo quando este rei aceita se ajoelhar; senão, o que ele responde. */
    public String recusaJoelho(Reino de, Reino alvo) {
        if (relacao(de.id, alvo.id) == 1) return "Já estamos sob a mesma bandeira.";
        if (alvo.deJogador()) return "Aquele rei não recebe recado. Isso se resolve cara a cara.";
        if (seTrairam(de.id, alvo.id) || de.deJogador() && seTrairam(alvo.id, chave(de.dono))) return "Já houve traição entre nós. Aqui não existe segunda chance.";
        if (de.nivel < alvo.nivel) return "Eu, de joelhos para um reino menor que o meu? Volte quando for " + alvo.nomeDoNivel() + ".";
        if (de.forca < alvo.forca * 2) return "Vocês têm " + de.forca + " soldados e eu, " + alvo.forca + ". Só me ajoelho diante do dobro.";
        return null;
    }

    // ---------------------------------------------------------------- medo

    public static final int FAMA_DO_MEDO = 50, FAMA_DO_PAVOR = 75, NIVEL_DO_MEDO = 3, ESPERA = 3;

    /** O peso de um reino numa guerra, com metade do que pesam os que servem a ele. */
    public double peso(Reino r) {
        double p = soDele(r);
        for (Reino v : vassalosDe(r.id)) p += soDele(v) / 2;
        return p;
    }

    private static double soDele(Reino r) {
        return r.forca * r.equipado() * r.doutrina() * (1 + 0.07 * r.carros);
    }

    /** O que falta para os reis da ilha terem medo deste reino. Nulo quando não falta nada. */
    public String faltaMedo(Reino r) {
        if (senhorDe(r.id) != null) return "Quem serve a outro não mete medo em ninguém";
        if (r.nivel < NIVEL_DO_MEDO) return "Ainda não metem medo: o reino precisa ser " + Reino.nomeDoNivel(NIVEL_DO_MEDO);
        if (fama(r.dono).forca < FAMA_DO_MEDO) return "Ainda não metem medo: a sua fama precisa chegar a " + FAMA_DO_MEDO;
        return null;
    }

    /** Este rei da ilha já perde o sono por causa daquele reino? */
    public boolean teme(Reino o, Reino r) {
        return !o.deJogador() && r.deJogador() && faltaMedo(r) == null && senhorDe(o.id) == null && relacao(o.id, r.id) == -1
                && !seTrairam(o.id, r.id) && !seTrairam(o.id, chave(r.dono)) && r.nivel >= o.nivel - 1 && peso(r) >= 1.3 * peso(o);
    }

    /** O reino cujo enviado espera neste trono. */
    public Reino enviadoEm(String reino) {
        for (var e : enviados.entrySet()) if (e.getValue()[0].equals(reino)) {
            Reino o = reinos.get(e.getKey());
            if (o != null && relacao(o.id, reino) == -1) return o;
        }
        return null;
    }

    public int diasDoEnviado(String de) {
        return enviados.containsKey(de) ? Integer.parseInt(enviados.get(de)[1]) : 0;
    }

    /** O que o enviado traz nas mãos. {fichas, sucata} */
    public int[] presente(Reino o) {
        return new int[] {Math.min(o.fichas, 15 * o.nivel), Math.min(o.sucata, 15 * o.nivel)};
    }

    public boolean aceitaDobro(Reino o, Reino r) {
        return fama(r.dono).forca >= FAMA_DO_PAVOR || peso(r) >= 2 * peso(o);
    }

    /** O reino se ajoelha com todos os que já serviam a ele. Falso se a oferta já não vale. */
    public boolean aceitarEnviado(Reino o, Reino r, boolean dobro) {
        if (enviadoEm(r.id) != o || dobro && !aceitaDobro(o, r)) return false;
        List<Reino> junto = vassalosDe(o.id);
        int[] p = presente(o);
        if (!ajoelhar(o.id, r.id)) return false;
        int f = Math.min(o.fichas, dobro ? p[0] * 2 : p[0]), s = Math.min(o.sucata, dobro ? p[1] * 2 : p[1]);
        o.fichas -= f;
        o.sucata -= s;
        r.fichas += f;
        r.sucata += s;
        enviados.remove(o.id);
        comMedo.add(o.id);
        for (Reino v : junto) if (!v.deJogador()) comMedo.add(v.id);
        fama(r.dono).mudar(5, dobro ? 4 : 0);
        return true;
    }

    /** @param dias quanto tempo passam sem mandar outro */
    public void dispensarEnviado(Reino o, Reino r, int dias) {
        enviados.remove(o.id);
        magoas.put(o.id + "|" + r.id, dias);
    }

    /** Mataram quem veio de mãos vazias. A ilha inteira fica sabendo. */
    public List<Noticia> enviadoMorto(Reino o, Reino r) {
        List<Noticia> n = new ArrayList<>();
        dispensarEnviado(o, r, 20);
        fama(r.dono).mudar(0, 20);
        n.add(new Noticia(Tipo.ENVIADO, o.id, "", "Mataram o enviado de " + o.nome + " dentro de " + r.nome));
        if (!ataques.containsKey(r.id)) marcarAtaque(o, r, n);
        return n;
    }

    // ---------------------------------------------------------------- o rival

    /** Chamado uma vez por dia para quem está no jogo. Devolve o rival que acabou de aparecer, ou nulo. */
    public Rival novoRival(String uuid, Random a) {
        if (rivais.containsKey(uuid) || fama(uuid).forca < Rival.FAMA) return null;
        Rival r = Rival.novo(a, ultimoDia, null);
        rivais.put(uuid, r);
        return r;
    }

    /** O rival morreu de verdade. Alguém da família assume a conta. */
    public Rival rivalMorreu(String uuid, Random a) {
        Rival r = Rival.novo(a, ultimoDia, rivais.get(uuid));
        rivais.put(uuid, r);
        fama(uuid).mudar(15, 0);
        return r;
    }

    // ---------------------------------------------------------------- noite de terror

    /** Marca a próxima. A primeira dá tempo de a pessoa ter onde se esconder. */
    public void marcarNoite(Random a) {
        if (noiteDeTerror < ultimoDia) noiteDeTerror = ultimoDia + (noiteDeTerror < 0 ? 5 : 7) + a.nextInt(5);
    }

    public boolean terrorHoje() {
        return noiteDeTerror >= 0 && noiteDeTerror == ultimoDia;
    }

    // ---------------------------------------------------------------- a coroa

    public static final List<String> GRANDES = List.of("A", "B", "C", "D", "N");
    public static final int PARA_A_COROA = 4, NIVEL_DA_COROA = 4, ONDAS_FINAIS = 3;
    private static final String LIVRES = "VZ";

    /** Quantos dos cinco grandes reinos estão sob esta bandeira. */
    public int dominio(Reino r) {
        int q = 0;
        for (String g : GRANDES) if (reinos.containsKey(g) && relacao(g, r.id) == 1 && senhorDe(r.id) == null) q++;
        return q;
    }

    /** O que falta para a ilha se levantar contra este rei, ou o que já aconteceu. */
    public String caminhoDaCoroa(Reino r) {
        if (senhorDaIlha.equals(r.dono)) return "Senhor da Ilha";
        if (coalizao.equals(r.id)) return diasDaCoalizao > 0 ? "Os últimos livres chegam em " + diasDaCoalizao + (diasDaCoalizao == 1 ? " dia" : " dias") : "Os últimos livres estão à porta";
        int d = dominio(r);
        return "Coroa da ilha: " + d + " de " + PARA_A_COROA + " grandes reinos" + (d >= PARA_A_COROA && r.nivel < NIVEL_DA_COROA ? ". Falta ser " + Reino.nomeDoNivel(NIVEL_DA_COROA) : "");
    }

    /** O exército dos que não se ajoelharam. Existe só enquanto dura a última guerra. */
    public Reino livres() {
        return reinos.get(LIVRES);
    }

    /** Os reinos que têm terra e nome no mapa. */
    public List<Reino> visiveis() {
        List<Reino> l = new ArrayList<>(reinos.values());
        l.remove(livres());
        return l;
    }

    private void coroa(Random a, List<Noticia> n) {
        if (!senhorDaIlha.isEmpty() && reinoDe(senhorDaIlha) == null) {
            n.add(new Noticia(Tipo.COROA, "", "", fama(senhorDaIlha).nome + " caiu. A ilha não tem mais senhor"));
            senhorDaIlha = "";
        }
        // A ilha inteira paga ao dono dela.
        else if (!senhorDaIlha.isEmpty()) {
            Reino r = reinoDe(senhorDaIlha);
            r.fichas += 8 * vassalosDe(r.id).size();
            r.comida += 15 * vassalosDe(r.id).size();
        }
        if (folegoDaCoalizao > 0) folegoDaCoalizao--;
        Reino alvo = reinos.get(coalizao);
        if (!coalizao.isEmpty()) {
            // Mudou de dono, deixou de existir ou se ajoelhou: a causa acabou.
            if (alvo == null || !alvo.deJogador() || senhorDe(alvo.id) != null) fimDaCoalizao(3);
            else if (diasDaCoalizao > 0 && !ausentes.contains(alvo.dono) && --diasDaCoalizao > 0) n.add(new Noticia(Tipo.COROA, LIVRES, alvo.id, "Os últimos livres marcham para " + alvo.nome + ". Chegam amanhã ao nascer do sol"));
            return;
        }
        if (folegoDaCoalizao > 0) return;
        for (Reino r : reinos.values()) {
            if (!r.deJogador() || ausentes.contains(r.dono) || !senhorDaIlha.isEmpty() || r.nivel < NIVEL_DA_COROA || dominio(r) < PARA_A_COROA) continue;
            coalizao = r.id;
            diasDaCoalizao = 2;
            // Quem lidera é o grande que sobrou; se não sobrou nenhum, alguém sem terra.
            Reino lider = reinos.values().stream().filter(o -> GRANDES.contains(o.id) && relacao(o.id, r.id) == -1).findFirst().orElse(null);
            String chefe = lider == null ? nomeNovo(a) : lider.rei;
            Reino l = new Reino(LIVRES, "Aliança dos Livres", chefe, Ideologia.MILITARISMO, 100000, 70, 100000, 1, 60, 0);
            l.nivel = 5;
            l.era = Math.min(Ramo.ULTIMA, r.era + 1);
            l.armaduras = l.armas = 60;
            l.carros = 6;
            reinos.put(LIVRES, l);
            n.add(new Noticia(Tipo.COROA, LIVRES, r.id, "Os que não se ajoelharam se juntaram sob " + chefe + ". Vão marchar contra " + r.nome + " em 2 dias. Quem vencer fica com a ilha"));
            return;
        }
    }

    /** @param folego dias até tentarem de novo */
    public void fimDaCoalizao(int folego) {
        coalizao = "";
        diasDaCoalizao = 0;
        folegoDaCoalizao = folego;
        reinos.remove(LIVRES);
        soltarVassalos(LIVRES);
    }

    /** As três ondas caíram. A partir daqui ninguém se ajoelha por medo: é lei. */
    public void coroar(String uuid) {
        fimDaCoalizao(0);
        senhorDaIlha = uuid;
        comMedo.clear();
        fama(uuid).mudar(100, 0);
    }

    /** Os livres venceram: metade dos que serviam perde o medo. */
    public List<Noticia> perdeuACoroa(Reino r) {
        List<Noticia> n = new ArrayList<>();
        fimDaCoalizao(10);
        List<Reino> v = vassalosDe(r.id).stream().filter(o -> !o.deJogador()).toList();
        for (int i = 0; i < (v.size() + 1) / 2; i++) {
            vassalos.remove(v.get(i).id);
            comMedo.remove(v.get(i).id);
            n.add(new Noticia(Tipo.ENVIADO, v.get(i).id, "", v.get(i).nome + " viu " + r.nome + " sangrar e largou a bandeira"));
        }
        fama(r.dono).mudar(-15, 0);
        return n;
    }

    private void esperaDosEnviados(List<Noticia> n) {
        magoas.replaceAll((k, d) -> d - 1);
        magoas.values().removeIf(d -> d <= 0);
        for (String de : List.copyOf(enviados.keySet())) {
            String[] e = enviados.get(de);
            Reino o = reinos.get(de), r = reinos.get(e[0]);
            if (o == null || r == null || !r.deJogador() || o.deJogador() || senhorDe(de) != null || relacao(de, r.id) == 1) enviados.remove(de);
            else if (!ausentes.contains(r.dono)) {
                int d = Integer.parseInt(e[1]) - 1;
                e[1] = "" + d;
                if (d > 0) continue;
                dispensarEnviado(o, r, 6);
                n.add(new Noticia(Tipo.ENVIADO, de, "", "O enviado de " + o.nome + " cansou de esperar em " + r.nome + " e foi embora"));
            }
        }
    }

    /** Quebra o juramento, se houver. Devolve true se foi traição, e traição não tem volta. */
    public boolean guerrear(String a, String b) {
        if (a.equals(b)) return false;
        boolean traicao = relacao(a, b) == 1;
        if (traicao) trair(a, b);
        else {
            romper(a, b);
            romper(b, a);
            inimizar(a, b);
        }
        return traicao;
    }

    /** Quem jura servir deixa para trás a guerra declarada, desde que ninguém tenha traído. */
    public void esquecerRixa(String a, String b) {
        relacoes.remove(par(a, b));
    }

    private void inimizar(String a, String b) {
        if (a.startsWith("@") || b.startsWith("@")) relacoes.put(par(a, b), -1);
    }

    /** Guerra com o próprio rei acaba com o juramento. */
    private void romper(String reino, String jogador) {
        if (!jogador.startsWith("@") || !reino.equals(servos.get(jogador.substring(1)))) return;
        String uuid = jogador.substring(1);
        if (carreira(uuid) != null && carreira(uuid).cargo.ordinal() >= Cargo.CAPITAO.ordinal()) golpistas.put(uuid, reino + "|" + ultimoDia);
        deixar(uuid);
    }

    public void trair(String a, String b) {
        romper(a, b);
        romper(b, a);
        traidos.add(par(a, b));
        vassalos.remove(a, b);
        vassalos.remove(b, a);
        // Romper com quem serve ao mesmo senhor é romper com o senhor.
        if (!a.startsWith("@") && !b.startsWith("@") && topo(a).equals(topo(b))) vassalos.remove(a);
        inimizar(a, b);
    }

    public Feitos feitos(String uuid) {
        return feitos.computeIfAbsent(uuid, k -> new Feitos());
    }

    /** O que falta para o reino de um jogador crescer: o material dele e a história de quem manda. Nulo no último nível. */
    public String faltaParaSubir(Reino r) {
        String a = r.faltaParaSubir();
        if (a == null || !r.deJogador()) return a;
        String b = feitos(r.dono).falta(r.nivel + 1);
        return a.isEmpty() ? b : b.isEmpty() ? a : a + ", " + b;
    }

    // ---------------------------------------------------------------- espionagem

    public static final int DIAS_DE_NOTICIA = 6, CUSTO_DO_ESPIAO = 25;

    /** O jogador sabe quantos são e como se defendem? */
    public boolean sabe(String uuid, String reino) {
        Reino r = reinos.get(reino);
        return r != null && (r.dono.equals(uuid) || reino.equals(servos.get(uuid)) || noticias.getOrDefault(uuid + "|" + reino, -1L) >= ultimoDia);
    }

    /** Viu com os próprios olhos, ou o espião contou. */
    public void observou(String uuid, String reino) {
        noticias.put(uuid + "|" + reino, ultimoDia + DIAS_DE_NOTICIA);
    }

    public String recusaEspiao(String uuid, Reino de) {
        if (espioes.containsKey(uuid)) return "O último espião ainda não voltou.";
        if (de.fichas < CUSTO_DO_ESPIAO) return "Espião custa " + CUSTO_DO_ESPIAO + " fichas do cofre. Temos " + de.fichas + ".";
        return de.forca < 1 ? "Não há ninguém para mandar." : null;
    }

    public void espiar(String uuid, Reino de, Reino alvo) {
        de.fichas -= CUSTO_DO_ESPIAO;
        espioes.put(uuid, alvo.id + "|" + de.id + "|" + (ultimoDia + 1));
    }

    /** O que os espiões de cada jogador têm a dizer hoje. Muralha boa e guarda numerosa pegam mais gente. */
    public Map<String, String> voltaDosEspioes(Random a) {
        Map<String, String> m = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : new ArrayList<>(espioes.entrySet())) {
            String[] c = e.getValue().split("\\|");
            if (Long.parseLong(c[2]) > ultimoDia) continue;
            espioes.remove(e.getKey());
            Reino alvo = reinos.get(c[0]), de = reinos.get(c[1]);
            if (alvo == null) continue;
            if (a.nextInt(100) < Math.min(60, 15 + alvo.nivel * 6 + alvo.muralha * 5)) {
                if (de != null) de.forca = Math.max(0, de.forca - 1);
                alvo.somarForca(1);
                m.put(e.getKey(), "O espião foi pego em " + alvo.nome + ". Mandaram a cabeça dele de volta e reforçaram a guarda.");
            } else {
                observou(e.getKey(), alvo.id);
                m.put(e.getKey(), "O espião voltou de " + alvo.nome + ". " + alvo.relatorio() + ".");
            }
        }
        return m;
    }

    // ---------------------------------------------------------------- por dentro

    /** Nulo quando dá para infiltrar alguém neste reino. */
    public String recusaInfiltrar(String uuid, Reino de, Reino alvo) {
        if (infiltrados.containsKey(uuid)) return "Você já tem alguém em " + reinos.get(infiltrados.get(uuid).alvo).nome + ". Um de cada vez.";
        if (alvo.deJogador() && alvo.novo()) return "Ali todos se conhecem. Um estranho não passaria do primeiro dia.";
        if (!sabe(uuid, alvo.id)) return "Primeiro espie ou observe " + alvo.nome + ".";
        if (de.fichas < Infiltrado.CUSTO) return "Infiltrar alguém custa " + Infiltrado.CUSTO + " fichas do cofre. Temos " + de.fichas + ".";
        return de.forca < 1 ? "Não há ninguém para mandar." : null;
    }

    public Infiltrado infiltrar(String uuid, Reino de, Reino alvo, Random a) {
        de.fichas -= Infiltrado.CUSTO;
        Infiltrado i = new Infiltrado(de.id, alvo.id, nomeNovo(a));
        infiltrados.put(uuid, i);
        return i;
    }

    /** O dia de quem está infiltrado. Devolve o que cada jogador fica sabendo. */
    public Map<String, String> diaDosInfiltrados(Random a) {
        Map<String, String> l = new LinkedHashMap<>();
        for (Map.Entry<String, Infiltrado> e : new ArrayList<>(infiltrados.entrySet())) {
            Infiltrado i = e.getValue();
            Reino r = reinos.get(i.alvo), de = reinos.get(i.de);
            if (r == null || de == null || relacao(i.de, i.alvo) != -1) {
                infiltrados.remove(e.getKey());
                l.put(e.getKey(), i.nome + " voltou para casa. Não há mais o que fazer lá.");
                continue;
            }
            if (i.modo == Infiltrado.Modo.SUBORNO && de.fichas < Infiltrado.SUBORNO_POR_DIA) i.modo = Infiltrado.Modo.AMIGOS;
            switch (i.modo) {
                case QUIETO -> {
                    i.influencia += 2;
                    i.suspeita -= 12;
                }
                case AMIGOS -> {
                    i.influencia += 7 + a.nextInt(5);
                    i.suspeita += 4 + a.nextInt(4);
                }
                case SUBORNO -> {
                    de.fichas -= Infiltrado.SUBORNO_POR_DIA;
                    i.influencia += 14 + a.nextInt(7);
                    i.suspeita += 9 + a.nextInt(6);
                }
            }
            i.influencia = Math.max(0, Math.min(100, i.influencia));
            i.suspeita = Math.max(0, Math.min(100, i.suspeita));
            if (a.nextInt(100) < i.risco(r)) l.put(e.getKey(), descoberto(e.getKey()));
            else {
                // Quem mora lá sabe de tudo.
                observou(e.getKey(), r.id);
                l.put(e.getKey(), i.nome + " mandou notícias de " + r.nome + ". Influência " + i.influencia + ", suspeita " + i.suspeita + (i.influencia >= Infiltrado.PARA_GOLPE ? ". Já dá para virar a guarda contra " + r.rei + "." : "."));
            }
        }
        return l;
    }

    private String descoberto(String uuid) {
        Infiltrado i = infiltrados.remove(uuid);
        Reino r = reinos.get(i.alvo), de = reinos.get(i.de);
        de.forca = Math.max(0, de.forca - 1);
        r.somarForca(3);
        r.tensao = Math.max(0, r.tensao - 10);
        destrancados.remove(r.id);
        mudarRespeito(uuid, r.id, -30);
        return i.nome + " foi descoberto em " + r.nome + " e enforcado no portão. " + r.rei + " dobrou a guarda e sabe quem mandou.";
    }

    /** Nulo quando o infiltrado pode fazer este serviço hoje. */
    public String recusaServico(String uuid, int precisa) {
        Infiltrado i = infiltrados.get(uuid);
        if (i == null) return "Você não tem ninguém lá dentro.";
        if (i.influencia < precisa) return i.nome + " ainda não tem influência para isso: " + i.influencia + " de " + precisa + ".";
        return i.servico == ultimoDia ? "Um serviço por dia. Mais do que isso é pedir para ser pego." : null;
    }

    /** Esta noite o portão fica só encostado. */
    public void destrancar(String uuid) {
        Infiltrado i = gastar(uuid, 8, 14);
        destrancados.put(i.alvo, ultimoDia);
    }

    public boolean destrancado(String reino) {
        return destrancados.getOrDefault(reino, -1L) >= ultimoDia;
    }

    /** Estraga um canhão por um dia e meio. Devolve a vaga do canhão, ou nulo se não há nenhum de pé. */
    public String estragarCanhao(String uuid, long agora) {
        Reino r = reinos.get(infiltrados.get(uuid).alvo);
        for (int k = 0; k < r.defesas; k++) {
            String v = vagaDoCanhao(r.id, k);
            if (vagas.getOrDefault(v, 0L) > agora) continue;
            gastar(uuid, 10, 20);
            vagas.put(v, agora + 36000);
            return v;
        }
        return null;
    }

    public static final int DIAS_DE_ATRASO = 4;

    /** Queima os desenhos: o que juntaram para a próxima era se perde, e a oficina para. */
    public void sabotarPesquisa(String uuid) {
        Reino r = reinos.get(gastar(uuid, 12, 22).alvo);
        r.pesquisa = 0;
        r.atraso = DIAS_DE_ATRASO;
    }

    /** Copia os desenhos para quem mandou. Rende mais quando eles estão na frente. Devolve quantos pontos vieram. */
    public int roubarPesquisa(String uuid) {
        Infiltrado i = gastar(uuid, 20, 26);
        Reino de = reinos.get(i.de), r = reinos.get(i.alvo);
        int q = Ramo.pede(de.era) * (r.era > de.era ? 70 : 30) / 100;
        de.pesquisa += q;
        if (!de.dono.equals(uuid)) merecer(uuid, 12);
        return q;
    }

    /** Nulo quando há o que copiar. */
    public String recusaRoubo(String uuid) {
        String nao = recusaServico(uuid, Infiltrado.PARA_ROUBO);
        if (nao != null) return nao;
        Reino de = reinos.get(infiltrados.get(uuid).de);
        return de.ramo == null ? "Escolha primeiro, no trono, o que o seu reino vai pesquisar." : de.era >= Ramo.ULTIMA ? "Não há nada lá que já não saibamos." : de.pesquisa >= Ramo.pede(de.era) ? "A nossa oficina já tem mais desenho do que consegue usar. O reino precisa crescer." : null;
    }

    private Infiltrado gastar(String uuid, int influencia, int suspeita) {
        Infiltrado i = infiltrados.get(uuid);
        i.influencia = Math.max(0, i.influencia - influencia);
        i.suspeita = Math.min(100, i.suspeita + suspeita);
        i.servico = ultimoDia;
        return i;
    }

    /** A guarda comprada se volta contra o rei. Dando certo, o trono cai sem batalha. */
    public Noticia golpeDeDentro(String uuid, Random a) {
        Infiltrado i = infiltrados.get(uuid);
        Reino r = reinos.get(i.alvo), de = reinos.get(i.de);
        String quem = fama(uuid).nome, rei = r.rei, era = r.nome;
        if (a.nextInt(100) >= i.chanceDoGolpe(r)) {
            descoberto(uuid);
            r.forca = Math.max(2, r.forca - 4);
            return new Noticia(Tipo.TRAICAO, r.id, de.id, "Um golpe contra " + rei + " fracassou em " + era + ". Os traidores foram enforcados e a guarda foi dobrada");
        }
        String nao = naoSegura(uuid, r);
        infiltrados.remove(uuid);
        destrancados.remove(r.id);
        if (nao != null) {
            // Derruba o rei, mas não tem peso para ficar com o trono.
            trocarRei(r, nomeNovo(a), a);
            r.forca = Math.max(2, r.forca / 2);
            return new Noticia(Tipo.GOLPE, r.id, de.id, rei + " foi morto pela própria guarda em " + era + ", mas " + quem + " não teve força para segurar o trono. " + r.rei + " assume");
        }
        if (de.dono.equals(uuid)) {
            conquistar(r.id, uuid);
            return new Noticia(Tipo.CONQUISTA, r.id, chave(uuid), "A guarda de " + era + " abriu os portões e entregou " + rei + ". " + quem + " tomou o trono sem disparar um tiro");
        }
        merecer(uuid, 50);
        mudarRespeito(uuid, de.id, 20);
        return tomarPor(de, r, a);
    }

    /** Capitão para cima está dentro do palácio: a guarda e os canhões não protegem o rei dele. */
    public boolean deDentro(String uuid, String reino) {
        if ((reino + "|" + ultimoDia).equals(golpistas.get(uuid))) return true;
        return reino.equals(servos.get(uuid)) && carreira(uuid) != null && carreira(uuid).cargo.ordinal() >= Cargo.CAPITAO.ordinal();
    }

    /** Nulo quando este jogador tem força para segurar o trono que derrubou; senão, o que falta. */
    public String naoSegura(String uuid, Reino alvo) {
        if (deDentro(uuid, alvo.id)) return null;
        // Reino de um rei caído em desgraça ou de um bando: basta ser alguém que poderia fundar o seu.
        if (alvo.nivel == 1 && feitos(uuid).falta(1).isEmpty()) return null;
        Reino meu = reinoDe(uuid), senhor = servindo(uuid) != null && carreira(uuid).cargo.ordinal() >= Cargo.CAPITAO.ordinal() ? servindo(uuid) : null;
        // Com metade da corte comprada, um reino um pouco menor já consegue mandar ali.
        Infiltrado i = infiltrados.get(uuid);
        int pede = Math.max(1, alvo.nivel - (i != null && i.alvo.equals(alvo.id) && i.influencia >= 60 ? 1 : 0));
        if (meu != null && meu != alvo && meu.nivel >= pede || senhor != null && senhor != alvo && senhor.nivel >= pede) return null;
        return "Ninguém obedece a quem não tem um reino à altura. Para tomar " + alvo.nome + " você precisa ter, ou servir como Capitão, um reino de nível " + alvo.nivel + " (" + alvo.nomeDoNivel() + ")";
    }

    public static String vagaDoCanhao(String reino, int i) {
        return "r:" + reino + ":t" + i;
    }

    /** Canhões de defesa ainda de pé. Enquanto houver um, o rei da ilha não sai do abrigo. */
    public int canhoes(Reino r, long agora) {
        int n = 0;
        for (int i = 0; i < r.defesas; i++) if (vagas.getOrDefault(vagaDoCanhao(r.id, i), 0L) <= agora) n++;
        return n;
    }

    // ---------------------------------------------------------------- jogadores

    public Fama fama(String uuid) {
        return famas.computeIfAbsent(uuid, k -> new Fama());
    }

    public int respeito(String uuid, String reino) {
        return respeito.getOrDefault(uuid + "|" + reino, 0);
    }

    public void mudarRespeito(String uuid, String reino, int v) {
        respeito.put(uuid + "|" + reino, Math.max(-100, Math.min(100, respeito(uuid, reino) + v)));
    }

    public static final int CONFIANCA_POR_DIA = 8;

    /** Confiança que se conquista: tem limite por dia e fica mais difícil quanto mais se tem. Devolve quanto entrou. */
    public int confiar(String uuid, String reino, int v) {
        int tem = respeito(uuid, reino);
        // Desfazer inimizade é outra conta: ainda não é confiança.
        if (tem < 0) {
            v = Math.min(v * 3, -tem);
            mudarRespeito(uuid, reino, v);
            return v;
        }
        if (tem >= 60) v = Math.max(1, v / 3);
        else if (tem >= 30) v = (v + 1) / 2;
        long[] g = ganho(uuid, reino);
        v = Math.max(0, Math.min(v, CONFIANCA_POR_DIA - (int) g[1]));
        g[1] += v;
        mudarRespeito(uuid, reino, v);
        return v;
    }

    private long[] ganho(String uuid, String reino) {
        long[] g = ganhos.computeIfAbsent(uuid + "|" + reino, k -> new long[] {ultimoDia, 0, Long.MIN_VALUE});
        if (g[0] != ultimoDia) {
            g[0] = ultimoDia;
            g[1] = 0;
        }
        return g;
    }

    /** Tributo e ameaça só têm efeito uma vez por dia. Devolve false se hoje já foi. */
    public boolean agradar(String uuid, String reino) {
        long[] g = ganho(uuid, reino);
        if (g[2] == ultimoDia) return false;
        g[2] = ultimoDia;
        return true;
    }

    // ---------------------------------------------------------------- rei jogador e a gente dele

    public Acesso acesso(String uuid, String reino) {
        return acessos.computeIfAbsent(uuid + "|" + reino, k -> new Acesso());
    }

    public boolean pode(String uuid, Reino r, Permissao p) {
        return r.dono.equals(uuid) || r.deJogador() && acessos.containsKey(uuid + "|" + r.id) && acesso(uuid, r.id).pode.contains(p);
    }

    /** Baú de reino de jogador só abre com licença. Inimigo declarado pode saquear: guerra é guerra. */
    public boolean abreBau(String uuid, Reino r) {
        return !r.deJogador() || pode(uuid, r, Permissao.BAUS) || relacao(r.id, chave(uuid)) == -1 || relacao(chave(r.dono), chave(uuid)) == -1
                || reinoDe(uuid) != null && relacao(r.id, reinoDe(uuid).id) == -1;
    }

    /** Confiança a partir da qual o servo leal do reino também serve a pessoa. */
    public static final int DE_CONFIANCA = 25;

    /** O servo leal obedece ao rei e a quem o rei confia. */
    public boolean servoAtende(String uuid, Reino r) {
        return r.dono.equals(uuid) || respeito(uuid, r.id) >= DE_CONFIANCA && !hostil(r.id, uuid);
    }

    /** O rei jogador diz se uma missão cumprida valeu a confiança dele. Devolve false se não há nada para julgar. */
    public boolean julgar(String uuid, Reino r, boolean confia) {
        Acesso a = acesso(uuid, r.id);
        if (a.provas <= 0) return false;
        a.provas--;
        if (confia) mudarRespeito(uuid, r.id, respeito(uuid, r.id) >= 60 ? 4 : respeito(uuid, r.id) >= 30 ? 6 : 8);
        return true;
    }

    /** O que falta para o próximo cargo. Vazio quando já dá, nulo no topo ou para quem não serve. */
    public String faltaParaCargo(String uuid) {
        Carreira c = carreira(uuid);
        Cargo p = c == null ? null : c.cargo.proximo();
        if (p == null) return null;
        int conf = respeito(uuid, c.reino);
        List<String> l = new ArrayList<>();
        if (c.merito < p.merito) l.add(p.merito - c.merito + " de mérito");
        if (conf < p.confianca) l.add(p.confianca - conf + " de confiança");
        return String.join(" e ", l);
    }

    /** Missões que o rei ainda dá hoje a esta pessoa. */
    public int missoesHoje(String uuid) {
        Carreira c = carreira(uuid);
        return c == null ? 0 : c.diaMissao == ultimoDia ? Math.max(0, Carreira.MISSOES_POR_DIA - c.missoes) : Carreira.MISSOES_POR_DIA;
    }

    public void pegouMissao(String uuid) {
        Carreira c = carreira(uuid);
        if (c == null) return;
        if (c.diaMissao != ultimoDia) c.missoes = 0;
        c.diaMissao = ultimoDia;
        c.missoes++;
    }

    private void esquecerReino(String id) {
        respeito.keySet().removeIf(k -> k.endsWith("|" + id));
        acessos.keySet().removeIf(k -> k.endsWith("|" + id));
        ganhos.keySet().removeIf(k -> k.endsWith("|" + id));
        moradias.keySet().removeIf(k -> k.endsWith("|" + id));
    }

    public Reino reinoDe(String uuid) {
        for (Reino r : reinos.values()) if (r.dono.equals(uuid)) return r;
        return null;
    }

    /** A primeira da fila. */
    public Obra obraDe(String reino) {
        for (Obra o : obras) if (o.reino.equals(reino)) return o;
        return null;
    }

    public Reino em(double x, double z) {
        for (Reino r : reinos.values()) if (r.contem(x, z)) return r;
        return null;
    }

    /** Os soldados deste reino atiram neste jogador ao vê-lo? */
    public boolean hostil(String reino, String uuid) {
        Reino r = reinos.get(reino);
        if (r == null || r.dono.equals(uuid) || reino.equals(servos.get(uuid))) return false;
        if (reino.equals(LIVRES)) return reinos.containsKey(coalizao) && reinos.get(coalizao).dono.equals(uuid);
        if (relacao(reino, chave(uuid)) == -1 || reino.equals(intrusos.get(uuid))) return true;
        Reino farda = servindo(uuid), meu = reinoDe(uuid);
        if (farda != null && relacao(reino, farda.id) == 1 || meu != null && relacao(reino, meu.id) == 1) return false;
        if (r.deJogador() && relacoes.getOrDefault(par(chave(r.dono), chave(uuid)), 0) == -1) return true;
        // Quem veste a farda, ou tem um trono, herda os inimigos. De mãos limpas ainda dá para conversar.
        if (!desarmados.contains(uuid) && (farda != null && carreira(uuid).cargo != Cargo.SERVO || meu != null)) return true;
        int resp = respeito(uuid, reino);
        // Os Carniceiros atacam qualquer um que não meta medo.
        if (reino.equals("N") && !r.deJogador()) return fama(uuid).forca < 55 && resp < 30;
        return resp <= -20;
    }

    /** Dono, servo, ou senhor de um reino sob a mesma bandeira: ali ele é de casa. */
    public boolean daCasa(String uuid, String reino) {
        Reino r = reinos.get(reino), farda = servindo(uuid), meu = reinoDe(uuid);
        return r != null && !hostil(reino, uuid) && (r.dono.equals(uuid) || farda != null && relacao(reino, farda.id) == 1 || meu != null && relacao(reino, meu.id) == 1);
    }

    // ---------------------------------------------------------------- servir

    /** O reino a que o jogador jurou servir, ou nulo. */
    public Reino servindo(String uuid) {
        return reinos.get(servos.getOrDefault(uuid, ""));
    }

    /** Nula para quem não serve ninguém. */
    public Carreira carreira(String uuid) {
        Reino r = servindo(uuid);
        if (r == null) return null;
        Carreira c = carreiras.get(uuid);
        if (c == null || !c.reino.equals(r.id)) carreiras.put(uuid, c = new Carreira(r.id));
        return c;
    }

    /** Trocar de rei custa o respeito do antigo. */
    public void jurar(String uuid, String reino) {
        Reino antes = servindo(uuid);
        if (antes != null && antes.id.equals(reino)) return;
        deixar(uuid);
        servos.put(uuid, reino);
        carreiras.put(uuid, new Carreira(reino));
        mudarRespeito(uuid, reino, 5);
    }

    public void deixar(String uuid) {
        Reino r = servindo(uuid);
        if (r != null) {
            mudarRespeito(uuid, r.id, -30);
            acessos.remove(uuid + "|" + r.id);
        }
        servos.remove(uuid);
        carreiras.remove(uuid);
        campanhas.remove(uuid);
    }

    public void merecer(String uuid, int v) {
        Carreira c = carreira(uuid);
        if (c != null) c.merito = Math.max(c.cargo.merito, Math.min(999, c.merito + v));
    }

    /** Doação ao cofre do rei. Devolve quanto virou mérito. */
    public int contribuir(String uuid, int v) {
        Carreira c = carreira(uuid);
        if (c == null) return 0;
        if (c.diaDoado != ultimoDia) {
            c.diaDoado = ultimoDia;
            c.doado = 0;
        }
        v = Math.min(v, Carreira.DOACAO_POR_DIA - c.doado);
        c.doado += v;
        merecer(uuid, v);
        return v;
    }

    /** O rei dá o próximo cargo a quem já tem mérito. Nulo se ainda não. */
    public Cargo promover(String uuid) {
        Carreira c = carreira(uuid);
        Cargo p = c == null ? null : c.cargo.proximo();
        if (p == null || !faltaParaCargo(uuid).isEmpty()) return null;
        acesso(uuid, c.reino).querCargo = false;
        return c.cargo = p;
    }

    /** Nulo quando o rei permite; senão, o que ele responde. */
    public String recusaOrdem(Ordem o, String uuid, Reino alvo) {
        Reino r = servindo(uuid);
        Carreira c = carreira(uuid);
        if (c == null) return "Você não serve a este trono.";
        if (r.deJogador()) {
            if (!pode(uuid, r, o.permissao)) return "Isso é com " + r.rei + ". Ele ainda não liberou você para isso.";
        } else if (c.cargo.ordinal() < o.cargo.ordinal()) return "Isso é assunto de " + o.cargo.nome + ". Você ainda não é.";
        if (respeito(uuid, r.id) < o.respeito && !r.deJogador()) return "Eu ainda não confio em você para isso. Mostre serviço.";
        if (o.grande && c.diaOrdem == ultimoDia) return "Uma ordem grande por dia. Amanhã eu escuto a próxima.";
        return switch (o) {
            case ATAQUE -> recusaAtaque(uuid, r, alvo, 10);
            case RECRUTAR -> r.forca >= r.teto() ? "Não cabe mais ninguém. O reino precisa crescer primeiro." : r.comida < 30 || r.fichas < 20 ? "Soldado novo custa 30 de comida e 20 fichas. O cofre não tem." : null;
            case MURALHA -> r.novo() || r.muralha >= 2 ? "A muralha já é o melhor que a gente sabe fazer." : r.sucata < CUSTO_MURALHA ? "Muralha nova pede " + CUSTO_MURALHA + " de sucata. Temos " + r.sucata + "." : null;
            case EVOLUIR -> faltaParaSubir(r) == null ? "Não há mais o que crescer. A ilha inteira já olha para nós." : faltaParaSubir(r).isEmpty() ? null : "Ainda falta: " + faltaParaSubir(r) + ".";
            case GUERRA -> relacao(r.id, alvo.id) == -1 ? "Já estamos em guerra com eles." : null;
            case JOELHO -> recusaJoelho(r, alvo);
            default -> null;
        };
    }

    public String recusaAtaque(String uuid, Reino de, Reino alvo, int minimo) {
        if (relacao(de.id, alvo.id) != -1) return "Não estamos em guerra com eles.";
        if (alvo.deJogador()) return "Aquele trono é de um jogador. Isso se resolve cara a cara.";
        if (de.ultimoAtaque == ultimoDia) return "O exército já marchou hoje. Deixe os homens dormirem.";
        if (de.forca < minimo) return "Com " + de.forca + " soldados? Isso é enterro, não ataque.";
        if (!sabe(uuid, alvo.id)) return "Ninguém marcha às cegas. Mande um espião, ou vá olhar " + alvo.nome + " de perto.";
        String falta = de.faltaParaAtacar(alvo);
        return falta.isEmpty() ? null : "Ainda não estamos prontos. Falta " + falta + ".";
    }

    /** O comandante vai junto: o exército espera por ele diante do inimigo. */
    public void marchar(String uuid, Reino de, Reino alvo) {
        ordenou(uuid, de);
        de.ultimoAtaque = ultimoDia;
        de.comida -= Math.min(de.comida, de.comidaDaMarcha());
        campanhas.put(uuid, new Campanha(de.id, alvo.id, ultimoDia + Campanha.PRAZO));
        // Exército em marcha não é segredo: do outro lado também se preparam.
        alvo.somarForca(3);
        alvo.armaduras = Math.min(alvo.teto(), alvo.armaduras + 3);
    }

    /** Quem está cercado passa fome: cada dia de acampamento enfraquece o inimigo. */
    public void cercar() {
        for (Campanha c : campanhas.values()) {
            Reino r = reinos.get(c.defensor);
            if (!c.armado() || ultimoDia < c.saida || r == null) continue;
            r.forca = Math.max(Math.min(4, r.forca), r.forca - Campanha.FOME);
            r.comida = Math.max(0, r.comida - r.forca);
            r.armaduras = Math.max(0, r.armaduras - 1);
        }
    }

    /** O exército vai sozinho e a conta sai na hora. */
    public Combate mandar(String uuid, Reino de, Reino alvo, Random a, List<Noticia> n) {
        ordenou(uuid, de);
        de.ultimoAtaque = ultimoDia;
        de.comida -= Math.min(de.comida, de.comidaDaMarcha());
        return atacar(uuid, de, alvo, a, n);
    }

    public Combate atacar(String uuid, Reino de, Reino alvo, Random a, List<Noticia> n) {
        Carreira c = de.dono.equals(uuid) ? null : carreira(uuid);
        Combate k = combate(de, alvo, a, n, c == null ? 1.1 : c.cargo == Cargo.MAO ? 1.2 : c.cargo == Cargo.GENERAL ? 1.1 : 1);
        if (k.venceu) {
            int f = Math.min(40, alvo.fichas / 3), s = Math.min(60, alvo.sucata / 3);
            alvo.fichas -= f;
            alvo.sucata -= s;
            de.fichas += f;
            de.sucata += s;
        }
        if (c != null) {
            merecer(uuid, k.tomou ? 30 : k.venceu ? 12 : -4);
            mudarRespeito(uuid, de.id, k.venceu ? 6 : -4);
        }
        return k;
    }

    /** Gasta a ordem grande do dia de quem serve. */
    public void ordenou(String uuid, Reino r) {
        Carreira c = carreira(uuid);
        if (c != null && c.reino.equals(r.id)) c.diaOrdem = ultimoDia;
    }

    /** Terra tomada por um servo, entregue ao rei dele. */
    public Noticia entregar(String uuid, Reino tomado, Random a) {
        Reino senhor = servindo(uuid);
        String era = tomado.nome;
        trocarRei(tomado, nomeNovo(a), a);
        tomado.ideologia = senhor.ideologia;
        ajoelhar(tomado.id, senhor.id);
        merecer(uuid, 60);
        mudarRespeito(uuid, senhor.id, 25);
        return new Noticia(Tipo.CONQUISTA, senhor.id, tomado.id, fama(uuid).nome + " entregou " + era + " a " + senhor.rei + ". Quem cuida de lá agora é " + tomado.rei);
    }

    /** O exército do rei derrubou o inimigo em campo. */
    public Noticia tomarPor(Reino atacante, Reino defensor, Random a) {
        List<Noticia> n = new ArrayList<>();
        tomar(atacante, defensor, a, n);
        return n.get(0);
    }

    /** Quem herda se o rei morrer sem ser pelas mãos de um jogador. Nulo se ninguém. */
    public String herdeiro(String reino) {
        for (String u : servos.keySet()) if (servos.get(u).equals(reino) && carreira(u).cargo == Cargo.MAO && reinoDe(u) == null) return u;
        return null;
    }

    public Noticia herdar(Reino r, String uuid) {
        String antigo = r.rei;
        servos.remove(uuid);
        carreiras.remove(uuid);
        campanhas.remove(uuid);
        r.dono = uuid;
        r.rei = fama(uuid).nome;
        r.tensao = 20;
        fama(uuid).mudar(10, 0);
        return new Noticia(Tipo.CONQUISTA, r.id, chave(uuid), antigo + " morreu. " + r.rei + ", a Mão do Rei, assume " + r.nome);
    }

    public int pesoDoMedo(String uuid) {
        Fama f = fama(uuid);
        Reino meu = reinoDe(uuid);
        return f.forca + f.crueldade / 2 + (meu == null ? 0 : meu.forca);
    }

    public boolean seIntimida(String reino, String uuid, int arma) {
        Reino r = reinos.get(reino);
        return r != null && pesoDoMedo(uuid) + arma > 25 + r.forca * 1.4;
    }

    /** O rei caiu pelas mãos de um jogador. O trono é dele, com outro nome e outras regras. */
    public Noticia conquistar(String reino, String uuid) {
        Reino r = reinos.get(reino);
        Fama f = fama(uuid);
        String antigo = r.rei;
        boolean traiu = reino.equals(servos.get(uuid)) || reinoDe(uuid) != null && relacao(reino, reinoDe(uuid).id) == 1;
        if (r.deJogador()) trair(chave(r.dono), chave(uuid));
        f.mudar(18, traiu ? 15 : 4);
        if (traiu) servos.remove(uuid);
        campanhas.values().removeIf(c -> c.atacante.equals(reino) || c.defensor.equals(reino));
        // Quem toma terra servindo a outro rei ainda é homem dele.
        Reino senhor = servindo(uuid);
        soltarVassalos(reino);
        if (senhor != null) ajoelhar(reino, senhor.id);
        relacoes.remove(par(reino, chave(uuid)));
        r.dono = uuid;
        String era = r.nome;
        r.rei = f.nome;
        r.nome = r.novo() ? "Reino de " + f.nome : base(r) + " de " + f.nome;
        obras.removeIf(o -> o.reino.equals(reino));
        r.ideologia = Ideologia.TIRANIA;
        r.forca = Math.max(4, r.forca / 2);
        r.tensao = 35;
        esquecerReino(reino);
        return new Noticia(traiu ? Tipo.TRAICAO : Tipo.CONQUISTA, reino, chave(uuid),
                f.nome + (traiu ? " traiu " : " matou ") + antigo + " e tomou " + era);
    }

    /** Um jogador rei morreu. Quem o matou leva o trono; se não foi jogador, alguém de dentro assume. */
    public List<Noticia> reiJogadorMorreu(String uuid, String matador, String novoRei, Random acaso) {
        List<Noticia> n = new ArrayList<>();
        // Morrer mancha a ficha, mas não apaga o serviço.
        merecer(uuid, -10);
        for (Reino r : reinos.values()) {
            if (!r.dono.equals(uuid)) continue;
            if (matador != null && !matador.equals(uuid) && naoSegura(matador, r) != null) {
                // Reino crescido aguenta perder o rei por uma noite.
                r.forca = r.forca * 3 / 4;
                r.tensao = Math.min(100, r.tensao + 25);
                n.add(new Noticia(Tipo.GOLPE, r.id, chave(matador), fama(matador).nome + " matou " + r.rei + ", mas não teve força para tomar " + r.nome));
            } else if (matador != null && !matador.equals(uuid)) n.add(conquistar(r.id, matador));
            else {
                String antigo = r.rei, era = r.nome;
                trocarRei(r, novoRei != null ? novoRei : nomeNovo(acaso), acaso);
                guerrear(r.id, chave(uuid));
                n.add(new Noticia(Tipo.GOLPE, r.id, chave(uuid), antigo + " caiu. " + r.rei + " tomou " + era + ", que agora é " + r.nome + " (" + r.ideologia.nome + ")"));
            }
        }
        fama(uuid).mudar(-20, 0);
        return n;
    }

    /** Trono que muda de mão não obedece a ninguém, e ninguém obedece a ele. */
    private void soltarVassalos(String reino) {
        vassalos.remove(reino);
        vassalos.values().removeIf(v -> v.equals(reino));
        ataques.remove(reino);
        ataques.values().removeIf(v -> v.startsWith(reino + "|"));
    }

    private void trocarRei(Reino r, String nome, Random acaso) {
        Map<String, Carreira> corte = new LinkedHashMap<>();
        if (!r.deJogador()) for (String u : servos.keySet()) if (servos.get(u).equals(r.id)) corte.put(u, carreira(u));
        r.dono = "";
        r.rei = nome;
        soltarVassalos(r.id);
        r.nome = batizar(r, acaso);
        obras.removeIf(o -> o.reino.equals(r.id));
        Ideologia antes = r.ideologia;
        while (r.ideologia == antes) r.ideologia = Ideologia.values()[acaso.nextInt(Ideologia.values().length)];
        r.forca = Math.max(5, r.forca * 2 / 3);
        r.tensao = 20;
        esquecerReino(r.id);
        servos.values().removeIf(v -> v.equals(r.id));
        // O rei novo aproveita quem já servia ao antigo, um degrau abaixo.
        corte.forEach((u, c) -> {
            if (c.cargo != Cargo.SERVO) c.cargo = Cargo.values()[c.cargo.ordinal() - 1];
            c.merito = c.cargo.merito;
            servos.put(u, r.id);
            mudarRespeito(u, r.id, 15);
        });
        campanhas.values().removeIf(c -> c.atacante.equals(r.id) || c.defensor.equals(r.id));
    }

    private static String base(Reino r) {
        return switch (r.id) { case "A" -> "Alfândega"; case "B" -> "Toca Verde"; case "C" -> "Forja"; case "D" -> "Covil"; case "N" -> "Ossário"; default -> "Reino"; };
    }

    /** Rei novo, lugar novo: o nome antigo morre junto com quem mandava. */
    private static String batizar(Reino r, Random a) {
        if (r.novo()) return "Domínio de " + r.rei;
        String b = base(r);
        String[] jeitos = {b + " Livre", b + " de Ferro", b + " de " + r.rei, "Última " + b, b + " Vermelha", "Cinzas de " + b};
        String n = r.nome;
        while (n.equals(r.nome)) n = jeitos[a.nextInt(jeitos.length)];
        return n;
    }

    public static String nomeNovo(Random acaso) {
        String n = NOMES[acaso.nextInt(NOMES.length)];
        return acaso.nextInt(3) == 0 ? TITULOS[acaso.nextInt(TITULOS.length)] + " " + n : n;
    }

    /** Nulo se não pode fundar aqui. */
    public Reino fundar(String uuid, int x, int y, int z) {
        for (Reino r : reinos.values()) if (Math.hypot(r.x - x, r.z - z) < r.raio + 130) return null;
        Fama f = fama(uuid);
        Reino r = new Reino("R" + ++contador, "Reino de " + f.nome, f.nome, Ideologia.TIRANIA, x, y, z, 48, 0, 0);
        r.dono = uuid;
        r.comida = 40;
        r.sucata = r.fichas = 0;
        reinos.put(r.id, r);
        f.mudar(5, 0);
        return r;
    }

    public void apagar(String id) {
        reinos.remove(id);
        soltarVassalos(id);
        obras.removeIf(o -> o.reino.equals(id));
        relacoes.keySet().removeIf(k -> k.startsWith(id + "|") || k.endsWith("|" + id));
        esquecerReino(id);
        servos.values().removeIf(v -> v.equals(id));
        campanhas.values().removeIf(c -> c.atacante.equals(id) || c.defensor.equals(id));
    }

    // ---------------------------------------------------------------- o dia

    /** @param protegidos reinos cujo dono está lá dentro: ataques e golpes neles acontecem de verdade, no jogo, e não na conta. */
    public List<Noticia> dia(Random a, Set<String> protegidos) {
        List<Noticia> n = new ArrayList<>();
        encontros(a, n);
        // Ninguém passou por lá em três dias: eles já taparam.
        estouros.entrySet().removeIf(e -> {
            Reino r = reinos.get(e.getKey());
            if (r != null && (r.novo() || ultimoDia - Integer.parseInt(e.getValue().split("\\|")[1]) < 3)) return false;
            if (r != null) r.brecha = brechas.containsKey(r.id);
            return true;
        });
        for (Reino r : reinos.values()) if (r != livres()) economia(r, a, n);
        esperaDosEnviados(n);
        comMedo.retainAll(vassalos.keySet());
        vassalos.forEach((v, s) -> {
            Reino p = reinos.get(v), q = reinos.get(s);
            if (p == null || q == null) return;
            int f = Math.min(p.fichas, 2 + p.nivel), k = Math.min(p.sucata, 2 + p.nivel * 2);
            p.fichas -= f;
            q.fichas += f;
            p.sucata -= k;
            q.sucata += k;
        });
        chegadas(a, n, protegidos);
        List<Reino> todos = new ArrayList<>(reinos.values());
        todos.remove(livres());
        for (int i = 0; i < todos.size(); i++)
            for (int j = i + 1; j < todos.size(); j++) diplomacia(todos.get(i), todos.get(j), a, n, protegidos);
        for (Reino r : todos) {
            double chance = 0.012 * r.ideologia.golpe * (r.comida <= 0 ? 3 : 1) * (r.deJogador() ? r.tensao / 25.0 : 1);
            if (a.nextDouble() >= chance) continue;
            if (r.deJogador() && r.forca == 0) continue;
            if (protegidos.contains(r.id)) {
                n.add(new Noticia(Tipo.GOLPE, r.id, "@", "Há cochichos em " + r.nome + ". Alguém quer o trono."));
                continue;
            }
            String antigo = r.rei, dono = r.dono, era = r.nome;
            trocarRei(r, nomeNovo(a), a);
            if (!dono.isEmpty()) guerrear(r.id, chave(dono));
            n.add(new Noticia(Tipo.GOLPE, r.id, "", "Golpe em " + era + ": " + r.rei + " traiu " + antigo + ". Agora é " + r.nome + ", regime de " + r.ideologia.nome));
        }
        surgir(a, n);
        coroa(a, n);
        // Sorte à parte: o que anda na estrada não muda o que os reis decidem.
        Random b = new Random(ultimoDia * 7919 + reinos.values().stream().mapToInt(r -> r.fichas * 31 + r.comida * 17 + r.forca).sum());
        comercio(b);
        despertar(b, n);
        return n;
    }

    // ---------------------------------------------------------------- caravanas

    private int numeroDaCaravana;

    /** O que está de pé em cada reino, com folga para uma carroça passar por fora: {x0, z0, x1, z1}. */
    List<int[]> lotes() {
        List<int[]> l = new ArrayList<>();
        for (Reino r : reinos.values()) r.predios.forEach((p, v) -> {
            int x = br.aquiaindacresce.obras.Industria.lx(p) + 2, z = br.aquiaindacresce.obras.Industria.lz(p) + 2;
            l.add(new int[] {v[1] - x, v[3] - z, v[1] + x, v[3] + z});
        });
        return l;
    }

    /** Vilas onde há feira: as que nenhum bando tomou. */
    public List<String> feiras() {
        List<String> l = new ArrayList<>();
        for (Ilha.Sitio s : Ilha.SITIOS)
            if (s.tipo() == Ilha.Tipo.VILA && reinos.values().stream().noneMatch(r -> Math.hypot(r.x - s.x(), r.z - s.z()) < r.raio + 60)) l.add(s.nome());
        return l;
    }

    public List<Caravana> caravanasDe(String reino) {
        return caravanas.stream().filter(c -> c.de.equals(reino)).toList();
    }

    /** Quantas carroças um reino põe na estrada ao mesmo tempo. */
    public static int maximoDeCaravanas(Reino r) {
        return r.deJogador() ? 1 + r.nivel / 2 : 1;
    }

    /** Tamanho do caminho até a vila, só de ida. -1 quando não se chega por terra. */
    public double caminho(Reino r, String vila) {
        var t = Caravana.rota(this, r, vila);
        return t == null ? -1 : t.tamanho();
    }

    /** Nulo quando a carroça pode sair. */
    public String recusaCaravana(Reino r, String vila, Caravana.Carga leva, int q, Caravana.Carga quer, int guardas) {
        if (leva == quer) return "Não faz sentido buscar o que já está levando";
        if (q <= 0 || q > Caravana.CABE) return "A carroça leva até " + Caravana.CABE;
        if (caravanasDe(r.id).size() >= maximoDeCaravanas(r)) return maximoDeCaravanas(r) == 1 ? "A carroça ainda não voltou" : "As " + maximoDeCaravanas(r) + " carroças estão na estrada";
        if (leva.tem(r) < q) return "O depósito não tem " + q + " de " + leva.nome;
        int custo = r.deJogador() ? guardas * Caravana.PRECO_DO_GUARDA : 0;
        if (r.fichas - (leva == Caravana.Carga.FICHAS ? q : 0) < custo) return "Os guardas custam " + custo + " fichas";
        if (!feiras().contains(vila)) return "Não há mais feira em " + vila;
        return caminho(r, vila) < 0 ? "Não há caminho por terra até a estrada" : null;
    }

    /** Põe a carroça na estrada. Nulo quando algo impede. */
    public Caravana enviar(Reino r, String vila, Caravana.Carga leva, int q, Caravana.Carga quer, int guardas, Random a) {
        guardas = Math.max(0, Math.min(Caravana.MAX_GUARDAS, guardas));
        if (recusaCaravana(r, vila, leva, q, quer, guardas) != null) return null;
        leva.por(r, -q);
        if (r.deJogador()) r.fichas -= guardas * Caravana.PRECO_DO_GUARDA;
        Caravana c = new Caravana(++numeroDaCaravana, r.id, vila, leva, q, quer, guardas);
        double longe = c.rota(this).tamanho();
        // Quanto mais longe, mais gente sabe que ela vem. Guarda à vista espanta uma parte.
        if (a.nextDouble() < Math.min(0.75, 0.25 + longe / 9000) - guardas * 0.02) {
            c.emboscada = longe * 2 * (0.15 + a.nextDouble() * 0.7);
            c.bando = 3 + a.nextInt(3) + (r.deJogador() ? r.nivel / 3 : 0);
            List<Reino> contra = reinos.values().stream().filter(o -> o != livres() && !o.deJogador() && o.forca >= 10 && relacao(o.id, r.id) == -1).toList();
            if (!contra.isEmpty() && a.nextInt(3) == 0) c.mandante = contra.get(a.nextInt(contra.size())).id;
        }
        caravanas.add(c);
        return c;
    }

    /** Rei da ilha também precisa do que não tem: manda o que sobra e busca o que falta. */
    private void comercio(Random a) {
        caravanas.removeIf(c -> !reinos.containsKey(c.de) || c.rota(this) == null);
        List<String> vilas = feiras();
        for (Reino r : new ArrayList<>(reinos.values())) {
            if (vilas.isEmpty() || r.deJogador() || r == livres() || r.forca < 8 || a.nextInt(5) >= 2 || !caravanasDe(r.id).isEmpty()) continue;
            Caravana.Carga sobra = null, falta = null;
            for (Caravana.Carga k : Caravana.Carga.values()) {
                if (k.tem(r) >= 50 && (sobra == null || k.tem(r) * k.valor > sobra.tem(r) * sobra.valor)) sobra = k;
                if (k != Caravana.Carga.FICHAS && (falta == null || k.tem(r) * k.valor < falta.tem(r) * falta.valor)) falta = k;
            }
            if (sobra == null || falta == null || sobra == falta) continue;
            // Cada um tem as vilas que costuma visitar: as mais próximas.
            List<String> perto = vilas.stream().filter(v -> caminho(r, v) >= 0).sorted(java.util.Comparator.comparingDouble(v -> caminho(r, v))).limit(3).toList();
            if (!perto.isEmpty()) enviar(r, perto.get(a.nextInt(perto.size())), sobra, Math.min(Caravana.CABE, sobra.tem(r) / 3), falta, Math.min(5, 2 + r.nivel / 2), a);
        }
    }

    /** Na feira: entrega o que levou e carrega o que foi buscar. */
    public void trocar(Caravana c) {
        if (c.trocou) return;
        c.trocou = true;
        c.quanto = Caravana.rende(c.carga, c.quanto, c.quer, c.rota(this).tamanho());
        c.carga = c.quer;
    }

    /** De volta em casa. */
    public Noticia entregar(Caravana c) {
        caravanas.remove(c);
        Reino r = reinos.get(c.de);
        if (r == null) return null;
        c.carga.por(r, c.quanto);
        return new Noticia(Tipo.CARAVANA, r.id, "", "A caravana de " + r.nome + " voltou de " + c.vila + " com " + c.quanto + " de " + c.carga.nome);
    }

    /** A carga se foi. Quem é o reino que a levou, ou vazio. */
    public Noticia perder(Caravana c, String quem, String nome) {
        caravanas.remove(c);
        Reino r = reinos.get(c.de), o = reinos.get(quem);
        if (o != null) c.carga.por(o, c.quanto);
        return r == null ? null : new Noticia(Tipo.CARAVANA, r.id, quem, nome + " tomaram a caravana de " + r.nome + " na estrada de " + c.vila + ": " + c.quanto + " de " + c.carga.nome);
    }

    public String nomeDoBando(Caravana c) {
        Reino o = reinos.get(c.mandante);
        return o == null ? "Bandidos" : "Homens de " + o.nome;
    }

    /** Anda sem ninguém por perto: a feira, a emboscada e a chegada se resolvem na conta. */
    public List<Noticia> andar(Caravana c, double blocos, Random a) {
        List<Noticia> n = new ArrayList<>();
        Reino r = reinos.get(c.de);
        if (r == null || c.rota(this) == null) {
            caravanas.remove(c);
            return n;
        }
        double longe = c.rota(this).tamanho();
        c.feito += blocos;
        if (c.emboscada >= 0 && c.feito >= c.emboscada) {
            c.emboscada = -1;
            double defesa = c.guardas * (1 + 0.12 * r.era);
            if (a.nextDouble() * (defesa + c.bando * 0.7) >= defesa) {
                if (!r.deJogador()) r.forca = Math.max(2, r.forca - c.guardas / 2);
                n.add(perder(c, c.mandante, nomeDoBando(c)));
                return n;
            }
            int caem = a.nextInt(1 + Math.min(c.guardas, 1 + c.bando / 3));
            c.guardas -= caem;
            if (!r.deJogador()) r.forca = Math.max(2, r.forca - caem);
            else n.add(new Noticia(Tipo.CARAVANA, r.id, c.mandante, nomeDoBando(c) + " atacaram a caravana de " + r.nome + ", mas a carga passou" + (caem == 0 ? "" : caem == 1 ? ". Um guarda caiu" : ". " + caem + " guardas caíram")));
        }
        if (c.feito >= longe) trocar(c);
        if (c.feito >= 2 * longe) {
            Noticia x = entregar(c);
            if (x != null && r.deJogador()) n.add(x);
        }
        return n;
    }

    // ---------------------------------------------------------------- Colosso

    public static final int DIA_DO_COLOSSO = 12, FOLEGO_DO_COLOSSO = 10;

    private void despertar(Random a, List<Noticia> n) {
        if (colosso != null) return;
        // O primeiro só sai quando alguém na ilha já aguenta ouvir falar dele.
        if (voltaDoColosso < 0) {
            if (ultimoDia < DIA_DO_COLOSSO || famas.values().stream().noneMatch(f -> f.forca >= 30)) return;
            voltaDoColosso = ultimoDia + 1 + a.nextInt(4);
            n.add(new Noticia(Tipo.COLOSSO, "", "", "Os poços da ilha estão tremendo. Alguma coisa grande se mexe no fundo da cratera"));
            return;
        }
        if (ultimoDia >= voltaDoColosso) n.add(soltarColosso(a));
    }

    public Noticia soltarColosso(Random a) {
        colosso = new Colosso(colossosMortos, Ilha.CRATERA_X, Ilha.CRATERA_Z);
        Reino r = proximoAlvo(a);
        colosso.rumar(r == null ? "" : r.id, colosso.x, colosso.z);
        return new Noticia(Tipo.COLOSSO, "", r == null ? "" : r.id, "O COLOSSO SAIU DA CRATERA" + (r == null ? "" : ". Está indo para " + r.nome) + ". Bala não fura aquilo. Juntem explosivo, carro e armadilha, ou saiam da frente");
    }

    /** O próximo reino a ser pisado. Rei ausente e reino de barraca ficam de fora. */
    private Reino proximoAlvo(Random a) {
        List<Reino> l = new ArrayList<>();
        for (Reino r : visiveis()) {
            if (r.id.equals(colosso.alvo) || r.deJogador() && ausentes.contains(r.dono) || r.novo() && r.nivel < 3) continue;
            l.add(r);
            if (r.deJogador()) l.add(r);
        }
        return l.isEmpty() ? null : l.get(a.nextInt(l.size()));
    }

    /** Terminou com um reino: escolhe outro, ou volta para o buraco se já andou demais. */
    public Noticia seguirAdiante(Random a) {
        colosso.cercos++;
        Reino r = colosso.cercos >= Colosso.CERCOS ? null : proximoAlvo(a);
        colosso.rumar(r == null ? "" : r.id, colosso.x, colosso.z);
        colosso.descanso = 120;
        return new Noticia(Tipo.COLOSSO, "", r == null ? "" : r.id, r == null ? "O Colosso virou as costas. Está voltando para a cratera" : "O Colosso mudou de rumo. Agora vai para " + r.nome);
    }

    /** Anda um segundo sem ninguém por perto. */
    public List<Noticia> andarColosso(Random a) {
        List<Noticia> n = new ArrayList<>();
        Colosso c = colosso;
        if (c == null) return n;
        if (c.descanso > 0) {
            c.descanso--;
            return n;
        }
        if (!c.alvo.isEmpty() && !reinos.containsKey(c.alvo)) c.rumar("", c.x, c.z);
        if (c.rota(this) == null) c.rumar("", Ilha.CRATERA_X, Ilha.CRATERA_Z);
        c.feito += Colosso.PASSO;
        double[] p = c.rota(this).em(c.feito);
        c.x = p[0];
        c.z = p[1];
        if (c.falta(this) > 0) return n;
        Reino r = reinos.get(c.alvo);
        if (r == null) {
            n.add(dormir());
            return n;
        }
        n.add(pisar(r, a));
        n.add(seguirAdiante(a));
        return n;
    }

    /** Voltou para o buraco sem que ninguém o derrubasse. */
    private Noticia dormir() {
        colosso = null;
        voltaDoColosso = ultimoDia + FOLEGO_DO_COLOSSO;
        return new Noticia(Tipo.COLOSSO, "", "", "O Colosso desceu de volta para a cratera. Ele vai sair de novo");
    }

    /** Passou por cima de um reino enquanto ninguém olhava. Nenhum rei o derruba: isso é coisa para quem quer ser lembrado. */
    public Noticia pisar(Reino r, Random a) {
        int canhoes = r.defesas, mortos = Math.min(r.forca, 2 + r.forca * (14 + a.nextInt(10)) / 100);
        colosso.vida = Math.max(colosso.cheio * 0.3F, colosso.vida - 15 * canhoes - r.forca);
        r.forca = Math.max(r.deJogador() ? 0 : 3, r.forca - mortos);
        r.comida -= r.comida / 4;
        r.sucata -= r.sucata / 5;
        r.tensao = Math.min(100, r.tensao + 15);
        if (r.grau() >= 0) {
            estouros.putIfAbsent(r.id, "COLOSSO|" + ultimoDia);
            r.brecha = true;
        }
        return new Noticia(Tipo.COLOSSO, "", r.id, "O Colosso passou por cima de " + r.nome + ". " + mortos + " mortos" + (r.grau() >= 0 ? " e a muralha no chão" : ""));
    }

    /** Caiu. */
    public void colossoMorreu() {
        colosso = null;
        colossosMortos++;
        voltaDoColosso = ultimoDia + FOLEGO_DO_COLOSSO + 4;
    }

    /** Um bando que cresceu demais toma uma vila abandonada e se declara reino. */
    private void surgir(Random a, List<Noticia> n) {
        long bandos = reinos.values().stream().filter(r -> r.id.startsWith("V") && r != livres() && !r.deJogador()).count();
        if (bandos >= 3 || a.nextDouble() >= 0.03) return;
        List<Ilha.Sitio> vilas = new ArrayList<>();
        for (Ilha.Sitio s : Ilha.SITIOS)
            if (s.tipo() == Ilha.Tipo.VILA && reinos.values().stream().noneMatch(r -> Math.hypot(r.x - s.x(), r.z - s.z()) < r.raio + 90)) vilas.add(s);
        if (vilas.isEmpty()) return;
        Ilha.Sitio s = vilas.get(a.nextInt(vilas.size()));
        String chefe = nomeNovo(a);
        Reino r = new Reino("V" + ++contador, s.nome() + " de " + chefe, chefe, Ideologia.values()[a.nextInt(Ideologia.values().length)], s.x(), Ilha.alturaSitio(s) + 1, s.z(), 44, 8, 0);
        reinos.put(r.id, r);
        n.add(new Noticia(Tipo.NOVO, r.id, "", chefe + " tomou " + s.nome() + " e se declarou rei. Nasceu um reino"));
    }

    private void economia(Reino r, Random a, List<Noticia> n) {
        int colhe = r.deJogador() ? 4 + r.forca / 2 + r.hortas * 14 : switch (r.id) { case "A" -> 34; case "B" -> 28; case "N" -> 18; default -> 24; };
        // Reino que descobre coisas também planta melhor, e a guarnição cresce com ele.
        colhe = (int) (colhe * r.porte() * (1 + 0.22 * r.era));
        colhe += 20 * r.soma(Predio.FAZENDA);
        r.comida += colhe - (int) Math.ceil(r.forca * 0.8 * r.ideologia.fome);
        r.fichas += (int) ((3 + r.forca * 0.35) * r.ideologia.renda * r.porte() * (r.ramo == Ramo.MERCENARIOS ? 1 + 0.15 * r.era : 1));
        r.sucata += (int) ((4 + r.forca * 0.5) * r.ideologia.renda * r.porte());
        produzir(r, a, n);
        if (r.comida < 0) {
            r.comida = 0;
            r.forca = Math.max(r.deJogador() ? 0 : 3, r.forca - 2);
            r.tensao = Math.min(100, r.tensao + 12);
            if (a.nextInt(3) == 0) n.add(new Noticia(Tipo.FOME, r.id, "", "A fome chegou em " + r.nome));
        } else {
            r.tensao = Math.max(0, r.tensao - 3 - Math.min(8, r.casas * 2));
            if (!r.deJogador()) {
                recrutar(r, a);
                armar(r, a);
            }
        }
        r.comida = Math.min(r.comida, 600);
        if (!r.novo() && r.muralha < 2 && r.sucata >= CUSTO_MURALHA) {
            r.sucata -= CUSTO_MURALHA;
            r.muralha++;
            n.add(new Noticia(Tipo.MURALHA, r.id, "", r.nome + " ergueu muralhas de " + (r.muralha == 1 ? "sucata" : "metal")));
        }
        // Rei da ilha cresce quando sobra um pouco. Com um servo ajudando, vai bem mais rápido.
        if (!r.deJogador() && r.nivel < Reino.NIVEL_MAXIMO && r.sucata >= 1.25 * r.sucataParaSubir() && r.fichas >= 1.25 * r.fichasParaSubir() && r.subir())
            n.add(new Noticia(Tipo.NIVEL, r.id, "", r.nome + " cresceu. Agora é " + r.nomeDoNivel()));
        pesquisar(r, a, n);
    }

    /** Fábrica, mina, oficina e quartel. Com fome ninguém trabalha. */
    private static void produzir(Reino r, Random a, List<Noticia> n) {
        if (r.comida <= 0) return;
        r.sucata += 12 * r.soma(Predio.FABRICA);
        r.metal = Math.min(999, r.metal + 5 * r.soma(Predio.MINA));
        int o = r.soma(Predio.OFICINA);
        if (!r.deJogador()) {
            for (int i = 0; i < o; i++) if (a.nextInt(3) == 0) {
                if (r.armaduras <= r.armas && r.armaduras < r.forca) r.armaduras++;
                else if (r.armas < r.forca) r.armas++;
            }
            if (a.nextInt(4) < r.soma(Predio.QUARTEL)) r.somarForca(1);
            return;
        }
        for (int i = 0; i < o; i++) {
            if (r.armaduras < r.teto() && r.armaduras <= r.armas && r.metal >= 4) {
                r.metal -= 4;
                r.armaduras++;
            } else if (r.armas < r.teto() && r.sucata >= 12) {
                r.sucata -= 12;
                r.armas++;
            }
        }
        if (o == Predio.MAXIMO && r.carros < r.tetoDeCarros() && r.metal >= 60 && a.nextInt(4) == 0) {
            r.metal -= 60;
            r.carros++;
        }
        if (r.comida <= r.forca || r.forca >= r.teto() || a.nextInt(5) >= r.soma(Predio.QUARTEL)) return;
        // Em reino fundado o recruta é gente de verdade, e quem o põe no mundo é o jogo.
        if (r.novo()) n.add(new Noticia(Tipo.RECRUTA, r.id, "", "Um recruta se alistou no quartel de " + r.nome));
        else r.somarForca(1);
    }

    private void pesquisar(Reino r, Random a, List<Noticia> n) {
        // Reino que perdeu o fundador antes de escolher: o novo rei decide.
        if (r.ramo == null && !r.deJogador()) r.ramo = Ramo.values()[a.nextInt(Ramo.values().length)];
        if (r.ramo == null || r.era >= Ramo.ULTIMA) return;
        if (r.atraso > 0) r.atraso--;
        else r.pesquisa += r.ritmo() + a.nextInt(3) - (r.comida == 0 ? 4 : 0);
        if (r.avancar()) n.add(new Noticia(Tipo.ERA, r.id, "", r.nome + " entrou na " + r.nomeDaEra() + ": " + r.ramo.descoberta(r.era)));
    }

    /** Guarnição rala se refaz depressa; cheia, cresce aos poucos. Reino pequeno e com fome não cresce. */
    private static void recrutar(Reino r, Random a) {
        int quer = 14 + r.nivel * 4 + r.era * 3;
        int vem = (r.forca < quer ? 1 + a.nextInt(3) : a.nextInt(2)) + (r.sabe(Ramo.MERCENARIOS, 2) && r.fichas >= 80 && r.forca < quer ? 1 : 0);
        // Ninguém alista quem não dá para alimentar.
        if (r.comida < r.forca) vem = Math.min(vem, a.nextInt(2));
        r.somarForca(vem);
    }

    /** As oficinas de um rei da ilha não param: aos poucos ele se arma até onde o nível deixa. */
    private static void armar(Reino r, Random a) {
        // A cada era a oficina trabalha mais depressa.
        if (r.armaduras < r.forca && a.nextInt(6) < 2 + r.era) r.armaduras++;
        if (r.armas < r.forca && a.nextInt(6) < 2 + r.era) r.armas++;
        if (r.carros < r.tetoDeCarros() && a.nextInt(r.ramo == Ramo.BLINDADOS ? 10 : 20) <= r.era / 2) r.carros++;
        if (r.defesas < r.tetoDeDefesas() && a.nextInt(r.ramo == Ramo.ARTILHARIA ? 10 : 20) <= r.era / 2) r.defesas++;
    }

    public static final int DIAS_DE_AVISO = 2;

    /** Quem vem atacar este reino e em quantos dias chega. Nulo se ninguém. */
    public Map.Entry<Reino, Integer> ataqueContra(String reino) {
        String v = ataques.get(reino);
        Reino de = v == null ? null : reinos.get(v.split("\\|")[0]);
        return de == null ? null : Map.entry(de, Integer.parseInt(v.split("\\|")[1]));
    }

    public void marcarAtaque(Reino de, Reino alvo, List<Noticia> n) {
        int dias = de.aviso();
        ataques.put(alvo.id, de.id + "|" + dias);
        n.add(new Noticia(Tipo.GUERRA, de.id, alvo.id, "Viram tropa de " + de.nome + " na estrada de " + alvo.nome + ". Chegam em " + dias + (dias == 1 ? " dia" : " dias") + ". Muralha, canhão e gente armada, agora"));
    }

    private void chegadas(Random a, List<Noticia> n, Set<String> protegidos) {
        for (String alvo : new ArrayList<>(ataques.keySet())) {
            var e = ataqueContra(alvo);
            Reino r = reinos.get(alvo);
            if (e == null || r == null || !r.deJogador()) {
                ataques.remove(alvo);
                continue;
            }
            if (ausentes.contains(r.dono)) continue;
            if (e.getValue() > 1) {
                ataques.put(alvo, e.getKey().id + "|" + (e.getValue() - 1));
                n.add(new Noticia(Tipo.GUERRA, e.getKey().id, alvo, e.getKey().nome + " ataca " + r.nome + " amanhã ao nascer do sol"));
                continue;
            }
            ataques.remove(alvo);
            batalha(e.getKey(), e.getKey(), r, a, n, protegidos);
        }
    }

    private void diplomacia(Reino p, Reino q, Random a, List<Noticia> n, Set<String> protegidos) {
        if (p.deJogador() && q.deJogador()) return;
        if (relacao(p.id, q.id) == 1) {
            // Vassalo que cresceu mais que o senhor não fica de joelhos para sempre.
            Reino v = senhorDe(q.id) == p ? q : senhorDe(p.id) == q ? p : null, s = v == p ? q : p;
            if (v != null && s.deJogador() && comMedo.contains(v.id) && !ausentes.contains(s.dono) && (fama(s.dono).forca < 30 || soDele(s) < soDele(v))) {
                // Medo não é lealdade. Mas também não houve traição: ele pode voltar a ter medo.
                if (a.nextDouble() >= 0.12) return;
                vassalos.remove(v.id);
                comMedo.remove(v.id);
                n.add(new Noticia(Tipo.ENVIADO, v.id, s.id, v.nome + " perdeu o medo de " + s.nome + " e voltou para a guerra"));
                return;
            }
            if (v == null || v.deJogador() || a.nextDouble() >= (v.forca > s.forca * 1.3 ? 0.06 : 0.006)) return;
            trair(v.id, s.id);
            n.add(new Noticia(Tipo.TRAICAO, v.id, s.id, v.nome + " cuspiu no juramento e se levantou contra " + s.nome));
            return;
        }
        if (p.deJogador() || q.deJogador()) {
            Reino meu = p.deJogador() ? p : q, outro = meu == p ? q : p;
            if (enviados.containsKey(outro.id) && enviados.get(outro.id)[0].equals(meu.id)) return;
            Fama fm = fama(meu.dono);
            var marcha = ataqueContra(meu.id);
            if (!ausentes.contains(meu.dono) && !enviados.containsKey(outro.id) && !magoas.containsKey(outro.id + "|" + meu.id) && enviadoEm(meu.id) == null && (marcha == null || marcha.getKey() != outro)
                    && teme(outro, meu) && a.nextDouble() < 0.03 + (fm.forca - FAMA_DO_MEDO) * 0.002 + (fm.crueldade >= 60 ? 0.05 : 0)) {
                enviados.put(outro.id, new String[] {meu.id, "" + ESPERA});
                List<Reino> junto = vassalosDe(outro.id);
                n.add(new Noticia(Tipo.ENVIADO, outro.id, meu.id, outro.nome + " mandou um enviado a " + meu.nome + (junto.isEmpty() ? "" : ", em nome de quem serve a eles também") + ". Dizem que " + outro.rei + " não dorme"));
                return;
            }
            if (meu.forca == 0 || outro.forca < 8 || ataques.containsKey(meu.id) || ausentes.contains(meu.dono)) return;
            double chance = 0.05 * meu.ideologia.saque * (meu.nivel == 1 ? 0.5 : 1);
            // Quem é temido apanha menos, mas ninguém é temido o bastante para ter paz.
            if (outro.forca <= meu.forca + 6 || seIntimida(outro.id, meu.dono, 0)) chance *= 0.3;
            if (a.nextDouble() < chance) marcarAtaque(outro, meu, n);
            return;
        }
        double sorte = a.nextDouble();
        Reino forte = p.forca >= q.forca ? p : q, fraco = forte == p ? q : p;
        if (sorte < 0.035) batalha(a.nextBoolean() ? p : q, p, q, a, n, protegidos);
        else if (sorte < 0.05 && recusaJoelho(forte, fraco) == null && ajoelhar(fraco.id, forte.id))
            n.add(new Noticia(Tipo.JOELHO, fraco.id, forte.id, fraco.nome + " se ajoelhou diante de " + forte.nome));
    }

    private void batalha(Reino atacante, Reino p, Reino q, Random a, List<Noticia> n, Set<String> protegidos) {
        Reino defensor = atacante == p ? q : p;
        if (atacante.deJogador() || atacante.forca < 8) return;
        if (protegidos.contains(defensor.id)) {
            n.add(new Noticia(Tipo.ATAQUE, atacante.id, defensor.id, atacante.nome + " está marchando contra " + defensor.nome));
            return;
        }
        if (defensor.deJogador()) {
            combate(atacante, defensor, a, n, 1);
            return;
        }
        // Exército que já tem batalha marcada não abre outra.
        for (Encontro e : encontros) if (e.envolve(atacante.id) || e.envolve(defensor.id)) return;
        Encontro e = campo(atacante, defensor);
        if (e == null) {
            combate(atacante, defensor, a, n, 1);
            return;
        }
        encontros.add(e);
        n.add(new Noticia(Tipo.BATALHA, atacante.id, defensor.id, atacante.nome + " marcha contra " + defensor.nome + ". Os exércitos se encontram amanhã de manhã em " + e.x + ", " + e.z + ". Está no mapa"));
    }

    /** Campo aberto entre os dois, perto de quem defende. Nulo quando não há. */
    private Encontro campo(Reino de, Reino contra) {
        double rumo = Math.atan2(de.z - contra.z, de.x - contra.x);
        for (int longe = 75; longe <= 155; longe += 40) for (int k = 0; k < 13; k++) {
            double a = rumo + ((k & 1) == 0 ? 1 : -1) * ((k + 1) / 2) * 0.3, d = contra.raio + longe;
            int x = (int) (contra.x + Math.cos(a) * d), z = (int) (contra.z + Math.sin(a) * d);
            if (serve(x, z)) return new Encontro(de.id, contra.id, x, z, 1);
        }
        return null;
    }

    private boolean serve(int x, int z) {
        int min = 999, max = 0;
        for (int dx = -24; dx <= 24; dx += 12) for (int dz = -24; dz <= 24; dz += 12) {
            if (Ilha.costa(x + dx, z + dz) < 10 || em(x + dx, z + dz) != null || Ilha.naPonte(x + dx, z + dz)) return false;
            int y = Ilha.altura(x + dx, z + dz);
            min = Math.min(min, y);
            max = Math.max(max, y);
        }
        return max - min <= 12 && min >= Ilha.NIVEL_MAR && Lugares.aoRedor(x, z, 45).isEmpty();
    }

    /** O dia virou: o que era para amanhã é hoje, e o que era para hoje e ninguém foi ver se resolve. */
    private void encontros(Random a, List<Noticia> n) {
        for (Encontro e : new ArrayList<>(encontros)) {
            if (e.falta <= 0) {
                n.addAll(resolver(e, a));
                continue;
            }
            e.falta--;
            Reino p = reinos.get(e.de), q = reinos.get(e.contra);
            if (!vale(e)) encontros.remove(e);
            else n.add(new Noticia(Tipo.BATALHA, p.id, q.id, "É hoje: " + p.nome + " contra " + q.nome + " em " + e.x + ", " + e.z + ", enquanto houver sol"));
        }
    }

    /** Os dois ainda existem, ainda são de reis da ilha e ainda estão em guerra. */
    private boolean vale(Encontro e) {
        Reino p = reinos.get(e.de), q = reinos.get(e.contra);
        return p != null && q != null && !p.deJogador() && !q.deJogador() && relacao(p.id, q.id) == -1 && p.forca >= 4;
    }

    /** Ninguém viu: decide na conta. */
    public List<Noticia> resolver(Encontro e, Random a) {
        List<Noticia> n = new ArrayList<>();
        encontros.remove(e);
        if (!vale(e)) return n;
        Reino p = reinos.get(e.de), q = reinos.get(e.contra);
        contar(p, q, p.nome, q.nome, combate(p, q, a, n, 1), n);
        return n;
    }

    /** A batalha foi lutada no mundo. Os mortos já saíram da conta; falta o que se perde na retirada. */
    public List<Noticia> encerrar(Encontro e, boolean venceu, Random a) {
        List<Noticia> n = new ArrayList<>();
        encontros.remove(e);
        if (!vale(e)) return n;
        Reino p = reinos.get(e.de), q = reinos.get(e.contra);
        contar(p, q, p.nome, q.nome, desfecho(p, q, venceu, venceu ? 1 : 3, venceu ? 4 : 1, a, n), n);
        return n;
    }

    private static void contar(Reino p, Reino q, String np, String nq, Combate c, List<Noticia> n) {
        if (!c.tomou) n.add(new Noticia(Tipo.BATALHA, p.id, q.id, c.venceu ? np + " venceu a batalha contra " + nq + ", mas o trono resistiu" : nq + " botou " + np + " para correr"));
    }

    /** tomou: além de vencer, o trono inimigo caiu. */
    public record Combate(boolean venceu, boolean tomou, int perdas, int baixas) {}

    private Combate combate(Reino atacante, Reino defensor, Random a, List<Noticia> n, double comando) {
        double fa = atacante.forca * atacante.ideologia.dano * atacante.porte() * atacante.equipado() * atacante.doutrina() * (1 + 0.07 * atacante.carros) * comando * (0.6 + a.nextDouble() * 0.8);
        double fd = defensor.forca * defensor.ideologia.dano * defensor.porte() * defensor.equipado() * defensor.doutrina() * (1.05 + defensor.muralha * 0.12 + defensor.defesas * 0.05) * (0.6 + a.nextDouble() * 0.8);
        return desfecho(atacante, defensor, fa > fd, (int) (2 + fd * 0.12), (int) (1 + fa * 0.12), a, n);
    }

    private Combate desfecho(Reino atacante, Reino defensor, boolean venceu, int perdas, int baixas, Random a, List<Noticia> n) {
        int antesA = atacante.forca, antesD = defensor.forca;
        atacante.forca = Math.max(3, atacante.forca - perdas);
        defensor.forca = Math.max(0, defensor.forca - baixas);
        gastar(atacante, antesA - atacante.forca);
        gastar(defensor, antesD - defensor.forca);
        // Sem carro para romper a muralha, ou vindo de um reino menor, o ataque sangra o inimigo mas não toma o trono.
        boolean tomou = venceu && defensor.forca <= 5 && atacante.carros >= defensor.carrosParaRomper() && atacante.nivel >= defensor.nivel;
        if (atacante.carros > 0 && a.nextInt(100) < (venceu ? 20 : 45)) atacante.carros--;
        if (venceu && defensor.defesas > 0 && a.nextInt(100) < 35) defensor.defesas--;
        Combate c = new Combate(venceu, tomou, antesA - atacante.forca, antesD - defensor.forca);
        if (tomou) tomar(atacante, defensor, a, n);
        else if (venceu && !defensor.brecha && defensor.grau() >= 0 && atacante.carga() >= defensor.grau() && a.nextInt(100) < 60) {
            // Com o campo ganho, a tropa vai até o muro com as cargas.
            defensor.brecha = true;
            estouros.put(defensor.id, atacante.id + "|" + ultimoDia);
            n.add(new Noticia(Tipo.BATALHA, atacante.id, defensor.id, atacante.nome + " foi para cima da muralha de " + defensor.nome + " com cargas explosivas"));
        }
        return c;
    }

    /** Metade do que os mortos levavam se perde. */
    private static void gastar(Reino r, int mortos) {
        r.armaduras = Math.max(0, r.armaduras - mortos / 2);
        r.armas = Math.max(0, r.armas - mortos / 2);
    }

    private void tomar(Reino atacante, Reino defensor, Random a, List<Noticia> n) {
        String antigo = defensor.rei, dono = defensor.dono, era = defensor.nome;
        trocarRei(defensor, nomeNovo(a), a);
        defensor.ideologia = atacante.ideologia;
        defensor.forca = 7;
        defensor.fichas /= 2;
        defensor.comida = Math.max(40, defensor.comida / 2);
        atacante.fichas += defensor.fichas;
        if (!dono.isEmpty()) guerrear(defensor.id, chave(dono));
        ajoelhar(defensor.id, atacante.id);
        n.add(new Noticia(Tipo.CONQUISTA, atacante.id, defensor.id, atacante.nome + " derrubou " + antigo + " em " + era + ". Agora é " + defensor.nome));
    }

    // ---------------------------------------------------------------- salvar em texto

    private static String limpo(String s) {
        return s.replace('\t', ' ').replace('\n', ' ');
    }

    private static String predios(Reino r) {
        StringBuilder s = new StringBuilder();
        r.predios.forEach((p, v) -> s.append(s.isEmpty() ? "" : " ").append(p).append(':').append(v[0]).append(':').append(v[1]).append(':').append(v[2]).append(':').append(v[3]));
        return s.toString();
    }

    public List<String> salvar() {
        List<String> l = new ArrayList<>();
        l.add("dia\t" + ultimoDia + "\t" + contador);
        for (Reino r : reinos.values())
            l.add(String.join("\t", "reino", r.id, limpo(r.nome), limpo(r.rei), r.dono, r.ideologia.name(), "" + r.x, "" + r.y, "" + r.z, "" + r.raio, "" + r.forca,
                    "" + r.comida, "" + r.sucata, "" + r.fichas, "" + r.muralha, "" + r.muralhaPronta, "" + r.tensao, "" + r.madeira, "" + r.metal, "" + r.casas, "" + r.hortas, "" + r.nivel, "" + r.ultimoAtaque,
                    "" + r.armaduras, "" + r.pecas, "" + r.armas, "" + r.carros, "" + r.defesas, "" + r.plano, "" + r.limpos,
                    "" + r.era, "" + r.pesquisa, "" + r.atraso, r.ramo == null ? "" : r.ramo.name(), "" + r.diaPago, "" + r.pagos, "" + r.vila, predios(r)));
        for (Obra o : obras) l.add(o.salvar());
        relacoes.forEach((k, v) -> l.add("rel\t" + k + "\t" + v));
        traidos.forEach(k -> l.add("traido\t" + k));
        vassalos.forEach((v, q) -> l.add("vassalo\t" + v + "\t" + q));
        enviados.forEach((v, e) -> l.add("enviado\t" + v + "\t" + e[0] + "\t" + e[1]));
        magoas.forEach((k, d) -> l.add("magoa\t" + k + "\t" + d));
        comMedo.forEach(k -> l.add("medo\t" + k));
        rivais.forEach((k, r) -> l.add(r.salvar(k)));
        encontros.forEach(e -> l.add(e.salvar()));
        estouros.forEach((k, v) -> l.add("estouro\t" + k + "\t" + v));
        l.add("fim\t" + noiteDeTerror + "\t" + diasDaCoalizao + "\t" + folegoDaCoalizao + "\t" + senhorDaIlha + "\t" + coalizao + "\t.");
        l.add("estrada\t" + numeroDaCaravana + "\t" + voltaDoColosso + "\t" + colossosMortos);
        caravanas.forEach(c -> l.add(c.salvar()));
        if (colosso != null) l.add(colosso.salvar());
        ataques.forEach((v, q) -> l.add("marcha\t" + v + "\t" + q));
        bercos.forEach((u, p) -> l.add("berco\t" + u + "\t" + p[0] + "\t" + p[1]));
        respeito.forEach((k, v) -> l.add("resp\t" + k + "\t" + v));
        famas.forEach((k, f) -> l.add("fama\t" + k + "\t" + limpo(f.nome) + "\t" + f.forca + "\t" + f.crueldade));
        servos.forEach((k, v) -> l.add("servo\t" + k + "\t" + v));
        for (String u : servos.keySet()) l.add(carreira(u) == null ? "" : carreira(u).salvar(u));
        l.removeIf(String::isEmpty);
        acessos.forEach((k, a) -> l.add(a.salvar(k)));
        ganhos.forEach((k, g) -> { if (g[0] >= ultimoDia) l.add("ganho\t" + k + "\t" + g[0] + "\t" + g[1] + "\t" + g[2]); });
        moradias.forEach((k, p) -> l.add("moradia\t" + k + "\t" + p[0] + "\t" + p[1] + "\t" + p[2]));
        feitos.forEach((k, f) -> l.add(f.salvar(k)));
        noticias.forEach((k, d) -> { if (d >= ultimoDia) l.add("noticia\t" + k + "\t" + d); });
        espioes.forEach((k, e) -> l.add("espiao\t" + k + "\t" + e));
        infiltrados.forEach((k, i) -> l.add(i.salvar(k)));
        destrancados.forEach((k, d) -> { if (d >= ultimoDia) l.add("destrancado\t" + k + "\t" + d); });
        brechas.forEach((k, b) -> b.forEach(x -> l.add("brecha\t" + k + "\t" + x)));
        campanhas.forEach((k, c) -> l.add("campanha\t" + k + "\t" + c.atacante + "\t" + c.defensor + "\t" + c.prazo + "\t" + c.saida + "\t" + c.x + "\t" + c.y + "\t" + c.z));
        vagas.forEach((k, v) -> l.add("vaga\t" + k + "\t" + v));
        return l;
    }

    public static Mundo ler(List<String> linhas) {
        Mundo m = new Mundo();
        for (String linha : linhas) {
            String[] c = linha.split("\t", -1);
            switch (c[0]) {
                case "dia" -> {
                    m.ultimoDia = Long.parseLong(c[1]);
                    m.contador = Integer.parseInt(c[2]);
                }
                case "reino" -> {
                    int[] v = new int[11];
                    for (int i = 0; i < 11; i++) v[i] = Integer.parseInt(c[i + 6]);
                    Reino r = new Reino(c[1], c[2], c[3], Ideologia.valueOf(c[5]), v[0], v[1], v[2], v[3], v[4], v[8]);
                    r.dono = c[4];
                    r.comida = v[5];
                    r.sucata = v[6];
                    r.fichas = v[7];
                    r.muralhaPronta = v[9];
                    r.tensao = v[10];
                    if (c.length > 20) {
                        r.madeira = Integer.parseInt(c[17]);
                        r.metal = Integer.parseInt(c[18]);
                        r.casas = Integer.parseInt(c[19]);
                        r.hortas = Integer.parseInt(c[20]);
                    }
                    if (c.length > 22) {
                        r.nivel = Integer.parseInt(c[21]);
                        r.ultimoAtaque = Long.parseLong(c[22]);
                    }
                    // Mundo anterior ao arsenal: cada reino fica com o que teria no primeiro dia.
                    if (c.length > 27) {
                        r.armaduras = Integer.parseInt(c[23]);
                        r.pecas = Integer.parseInt(c[24]);
                        r.armas = Integer.parseInt(c[25]);
                        r.carros = Integer.parseInt(c[26]);
                        r.defesas = Integer.parseInt(c[27]);
                    } else if (r.novo() && r.deJogador()) r.defesas = 0;
                    if (c.length > 29) {
                        r.plano = Integer.parseInt(c[28]);
                        r.limpos = Integer.parseInt(c[29]);
                    }
                    if (c.length > 35) {
                        r.era = Integer.parseInt(c[30]);
                        r.pesquisa = Integer.parseInt(c[31]);
                        r.atraso = Integer.parseInt(c[32]);
                        r.ramo = c[33].isEmpty() ? null : Ramo.valueOf(c[33]);
                        r.diaPago = Long.parseLong(c[34]);
                        r.pagos = Integer.parseInt(c[35]);
                        if (c.length > 36) r.vila = Integer.parseInt(c[36]);
                        if (c.length > 37) for (String q : c[37].split(" ")) if (!q.isEmpty()) {
                            String[] w = q.split(":");
                            r.predios.put(Predio.valueOf(w[0]), new int[] {Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]), Integer.parseInt(w[4])});
                        }
                    } else if (!r.deJogador()) r.era = Math.max(0, r.nivel - 3); // Mundo anterior às eras: quem já cresceu não volta à sucata.
                    m.reinos.put(r.id, r);
                }
                case "acesso" -> m.acessos.put(c[1], Acesso.ler(c));
                case "moradia" -> m.moradias.put(c[1], new int[] {Integer.parseInt(c[2]), Integer.parseInt(c[3]), Integer.parseInt(c[4])});
                case "ganho" -> m.ganhos.put(c[1], new long[] {Long.parseLong(c[2]), Long.parseLong(c[3]), Long.parseLong(c[4])});
                case "obra" -> m.obras.add(Obra.ler(c));
                // Mundo antigo ainda tinha alianças: aqui só fica o que é inimizade com jogador.
                case "rel" -> { if (c[1].contains("@") && c[2].equals("-1")) m.relacoes.put(c[1], -1); }
                case "vassalo" -> m.vassalos.put(c[1], c[2]);
                case "enviado" -> m.enviados.put(c[1], new String[] {c[2], c[3]});
                case "magoa" -> m.magoas.put(c[1], Integer.parseInt(c[2]));
                case "medo" -> m.comMedo.add(c[1]);
                case "estouro" -> {
                    m.estouros.put(c[1], c[2]);
                    if (m.reinos.containsKey(c[1])) m.reinos.get(c[1]).brecha = true;
                }
                case "encontro" -> m.encontros.add(Encontro.ler(c));
                case "estrada" -> {
                    m.numeroDaCaravana = Integer.parseInt(c[1]);
                    m.voltaDoColosso = Long.parseLong(c[2]);
                    m.colossosMortos = Integer.parseInt(c[3]);
                }
                case "caravana" -> m.caravanas.add(Caravana.ler(c));
                case "colosso" -> m.colosso = Colosso.ler(c);
                case "rival" -> m.rivais.put(c[1], Rival.ler(c));
                case "fim" -> {
                    m.noiteDeTerror = Long.parseLong(c[1]);
                    m.diasDaCoalizao = Integer.parseInt(c[2]);
                    m.folegoDaCoalizao = Integer.parseInt(c[3]);
                    m.senhorDaIlha = c[4];
                    m.coalizao = c[5];
                }
                case "marcha" -> m.ataques.put(c[1], c[2]);
                case "berco" -> m.bercos.put(c[1], new int[] {Integer.parseInt(c[2]), Integer.parseInt(c[3])});
                case "traido" -> m.traidos.add(c[1]);
                case "resp" -> m.respeito.put(c[1], Integer.parseInt(c[2]));
                case "fama" -> {
                    Fama f = m.fama(c[1]);
                    f.nome = c[2];
                    f.forca = Integer.parseInt(c[3]);
                    f.crueldade = Integer.parseInt(c[4]);
                }
                case "vaga" -> m.vagas.put(c[1], Long.parseLong(c[2]));
                case "servo" -> m.servos.put(c[1], c[2]);
                case "carreira" -> m.carreiras.put(c[1], Carreira.ler(c));
                case "campanha" -> {
                    Campanha k = new Campanha(c[2], c[3], Long.parseLong(c[4]));
                    if (c.length > 8) {
                        k.armar(Integer.parseInt(c[6]), Integer.parseInt(c[7]), Integer.parseInt(c[8]), 0);
                        k.saida = Long.parseLong(c[5]);
                    }
                    m.campanhas.put(c[1], k);
                }
                case "feitos" -> m.feitos.put(c[1], Feitos.ler(c));
                case "noticia" -> m.noticias.put(c[1], Long.parseLong(c[2]));
                case "espiao" -> m.espioes.put(c[1], c[2]);
                case "infiltrado" -> m.infiltrados.put(c[1], Infiltrado.ler(c));
                case "destrancado" -> m.destrancados.put(c[1], Long.parseLong(c[2]));
                case "brecha" -> {
                    m.brechas.computeIfAbsent(c[1], k -> new ArrayList<>()).add(c[2]);
                    if (m.reinos.containsKey(c[1])) m.reinos.get(c[1]).brecha = true;
                }
                default -> { }
            }
        }
        for (String u : m.servos.keySet()) {
            Reino r = m.servindo(u);
            if (r != null && r.deJogador()) m.acessos.computeIfAbsent(u + "|" + r.id, k -> Acesso.doCargo(m.carreira(u).cargo));
        }
        return m;
    }

    /** Os cinco reinos originais, todos contra todos. */
    public static Mundo inicial() {
        Mundo m = new Mundo();
        String[][] d = {{"A", "Alfândega", "Barão Moeda", "COMERCIO", "24", "0"}, {"B", "Toca Verde", "Mãe Arapuca", "IRMANDADE", "22", "0"},
                {"C", "Forja", "Mestre Fornalha", "MILITARISMO", "28", "1"}, {"D", "Covil", "Lobo Velho", "TIRANIA", "28", "2"}, {"N", "Ossário", "O Professor", "TIRANIA", "32", "1"}};
        for (String[] k : d)
            for (br.aquiaindacresce.mundo.Ilha.Sitio s : br.aquiaindacresce.mundo.Ilha.SITIOS)
                if (s.tipo() == br.aquiaindacresce.mundo.Ilha.Tipo.REINO && s.nome().equals(k[1]))
                    m.reinos.put(k[0], new Reino(k[0], k[1], k[2], Ideologia.valueOf(k[3]), s.x(), br.aquiaindacresce.mundo.Ilha.alturaSitio(s), s.z(), s.raio(),
                            Integer.parseInt(k[4]), Integer.parseInt(k[5])));
        return m;
    }
}
