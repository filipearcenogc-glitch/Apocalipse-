package br.aquiaindacresce.mundo;

import static br.aquiaindacresce.mundo.Bloco.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Tudo que existe entre os reinos: acampamentos com gente e o que sobrou da vida de antes. Sempre no mesmo lugar, em todo mundo. */
public final class Lugares {
    private Lugares() {}

    /** O que a fumaça conta para quem vê de longe. */
    public enum Fumaca { NENHUMA, CINZA, BRANCA, PRETA }

    public enum Tipo {
        FAMILIA("Acampamento de refugiados", 14, Fumaca.BRANCA), CARAVANA("Caravana", 14, Fumaca.BRANCA), ENFERMARIA("Posto médico", 15, Fumaca.BRANCA),
        CACADORES("Acampamento de caçadores", 13, Fumaca.BRANCA), OFICINA("Oficina do armeiro", 14, Fumaca.CINZA), DESERTORES("Acampamento de desertores", 14, Fumaca.CINZA),
        SAQUEADORES("Covil de saqueadores", 18, Fumaca.PRETA), COLETORES("Ninho de coletores", 16, Fumaca.PRETA),
        FAZENDA("Fazenda abandonada", 26, Fumaca.NENHUMA), CASAS("Casas destruídas", 24, Fumaca.NENHUMA), POSTO("Posto de gasolina", 16, Fumaca.NENHUMA),
        IGREJA("Igreja em ruínas", 16, Fumaca.NENHUMA), ESCOLA("Escola bombardeada", 24, Fumaca.NENHUMA), HOSPITAL("Hospital de campanha", 24, Fumaca.NENHUMA),
        BUNKER("Bunker", 14, Fumaca.NENHUMA), AVIAO("Avião caído", 28, Fumaca.PRETA), HELICOPTERO("Helicóptero abatido", 11, Fumaca.PRETA),
        BATALHA("Campo de batalha", 30, Fumaca.PRETA), COMBOIO("Comboio emboscado", 20, Fumaca.PRETA), PARQUE("Parquinho", 14, Fumaca.NENHUMA),
        CEMITERIO("Cemitério", 15, Fumaca.NENHUMA), TORRE("Torre de rádio", 9, Fumaca.NENHUMA), MERCADO("Supermercado saqueado", 19, Fumaca.NENHUMA),
        MOTEL("Motel", 20, Fumaca.NENHUMA), TREM("Trem descarrilado", 26, Fumaca.NENHUMA), NAVIO("Navio tombado", 28, Fumaca.NENHUMA);

        public final String nome;
        public final int raio;
        public final Fumaca fumaca;

        Tipo(String nome, int raio, Fumaca fumaca) {
            this.nome = nome;
            this.raio = raio;
            this.fumaca = fumaca;
        }

        /** Tem gente que conversa. */
        public boolean amigo() {
            return ordinal() <= DESERTORES.ordinal();
        }

        public boolean bandido() {
            return this == SAQUEADORES || this == COLETORES;
        }

        public boolean ruina() {
            return ordinal() > COLETORES.ordinal();
        }
    }

    /** O papel vai como texto porque este pacote não conhece o jogo. INFECTADO, CAO e JAVALI também valem. */
    public record Vaga(String papel, int x, int y, int z, int raio) {}

    public record Lugar(int id, Tipo tipo, String nome, Zona zona, int x, int y, int z, int giro) {
        public int sal() {
            return Ruido.hash(x, z, 300);
        }
    }

    public static final int PASSO = 165;
    public static final List<Lugar> TODOS = new ArrayList<>();
    private static final Map<Long, List<Lugar>> CELULAS = new HashMap<>();

    private static final String[] FAMILIAS = {"dos Três Pinheiros", "da Dona Zefa", "do Rio Seco", "dos Descalços", "da Última Panela", "do Seu Tonho", "da Ponte Quebrada", "dos Órfãos", "da Lona Azul",
        "do Poço Fundo", "dos Retirantes", "da Madrugada", "do Pão Dividido", "da Velha Kombi", "dos Sem-Nome", "da Santa Luzia"};
    private static final String[] BANDOS = {"dos Dentes de Lata", "da Mão Cortada", "dos Urubus", "do Capa-Preta", "dos Queima-Casa", "da Navalha", "dos Filhos do Asfalto", "do Olho Furado", "dos Cães de Guerra",
        "da Gasolina", "dos Risonhos", "do Prego Torto"};
    private static final String[] LOCAIS = {"São Benedito", "Boa Esperança", "Água Branca", "Monte Alegre", "Santa Rita", "Pedra Funda", "Vale Verde", "Bom Jesus", "Três Marias", "Ipê", "Nova Aurora", "Campo Largo",
        "Serra Negra", "Areia Fina", "Ribeirão", "Alvorada"};

    private static final String[] NAVIOS = {"Cargueiro Santa Bárbara", "Navio Estrela do Sul", "Cargueiro Boa Viagem", "Navio Almirante Rocha", "Cargueiro Netuno", "Navio Dona Aurora", "Cargueiro Mar Calmo",
        "Navio Tamandaré", "Cargueiro Última Maré", "Navio Iemanjá"};

    static {
        int[] usados = new int[Tipo.values().length];
        for (int gz = Math.floorDiv(-2350, PASSO); gz <= Math.floorDiv(2300, PASSO); gz++)
            for (int gx = Math.floorDiv(-3000, PASSO); gx <= Math.floorDiv(3100, PASSO); gx++) {
                for (int t = 0; t < 7; t++) {
                    int x = gx * PASSO + 20 + (int) (Ruido.acaso(gx, gz, 310 + t) * (PASSO - 40)), z = gz * PASSO + 20 + (int) (Ruido.acaso(gx, gz, 330 + t) * (PASSO - 40));
                    Tipo tipo = sortear(gx, gz, Ilha.zona(x, z), t);
                    if (tipo == null || !cabe(x, z, tipo)) continue;
                    String[] l = tipo.bandido() ? BANDOS : tipo.amigo() ? FAMILIAS : LOCAIS;
                    int n = usados[tipo.ordinal()]++;
                    String nome = tipo.nome + " " + l[Math.floorMod(n * 5 + tipo.ordinal() * 3, l.length)] + (n >= l.length ? " " + (n / l.length + 1) : "");
                    // As frentes ficam para o lado da estrada mais próxima, quando há uma.
                    Lugar lugar = new Lugar(TODOS.size(), tipo, nome, Ilha.zona(x, z), x, nivel(x, z), z, frente(x, z));
                    TODOS.add(lugar);
                    CELULAS.computeIfAbsent(chave(gx, gz), k -> new ArrayList<>()).add(lugar);
                    break;
                }
            }
    }

    /** Navios vão onde a costa passa, longe uns dos outros, com a frente para a terra. */
    static {
        int n = 0;
        int[][] d = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
        for (int z = -2500; z <= 2500; z += 22) for (int x = -3200; x <= 3200; x += 22) {
            double c = Ilha.costa(x, z);
            if (c < -2 || c > 7 || Ilha.distEstrada(x, z) < 45 || Math.hypot(x - Ilha.INICIO_X, z - Ilha.INICIO_Z) < 60) continue;
            int g = -1;
            for (int i = 0; i < 4; i++) if (Ilha.costa(x + d[i][0] * 22, z + d[i][1] * 22) > c + 15 && Ilha.costa(x - d[i][0] * 22, z - d[i][1] * 22) < c - 15) g = i;
            if (g < 0 || Math.abs(Ilha.costa(x + d[g][1] * 22, z + d[g][0] * 22) - c) > 11 || Math.abs(Ilha.costa(x - d[g][1] * 22, z - d[g][0] * 22) - c) > 11) continue;
            boolean livre = Ilha.altura(x + d[g][0] * 18, z + d[g][1] * 18) < Ilha.NIVEL_MAR + 9;
            for (Lugar l : TODOS) livre &= Math.hypot(x - l.x, z - l.z) > (l.tipo == Tipo.NAVIO ? 620 : 40 + l.tipo.raio);
            for (Ilha.Sitio s : Ilha.SITIOS) livre &= Math.max(Math.abs(x - s.x()), Math.abs(z - s.z())) > s.raio() + 45;
            for (Ilha.Fogueira f : Ilha.FOGUEIRAS) livre &= Math.hypot(x - f.x(), z - f.z()) > 50;
            for (Ilha.Passagem p : Ilha.PASSAGENS) livre &= x < p.x0() - 45 || x > p.x1() + 45 || z < p.z0() - 45 || z > p.z1() + 45;
            if (!livre) continue;
            Zona zona = Ilha.zona(x + d[g][0] * 22, z + d[g][1] * 22);
            Lugar l = new Lugar(TODOS.size(), Tipo.NAVIO, NAVIOS[n % NAVIOS.length] + (n >= NAVIOS.length ? " " + (n / NAVIOS.length + 1) : ""), zona, x, Ilha.NIVEL_MAR + 2, z, g);
            n++;
            TODOS.add(l);
            CELULAS.computeIfAbsent(chave(Math.floorDiv(x, PASSO), Math.floorDiv(z, PASSO)), k -> new ArrayList<>()).add(l);
        }
    }

    private static long chave(int gx, int gz) {
        return ((long) gx << 32) ^ (gz & 0xFFFFFFFFL);
    }

    private static int nivel(int x, int z) {
        return Math.max(Ilha.NIVEL_MAR + 2, (Ilha.altura(x, z) * 2 + Ilha.altura(x + 7, z) + Ilha.altura(x - 7, z) + Ilha.altura(x, z + 7) + Ilha.altura(x, z - 7)) / 6);
    }

    private static int frente(int x, int z) {
        double melhor = 1e9;
        int g = Ruido.hash(x, z, 301) & 3;
        int[][] d = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
        for (int i = 0; i < 4; i++) {
            double e = Ilha.distEstrada(x + d[i][0] * 30, z + d[i][1] * 30);
            if (e < 60 && e < melhor) {
                melhor = e;
                g = i;
            }
        }
        return g;
    }

    /** Um lugar com gente a cada dois ou três, e o resto varia com a zona. */
    private static Tipo sortear(int gx, int gz, Zona zona, int tentativa) {
        if (zona == Zona.MAR) return null;
        double a = Ruido.acaso(gx, gz, 302 + tentativa * 7);
        boolean gente = Math.floorMod(gx + gz * 2, 5) < 2;
        Tipo[] l;
        if (gente) l = switch (zona) {
            case A -> new Tipo[] {Tipo.FAMILIA, Tipo.FAMILIA, Tipo.CARAVANA, Tipo.ENFERMARIA, Tipo.OFICINA, Tipo.SAQUEADORES, Tipo.SAQUEADORES, Tipo.DESERTORES};
            case B -> new Tipo[] {Tipo.CACADORES, Tipo.CACADORES, Tipo.FAMILIA, Tipo.CARAVANA, Tipo.SAQUEADORES, Tipo.SAQUEADORES, Tipo.ENFERMARIA, Tipo.OFICINA};
            case C -> new Tipo[] {Tipo.OFICINA, Tipo.DESERTORES, Tipo.SAQUEADORES, Tipo.SAQUEADORES, Tipo.FAMILIA, Tipo.CARAVANA, Tipo.ENFERMARIA};
            case D -> new Tipo[] {Tipo.DESERTORES, Tipo.DESERTORES, Tipo.SAQUEADORES, Tipo.SAQUEADORES, Tipo.CARAVANA, Tipo.ENFERMARIA, Tipo.OFICINA};
            default -> new Tipo[] {Tipo.COLETORES, Tipo.COLETORES, Tipo.SAQUEADORES, Tipo.DESERTORES, Tipo.CARAVANA};
        };
        else l = switch (zona) {
            case A -> new Tipo[] {Tipo.FAZENDA, Tipo.FAZENDA, Tipo.CASAS, Tipo.CASAS, Tipo.POSTO, Tipo.IGREJA, Tipo.ESCOLA, Tipo.PARQUE, Tipo.CEMITERIO, Tipo.MOTEL, Tipo.AVIAO, Tipo.COMBOIO, Tipo.TORRE, Tipo.BUNKER, Tipo.HOSPITAL, Tipo.MERCADO};
            case B -> new Tipo[] {Tipo.CASAS, Tipo.CASAS, Tipo.HELICOPTERO, Tipo.CEMITERIO, Tipo.IGREJA, Tipo.BUNKER, Tipo.TORRE, Tipo.AVIAO, Tipo.PARQUE, Tipo.MOTEL, Tipo.FAZENDA, Tipo.HOSPITAL};
            case C, D -> new Tipo[] {Tipo.BATALHA, Tipo.BATALHA, Tipo.COMBOIO, Tipo.BUNKER, Tipo.HOSPITAL, Tipo.TREM, Tipo.CASAS, Tipo.ESCOLA, Tipo.HELICOPTERO, Tipo.POSTO, Tipo.MERCADO, Tipo.TORRE};
            default -> new Tipo[] {Tipo.BATALHA, Tipo.BATALHA, Tipo.ESCOLA, Tipo.CASAS, Tipo.BUNKER, Tipo.AVIAO, Tipo.HOSPITAL, Tipo.MERCADO, Tipo.CEMITERIO, Tipo.TREM, Tipo.PARQUE};
        };
        return l[Math.min(l.length - 1, (int) (a * l.length))];
    }

    private static boolean cabe(int x, int z, Tipo t) {
        int r = t.raio;
        if (Ilha.costa(x, z) < r + 22 || Ilha.distEstrada(x, z) < r + 5) return false;
        for (Ilha.Sitio s : Ilha.SITIOS) if (Math.max(Math.abs(x - s.x()), Math.abs(z - s.z())) < s.raio() + r + 14) return false;
        for (Ilha.Fogueira f : Ilha.FOGUEIRAS) if (Math.hypot(x - f.x(), z - f.z()) < r + 16) return false;
        if (Math.hypot(x - Ilha.CRATERA_X, z - Ilha.CRATERA_Z) < Ilha.CRATERA_RAIO + 50 + r || Math.hypot(x - Ilha.INICIO_X, z - Ilha.INICIO_Z) < r + 14) return false;
        for (Lugar l : TODOS) if (Math.hypot(x - l.x, z - l.z) < r + l.tipo.raio + 18) return false;
        int min = 999, max = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            int h = Ilha.altura(x + dx * r * 3 / 4, z + dz * r * 3 / 4);
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        return min > Ilha.NIVEL_MAR && max - min <= (t.raio > 20 ? 7 : 6);
    }

    /** Os lugares que podem alcançar este ponto. */
    static List<Lugar> perto(int x, int z) {
        int gx = Math.floorDiv(x, PASSO), gz = Math.floorDiv(z, PASSO), lx = Math.floorMod(x, PASSO), lz = Math.floorMod(z, PASSO);
        List<Lugar> meu = CELULAS.getOrDefault(chave(gx, gz), List.of());
        int vx = lx < 40 ? -1 : lx > PASSO - 40 ? 1 : 0, vz = lz < 40 ? -1 : lz > PASSO - 40 ? 1 : 0;
        if (vx == 0 && vz == 0) return meu;
        List<Lugar> l = new ArrayList<>(meu);
        if (vx != 0) l.addAll(CELULAS.getOrDefault(chave(gx + vx, gz), List.of()));
        if (vz != 0) l.addAll(CELULAS.getOrDefault(chave(gx, gz + vz), List.of()));
        if (vx != 0 && vz != 0) l.addAll(CELULAS.getOrDefault(chave(gx + vx, gz + vz), List.of()));
        return l;
    }

    /** O lugar em que o ponto está, ou nulo. */
    public static Lugar em(double x, double z) {
        for (Lugar l : perto((int) x, (int) z)) if (Math.hypot(x - l.x, z - l.z) < l.tipo.raio + 6) return l;
        return null;
    }

    /** Lugares a até d blocos, em qualquer ordem. */
    public static List<Lugar> aoRedor(double x, double z, double d) {
        List<Lugar> l = new ArrayList<>();
        for (int gx = Math.floorDiv((int) (x - d), PASSO); gx <= Math.floorDiv((int) (x + d), PASSO); gx++)
            for (int gz = Math.floorDiv((int) (z - d), PASSO); gz <= Math.floorDiv((int) (z + d), PASSO); gz++)
                for (Lugar q : CELULAS.getOrDefault(chave(gx, gz), List.of())) if (Math.hypot(x - q.x, z - q.z) <= d) l.add(q);
        return l;
    }

    // ---------------------------------------------------------------- quem mora aqui

    private static final Map<Integer, List<Vaga>> VAGAS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Os lugares fixos de cada pessoa e bicho daqui. */
    public static List<Vaga> vagas(Lugar l) {
        return VAGAS.computeIfAbsent(l.id, k -> {
            List<Vaga> v = new ArrayList<>();
            Pincel q = new Pincel(null, l.x, l.y, l.z, l.giro, l.sal());
            String inf = "INFECTADO";
            switch (l.tipo) {
                case FAMILIA -> por(v, q, "LIDER 2 3 4", "ANDARILHO -3 4 5", "ANDARILHO 4 -2 5", "ANDARILHO -4 -1 5");
                case CARAVANA -> por(v, q, "COMERCIANTE 0 4 2", "VIGIA 6 5 5", "VIGIA -6 4 5");
                case ENFERMARIA -> por(v, q, "MEDICO 0 10 3", "ANDARILHO 5 11 4", "VIGIA -6 11 5");
                case CACADORES -> por(v, q, "LIDER 2 3 4", "CACADOR -3 3 7", "CACADOR 5 -1 7");
                case OFICINA -> por(v, q, "ARMEIRO 1 7 2", "VIGIA 7 7 5");
                case DESERTORES -> por(v, q, "LIDER 1 4 3", "DESERTOR -4 3 6", "DESERTOR 5 2 6", "DESERTOR -2 -4 6");
                case SAQUEADORES -> por(v, q, "CHEFE 0 3 4", "SAQUEADOR 4 5 8", "SAQUEADOR -5 4 8", "SAQUEADOR 6 -3 8", "SAQUEADOR -6 -3 8", "REFEM -9 -8 1");
                case COLETORES -> por(v, q, "CHEFE 0 3 4", "COLETOR 5 4 8", "COLETOR -5 4 8", "COLETOR 0 -5 8", "REFEM -8 -6 1");
                case FAZENDA -> por(v, q, inf + " 6 14 8", inf + " -14 12 8", "JAVALI 12 16 9");
                case CASAS -> por(v, q, inf + " 0 0 8", inf + " 6 5 8", inf + " -5 3 8", "CAO 2 14 9");
                case POSTO -> por(v, q, inf + " 0 11 8", inf + " 6 12 8");
                case IGREJA -> por(v, q, inf + " 0 -2 6", inf + " 1 5 6", inf + " 0 13 6", inf + " -1 9 6");
                case ESCOLA -> por(v, q, inf + " 0 0 9", inf + " -10 0 9", inf + " 10 0 9", inf + " 5 0 9", inf + " -5 12 9", inf + " 3 13 9");
                case HOSPITAL -> por(v, q, inf + " 0 12 9", inf + " 0 0 9", inf + " -11 13 9", inf + " 11 13 9", inf + " 4 14 9");
                case BUNKER -> {
                    por(v, q, inf + " 4 9 6");
                    for (int[] c : new int[][] {{-3, -2}, {4, 1}, {0, -6}}) v.add(new Vaga(l.id % 3 == 0 ? "SAQUEADOR" : inf, q.x(c[0], c[1]), l.y - 11, q.z(c[0], c[1]), 6));
                }
                case AVIAO -> por(v, q, inf + " 4 12 9", inf + " -14 9 9", inf + " 18 9 9");
                case HELICOPTERO -> por(v, q, inf + " 3 6 7", inf + " -6 5 7");
                case BATALHA -> por(v, q, inf + " 0 6 12", inf + " 12 4 12", inf + " -12 5 12", inf + " 6 -10 12", "CAO -8 -12 12");
                case COMBOIO -> por(v, q, "SAQUEADOR 0 7 8", "SAQUEADOR 8 6 8", inf + " -9 7 8");
                case PARQUE -> por(v, q, inf + " 0 6 7", inf + " 5 8 7", inf + " -6 7 7");
                case CEMITERIO -> por(v, q, inf + " 0 0 9", inf + " 5 9 9", inf + " -6 9 9", inf + " 0 11 9");
                case TORRE -> por(v, q, l.id % 2 == 0 ? "SAQUEADOR 3 6 5" : inf + " 3 6 5", inf + " -4 6 6");
                case MERCADO -> por(v, q, inf + " 0 14 8", inf + " 0 0 8", inf + " -9 14 8", inf + " 8 14 8");
                case MOTEL -> por(v, q, inf + " 0 6 8", inf + " 9 7 8", "SAQUEADOR -9 8 6", "SAQUEADOR -6 9 6");
                case NAVIO -> por(v, q, inf + " 0 19 9", inf + " -14 18 9", inf + " 13 20 9", inf + " 6 23 9");
                default -> por(v, q, inf + " 0 8 9", inf + " 12 9 9", inf + " -12 8 9");
            }
            return List.copyOf(v);
        });
    }

    private static void por(List<Vaga> v, Pincel q, String... linhas) {
        for (String s : linhas) {
            String[] c = s.split(" ");
            int dx = Integer.parseInt(c[1]), dz = Integer.parseInt(c[2]);
            v.add(new Vaga(c[0], q.x(dx, dz), Integer.MIN_VALUE, q.z(dx, dz), Integer.parseInt(c[3])));
        }
    }

    // ---------------------------------------------------------------- desenho

    static void desenhar(Pedaco p, Lugar l) {
        Pincel q = new Pincel(p, l.x, l.y, l.z, l.giro, l.sal());
        int s = l.sal() >>> 1;
        double g = l.zona == Zona.NUCLEO ? 0.75 : l.zona == Zona.C || l.zona == Zona.D ? 0.55 : 0.38;
        Bloco lona = new Bloco[] {LA_VERDE, LA_MARROM, LA_CINZA, LARANJA}[s & 3];
        switch (l.tipo) {
            case FAMILIA -> {
                roda(q, 10);
                Moldes.tenda(q.em(-7, 0, -6, 0), lona);
                Moldes.tenda(q.em(1, 0, -8, 0), LA_BRANCA);
                Moldes.tenda(q.em(9, 0, -2, 1), LA_MARROM);
                Moldes.fogueirinha(q.em(0, 0, 0, 0));
                Moldes.carro(q.em(-10, 1, 5, 1), s);
                varal(q, -2, 9, 7);
                q.b(6, 1, 6, BARRIL);
                q.b(7, 1, 6, CALDEIRAO);
                q.bau(5, 1, 6, "acampamento");
            }
            case CARAVANA -> {
                roda(q, 11);
                Moldes.caminhao(q.em(-1, 1, -5, 0), new Bloco[] {VERDE, CARRO_AZUL, LARANJA, CARRO_VERMELHO}[s & 3], false);
                for (int x : new int[] {-3, 3}) for (int z : new int[] {1, 5}) q.caixa(x, 1, z, x, 3, z, CERCA);
                for (int x = -4; x <= 4; x++) for (int z = 0; z <= 6; z++) q.b(x, 4, z, x % 2 == 0 ? lona : LA_BRANCA);
                q.caixa(-2, 1, 5, 2, 1, 5, LAJE_TABUA);
                q.b(-2, 1, 1, BARRIL);
                q.b(2, 1, 1, BARRIL);
                q.b(2, 2, 1, TOCHA);
                Moldes.fogueirinha(q.em(7, 0, 1, 0));
                Moldes.tenda(q.em(-9, 0, 2, 3), lona);
            }
            case ENFERMARIA -> {
                Moldes.enfermaria(q);
                Moldes.onibus(q.em(10, 1, -2, 1), BRANCO);
                q.b(-7, 1, 8, BRASEIRO);
                q.b(3, 1, 10, BARRIL);
            }
            case CACADORES -> {
                roda(q, 9);
                Moldes.oca(q.em(-6, 0, -5, 0), 4, TRONCO, LA_MARROM);
                Moldes.oca(q.em(6, 0, -6, 0), 3, TABUA, FENO);
                Moldes.fogueirinha(q.em(0, 0, 0, 0));
                varal(q, 4, 7, 5);
                q.caixa(-7, 1, 5, -7, 3, 5, CERCA);
                q.b(-7, 4, 5, CABECA_DE_JAVALI);
                q.b(-5, 1, 5, OSSO);
                q.bau(6, 1, 3, "acampamento");
            }
            case OFICINA -> {
                roda(q, 12);
                Moldes.galpaoCurvo(q.em(0, 0, -2, 0), 6, 6, SUCATA, true);
                q.b(-3, 1, -5, FORNALHA);
                q.b(-2, 1, -5, FORNALHA);
                q.b(0, 1, -5, BIGORNA);
                q.b(3, 1, -5, MESA);
                q.bau(4, 1, -4, "militar");
                q.caixa(-1, 1, 5, 2, 1, 5, LAJE);
                Moldes.carro(q.em(-9, 1, 3, 1), s);
                Moldes.trator(q.em(9, 1, 0, 1));
                for (int k = 0; k < 4; k++) q.disco(8, 1 + k, -8, 3 - k, k % 2 == 0 ? SUCATA : CHAPA);
                q.b(4, 1, 7, BRASEIRO);
            }
            case DESERTORES -> {
                roda(q, 10);
                Moldes.tenda(q.em(-6, 0, -6, 0), VERDE);
                Moldes.tenda(q.em(4, 0, -7, 0), VERDE);
                Moldes.tanque(q.em(9, 1, 5, 1));
                Moldes.fogueirinha(q.em(0, 0, 0, 0));
                for (int x = -9; x <= -3; x++) q.noChao(x, 1, 8, SACO);
                q.bau(-1, 1, -4, "militar");
            }
            case SAQUEADORES -> {
                roda(q, 13);
                cerco(q, 15, CHAPA, s);
                Moldes.conteiner(q.em(-6, 0, -8, 1), 1, CARRO_VERMELHO, true);
                Moldes.conteiner(q.em(4, 0, -9, 1), 1, SUCATA, true);
                Moldes.conteiner(q.em(3, 0, -9, 1), 4, CARRO_AMARELO, true);
                Moldes.torreDeVigia(q.em(9, 0, 7, 0), 7, TRONCO, CHAPA);
                Moldes.gaiola(q.em(-9, 1, -8 + 0, 1));
                Moldes.onibus(q.em(-10, 1, 3, 1), CARRO_AMARELO);
                q.disco(0, 0, 0, 2, BASALTO);
                q.b(0, 1, 0, BRASEIRO);
                for (int[] c : new int[][] {{4, 2}, {-4, 2}, {3, -4}}) {
                    q.caixa(c[0], 1, c[1], c[0], 3, c[1], CERCA);
                    q.b(c[0], 4, c[1], CAVEIRA);
                }
                q.bau(5, 2, -9, "saque");
                q.bau(3, 5, -9, "militar");
            }
            case COLETORES -> {
                roda(q, 12);
                for (int i = 0; i < 14; i++) {
                    double a = i * Math.PI / 7 + 0.2;
                    if (Math.abs(a - Math.PI / 2) < 0.35) continue;
                    for (int y = 0; y <= 8; y++) q.b((int) Math.round(Math.cos(a) * (13 - y * y * 0.11)), y, (int) Math.round(Math.sin(a) * (13 - y * y * 0.11)), OSSO);
                }
                Moldes.oca(q.em(4, 0, -7, 0), 4, OSSO, LA_CINZA);
                Moldes.gaiola(q.em(-8, 1, -6, 1));
                q.b(0, 1, 0, BRASEIRO);
                for (int k = 0; k < 4; k++) q.disco(7, 1 + k, 4, 2.6 - k * 0.7, k == 3 ? CAVEIRA : OSSO);
                q.bau(5, 1, -8, "nucleo");
                q.bau(3, 1, -8, "saque");
            }
            case FAZENDA -> {
                Moldes.casa(q.em(-14, 0, -10, 0), l.zona, g, "ruina");
                Moldes.silo(q.em(12, 0, -14, 0), 13);
                celeiro(q.em(13, 0, 0, 3), g);
                for (int x = -20; x <= 4; x++) for (int z = 8; z <= 22; z++) {
                    if (!q.tem(x, z)) continue;
                    double a = q.acaso(x, 0, z, 303);
                    q.noChao(x, 0, z, z % 4 == 0 ? CASCALHO : a < 0.3 ? TERRA_SECA : TERRA);
                    q.noChao(x, 1, z, z % 4 != 0 && a > 0.8 ? ARBUSTO_MORTO : AR);
                }
                Moldes.trator(q.em(-4, Math.max(0, q.chao(-4, 14)) + 1, 14, 0));
                espantalho(q, -12, 14);
                Moldes.torreDeAgua(q.em(-2, 0, -20, 0), 9);
                Moldes.cratera(q.em(4, 0, 18, 0), 4, false);
            }
            case CASAS -> {
                Moldes.casa(q.em(-13, q.chao(-13, -6), -6, 0), l.zona, g + 0.15, "ruina");
                Moldes.casa(q.em(12, q.chao(12, -8), -8, 0), l.zona, g + 0.3, "ruina");
                if ((s & 4) == 0) Moldes.casa(q.em(-2, q.chao(-2, 13), 13, 2), l.zona, g + 0.4, "ruina");
                Moldes.cratera(q.em(1, 0, -3, 0), 5, (s & 8) == 0);
                for (int x = -20; x <= 18; x += 13) Moldes.poste(q.em(x, 0, 4, 0), (x + s & 1) == 0);
                Moldes.carro(q.em(6, q.chao(6, 6) + 1, 6, s & 1), s >> 3);
                for (int i = 0; i < 5; i++) Moldes.ossada(q.em(-9 + i * 5, 0, 5 + i % 3, i));
            }
            case POSTO -> postoDeGasolina(q, g);
            case IGREJA -> igreja(q, g);
            case ESCOLA -> escola(q, g);
            case HOSPITAL -> hospital(q, g);
            case BUNKER -> bunker(q, s);
            case AVIAO -> {
                for (int t = -28; t <= 30; t++) for (int k = -4; k <= 4; k++) if (q.tem(t, k)) {
                    int c = q.chao(t, k);
                    for (int y = 1; y <= c; y++) q.b(t, y, k, AR);
                    q.b(t, Math.min(0, c), k, q.acaso(t, 0, k, 304) < 0.5 ? TERRA_SECA : CINZA);
                }
                Moldes.aviao(q);
                Moldes.cratera(q.em(4, 0, 9, 0), 3, true);
                for (int i = 0; i < 7; i++) Moldes.ossada(q.em(-18 + i * 6, 0, 8 - i % 3 * 8, i));
            }
            case HELICOPTERO -> {
                Moldes.cratera(q, 7, true);
                Moldes.helicoptero(q.em(1, q.chao(0, 0) - 2, -1, 0));
            }
            case BATALHA -> {
                Moldes.trincheira(q.em(0, 0, -14, 0), 24);
                Moldes.trincheira(q.em(2, 0, 16, 0), 22);
                for (int i = 0; i < 9; i++) Moldes.cratera(q.em(-22 + i * 5 + (s >> i & 3), 0, (Math.floorMod(s >> i * 2, 15)) - 7, 0), 2 + (s >> i & 3), i % 4 == 0);
                Moldes.tanque(q.em(-13, q.chao(-13, 3) + 1, 3, 1));
                Moldes.tanque(q.em(14, q.chao(14, -4) + 1, -4, 2));
                if ((s & 1) == 0) Moldes.helicoptero(q.em(2, q.chao(2, 24) + 1, 24, 1));
                for (int x = -24; x <= 24; x += 1) if (q.acaso(x, 1, 0, 305) < 0.75) {
                    q.noChao(x, 1, -9, ARAME);
                    q.noChao(x + 1, 1, 10, ARAME);
                }
                for (int i = 0; i < 12; i++) Moldes.ossada(q.em(-20 + i * 4, 0, (i * 7 + s) % 19 - 9, i));
                Moldes.tenda(q.em(-18, q.chao(-18, -21), -21, 0), VERDE);
                q.bau(-17, q.chao(-18, -21) + 1, -22, "militar");
                q.bau(16, q.chao(16, 20) + 1, 20, "militar");
            }
            case COMBOIO -> {
                for (int x = -18; x <= 18; x++) for (int z = -3; z <= 3; z++) q.noChao(x, 0, z, q.acaso(x, 0, z, 306) < 0.7 ? ASFALTO : CASCALHO);
                Moldes.caminhao(q.em(-12, q.chao(-12, 0) + 1, 0, 0), VERDE, true);
                Moldes.caminhao(q.em(2, q.chao(2, 1) + 1, 1, (s & 1) == 0 ? 3 : 0), VERDE, false);
                Moldes.caminhao(q.em(13, q.chao(13, -1) + 1, -1, 2), VERDE, true);
                Moldes.cratera(q.em(-3, 0, -5, 0), 4, true);
                Moldes.cratera(q.em(9, 0, 4, 0), 3, false);
                for (int i = 0; i < 6; i++) Moldes.ossada(q.em(-13 + i * 5, 0, i % 2 == 0 ? 5 : -5, i));
            }
            case PARQUE -> parquinho(q, s);
            case CEMITERIO -> cemiterio(q, s);
            case TORRE -> {
                Moldes.torreDeRadio(q.em(0, 0, -2, 0), 26);
                q.base(-6, 2, -2, 6, 4, CONCRETO);
                q.paredes(-6, 1, 2, -2, 3, 6, CHAPA);
                q.caixa(-6, 4, 2, -2, 4, 6, CHAPA);
                q.caixa(-2, 1, 4, -2, 2, 4, AR);
                q.b(-5, 1, 3, RADIO);
                q.bau(-5, 1, 5, "militar");
            }
            case MERCADO -> mercado(q, g);
            case MOTEL -> motel(q, g, s);
            case NAVIO -> Navios.desenhar(q, s);
            default -> trem(q, s);
        }
    }

    /** Chão batido e plano, com a borda acompanhando o terreno. */
    private static void roda(Pincel q, int r) {
        for (int x = -r - 3; x <= r + 3; x++) for (int z = -r - 3; z <= r + 3; z++) {
            if (!q.tem(x, z)) continue;
            double d = Math.hypot(x, z);
            int c = q.chao(x, z);
            if (d > r + 3) continue;
            int alvo = d <= r ? 0 : (int) Math.round(c * (d - r) / 3);
            for (int y = Math.min(c, alvo) - 1; y < alvo; y++) q.b(x, y, z, TERRA);
            for (int y = alvo + 1; y <= Math.max(c + 1, alvo + 1); y++) q.b(x, y, z, AR);
            q.b(x, alvo, z, q.acaso(x, 0, z, 307) < 0.75 ? TERRA_SECA : CASCALHO);
        }
    }

    private static void varal(Pincel q, int x, int z, int comp) {
        q.caixa(x, 1, z, x, 3, z, CERCA);
        q.caixa(x + comp, 1, z, x + comp, 3, z, CERCA);
        for (int i = 1; i < comp; i++) {
            q.b(x + i, 3, z, CERCA_X);
            if (i % 2 == 0) q.b(x + i, 2, z, i % 4 == 0 ? LA_BRANCA : LA_VERMELHA);
        }
    }

    /** Cerca torta de sucata e estacas, com uma abertura para a frente. */
    private static void cerco(Pincel q, int r, Bloco chapa, int s) {
        for (int x = -r - 3; x <= r + 3; x++) for (int z = -r - 3; z <= r + 3; z++) {
            if (!q.tem(x, z)) continue;
            double a = Math.atan2(z, x), d = Math.hypot(x, z), m = r + Ruido.camadas(a * 3 + 20, s & 63, 1, 2, 308) * 2.2;
            if (Math.abs(d - m) > 0.75 || Math.abs(x) <= 2 && z > 0) continue;
            int h = Ruido.hash(q.x(x, z), q.z(x, z), 309), c = q.chao(x, z), fundo = Math.min(c, 0);
            Bloco b = (h & 7) < 3 ? TRONCO : (h & 7) < 6 ? chapa : SUCATA;
            for (int y = fundo; y <= Math.max(c, 0) + 3 + (h >> 4 & 3); y++) q.b(x, y, z, b);
        }
    }

    private static void espantalho(Pincel q, int x, int z) {
        int c = q.tem(x, z) ? q.chao(x, z) : 0;
        q.b(x, c + 1, z, CERCA);
        q.b(x, c + 2, z, FENO);
        q.b(x, c + 3, z, CABECA_DE_JAVALI);
    }

    private static void celeiro(Pincel q, double g) {
        q.base(-6, -8, 6, 8, 13, TERRA_SECA);
        q.paredes(-6, 1, -8, 6, 5, 8, CARRO_VERMELHO);
        for (int x : new int[] {-6, 6}) for (int z = -8; z <= 8; z += 4) q.caixa(x, 1, z, x, 5, z, BRANCO);
        for (int x = -7; x <= 7; x++) {
            int h = 5 + (int) Math.round(Math.sqrt(49 - x * x) * 0.85);
            q.caixa(x, h, -9, x, h, 9, x % 3 == 0 ? CHAPA : TABUA);
            if (Math.abs(x) < 6) for (int z : new int[] {-8, 8}) q.caixa(x, 6, z, x, h - 1, z, CARRO_VERMELHO);
        }
        q.caixa(-2, 1, 8, 2, 4, 8, AR);
        for (int i = 0; i < 6; i++) q.b(-4 + i % 3, 1 + i / 4, -6 + i / 3, FENO);
        q.bau(4, 1, -6, "ruina");
        q.bombardear(-6, -8, 6, 8, 9, 2 + (int) (g * 3), 3.6);
        q.envelhecer(-7, -9, 7, 9, 12, g * 0.2);
    }

    private static void postoDeGasolina(Pincel q, double g) {
        q.base(-13, -10, 13, 13, 9, ASFALTO);
        // Loja de conveniência.
        q.paredes(-8, 1, -9, 8, 4, -3, BRANCO);
        q.caixa(-8, 5, -9, 8, 5, -3, CHAPA);
        q.caixa(-9, 5, -2, 9, 5, -2, VERMELHO);
        for (int x = -7; x <= 7; x++) if (x % 3 != 0) q.caixa(x, 2, -3, x, 3, -3, VIDRO);
        q.caixa(0, 1, -3, 0, 2, -3, AR);
        for (int x = -6; x <= 6; x += 3) q.caixa(x, 1, -7, x, 2, -6, x % 2 == 0 ? ESTANTE : BARRIL);
        q.bau(7, 1, -8, "ruina");
        q.bau(-7, 1, -8, "carro");
        // Cobertura das bombas, meio caída.
        for (int x : new int[] {-8, 8}) for (int z : new int[] {3, 9}) q.caixa(x, 1, z, x, 6, z, FERRO_BLOCO);
        for (int x = -10; x <= 10; x++) for (int z = 1; z <= 11; z++) {
            int y = x > 2 ? 7 - (x - 2) / 2 : 7;
            q.b(x, y, z, z == 1 || z == 11 || Math.abs(x) == 10 ? VERMELHO : BRANCO);
        }
        for (int x : new int[] {-4, 4}) {
            q.caixa(x, 1, 4, x, 2, 4, VERMELHO);
            q.caixa(x, 1, 8, x, 2, 8, VERMELHO);
            q.b(x, 3, 4, CONCRETO_PRETO);
            q.b(x, 3, 8, CONCRETO_PRETO);
        }
        Moldes.carro(q.em(-1, 1, 6, 1), q.sal);
        q.caixa(12, 1, 11, 12, 9, 11, CHAPA);
        q.caixa(11, 7, 11, 13, 10, 11, CARRO_AMARELO);
        q.bombardear(-10, -9, 10, 11, 6, 2 + (int) (g * 3), 3);
        q.envelhecer(-10, -9, 10, 11, 7, g * 0.18);
        Moldes.cratera(q.em(5, 0, 10, 0), 3, true);
    }

    private static void igreja(Pincel q, double g) {
        q.base(-6, -12, 6, 10, 26, TIJOLO_PEDRA);
        q.paredes(-6, 1, -12, 6, 7, 10, BRANCO);
        for (int z = -9; z <= 7; z += 4) for (int x : new int[] {-6, 6}) {
            q.caixa(x, 3, z, x, 5, z, (z & 4) == 0 ? VIDRO_LIMPO : LARANJA);
            q.caixa(x > 0 ? 7 : -7, 1, z + 2, x > 0 ? 7 : -7, 4, z + 2, TIJOLO_PEDRA);
        }
        for (int x = -7; x <= 7; x++) {
            q.caixa(x, 8 + (7 - Math.abs(x)), -13, x, 8 + (7 - Math.abs(x)), 11, CARRO_VERMELHO);
            for (int z : new int[] {-12, 10}) if (Math.abs(x) < 7) q.caixa(x, 8, z, x, 7 + (7 - Math.abs(x)), z, BRANCO);
        }
        // Torre do sino.
        q.paredes(-2, 1, 9, 2, 20, 13, BRANCO);
        q.caixa(-1, 1, 10, 1, 19, 12, AR);
        for (int x : new int[] {-2, 2}) q.caixa(x, 15, 10, x, 18, 12, AR);
        q.b(0, 18, 11, OURO_BLOCO);
        for (int k = 0; k < 4; k++) q.disco(0, 21 + k, 11, 3 - k, CARRO_VERMELHO);
        q.caixa(0, 25, 11, 0, 28, 11, CERCA);
        q.caixa(-1, 27, 11, 1, 27, 11, CERCA_X);
        q.caixa(0, 1, 13, 0, 3, 13, AR);
        q.caixa(0, 1, 9, 0, 3, 10, AR);
        for (int z = -5; z <= 6; z += 2) for (int x : new int[] {-4, -3, -2, 2, 3, 4}) if (q.acaso(x, 0, z, 311) < 0.75) q.b(x, 1, z, DEGRAU_S);
        q.caixa(0, 0, -10, 0, 0, 9, LA_VERMELHA);
        q.caixa(-3, 1, -10, 3, 1, -9, QUARTZO);
        q.caixa(0, 2, -11, 0, 5, -11, TRONCO_MORTO);
        q.caixa(-1, 4, -11, 1, 4, -11, TRONCO_MORTO);
        q.bau(-4, 1, -11, "ruina");
        q.bau(4, 1, -11, "hospital");
        q.bombardear(-6, -12, 6, 6, 9, 3 + (int) (g * 4), 3.6);
        q.envelhecer(-7, -13, 7, 13, 26, g * 0.15);
    }

    private static void escola(Pincel q, double g) {
        // Dois braços em L e pátio com quadra.
        q.base(-20, -12, 20, -2, 11, CONCRETO);
        q.base(-20, -1, -11, 14, 11, CONCRETO);
        for (int[] c : new int[][] {{-20, -12, 20, -2}, {-20, -1, -11, 14}}) {
            for (int a = 0; a < 2; a++) {
                q.paredes(c[0], 1 + a * 4, c[1], c[2], 4 + a * 4, c[3], CARRO_AMARELO);
                q.caixa(c[0] + 1, 4 + a * 4, c[1] + 1, c[2] - 1, 4 + a * 4, c[3] - 1, CONCRETO);
                for (int x = c[0] + 2; x < c[2]; x++) if (Math.floorMod(x, 4) != 0) for (int z : new int[] {c[1], c[3]}) q.caixa(x, 2 + a * 4, z, x, 3 + a * 4, z, q.acaso(x, a, z, 312) < 0.4 ? VIDRO : AR);
                for (int z = c[1] + 2; z < c[3]; z++) if (Math.floorMod(z, 4) != 0) q.caixa(c[0], 2 + a * 4, z, c[0], 3 + a * 4, z, VIDRO);
            }
        }
        for (int x = -10; x <= 12; x += 8) for (int a = 0; a < 2; a++) {
            q.caixa(x, 1 + a * 4, -11, x, 3 + a * 4, -5, BRANCO);
            // Carteiras e quadro de giz.
            q.caixa(x + 2, 2 + a * 4, -11, x + 5, 3 + a * 4, -11, VERDE);
            for (int i = 0; i < 3; i++) for (int k = 0; k < 2; k++) if (q.acaso(x + i, a, k, 313) < 0.7) {
                q.b(x + 2 + i * 2, 1 + a * 4, -9 + k * 2, LAJE_TABUA);
                q.b(x + 2 + i * 2, 1 + a * 4, -8 + k * 2, DEGRAU_S);
            }
        }
        q.caixa(-15, 1, -2, -14, 3, -1, AR);
        q.caixa(-2, 1, -2, 2, 3, -2, AR);
        q.caixa(-12, 1, 12, -12, 8, 12, ESCADA_O);
        q.caixa(-5, 9, -2, 5, 11, -2, BRANCO);
        for (int x = -4; x <= 4; x += 2) q.b(x, 10, -1, AZUL);
        q.bau(-18, 1, -10, "ruina");
        q.bau(17, 5, -10, "ruina");
        q.bau(-18, 5, 12, "hospital");
        // Quadra.
        q.base(-7, 2, 15, 16, 3, LARANJA);
        q.paredes(-6, 0, 3, 14, 0, 15, BRANCO);
        q.caixa(4, 0, 3, 4, 0, 15, BRANCO);
        for (int x : new int[] {-6, 14}) {
            q.caixa(x, 1, 9, x, 4, 9, FERRO_BLOCO);
            q.caixa(x, 5, 8, x, 6, 10, BRANCO);
        }
        Moldes.onibus(q.em(10, 1, 20, 0), CARRO_AMARELO);
        q.bombardear(-20, -12, 20, -2, 8, 4 + (int) (g * 5), 4.2);
        q.bombardear(-20, 0, -11, 14, 8, 2 + (int) (g * 3), 3.8);
        q.envelhecer(-20, -12, 20, 14, 11, g * 0.14);
        Moldes.cratera(q.em(6, 0, 9, 0), 4, false);
        for (int i = 0; i < 6; i++) Moldes.ossada(q.em(-6 + i * 4, 0, 1 + i % 4 * 5, i));
    }

    private static void hospital(Pincel q, double g) {
        // Bloco principal com as pontas arredondadas, três andares, e uma cruz.
        for (int a = 0; a < 3; a++) for (int x = -17; x <= 17; x++) for (int z = -14; z <= 0; z++) {
            double d = Math.abs(x) <= 10 ? Math.abs(z + 7) : Math.hypot(Math.abs(x) - 10, z + 7);
            if (d > 7.4 || !q.tem(x, z)) continue;
            boolean borda = d > 6.4;
            int y0 = a * 4;
            if (a == 0) {
                q.b(x, 0, z, QUARTZO);
                for (int y = -1; y >= Math.min(0, q.chao(x, z)) - 1; y--) q.b(x, y, z, PEDREGULHO);
                for (int y = 13; y <= q.chao(x, z); y++) q.b(x, y, z, AR);
            }
            for (int y = 1; y <= 3; y++) q.b(x, y0 + y, z, !borda ? AR : y == 2 && Math.floorMod(x + z, 4) != 0 ? q.acaso(x, y0, z, 314) < 0.45 ? VIDRO_LIMPO : AR : BRANCO);
            q.b(x, y0 + 4, z, borda ? VERMELHO : CONCRETO);
        }
        for (int a = 0; a < 3; a++) {
            for (int x = -9; x <= 9; x += 6) if (a > 0 || x != 3 && x != -3) {
                q.caixa(x, 1 + a * 4, -12, x, 3 + a * 4, -8, BRANCO);
                q.b(x + 2, 1 + a * 4, -12, CAMA_CAB_N);
                q.b(x + 2, 1 + a * 4, -11, CAMA_PE_N);
                q.b(x + 3, 1 + a * 4, -12, CALDEIRAO);
            }
            q.b(11, 3 + a * 4, -7, LUZ);
        }
        q.caixa(-13, 1, -6, -13, 13, -6, BRANCO);
        q.caixa(-13, 1, -5, -13, 12, -5, ESCADA);
        q.caixa(-2, 1, 0, 2, 3, 1, AR);
        q.caixa(-4, 4, 1, 4, 4, 5, CHAPA);
        for (int x : new int[] {-4, 4}) q.caixa(x, 1, 5, x, 3, 5, FERRO_BLOCO);
        q.caixa(-1, 8, 1, 1, 14, 1, VERMELHO);
        q.caixa(-3, 10, 1, 3, 12, 1, VERMELHO);
        q.bau(-9, 1, -11, "hospital");
        q.bau(13, 5, -6, "hospital");
        q.bau(-6, 9, -11, "hospital");
        q.bombardear(-16, -14, 16, 0, 12, 4 + (int) (g * 6), 4);
        q.envelhecer(-17, -14, 17, 5, 14, g * 0.15);
        for (int x : new int[] {-11, 11}) Moldes.enfermaria(q.em(x, Math.max(-1, Math.min(1, q.chao(x, 14))), 14 + 0, 0));
        Moldes.onibus(q.em(0, q.chao(0, 9) + 1, 9, 0), BRANCO);
        for (int i = 0; i < 8; i++) Moldes.ossada(q.em(-4 + i % 3 * 4, 0, 11 + i, i));
    }

    /** Entrada discreta em cima; embaixo, corredor, dormitório, sala de máquinas e depósito. */
    private static void bunker(Pincel q, int s) {
        for (int x = -12; x <= 12; x++) for (int z = -11; z <= 8; z++) if (q.tem(x, z)) {
            for (int y = -13; y <= -6; y++) {
                boolean casca = Math.abs(x) == 12 || z == -11 || z == 8 || y == -13 || y == -6 || y == -7;
                q.b(x, y, z, casca || x == -1 && (z < 0 || z > 2) || z == -3 && x > -1 && x != 5 ? CONCRETO : y == -12 ? (x + z) % 2 == 0 ? CHAPA : TIJOLO_PEDRA : AR);
            }
        }
        q.caixa(-1, -11, -7, -1, -10, -6, AR);
        q.caixa(-1, -11, 5, -1, -10, 5, AR);
        // Beliches, cozinha e gerador.
        for (int z = -9; z <= -5; z += 3) for (int x : new int[] {-10, -7, -4}) {
            q.b(x, -11, z, CAMA_CAB_N);
            q.b(x, -11, z + 1, CAMA_PE_N);
        }
        for (int x = -10; x <= -5; x++) q.b(x, -11, 7, x % 3 == 0 ? FORNALHA : x % 3 == 1 ? CALDEIRAO : LAJE);
        q.caixa(-9, -11, 3, -7, -11, 3, LAJE_TABUA);
        for (int x = 2; x <= 10; x += 2) q.caixa(x, -11, -10, x, -9, -9, x % 4 == 0 ? BARRIL : FERRO_BLOCO);
        q.tubo(8, -11, -9, 4, 2, 1, COBRE_VELHO);
        for (int x : new int[] {-6, 3, 9}) for (int z : new int[] {-7, 4}) q.b(x, -8, z, (s >> x + 6 & 3) == 0 ? CORRENTE : LUZ);
        q.bau(3, -11, -8, "militar");
        q.bau(9, -11, -8, "militar");
        q.bau(-10, -11, 5, "acampamento");
        q.bau(10, -11, 7, "bunker");
        // Cúpula na superfície e poço com escada.
        q.disco(4, 0, 4, 5, CONCRETO);
        for (int y = 1; y <= 4; y++) q.anel(4, y, 4, 5.4 - y * 0.7, y == 4 ? 9 : 1.6, y == 2 ? VERDE : CONCRETO);
        q.caixa(2, 1, 3, 5, 3, 5, AR);
        q.caixa(4, 1, 6, 5, 2, 9, AR);
        q.caixa(2, -10, 3, 4, 0, 5, CONCRETO);
        q.caixa(3, -11, 4, 3, 3, 4, ESCADA);
        q.caixa(3, -11, 3, 3, 1, 3, CONCRETO);
        q.caixa(3, -11, 5, 3, -9, 5, AR);
        q.caixa(4, 0, 4, 5, 0, 9, CHAPA);
        q.b(2, 3, 4, LUZ_FRIA);
        for (int x = 0; x <= 8; x++) if (x != 4 && x != 5) q.noChao(x, 1, 11, SACO);
        Moldes.placa(q.em(-6, 0, 6, 0), CARRO_AMARELO);
    }

    private static void parquinho(Pincel q, int s) {
        roda(q, 11);
        // Roda-gigante pequena, parada para sempre.
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            q.b((int) Math.round(Math.cos(a) * 7), 9 + (int) Math.round(Math.sin(a) * 7), -7, CARRO_VERMELHO);
        }
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 4;
            q.viga(Math.cos(a) * 7, 9 + Math.sin(a) * 7, -7, -Math.cos(a) * 7, 9 - Math.sin(a) * 7, -7, FERRO_BLOCO);
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.2;
            if ((s >> i & 3) != 0) q.caixa((int) Math.round(Math.cos(a) * 7), 7 + (int) Math.round(Math.sin(a) * 7), -7, (int) Math.round(Math.cos(a) * 7), 8 + (int) Math.round(Math.sin(a) * 7), -7, i % 2 == 0 ? CARRO_AMARELO : AZUL);
        }
        for (int x : new int[] {-3, 3}) q.viga(x, 1, -5, 0, 9, -6, CHAPA);
        // Balanços, escorregador e gira-gira.
        for (int x : new int[] {-9, -3}) q.caixa(x, 1, 3, x, 4, 3, CERCA);
        q.caixa(-9, 5, 3, -3, 5, 3, TABUA);
        for (int x : new int[] {-7, -5}) {
            q.caixa(x, 3, 3, x, 4, 3, CORRENTE);
            q.b(x, 2, 3, LAJE_TABUA);
        }
        q.caixa(4, 1, 2, 4, 3, 2, CARRO_AZUL);
        for (int k = 0; k < 4; k++) q.b(4, 4 - k, 3 + k, LAJE);
        q.disco(1, 1, 7, 2, VERMELHO);
        q.caixa(1, 1, 7, 1, 2, 7, FERRO_BLOCO);
        Moldes.cratera(q.em(8, 0, 7, 0), 3, false);
        for (int i = 0; i < 4; i++) Moldes.ossada(q.em(-6 + i * 4, 0, 5 + i % 2 * 3, i));
        q.bau(-8, 1, -4, "ruina");
    }

    private static void cemiterio(Pincel q, int s) {
        for (int x = -12; x <= 12; x++) for (int z = -10; z <= 12; z++) {
            boolean beira = Math.abs(x) == 12 || z == -10 || z == 12;
            if (beira && !(z == 12 && Math.abs(x) < 2) && q.acaso(x, 0, z, 315) < 0.8) q.noChao(x, 1, z, MURETA);
        }
        for (int x = -10; x <= 10; x += 4) for (int z = -3; z <= 9; z += 4) {
            int k = Ruido.hash(x, z, s);
            if ((k & 7) == 0) continue;
            q.noChao(x, 1, z, (k & 8) == 0 ? TIJOLO_PEDRA : MURETA);
            if ((k & 16) == 0) q.noChao(x, 2, z, LAJE);
            for (int d = 1; d <= 2; d++) q.noChao(x, 0, z + d, TERRA_SECA);
            if ((k >> 5 & 3) == 0) {
                // Cova aberta por dentro.
                q.noChao(x, 0, z + 1, AR);
                q.noChao(x, 0, z + 2, AR);
                q.noChao(x, -1, z + 1, OSSO);
                q.noChao(x, -1, z + 2, TERRA_SECA);
            } else if ((k >> 7 & 3) == 0) q.noChao(x, 1, z + 1, FLOR);
        }
        q.base(-3, -9, 3, -5, 7, TIJOLO_PEDRA);
        q.paredes(-3, 1, -9, 3, 4, -5, TIJOLO_PEDRA);
        for (int k = 0; k < 4; k++) q.caixa(-3 + k, 5 + k, -9, 3 - k, 5 + k, -5, PEDREGULHO);
        q.caixa(0, 1, -5, 0, 2, -5, AR);
        q.bau(0, 1, -8, "ruina");
        q.b(-2, 1, -8, CAVEIRA);
    }

    private static void mercado(Pincel q, double g) {
        q.base(-15, -11, 15, 6, 9, QUARTZO);
        q.base(-15, 7, 15, 17, 3, ASFALTO);
        q.paredes(-15, 1, -11, 15, 6, 6, BRANCO);
        q.caixa(-15, 7, -11, 15, 7, 6, CHAPA);
        for (int x = -13; x <= 13; x++) if (Math.floorMod(x, 5) != 0) q.caixa(x, 1, 6, x, 3, 6, q.acaso(x, 0, 6, 316) < 0.35 ? VIDRO_LIMPO : AR);
        q.caixa(-15, 5, 7, 15, 6, 7, VERDE);
        for (int x = -9; x <= 9; x += 3) q.b(x, 6, 7, BRANCO);
        // Gôndolas, algumas tombadas.
        for (int x = -12; x <= 12; x += 4) for (int z = -8; z <= 1; z++) {
            double a = q.acaso(x, 0, z, 317);
            if (a < 0.75) q.b(x, 1, z, a < 0.35 ? ESTANTE : LAJE_TABUA);
            if (a < 0.45) q.b(x, 2, z, ESTANTE);
        }
        for (int x = -10; x <= 10; x += 5) q.caixa(x, 1, 3, x, 1, 4, CONCRETO_PRETO);
        for (int x = -13; x <= 13; x += 2) q.caixa(x, 1, -10, x, 2, -10, x % 4 == 1 ? FERRO_BLOCO : BRANCO);
        for (int x : new int[] {-8, 0, 8}) q.b(x, 6, -3, LUZ);
        q.bau(-14, 1, -7, "mercado");
        q.bau(14, 1, -5, "mercado");
        q.bau(3, 1, -9, "mercado");
        for (int x = -12; x <= 12; x += 6) q.caixa(x, 0, 9, x, 0, 14, BRANCO);
        Moldes.carro(q.em(-9, 1, 12, 1), q.sal);
        Moldes.carro(q.em(9, 1, 12, 1), q.sal >> 3);
        q.bombardear(-15, -11, 15, 6, 6, 4 + (int) (g * 4), 4);
        q.envelhecer(-15, -11, 15, 7, 7, g * 0.16);
    }

    private static void motel(Pincel q, double g, int s) {
        q.base(-17, -9, 17, -2, 11, CONCRETO);
        q.base(-17, -1, 17, 9, 3, ASFALTO);
        for (int a = 0; a < 2; a++) {
            q.paredes(-17, 1 + a * 4, -9, 17, 4 + a * 4, -3, a == 0 ? CARRO_AZUL : BRANCO);
            q.caixa(-17, 4 + a * 4, -9, 17, 4 + a * 4, -1, CONCRETO);
            for (int x = -17; x <= 15; x += 5) {
                q.caixa(x, 1 + a * 4, -9, x, 3 + a * 4, -3, BRANCO);
                q.caixa(x + 1, 1 + a * 4, -3, x + 1, 2 + a * 4, -3, AR);
                q.b(x + 3, 2 + a * 4, -3, q.acaso(x, a, 0, 318) < 0.5 ? VIDRO : AR);
                q.b(x + 2, 1 + a * 4, -8, CAMA_CAB_N);
                q.b(x + 2, 1 + a * 4, -7, CAMA_PE_N);
                q.b(x + 3, 1 + a * 4, -8, (s >> x + 17 & 1) == 0 ? BARRIL : ESTANTE);
            }
        }
        for (int x = -17; x <= 17; x++) q.b(x, 5, -1, CERCA_X);
        for (int x = -16; x <= 16; x += 8) q.caixa(x, 1, -1, x, 3, -1, FERRO_BLOCO);
        for (int k = 0; k < 4; k++) q.b(14 - k, 1 + k, 0, DEGRAU_O);
        q.b(10, 5, -1, AR);
        q.b(11, 4, 0, LAJE);
        // Piscina seca.
        for (int x = -13; x <= -3; x++) for (int z = 3; z <= 8; z++) if (Math.hypot((x + 8) / 5.4, (z - 5.5) / 3.2) < 1) {
            q.caixa(x, -1, z, x, 0, z, AR);
            q.b(x, -2, z, CARRO_AZUL);
        }
        q.caixa(13, 1, 8, 13, 9, 8, CHAPA);
        q.caixa(11, 7, 8, 15, 10, 8, VERMELHO);
        q.b(13, 11, 8, OURO_BLOCO);
        Moldes.carro(q.em(5, 1, 5, 1), s);
        q.bau(-15, 1, -8, "ruina");
        q.bau(10, 5, -8, "ruina");
        q.bombardear(-17, -9, 17, -2, 8, 3 + (int) (g * 4), 3.6);
        q.envelhecer(-17, -9, 17, 0, 9, g * 0.15);
    }

    private static void trem(Pincel q, int s) {
        for (int x = -26; x <= 26; x++) {
            q.noChao(x, 0, 0, CASCALHO);
            q.noChao(x, 0, 1, CASCALHO);
            if (q.acaso(x, 0, 0, 319) < 0.8) q.noChao(x, 1, 0, TRILHO_X);
        }
        int[][] v = {{-19, 1, 0}, {-6, 3, 0}, {5, 6, 1}, {17, 1, 0}};
        Bloco[] cor = {VERMELHO, CARRO_AZUL, CARRO_AMARELO, SUCATA};
        for (int i = 0; i < 4; i++) {
            Pincel c = q.em(v[i][0], q.chao(v[i][0], v[i][1]) + 1, v[i][1], v[i][2]);
            for (int t = -5; t <= 5; t++) for (int l = -2; l <= 2; l++) {
                c.b(t, 0, l, Math.abs(l) == 1 && Math.abs(t) > 2 ? CONCRETO_PRETO : CHAPA);
                for (int y = 1; y <= 4; y++) {
                    boolean casca = Math.abs(t) == 5 || Math.abs(l) == 2 || y == 4;
                    c.b(t, y, l, !casca || y < 4 && l == 2 && Math.abs(t) < 2 ? AR : y == 2 && t % 2 == 0 && i < 2 ? VIDRO : cor[(i + (s & 3)) % 4]);
                }
            }
            c.bau(-3, 1, 0, i == 2 ? "militar" : "ruina");
            c.bombardear(-5, -2, 5, 2, 3, 1 + i % 2, 2.6);
        }
        Moldes.cratera(q.em(6, 0, -5, 0), 5, true);
        for (int i = 0; i < 6; i++) Moldes.ossada(q.em(-20 + i * 7, 0, 5 + i % 3, i));
    }
}
