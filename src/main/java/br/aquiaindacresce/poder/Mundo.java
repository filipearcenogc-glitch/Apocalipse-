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
    public enum Tipo { GUERRA, ALIANCA, TRAICAO, GOLPE, CONQUISTA, ATAQUE, MURALHA, FOME, NOVO }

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
    public final List<Obra> obras = new ArrayList<>();
    /** Vaga de quem morreu ou foi embora → tempo de jogo em que outro ocupa o lugar. */
    public final Map<String, Long> vagas = new LinkedHashMap<>();
    public long ultimoDia = -1;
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
        if (traicao) traidos.add(par(a, b));
        relacoes.put(par(a, b), -1);
        return traicao;
    }

    public void trair(String a, String b) {
        traidos.add(par(a, b));
        relacoes.put(par(a, b), -1);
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
        Reino meu = reinoDe(uuid);
        if (meu != null && relacao(reino, meu.id) == -1) return true;
        if (r.deJogador() && relacao(chave(r.dono), chave(uuid)) == -1) return true;
        int resp = respeito(uuid, reino);
        // Os Carniceiros atacam qualquer um que não meta medo.
        if (reino.equals("N") && !r.deJogador()) return fama(uuid).forca < 55 && resp < 30;
        return resp <= -20;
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
        relacoes.remove(par(reino, chave(uuid)));
        r.dono = uuid;
        String era = r.nome;
        r.rei = f.nome;
        r.nome = r.novo() ? "Reino de " + f.nome : base(r) + " de " + f.nome;
        obras.removeIf(o -> o.reino.equals(reino));
        r.ideologia = Ideologia.TIRANIA;
        r.forca = Math.max(4, r.forca / 2);
        r.tensao = 35;
        respeito.keySet().removeIf(k -> k.endsWith("|" + reino));
        return new Noticia(traiu ? Tipo.TRAICAO : Tipo.CONQUISTA, reino, chave(uuid),
                f.nome + (traiu ? " traiu " : " matou ") + antigo + " e tomou " + era);
    }

    /** Um jogador rei morreu. Quem o matou leva o trono; se não foi jogador, alguém de dentro assume. */
    public List<Noticia> reiJogadorMorreu(String uuid, String matador, String novoRei, Random acaso) {
        List<Noticia> n = new ArrayList<>();
        servos.remove(uuid);
        for (Reino r : reinos.values()) {
            if (!r.dono.equals(uuid)) continue;
            if (matador != null && !matador.equals(uuid)) n.add(conquistar(r.id, matador));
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
        r.dono = "";
        r.rei = nome;
        r.nome = batizar(r, acaso);
        obras.removeIf(o -> o.reino.equals(r.id));
        Ideologia antes = r.ideologia;
        while (r.ideologia == antes) r.ideologia = Ideologia.values()[acaso.nextInt(Ideologia.values().length)];
        r.forca = Math.max(5, r.forca * 2 / 3);
        r.tensao = 20;
        respeito.keySet().removeIf(k -> k.endsWith("|" + r.id));
        servos.values().removeIf(v -> v.equals(r.id));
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
        respeito.keySet().removeIf(k -> k.endsWith("|" + id));
        servos.values().removeIf(v -> v.equals(id));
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
        r.comida += colhe - (int) Math.ceil(r.forca * 0.8 * r.ideologia.fome);
        r.fichas += (int) ((3 + r.forca * 0.35) * r.ideologia.renda);
        r.sucata += (int) ((4 + r.forca * 0.5) * r.ideologia.renda);
        if (r.comida < 0) {
            r.comida = 0;
            r.forca = Math.max(r.deJogador() ? 0 : 3, r.forca - 2);
            r.tensao = Math.min(100, r.tensao + 12);
            if (a.nextInt(3) == 0) n.add(new Noticia(Tipo.FOME, r.id, "", "A fome chegou em " + r.nome));
        } else {
            r.tensao = Math.max(0, r.tensao - 3 - Math.min(8, r.casas * 2));
            if (!r.deJogador() && r.forca < Reino.FORCA_MAXIMA && a.nextInt(2) == 0) r.forca++;
        }
        r.comida = Math.min(r.comida, 600);
        if (!r.novo() && r.muralha < 2 && r.sucata >= CUSTO_MURALHA) {
            r.sucata -= CUSTO_MURALHA;
            r.muralha++;
            n.add(new Noticia(Tipo.MURALHA, r.id, "", r.nome + " ergueu muralhas de " + (r.muralha == 1 ? "sucata" : "metal")));
        }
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
        double fa = atacante.forca * atacante.ideologia.dano * (0.6 + a.nextDouble() * 0.8);
        double fd = defensor.forca * defensor.ideologia.dano * (1.05 + defensor.muralha * 0.15) * (0.6 + a.nextDouble() * 0.8);
        atacante.forca = Math.max(3, atacante.forca - (int) (2 + fd * 0.12));
        defensor.forca = Math.max(0, defensor.forca - (int) (1 + fa * 0.12));
        if (fa <= fd || defensor.forca > 5) return;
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
                    "" + r.comida, "" + r.sucata, "" + r.fichas, "" + r.muralha, "" + r.muralhaPronta, "" + r.tensao, "" + r.madeira, "" + r.metal, "" + r.casas, "" + r.hortas));
        for (Obra o : obras) l.add(o.salvar());
        relacoes.forEach((k, v) -> l.add("rel\t" + k + "\t" + v));
        traidos.forEach(k -> l.add("traido\t" + k));
        respeito.forEach((k, v) -> l.add("resp\t" + k + "\t" + v));
        famas.forEach((k, f) -> l.add("fama\t" + k + "\t" + limpo(f.nome) + "\t" + f.forca + "\t" + f.crueldade));
        servos.forEach((k, v) -> l.add("servo\t" + k + "\t" + v));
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
                    m.reinos.put(r.id, r);
                }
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
                default -> { }
            }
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
