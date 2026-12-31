package br.aquiaindacresce.poder;

import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.obras.Obra;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * O jogo de poder da ilha: reinos, guerras, alianças, traições e golpes. Anda um passo por dia, com ou sem jogadores por perto.
 * Jogadores entram nas relações com a chave "@uuid".
 */
public final class Mundo {
    public enum Tipo { GUERRA, ALIANCA, TRAICAO, GOLPE, CONQUISTA, ATAQUE, MURALHA, FOME, NOVO, NIVEL }

    public record Noticia(Tipo tipo, String reino, String outro, String texto) {}

    public static final int CUSTO_MURALHA = 260;
    private static final String[] NOMES = {"Brasa", "Corvo", "Dente", "Ferrugem", "Navalha", "Cinzento", "Víbora", "Marreta", "Sombra", "Cicatriz", "Urtiga", "Chumbo",
            "Mudo", "Tocha", "Ratazana", "Fuligem", "Gancho", "Seca", "Trovão", "Arame"};
    private static final String[] TITULOS = {"Velho", "Capitão", "Dona", "Mestre", "Irmã", "General", "Doutor", "Mãe"};

    public final Map<String, Reino> reinos = new LinkedHashMap<>();
    /** 1 aliança, -1 guerra. */
    private final Map<String, Integer> relacoes = new LinkedHashMap<>();
    /** Quem já se traiu nunca mais se alia. */
    private final Set<String> traidos = new HashSet<>();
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
    private int contador;

    // ---------------------------------------------------------------- relações

    private static String par(String a, String b) {
        return a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
    }

    public static String chave(String uuid) {
        return "@" + uuid;
    }

    public int relacao(String a, String b) {
        return a.equals(b) ? 1 : relacoes.getOrDefault(par(a, b), 0);
    }

    public boolean seTrairam(String a, String b) {
        return traidos.contains(par(a, b));
    }

    /** Devolve false se já houve traição entre os dois. */
    public boolean aliar(String a, String b) {
        if (a.equals(b) || seTrairam(a, b)) return false;
        relacoes.put(par(a, b), 1);
        return true;
    }

    /** Declarar guerra a um aliado é traição, e não tem volta. Devolve true se foi traição. */
    public boolean guerrear(String a, String b) {
        if (a.equals(b)) return false;
        boolean traicao = relacao(a, b) == 1;
        romper(a, b);
        romper(b, a);
        if (traicao) traidos.add(par(a, b));
        relacoes.put(par(a, b), -1);
        return traicao;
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
        relacoes.put(par(a, b), -1);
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
        if (meu != null && meu != alvo && meu.nivel >= alvo.nivel || senhor != null && senhor != alvo && senhor.nivel >= alvo.nivel) return null;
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

    /** Fim de guerra sem amizade. */
    public void paz(String a, String b) {
        if (relacao(a, b) == -1) relacoes.remove(par(a, b));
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
        int rel = relacao(reino, chave(uuid));
        if (rel == 1) return false;
        if (rel == -1) return true;
        // Quem veste a farda herda os inimigos dela.
        Reino farda = servindo(uuid);
        if (farda != null && relacao(reino, farda.id) == -1 && carreira(uuid).cargo != Cargo.SERVO) return true;
        Reino meu = reinoDe(uuid);
        if (meu != null && relacao(reino, meu.id) == -1) return true;
        if (r.deJogador() && relacao(chave(r.dono), chave(uuid)) == -1) return true;
        int resp = respeito(uuid, reino);
        // Os Carniceiros atacam qualquer um que não meta medo.
        if (reino.equals("N") && !r.deJogador()) return fama(uuid).forca < 55 && resp < 30;
        return resp <= -20;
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
            case GUERRA -> relacao(r.id, alvo.id) == -1 ? "Já estamos em guerra com eles." : r.forca < alvo.forca * 0.7 ? "Eles têm " + alvo.forca + " soldados e nós, " + r.forca + ". Eu sou louco, não burro." : null;
            case PAZ -> relacao(r.id, alvo.id) != -1 ? "Não há guerra para acabar." : alvo.forca > r.forca * 1.6 ? "Eles estão ganhando. Por que aceitariam?" : null;
            case ALIANCA -> relacao(r.id, alvo.id) == -1 ? "Primeiro a paz. Depois a gente aperta a mão." : seTrairam(r.id, alvo.id) ? "Eles já nos traíram, ou nós a eles. Não tem volta." : null;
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
        relacoes.put(par(tomado.id, senhor.id), 1);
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

    /** Nulo quando o reino aceita a aliança; senão, o motivo da recusa. */
    public String recusaAlianca(String reino, String uuid) {
        if (seTrairam(reino, chave(uuid))) return "Você já traiu este reino. Aqui não existe segunda chance.";
        if (relacao(reino, chave(uuid)) == -1) return "Estamos em guerra. Só paro quando um de nós cair.";
        if (pesoDoMedo(uuid) + respeito(uuid, reino) < 45) return "Aliança com um fraco? Volte quando alguém tiver medo de você.";
        if (respeito(uuid, reino) < 20) return "Força você tem. Confiança, não. Traga tributo e volte outro dia.";
        return null;
    }

    /** O rei caiu pelas mãos de um jogador. O trono é dele, com outro nome e outras regras. */
    public Noticia conquistar(String reino, String uuid) {
        Reino r = reinos.get(reino);
        Fama f = fama(uuid);
        String antigo = r.rei;
        boolean traiu = reino.equals(servos.get(uuid)) || relacao(reino, chave(uuid)) == 1;
        if (r.deJogador()) trair(chave(r.dono), chave(uuid));
        f.mudar(18, traiu ? 15 : 4);
        if (traiu) servos.remove(uuid);
        campanhas.values().removeIf(c -> c.atacante.equals(reino) || c.defensor.equals(reino));
        // Quem toma terra servindo a outro rei ainda é homem dele.
        Reino senhor = servindo(uuid);
        if (senhor != null) relacoes.put(par(reino, senhor.id), 1);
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

    private void trocarRei(Reino r, String nome, Random acaso) {
        Map<String, Carreira> corte = new LinkedHashMap<>();
        if (!r.deJogador()) for (String u : servos.keySet()) if (servos.get(u).equals(r.id)) corte.put(u, carreira(u));
        r.dono = "";
        r.rei = nome;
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
        for (Reino r : reinos.values()) economia(r, a, n);
        List<Reino> todos = new ArrayList<>(reinos.values());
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
        return n;
    }

    /** Um bando que cresceu demais toma uma vila abandonada e se declara reino. */
    private void surgir(Random a, List<Noticia> n) {
        long bandos = reinos.values().stream().filter(r -> r.id.startsWith("V") && !r.deJogador()).count();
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
        colhe = (int) (colhe * r.porte());
        r.comida += colhe - (int) Math.ceil(r.forca * 0.8 * r.ideologia.fome);
        r.fichas += (int) ((3 + r.forca * 0.35) * r.ideologia.renda * r.porte());
        r.sucata += (int) ((4 + r.forca * 0.5) * r.ideologia.renda * r.porte());
        if (r.comida < 0) {
            r.comida = 0;
            r.forca = Math.max(r.deJogador() ? 0 : 3, r.forca - 2);
            r.tensao = Math.min(100, r.tensao + 12);
            if (a.nextInt(3) == 0) n.add(new Noticia(Tipo.FOME, r.id, "", "A fome chegou em " + r.nome));
        } else {
            r.tensao = Math.max(0, r.tensao - 3 - Math.min(8, r.casas * 2));
            if (!r.deJogador() && r.forca < r.teto() && a.nextInt(2) == 0) r.forca++;
            if (!r.deJogador()) armar(r, a);
        }
        r.comida = Math.min(r.comida, 600);
        if (!r.novo() && r.muralha < 2 && r.sucata >= CUSTO_MURALHA) {
            r.sucata -= CUSTO_MURALHA;
            r.muralha++;
            n.add(new Noticia(Tipo.MURALHA, r.id, "", r.nome + " ergueu muralhas de " + (r.muralha == 1 ? "sucata" : "metal")));
        }
        // Rei da ilha só cresce sozinho quando está sobrando. Com um servo ajudando, vai bem mais rápido.
        if (!r.deJogador() && r.nivel < Reino.NIVEL_MAXIMO && r.sucata >= 2 * r.sucataParaSubir() && r.fichas >= 2 * r.fichasParaSubir() && r.subir())
            n.add(new Noticia(Tipo.NIVEL, r.id, "", r.nome + " cresceu. Agora é " + r.nomeDoNivel()));
    }

    /** As oficinas de um rei da ilha não param: aos poucos ele se arma até onde o nível deixa. */
    private static void armar(Reino r, Random a) {
        if (r.armaduras < r.forca && a.nextInt(3) == 0) r.armaduras++;
        if (r.armas < r.forca && a.nextInt(3) == 0) r.armas++;
        if (r.carros < r.tetoDeCarros() && a.nextInt(20) == 0) r.carros++;
        if (r.defesas < r.tetoDeDefesas() && a.nextInt(20) == 0) r.defesas++;
    }

    private void diplomacia(Reino p, Reino q, Random a, List<Noticia> n, Set<String> protegidos) {
        if (p.deJogador() && q.deJogador()) return;
        int rel = relacao(p.id, q.id);
        if (rel == -1) {
            if (a.nextDouble() < 0.22) batalha(a.nextBoolean() ? p : q, p, q, a, n, protegidos);
            else if (a.nextDouble() < 0.05) {
                paz(p.id, q.id);
                n.add(new Noticia(Tipo.ALIANCA, p.id, q.id, p.nome + " e " + q.nome + " baixaram as armas"));
            }
            return;
        }
        if (rel == 1) {
            // Aliado que ficou fraco vira presa. O reino do jogador também.
            Reino forte = p.forca >= q.forca ? p : q, fraco = forte == p ? q : p;
            double chance = forte.forca > fraco.forca * 2 + 4 ? 0.06 : 0.008;
            if (forte.deJogador() || a.nextDouble() >= chance) return;
            guerrear(forte.id, fraco.id);
            n.add(new Noticia(Tipo.TRAICAO, forte.id, fraco.id, forte.nome + " traiu a aliança com " + fraco.nome));
            return;
        }
        double sorte = a.nextDouble();
        if (p.deJogador() || q.deJogador()) {
            Reino meu = p.deJogador() ? p : q, outro = meu == p ? q : p;
            boolean aliado = relacao(outro.id, chave(meu.dono)) == 1;
            if (!aliado && meu.forca > 0 && outro.forca > meu.forca + 6 && sorte < 0.05 * meu.ideologia.saque && !seIntimida(outro.id, meu.dono, 0)) {
                guerrear(outro.id, meu.id);
                n.add(new Noticia(Tipo.GUERRA, outro.id, meu.id, outro.nome + " declarou guerra a " + meu.nome));
            }
            return;
        }
        if (sorte < 0.035) {
            guerrear(p.id, q.id);
            n.add(new Noticia(Tipo.GUERRA, p.id, q.id, p.nome + " declarou guerra a " + q.nome));
        } else if (sorte < 0.065 && aliar(p.id, q.id)) n.add(new Noticia(Tipo.ALIANCA, p.id, q.id, p.nome + " e " + q.nome + " firmaram aliança"));
    }

    private void batalha(Reino atacante, Reino p, Reino q, Random a, List<Noticia> n, Set<String> protegidos) {
        Reino defensor = atacante == p ? q : p;
        if (atacante.deJogador() || atacante.forca < 8) return;
        if (protegidos.contains(defensor.id)) {
            n.add(new Noticia(Tipo.ATAQUE, atacante.id, defensor.id, atacante.nome + " está marchando contra " + defensor.nome));
            return;
        }
        combate(atacante, defensor, a, n, 1);
    }

    /** tomou: além de vencer, o trono inimigo caiu. */
    public record Combate(boolean venceu, boolean tomou, int perdas, int baixas) {}

    private Combate combate(Reino atacante, Reino defensor, Random a, List<Noticia> n, double comando) {
        int antesA = atacante.forca, antesD = defensor.forca;
        double fa = atacante.forca * atacante.ideologia.dano * atacante.porte() * atacante.equipado() * (1 + 0.07 * atacante.carros) * comando * (0.6 + a.nextDouble() * 0.8);
        double fd = defensor.forca * defensor.ideologia.dano * defensor.porte() * defensor.equipado() * (1.05 + defensor.muralha * 0.12 + defensor.defesas * 0.05) * (0.6 + a.nextDouble() * 0.8);
        atacante.forca = Math.max(3, atacante.forca - (int) (2 + fd * 0.12));
        defensor.forca = Math.max(0, defensor.forca - (int) (1 + fa * 0.12));
        gastar(atacante, antesA - atacante.forca);
        gastar(defensor, antesD - defensor.forca);
        // Sem carro para romper a muralha, ou vindo de um reino menor, o ataque sangra o inimigo mas não toma o trono.
        boolean tomou = fa > fd && defensor.forca <= 5 && atacante.carros >= defensor.carrosParaRomper() && atacante.nivel >= defensor.nivel;
        if (atacante.carros > 0 && a.nextInt(100) < (fa > fd ? 20 : 45)) atacante.carros--;
        if (fa > fd && defensor.defesas > 0 && a.nextInt(100) < 35) defensor.defesas--;
        Combate c = new Combate(fa > fd, tomou, antesA - atacante.forca, antesD - defensor.forca);
        if (tomou) tomar(atacante, defensor, a, n);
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
        relacoes.remove(par(atacante.id, defensor.id));
        aliar(atacante.id, defensor.id);
        n.add(new Noticia(Tipo.CONQUISTA, atacante.id, defensor.id, atacante.nome + " derrubou " + antigo + " em " + era + ". Agora é " + defensor.nome));
    }

    // ---------------------------------------------------------------- salvar em texto

    private static String limpo(String s) {
        return s.replace('\t', ' ').replace('\n', ' ');
    }

    public List<String> salvar() {
        List<String> l = new ArrayList<>();
        l.add("dia\t" + ultimoDia + "\t" + contador);
        for (Reino r : reinos.values())
            l.add(String.join("\t", "reino", r.id, limpo(r.nome), limpo(r.rei), r.dono, r.ideologia.name(), "" + r.x, "" + r.y, "" + r.z, "" + r.raio, "" + r.forca,
                    "" + r.comida, "" + r.sucata, "" + r.fichas, "" + r.muralha, "" + r.muralhaPronta, "" + r.tensao, "" + r.madeira, "" + r.metal, "" + r.casas, "" + r.hortas, "" + r.nivel, "" + r.ultimoAtaque,
                    "" + r.armaduras, "" + r.pecas, "" + r.armas, "" + r.carros, "" + r.defesas, "" + r.plano, "" + r.limpos));
        for (Obra o : obras) l.add(o.salvar());
        relacoes.forEach((k, v) -> l.add("rel\t" + k + "\t" + v));
        traidos.forEach(k -> l.add("traido\t" + k));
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
                    m.reinos.put(r.id, r);
                }
                case "acesso" -> m.acessos.put(c[1], Acesso.ler(c));
                case "moradia" -> m.moradias.put(c[1], new int[] {Integer.parseInt(c[2]), Integer.parseInt(c[3]), Integer.parseInt(c[4])});
                case "ganho" -> m.ganhos.put(c[1], new long[] {Long.parseLong(c[2]), Long.parseLong(c[3]), Long.parseLong(c[4])});
                case "obra" -> m.obras.add(Obra.ler(c));
                case "rel" -> m.relacoes.put(c[1], Integer.parseInt(c[2]));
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
                default -> { }
            }
        }
        for (String u : m.servos.keySet()) {
            Reino r = m.servindo(u);
            if (r != null && r.deJogador()) m.acessos.computeIfAbsent(u + "|" + r.id, k -> Acesso.doCargo(m.carreira(u).cargo));
        }
        return m;
    }

    /** Os cinco reinos originais. C e D já começam em guerra. */
    public static Mundo inicial() {
        Mundo m = new Mundo();
        String[][] d = {{"A", "Alfândega", "Barão Moeda", "COMERCIO", "24", "0"}, {"B", "Toca Verde", "Mãe Arapuca", "IRMANDADE", "22", "0"},
                {"C", "Forja", "Mestre Fornalha", "MILITARISMO", "28", "1"}, {"D", "Covil", "Lobo Velho", "TIRANIA", "28", "2"}, {"N", "Ossário", "O Professor", "TIRANIA", "32", "1"}};
        for (String[] k : d)
            for (br.aquiaindacresce.mundo.Ilha.Sitio s : br.aquiaindacresce.mundo.Ilha.SITIOS)
                if (s.tipo() == br.aquiaindacresce.mundo.Ilha.Tipo.REINO && s.nome().equals(k[1]))
                    m.reinos.put(k[0], new Reino(k[0], k[1], k[2], Ideologia.valueOf(k[3]), s.x(), br.aquiaindacresce.mundo.Ilha.alturaSitio(s), s.z(), s.raio(),
                            Integer.parseInt(k[4]), Integer.parseInt(k[5])));
        m.guerrear("C", "D");
        return m;
    }
}
