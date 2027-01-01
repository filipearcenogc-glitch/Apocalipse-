package br.aquiaindacresce.obras;

import static br.aquiaindacresce.mundo.Bloco.*;

import br.aquiaindacresce.mundo.Bloco;
import br.aquiaindacresce.mundo.Ruido;
import br.aquiaindacresce.poder.Predio;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** O desenho de cada prédio que produz, nos três tamanhos. Nada aqui vale metal: prédio barato não pode virar ferro na picareta. Também diz onde a gente trabalha e onde ficam os bichos. A frente olha para o sul. */
public final class Industria {
    private Industria() {}

    /** Quanto além da divisa do reino um prédio ainda pode ficar. */
    public static final int ALEM = 28;
    /** Até onde a cava da mina desce. */
    public static final int FUNDO = 5;

    /** Onde a pessoa pisa (y 0 é o chão) e no que ela mexe, a partir do centro. */
    public record Posto(int x, int y, int z, int ax, int ay, int az) {}

    public enum Bicho { VACA, OVELHA, PORCO, GALINHA }

    /** O cercado desta espécie numa fazenda. As vacas entram no celeiro. */
    public static boolean noCercado(Bicho b, int[] v, double x, double z) {
        double dx = x - v[1] - 0.5, dz = z - v[3] - 0.5;
        return switch (b) {
            case VACA, OVELHA -> dx > -13 && dx < -3 && dz > -4 && dz < 10;
            case PORCO -> dx > 7 && dx < 13 && dz > -5 && dz < -1;
            case GALINHA -> dx > 7 && dx < 13 && dz > -10 && dz < -5;
        };
    }

    /** Um bicho e o meio do cercado dele. */
    public record Cria(Bicho bicho, int x, int z) {}

    /** Meia largura, de leste a oeste. */
    public static int lx(Predio p) {
        return switch (p) { case FAZENDA -> 13; case MINA -> 8; case OFICINA -> 9; default -> 10; };
    }

    /** Meia profundidade, de norte a sul. */
    public static int lz(Predio p) {
        return switch (p) { case FAZENDA -> 10; case OFICINA -> 7; default -> 8; };
    }

    public static int altura(int nivel) {
        return 16 + 3 * nivel;
    }

    /** O ponto está no lote deste prédio, contando uma folga em volta? */
    public static boolean contem(Predio p, int[] v, double x, double z, int folga) {
        return Math.abs(x - v[1]) <= lx(p) + folga && Math.abs(z - v[3]) <= lz(p) + folga;
    }

    public static List<Posto> postos(Predio p, int tamanho) {
        List<Posto> l = new ArrayList<>();
        switch (p) {
            case FABRICA -> {
                l.add(new Posto(2, 0, -6, 3, 1, -6));
                l.add(new Posto(-6, 0, 7, -7, 1, 7));
                l.add(new Posto(-1, 0, -2, -2, 1, -2));
                if (tamanho > 1) {
                    l.add(new Posto(2, 0, -2, 3, 1, -2));
                    l.add(new Posto(-8, 0, -5, -8, 1, -6));
                }
            }
            case FAZENDA -> {
                l.add(new Posto(-2, 0, 6, -3, 1, 6));
                l.add(new Posto(5, 0, 4, 5, 1, 3));
                l.add(new Posto(10, 0, 5, 10, 1, 6));
                l.add(new Posto(-7, 0, -7, -7, 1, -8));
                l.add(new Posto(6, 0, -4, 7, 1, -4));
            }
            case MINA -> {
                l.add(new Posto(-2, -4, -4, -2, -3, -5));
                l.add(new Posto(-6, 0, 6, -6, 1, 7));
                l.add(new Posto(2, -4, -4, 2, -3, -5));
                l.add(new Posto(1, -5, -7, 1, -3, -8));
            }
            case OFICINA -> {
                l.add(new Posto(-6, 0, -3, -6, 1, -4));
                l.add(new Posto(6, 0, -5, 6, 1, -6));
                l.add(new Posto(2, 0, -2, 1, 1, -2));
                l.add(new Posto(-7, 0, -5, -7, 1, -6));
            }
            case QUARTEL -> {
                l.add(new Posto(-8, 0, 2, -8, 2, 3));
                l.add(new Posto(3, 0, 1, 9, 2, 1));
                l.add(new Posto(-6, 0, 2, -6, 2, 3));
                l.add(new Posto(3, 0, 3, 9, 2, 3));
                if (tamanho > 1) l.add(new Posto(-4, 0, 2, -4, 2, 3));
            }
        }
        return l;
    }

    /** Quanto bicho cada fazenda cria. */
    public static List<Cria> gado(int tamanho) {
        List<Cria> l = new ArrayList<>();
        for (int i = 0; i < 2 + tamanho; i++) l.add(new Cria(Bicho.VACA, -8 + i % 3, 2 + i % 2 * 2));
        for (int i = 0; i < tamanho; i++) l.add(new Cria(Bicho.OVELHA, -7 + i, 8));
        for (int i = 0; i < 1 + tamanho; i++) l.add(new Cria(Bicho.PORCO, 9 + i % 3, -3));
        for (int i = 0; i < 2 + tamanho; i++) l.add(new Cria(Bicho.GALINHA, 9 + i % 3, -6));
        return l;
    }

    /** Precisa de apoio ou escorre: vai por último. */
    private static final Set<Bloco> SOLTOS = EnumSet.of(AGUA, TRIGO, CENOURA, BATATA, BETERRABA, TRILHO_X, TRILHO_Z, LAMPIAO, TOCHA, LUZ_FRIA, ESCADA, TAPETE, PARA_RAIOS, CAPIM);

    static void desenhar(Obra o, Predio tipo, Marco.Tema tema, List<Planta.Peca> saida) {
        Folha f = riscar(o, tipo, o.nivel + 1, tema);
        Map<Lugar, Bloco> velho = o.nivel == 0 ? Map.of() : riscar(o, tipo, o.nivel, tema).m;
        int lx = lx(tipo), lz = lz(tipo);
        List<Planta.Peca> vagos = new ArrayList<>(), cheios = new ArrayList<>();
        // Fundação até o chão e o mato de cima.
        List<Planta.Peca> base = new ArrayList<>();
        Planta.base(o, base, lx, lz, 9, CONCRETO);
        for (Planta.Peca q : base) {
            Lugar l = new Lugar(q.x() - o.x, q.y() - o.y, q.z() - o.z);
            if (f.m.containsKey(l)) continue;
            if (q.abrir()) f.m.put(l, AR);
            else cheios.add(q);
        }
        // O que era do tamanho menor e não faz parte do novo sai.
        velho.forEach((l, b) -> { if (b != AR) f.m.putIfAbsent(l, AR); });
        f.m.forEach((l, b) -> (b == AR ? vagos : cheios).add(new Planta.Peca(o.x + l.x, o.y + l.y, o.z + l.z, b, b == AR)));
        vagos.stream().sorted(Comparator.comparingInt((Planta.Peca q) -> -q.y()).thenComparingInt(Industria::quadra)).forEach(saida::add);
        cheios.stream().sorted(Comparator.comparingInt((Planta.Peca q) -> SOLTOS.contains(q.bloco()) ? 1 : 0).thenComparingInt(Planta.Peca::y).thenComparingInt(Industria::quadra)).forEach(saida::add);
    }

    /** Quem constrói acaba um canto antes de ir para o outro. */
    private static int quadra(Planta.Peca q) {
        int a = Math.floorDiv(q.x(), 7), b = Math.floorDiv(q.z(), 7);
        return a * 1000 + (Math.floorMod(a, 2) == 0 ? b : -b);
    }

    private static Folha riscar(Obra o, Predio tipo, int t, Marco.Tema tema) {
        Folha f = new Folha(t, tema);
        switch (tipo) {
            case FABRICA -> fabrica(f);
            case FAZENDA -> fazenda(f);
            case MINA -> mina(f);
            case OFICINA -> oficina(f);
            case QUARTEL -> quartel(f);
        }
        return f;
    }

    private record Lugar(int x, int y, int z) {}

    /** A folha de desenho: um lugar, um bloco, e vale o último. */
    private static final class Folha {
        final Map<Lugar, Bloco> m = new LinkedHashMap<>();
        final int t;
        final Marco.Tema tema;

        Folha(int t, Marco.Tema tema) {
            this.t = t;
            this.tema = tema;
        }

        /** Material do reino, se ele tem um; senão o do desenho. */
        Bloco par(Bloco meu) {
            return tema == null ? meu : tema.parede();
        }

        Bloco det(Bloco meu) {
            return tema == null ? meu : tema.detalhe();
        }

        Bloco pano() {
            return tema == null ? LA_VERMELHA : tema.pano();
        }

        Bloco luz() {
            return tema == null ? TOCHA : tema.luz();
        }

        void b(int x, int y, int z, Bloco b) {
            m.put(new Lugar(x, y, z), b);
        }

        void cx(int x1, int y1, int z1, int x2, int y2, int z2, Bloco b) {
            for (int y = y1; y <= y2; y++) for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) b(x, y, z, b);
        }

        /** Só as quatro paredes. */
        void oco(int x1, int y1, int z1, int x2, int y2, int z2, Bloco b) {
            for (int y = y1; y <= y2; y++) for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++)
                if (x == x1 || x == x2 || z == z1 || z == z2) b(x, y, z, b);
        }

        /** Telhado de duas águas com a cumeeira de norte a sul. A largura precisa ser ímpar. */
        void telhadoZ(int x1, int x2, int z1, int z2, int y) {
            for (int i = 0; x1 + i <= x2 - i; i++) for (int z = z1; z <= z2; z++) {
                if (x1 + i == x2 - i) b(x1 + i, y + i, z, TELHA);
                else {
                    b(x1 + i, y + i, z, TELHA_L);
                    b(x2 - i, y + i, z, TELHA_O);
                }
            }
        }

        /** O mesmo, com a cumeeira de leste a oeste. */
        void telhadoX(int x1, int x2, int z1, int z2, int y) {
            for (int i = 0; z1 + i <= z2 - i; i++) for (int x = x1; x <= x2; x++) {
                if (z1 + i == z2 - i) b(x, y + i, z1 + i, TELHA);
                else {
                    b(x, y + i, z1 + i, TELHA_S);
                    b(x, y + i, z2 - i, TELHA_N);
                }
            }
        }

        void poste(int x, int z) {
            cx(x, 1, z, x, 3, z, CERCA);
            b(x, 4, z, luz());
        }

        /** Carro velho de 3 por 5, de frente para o sul. */
        void carro(int x, int y, int z, Bloco cor, int gasto) {
            for (int a = -1; a <= 1; a++) for (int c = -2; c <= 2; c++) {
                if (Ruido.acaso(x + a, y, z + c, 73) * 100 < gasto && a != 0) continue;
                b(x + a, y, z + c, a != 0 && Math.abs(c) == 1 ? CONCRETO_PRETO : cor);
                if (Math.abs(c) < 2 && Ruido.acaso(x + a, y + 1, z + c, 74) * 100 >= gasto) b(x + a, y + 1, z + c, c == 1 || a != 0 && c == 0 ? VIDRO : cor);
            }
        }
    }

    // ---------------------------------------------------------------- fazenda

    private static void fazenda(Folha f) {
        f.cx(-13, 0, -10, 13, 0, 10, GRAMA);
        for (int x = -13; x <= 13; x++) {
            f.b(x, 1, -10, CERCA);
            if (Math.abs(x) > 1) f.b(x, 1, 10, CERCA);
        }
        for (int z = -9; z <= 9; z++) {
            f.b(-13, 1, z, CERCA);
            f.b(13, 1, z, CERCA);
        }
        // Porteira.
        for (int x : new int[] {-2, 2}) f.cx(x, 1, 10, x, 4, 10, TRONCO);
        f.cx(-3, 5, 10, 3, 5, 10, TRONCO_X);
        f.cx(-1, 6, 10, 1, 6, 10, f.pano());
        f.b(-1, 4, 10, LAMPIAO);
        f.b(1, 4, 10, LAMPIAO);
        f.cx(-1, 0, -9, 1, 0, 10, CAMINHO);
        f.cx(-3, 0, -8, -2, 0, -5, CAMINHO);
        f.cx(2, 0, -4, 6, 0, -1, CAMINHO);
        celeiro(f);
        pasto(f);
        criacao(f);
        lavoura(f);
        silo(f);
        if (f.t == 1) poco(f);
        else catavento(f);
        f.poste(-2, -3);
        f.poste(-2, 9);
        if (f.t >= 2) f.poste(2, -9);
        if (f.t >= 3) estufa(f);
    }

    private static void celeiro(Folha f) {
        Bloco p = f.par(MADEIRA_VERMELHA), branco = f.det(QUARTZO);
        f.cx(-12, 0, -9, -4, 0, -1, TIJOLO_PEDRA);
        f.cx(-11, 0, -8, -5, 0, -2, TERRA_SECA);
        f.cx(-11, 1, -8, -5, 9, -2, AR);
        f.oco(-12, 1, -9, -4, 4, -1, p);
        for (int x : new int[] {-12, -4}) for (int z : new int[] {-9, -1}) f.cx(x, 1, z, x, 4, z, branco);
        // Empenas.
        for (int z : new int[] {-9, -1}) for (int y = 5; y <= 8; y++) f.cx(-12 + y - 4, y, z, -4 - y + 4, y, z, p);
        f.telhadoZ(-13, -3, -10, 0, 4);
        // Portão para o pasto, com moldura, e a porta do feno em cima.
        f.cx(-10, 1, -1, -6, 4, -1, branco);
        f.cx(-9, 1, -1, -7, 3, -1, AR);
        f.cx(-9, 5, -1, -7, 7, -1, branco);
        f.b(-8, 6, -1, FARDO);
        f.b(-8, 5, -1, FARDO);
        f.b(-8, 8, 0, TRONCO_Z);
        f.b(-8, 7, 0, CORRENTE);
        // Entrada de gente, pelo lado do caminho.
        f.cx(-4, 1, -8, -4, 4, -5, branco);
        f.cx(-4, 1, -7, -4, 3, -6, AR);
        for (int z : new int[] {-7, -5, -3}) f.cx(-12, 2, z, -12, 3, z, VIDRO_CLARO);
        for (int x : new int[] {-10, -6}) f.cx(x, 2, -9, x, 3, -9, VIDRO_CLARO);
        // Baia separada do depósito.
        f.cx(-11, 1, -4, -5, 1, -4, CERCA);
        f.b(-8, 1, -4, PORTAO);
        // Mezanino com feno.
        f.cx(-11, 5, -8, -5, 5, -5, TABUA);
        f.cx(-10, 6, -8, -6, 6, -7, FARDO);
        f.cx(-9, 7, -8, -7, 7, -8, FARDO);
        f.cx(-11, 1, -8, -10, 2, -8, FARDO);
        f.b(-11, 1, -7, FARDO);
        f.b(-9, 1, -8, BARRIL);
        f.b(-8, 1, -8, BARRIL);
        f.b(-7, 1, -8, COMPOSTEIRA);
        f.b(-5, 1, -8, SACO);
        f.b(-6, 1, -8, SACO);
        f.b(-6, 2, -8, SACO);
        f.b(-8, 4, -6, LAMPIAO);
        f.cx(-11, 5, -3, -5, 5, -3, TRONCO_X);
        f.b(-8, 4, -3, LAMPIAO);
        f.b(-11, 1, -3, CALDEIRAO_AGUA);
        f.b(-5, 1, -3, FARDO);
        f.b(-8, 10, -1, PARA_RAIOS);
    }

    private static void pasto(Folha f) {
        f.cx(-3, 1, -1, -3, 1, 9, CERCA);
        f.b(-3, 1, 1, PORTAO_L);
        f.cx(-4, 1, 3, -4, 1, 4, CALDEIRAO_AGUA);
        f.cx(-4, 1, 6, -4, 1, 7, FARDO);
        f.cx(-12, 0, 7, -10, 0, 8, AREIA);
        f.cx(-12, 0, 7, -11, 0, 8, AGUA);
        // Uma árvore viva para dar sombra.
        for (int x = -13; x <= -9; x++) for (int y = 4; y <= 6; y++) for (int z = 1; z <= 5; z++)
            if (Math.hypot(Math.hypot(x + 11, (y - 4.6) * 1.2), z - 3) < 2.5) f.b(x, y, z, FOLHA);
        f.cx(-11, 1, 3, -11, 5, 3, TRONCO_CARVALHO);
        for (int i = 0; i < 12; i++) {
            int x = -12 + Math.floorMod(Ruido.hash(i, 3, 75), 8), z = Math.floorMod(Ruido.hash(i, 4, 75), 10);
            if (!f.m.containsKey(new Lugar(x, 1, z)) && f.m.get(new Lugar(x, 0, z)) == GRAMA) f.b(x, 1, z, CAPIM);
        }
    }

    private static void criacao(Folha f) {
        f.cx(7, 1, -9, 7, 1, -1, CERCA);
        f.cx(8, 1, -5, 12, 1, -5, CERCA);
        f.b(7, 1, -7, PORTAO_L);
        f.b(7, 1, -2, PORTAO_L);
        for (int x = 8; x <= 12; x++) for (int z = -9; z <= -2; z++) if (z != -5) f.b(x, 0, z, z > -5 ? Ruido.acaso(x, z, 76) < 0.6 ? LAMA : TERRA_SECA : Ruido.acaso(x, z, 76) < 0.5 ? TERRA_SECA : GRAMA);
        // Galinheiro.
        Bloco p = f.par(MADEIRA_VERMELHA);
        f.cx(10, 1, -9, 12, 2, -8, p);
        f.b(11, 1, -8, AR);
        f.b(11, 1, -9, FARDO);
        f.cx(9, 3, -9, 12, 3, -7, LAJE_TABUA);
        // Cocho e abrigo dos porcos.
        f.b(8, 1, -4, COMPOSTEIRA);
        f.b(8, 1, -3, CALDEIRAO_AGUA);
        for (int z : new int[] {-4, -2}) f.cx(12, 1, z, 12, 2, z, CERCA);
        f.cx(11, 3, -4, 12, 3, -2, LAJE_TABUA);
    }

    private static void lavoura(Folha f) {
        f.cx(2, 1, -1, 12, 1, -1, CERCA);
        f.cx(2, 1, 0, 2, 1, 9, CERCA);
        f.cx(2, 1, 4, 2, 1, 5, AR);
        for (int x = 3; x <= 12; x++) for (int z = 0; z <= 9; z++) {
            if (z == 4 || z == 5) f.b(x, 0, z, CAMINHO);
            else if (x == 7) f.b(x, 0, z, AGUA);
            else if (x < 12) {
                f.b(x, 0, z, TERRA_ARADA);
                f.b(x, 1, z, x < 5 || x > 9 && f.t < 2 ? TRIGO : x < 7 ? CENOURA : x < 10 ? BATATA : BETERRABA);
            } else {
                f.b(x, 0, z, TERRA);
                if (z % 3 == 1) f.b(x, 1, z, ABOBORA);
            }
        }
        f.cx(2, 0, 4, 2, 0, 5, CAMINHO);
        // Espantalho.
        f.b(9, 0, 7, TERRA);
        f.b(9, 1, 7, CERCA);
        f.b(9, 2, 7, FARDO);
        f.b(8, 2, 7, CERCA);
        f.b(10, 2, 7, CERCA);
        f.b(9, 3, 7, CABECA_DE_JAVALI);
    }

    private static void silo(Folha f) {
        int alto = f.t == 1 ? 6 : f.t == 2 ? 11 : 15;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            int m = Math.max(Math.abs(x), Math.abs(z));
            if (Math.abs(x) + Math.abs(z) == 4) continue;
            f.b(4 + x, 0, -7 + z, CONCRETO);
            for (int y = 1; y <= alto; y++) f.b(4 + x, y, -7 + z, m < 2 && Math.abs(x) + Math.abs(z) < 2 ? AR : y % 4 == 0 ? BRANCO : COBRE_VELHO);
            f.b(4 + x, alto + 1, -7 + z, m == 2 ? LAJE : COBRE_VERDE);
            if (m < 2) f.b(4 + x, alto + 2, -7 + z, x == 0 && z == 0 ? COBRE_VERDE : LAJE);
        }
        f.cx(4, 1, -4, 4, alto, -4, ESCADA);
    }

    private static void poco(Folha f) {
        f.cx(3, 1, -3, 5, 1, -1, MURETA);
        f.b(4, 1, -2, AR);
        f.b(4, 0, -2, AGUA);
        f.cx(3, 2, -2, 3, 3, -2, CERCA);
        f.cx(5, 2, -2, 5, 3, -2, CERCA);
        f.cx(3, 4, -3, 5, 4, -1, LAJE_TABUA);
        f.b(4, 3, -2, CORRENTE);
    }

    private static void catavento(Folha f) {
        f.b(4, 0, -2, AGUA);
        for (int x : new int[] {3, 5}) for (int z : new int[] {-3, -1}) f.cx(x, 1, z, x, 9, z, TRONCO);
        for (int y : new int[] {4, 7}) f.oco(3, y, -3, 5, y, -1, CERCA);
        for (int y : new int[] {4, 7}) for (int x : new int[] {3, 5}) for (int z : new int[] {-3, -1}) f.b(x, y, z, TRONCO);
        f.cx(4, 1, -2, 4, 9, -2, CORRENTE);
        f.cx(3, 10, -3, 5, 10, -1, TABUA);
        f.cx(4, 11, -2, 4, 12, -2, TRONCO);
        f.b(4, 12, -3, TRONCO_Z);
        f.cx(4, 12, -4, 4, 13, -4, f.pano());
        // Pás.
        for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) {
            boolean reta = x == 0 || y == 0, quina = Math.abs(x) == Math.abs(y) && Math.abs(x) <= 2;
            if (reta || quina) f.b(4 + x, 12 + y, -1, x == 0 && y == 0 ? BRANCO : quina && !reta ? LA_CINZA : LA_BRANCA);
        }
    }

    /** Vidro por cima da lavoura inteira: cresce até no inverno de cinza. */
    private static void estufa(Folha f) {
        int[] h = {4, 5, 6, 6, 7, 7, 7, 7, 6, 6, 5, 4};
        for (int z = -1; z <= 10; z++) {
            boolean arco = Math.floorMod(z + 1, 11) == 0 || z == 2 || z == 7;
            for (int i = 0; i < 12; i++) {
                int x = 2 + i;
                f.b(x, h[i], z, arco ? BRANCO : VIDRO_CLARO);
                if (i == 0 || i == 11) {
                    f.b(x, 1, z, arco ? BRANCO : f.det(TIJOLO_PEDRA));
                    f.cx(x, 2, z, x, 3, z, arco ? BRANCO : VIDRO_CLARO);
                } else if (z == -1 || z == 10) {
                    f.b(x, 1, z, f.det(TIJOLO_PEDRA));
                    f.cx(x, 2, z, x, h[i] - 1, z, VIDRO_CLARO);
                }
            }
        }
        f.cx(2, 1, 4, 2, 3, 5, AR);
        for (int z : new int[] {1, 4, 8}) f.b(7, 6, z, LAMPIAO);
    }

    // ---------------------------------------------------------------- fábrica

    private static void fabrica(Folha f) {
        Bloco p = f.par(TIJOLO), coluna = f.det(TIJOLO_PEDRA);
        for (int x = -10; x <= 10; x++) for (int z = -8; z <= 8; z++) f.b(x, 0, z, Ruido.acaso(x, z, 77) < 0.25 ? CASCALHO : ASFALTO);
        f.cx(-10, 0, -8, 4, 0, 2, CONCRETO);
        f.cx(-9, 1, -7, 3, 10, 1, AR);
        f.oco(-10, 1, -8, 4, 1, 2, TIJOLO_PEDRA);
        f.oco(-10, 2, -8, 4, 6, 2, p);
        for (int z : new int[] {-8, 2}) for (int x : new int[] {-9, -8, -6, -5, 2, 3}) f.cx(x, 3, z, x, 5, z, VIDRO);
        for (int x : new int[] {-3, -2, 0, 1}) f.cx(x, 3, -8, x, 5, -8, VIDRO);
        for (int z : new int[] {-6, -5, -1, 0}) f.cx(-10, 3, z, -10, 5, z, VIDRO);
        for (int z : new int[] {-8, 2}) for (int x : new int[] {-10, -7, -4, 1, 4}) f.cx(x, 1, z, x, 6, z, coluna);
        f.cx(-10, 1, -3, -10, 6, -3, coluna);
        // Telhado em dente de serra: vidro para o leste, telha para o oeste.
        for (int s = -10; s <= 0; s += 5) for (int z = -8; z <= 2; z++) {
            for (int i = 0; i < 4; i++) {
                f.b(s + i, 7 + i, z, TELHA_L);
                if (z == -8 || z == 2) f.cx(s + i, 6, z, s + i, 6 + i, z, p);
            }
            f.cx(s + 4, 7, z, s + 4, 9, z, z == -8 || z == 2 ? p : VIDRO_CLARO);
            f.b(s + 4, 10, z, TELHA);
        }
        // Portão listrado.
        for (int y = 1; y <= 5; y++) for (int x = -4; x <= 1; x++) if (x == -4 || x == 1 || y == 5) f.b(x, y, 2, (x + y & 1) == 0 ? AMARELO : CONCRETO_PRETO);
        f.cx(-3, 1, 2, 0, 4, 2, AR);
        for (int i = 0; i < f.t; i++) chamine(f, 7, -6 + 4 * i, 12 + 3 * f.t - i * 2);
        forno(f, -6);
        if (f.t >= 2) forno(f, -2);
        f.b(0, 1, -6, CALDEIRAO_LAVA);
        f.cx(0, 4, -6, 0, 6, -6, CORRENTE);
        f.cx(-9, 7, -6, 3, 7, -6, TRONCO_X);
        f.cx(-9, 7, -1, 3, 7, -1, TRONCO_X);
        for (int x : new int[] {-7, -2, 2}) f.b(x, 6, -1, LAMPIAO);
        f.b(-5, 6, -6, LAMPIAO);
        // Esteira do pátio até o moedor.
        f.cx(-2, 1, -5, -2, 1, 7, LAJE_PRETA);
        f.cx(-3, 1, -7, -1, 2, -6, BRANCO);
        f.b(-2, 2, -6, MAGMA);
        f.cx(-3, 3, -7, -1, 3, -6, FUNIL);
        // Chapas prontas.
        f.cx(-9, 1, -1, -8, f.t, 0, CHAPA);
        if (f.t >= 2) f.cx(-7, 1, 0, -6, f.t - 1, 0, COBRE_VELHO);
        f.b(-9, 1, -3, BARRIL);
        f.b(-9, 2, -3, BARRIL);
        f.b(-9, 1, -2, BARRIL);
        if (f.t >= 2) {
            // Prensa.
            for (int x : new int[] {-9, -7}) f.cx(x, 1, -6, x, 4, -6, BRANCO);
            f.cx(-9, 5, -6, -7, 5, -6, CHAPA);
            f.b(-8, 4, -6, CHAPA);
            f.b(-8, 3, -6, PISTAO);
            f.b(-8, 1, -6, BIGORNA);
        }
        // Pátio de ferro-velho.
        f.carro(-8, 1, 6, CARRO_VERMELHO, 15);
        if (f.t >= 2) f.carro(-8, 3, 6, COBRE_VELHO, 20);
        f.b(-10, 1, 4, CONCRETO_PRETO);
        f.b(-10, 1, 5, CONCRETO_PRETO);
        f.b(-10, 2, 4, CONCRETO_PRETO);
        f.b(-10, 1, 8, CARRO_AMARELO);
        f.carro(3, 1, 6, CARRO_AMARELO, f.t == 1 ? 45 : 10);
        f.b(1, 1, 8, BARRIL);
        f.b(5, 1, 8, CARRO_AZUL);
        f.poste(-4, 3);
        f.poste(0, 8);
        if (f.t >= 2) {
            // Ponte do ímã.
            for (int x : new int[] {-10, -5}) f.cx(x, 1, 6, x, 8, 6, BRANCO);
            f.cx(-10, 9, 6, -4, 9, 6, CHAPA);
            f.cx(-8, 7, 6, -8, 8, 6, CORRENTE);
            f.cx(-9, 6, 5, -7, 6, 7, CONCRETO_PRETO);
        }
        if (f.t >= 3) {
            // Caminhão de carga cheio.
            f.cx(8, 1, 5, 10, 1, 8, CONCRETO_PRETO);
            f.cx(8, 2, 5, 10, 2, 6, CHAPA);
            f.cx(8, 3, 5, 10, 3, 5, COBRE_VELHO);
            f.cx(8, 2, 7, 10, 3, 8, f.tema == null ? VERMELHO : f.tema.parede());
            f.cx(8, 3, 8, 10, 3, 8, VIDRO);
            // Passarela por cima dos fornos.
            f.cx(-9, 5, 0, -5, 5, 1, CHAPA);
            f.cx(-9, 6, -0, -5, 6, 0, GRADE_X);
            f.cx(-4, 1, 1, -4, 5, 1, ESCADA_N);
        }
    }

    private static void chamine(Folha f, int x, int z, int alto) {
        for (int y = 1; y <= alto; y++) f.cx(x - 1, y, z - 1, x + 1, y, z + 1, y == alto - 2 || y == alto - 3 ? CONCRETO_PRETO : y < 3 ? TIJOLO_PEDRA : TIJOLO);
        f.oco(x - 1, alto + 1, z - 1, x + 1, alto + 1, z + 1, CONCRETO_PRETO);
        f.b(x, alto + 1, z, BRASEIRO_ALTO);
        if (z < 2) f.cx(4, 5, z, 5, 5, z, COBRE_VELHO);
    }

    private static void forno(Folha f, int z) {
        for (int a = -1; a <= 1; a++) {
            f.b(3, 1, z + a, FORNALHA_O);
            f.b(3, 2, z + a, a == 0 ? MAGMA : TIJOLO);
            f.b(3, 3, z + a, TIJOLO);
        }
        f.b(3, 4, z, TIJOLO);
    }

    // ---------------------------------------------------------------- mina

    /** Quanto a cava desce nesta coluna; 0 fora dela. */
    private static int cava(int x, int z) {
        if (z < -4 || z > 3 || Math.abs(x) > 6) return 0;
        return switch (Math.max(Math.abs(x), z + 3)) { case 6 -> 1; case 5, 4 -> 2; case 3 -> 3; case 2 -> 4; default -> FUNDO; };
    }

    private static Bloco rocha(int x, int y, int z) {
        double a = Ruido.acaso(x, y, z, 72);
        return y > -2 ? a < 0.5 ? TERRA_SECA : PEDREGULHO : a < 0.08 ? CARVAO : a < 0.18 ? COBRE : a < 0.4 ? PEDREGULHO : PEDRA;
    }

    private static void mina(Folha f) {
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
            int d = cava(x, z);
            for (int y = -d; y <= 0; y++) f.b(x, y, z, y == -d ? d == 0 ? Ruido.acaso(x, z, 78) < 0.4 ? CASCALHO : TERRA_SECA : rocha(x, y, z) : AR);
        }
        // A parede do fundo, com a boca do túnel e as galerias.
        for (int x = -6; x <= 6; x++) for (int y = -FUNDO; y < 0; y++) f.b(x, y, -5, rocha(x, y, -5));
        tunel(f, -1, 1);
        if (f.t >= 2) tunel(f, -5, -2);
        if (f.t >= 3) tunel(f, 2, 5);
        f.cx(-1, -4, -5, 1, -2, -5, AR);
        for (int x : new int[] {-2, 2}) f.cx(x, -4, -5, x, -2, -5, TRONCO);
        f.cx(-2, -1, -5, 2, -1, -5, TRONCO_X);
        f.b(-2, -3, -5, CARVAO);
        f.b(2, -3, -5, COBRE);
        f.b(1, -3, -8, COBRE);
        f.cx(0, -4, -7, 0, -4, -3, TRILHO_Z);
        f.b(-1, -2, -6, LAMPIAO);
        // Cerca na beira, com a entrada no sul.
        for (int z = -5; z <= 4; z++) for (int x : new int[] {-7, 7}) f.b(x, 1, z, CERCA);
        for (int x = -7; x <= 7; x++) {
            f.b(x, 1, -5, CERCA);
            if (Math.abs(x) > 1) f.b(x, 1, 4, CERCA);
        }
        for (int x : new int[] {-5, 5}) for (int z : new int[] {1}) {
            f.b(x, -1, z, CERCA);
            f.b(x, 0, z, TOCHA);
        }
        torre(f);
        // Trilho, minério separado e vagonete.
        f.cx(-8, 1, 5, 8, 1, 5, TRILHO_X);
        f.cx(-8, 1, 7, -5, 1, 8, PEDREGULHO);
        f.cx(-7, 2, 8, -6, 2, 8, CARVAO);
        f.b(-6, 1, 7, COBRE);
        f.b(-7, 1, 7, COBRE);
        f.poste(-3, 6);
        f.poste(3, 8);
        deposito(f);
        if (f.t == 1) {
            f.cx(5, 1, 7, 6, 1, 8, BARRIL);
            f.b(5, 2, 8, BARRIL);
            f.b(7, 1, 8, TRONCO_X);
        }
        if (f.t >= 2) baias(f);
        if (f.t >= 3) britador(f);
        else if (f.t == 2) {
            f.cx(5, 1, 7, 7, 2, 8, BARRIL);
            f.b(4, 1, 8, CHAPA);
        }
    }

    /** Um trecho de galeria de x1 a x2, com a rocha toda em volta fechada. */
    private static void tunel(Folha f, int x1, int x2) {
        for (int x = x1 - 1; x <= x2 + 1; x++) for (int z = -8; z <= -6; z++) for (int y = -FUNDO; y <= -1; y++) {
            boolean dentro = x >= x1 && x <= x2 && z >= -7 && y >= -4 && y <= -2;
            Lugar l = new Lugar(x, y, z);
            if (dentro) f.b(x, y, z, AR);
            else if (f.m.get(l) != AR) f.b(x, y, z, y == -FUNDO ? PEDREGULHO : rocha(x, y, z));
        }
        if (x1 == -1) return;
        int ponta = x1 < 0 ? x1 : x2, meio = (x1 + x2) / 2;
        f.cx(meio, -1, -7, meio, -1, -6, TRONCO_Z);
        f.b(meio, -2, -7, LAMPIAO);
        f.b(ponta, -4, -7, BARRIL);
        f.b(ponta + Integer.signum(ponta), -3, -6, COBRE);
        f.b(ponta + Integer.signum(ponta), -2, -6, CARVAO);
    }

    /** O guincho: quatro pernas, a roda lá em cima e o balde pendurado na cava. */
    private static void torre(Folha f) {
        int h = f.t == 1 ? 8 : 11;
        for (int x : new int[] {-3, 3}) for (int z : new int[] {-7, -5}) f.cx(x, 1, z, x, h, z, f.t == 3 ? f.det(BRANCO) : TRONCO);
        for (int y = 4; y < h; y += 4) {
            for (int z : new int[] {-7, -5}) f.cx(-2, y, z, 2, y, z, TRONCO_X);
            for (int x : new int[] {-3, 3}) f.b(x, y, -6, TRONCO_Z);
        }
        f.cx(-3, h, -7, 3, h, -5, TABUA);
        for (int x : new int[] {-1, 1}) {
            f.cx(x, h, -4, x, h, -2, TRONCO_Z);
            f.cx(x, h + 1, -4, x, h + 3, -4, TRONCO);
        }
        for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            double d = Math.hypot(y, z);
            if (d > 1.9 && d < 2.5) f.b(0, h + 3 + y, -4 + z, CHAPA);
            else if (d < 1.9 && (y == 0 || z == 0)) f.b(0, h + 3 + y, -4 + z, d == 0 ? BRANCO : CERCA);
        }
        f.cx(0, -2, -2, 0, h + 1, -2, CORRENTE);
        f.b(0, -3, -2, CALDEIRAO);
        f.cx(-3, h + 1, -7, -2, h + 2, -7, f.pano());
        f.b(3, h + 1, -7, f.luz());
    }

    /** Casa das ferramentas; do tamanho 2 em diante, casa de máquinas com chaminé. */
    private static void deposito(Folha f) {
        Bloco p = f.par(f.t == 1 ? TABUA : SUCATA);
        f.cx(4, 0, -8, 8, 0, -5, f.t == 1 ? TABUA : CONCRETO);
        f.oco(4, 1, -8, 8, 3, -5, p);
        for (int x : new int[] {4, 8}) for (int z : new int[] {-8, -5}) f.cx(x, 1, z, x, 3, z, TRONCO);
        f.cx(5, 1, -7, 7, 3, -6, AR);
        f.cx(6, 1, -5, 6, 2, -5, AR);
        f.b(8, 2, -6, VIDRO_CLARO);
        f.cx(4, 4, -8, 8, 4, -5, f.t == 1 ? LAJE_TABUA : LAJE);
        f.b(5, 1, -7, BARRIL);
        f.b(7, 1, -7, f.t == 1 ? MESA : FORNALHA_S);
        f.b(5, 2, -7, TOCHA);
        // O acesso passa por dentro da cerca.
        f.b(6, 1, -4, AR);
        if (f.t >= 2) {
            f.cx(7, 2, -7, 7, 7 + f.t, -7, TIJOLO);
            f.b(7, 8 + f.t, -7, BRASEIRO_ALTO);
        }
    }

    private static void baias(Folha f) {
        f.cx(-8, 1, -8, -4, 2, -8, f.par(SUCATA));
        for (int x : new int[] {-8, -6, -4}) f.cx(x, 1, -7, x, 2, -6, f.par(SUCATA));
        f.cx(-7, 1, -7, -7, 2, -7, CARVAO);
        f.b(-7, 1, -6, CARVAO);
        f.cx(-5, 1, -7, -5, 2, -7, COBRE);
        f.b(-5, 1, -6, COBRE);
        for (int x : new int[] {-8, -4}) f.cx(x, 3, -8, x, 3, -6, TRONCO);
        f.cx(-8, 4, -8, -4, 4, -6, LAJE);
    }

    private static void britador(Folha f) {
        f.cx(5, 1, 6, 8, 4, 8, f.det(CHAPA));
        f.cx(5, 2, 6, 7, 2, 6, MAGMA);
        f.cx(5, 5, 7, 7, 5, 8, FUNIL);
        f.cx(8, 5, 8, 8, 7, 8, TIJOLO);
        f.b(8, 8, 8, BRASEIRO_ALTO);
        // Esteira que sobe até o moedor.
        for (int i = 0; i <= 4; i++) {
            f.b(i, 1 + i, 7, CONCRETO_PRETO);
            if (i > 1) f.cx(i, 1, 7, i, i, 7, CERCA);
        }
        f.b(5, 1, 5, AR);
        f.cx(-8, 1, 5, 8, 1, 5, TRILHO_X);
    }

    // ---------------------------------------------------------------- oficina

    private static void oficina(Folha f) {
        Bloco p = f.par(f.t == 3 ? CHAPA : SUCATA), viga = f.det(f.t == 1 ? TRONCO : BRANCO);
        int[] h = {5, 6, 7, 7, 7, 7, 6, 5};
        for (int x = -9; x <= 9; x++) for (int z = -7; z <= 7; z++) f.b(x, 0, z, z <= 0 ? CONCRETO : Math.abs(x) == 3 && z % 2 == 0 ? AMARELO : ASFALTO);
        f.cx(-8, 1, -6, 8, 6, -1, AR);
        for (int x = -9; x <= 9; x++) {
            boolean costela = Math.floorMod(x, 6) == 3;
            for (int i = 0; i < 8; i++) {
                f.b(x, h[i], i - 7, costela ? viga : f.t == 1 ? CHAPA : COBRE_VERDE);
                // Sem fresta entre um degrau e outro.
                if (i > 0 && h[i - 1] < h[i]) f.b(x, h[i] - 1, i - 7, costela ? viga : CHAPA);
                if (i < 7 && h[i + 1] < h[i]) f.b(x, h[i] - 1, i - 7, costela ? viga : CHAPA);
                if (Math.abs(x) == 9) f.cx(x, 1, i - 7, x, h[i] - 1, i - 7, p);
            }
            f.cx(x, 1, -7, x, 4, -7, costela ? viga : p);
            f.b(x, 4, 0, costela ? viga : (x & 1) == 0 ? AMARELO : CONCRETO_PRETO);
            if (costela) f.cx(x, 1, 0, x, 4, 0, viga);
        }
        for (int x : new int[] {-6, -5, 0, 5, 6}) f.cx(x, 2, -7, x, 3, -7, VIDRO_CLARO);
        for (int x : new int[] {-9, 9}) f.cx(x, 2, -4, x, 3, -3, VIDRO_CLARO);
        for (int x : new int[] {-6, 0, 6}) {
            f.b(x, 6, -4, CORRENTE);
            f.b(x, 5, -4, LAMPIAO);
        }
        // Forja.
        f.b(-6, 1, -4, BIGORNA);
        f.b(-8, 1, -6, FORNALHA_S);
        f.b(-7, 1, -6, FORNALHA_S);
        f.b(-8, 2, -6, TIJOLO);
        f.b(-7, 2, -6, TIJOLO);
        f.cx(-8, 3, -6, -8, 9, -6, TIJOLO);
        f.b(-8, 10, -6, BRASEIRO_ALTO);
        f.b(-5, 1, -6, CALDEIRAO_AGUA);
        f.b(-8, 1, -3, FERRARIA);
        f.b(-8, 1, -2, REBOLO);
        f.b(-4, 1, -6, BARRIL);
        f.b(-4, 2, -6, BARRIL);
        // O carro em montagem avança junto com a oficina.
        for (int x : new int[] {-2, 2}) f.cx(x, 1, -4, x, 3, -4, BRANCO);
        for (int x = -1; x <= 1; x++) for (int z = -5; z <= -1; z++) {
            f.b(x, 1, z, x != 0 && (z == -4 || z == -2) ? CONCRETO_PRETO : f.t == 1 && x != 0 ? AR : f.t == 3 ? f.det(CHAPA) : CARRO_AZUL);
            if (f.t >= 2 && z > -5 && z < -1) f.b(x, 2, z, z == -2 ? VIDRO : f.t == 3 ? f.det(CHAPA) : CARRO_AZUL);
        }
        if (f.t == 1) f.b(0, 2, -4, FORNALHA);
        if (f.t >= 3) f.b(0, 3, -3, TORRETA);
        // Bancada de armas.
        f.b(5, 1, -6, SERRA);
        f.b(6, 1, -6, MESA);
        f.b(7, 1, -6, FERRARIA);
        f.cx(8, 1, -6, 8, 3, -5, BARRIL);
        f.b(4, 1, -6, BARRIL);
        f.b(8, 1, -2, TRONCO_CARVALHO);
        f.b(8, 2, -2, BONECO);
        if (f.t >= 2) {
            f.b(8, 1, -4, SACO);
            f.b(8, 2, -4, SACO);
            f.b(4, 2, -6, BARRIL);
            f.cx(3, 1, -6, 3, 2, -5, ESTANTE);
        }
        // Pátio.
        f.carro(-6, 1, 4, CARRO_VERMELHO, 25);
        for (int[] q : new int[][] {{-9, 2, 2}, {-9, 3, 1}, {-9, 7, 3}, {-3, 7, 2}}) f.cx(q[0], 1, q[1], q[0], q[2], q[1], CONCRETO_PRETO);
        f.poste(-3, 1);
        f.poste(3, 7);
        if (f.t == 1) f.cx(6, 1, 5, 7, 1, 6, BARRIL);
        else {
            // Tanque de combustível e bomba.
            for (int x = 5; x <= 9; x++) for (int y = 2; y <= 4; y++) for (int z = 4; z <= 6; z++) if (y == 3 || z == 5) f.b(x, y, z, x == 7 ? BRANCO : VERMELHO);
            for (int x : new int[] {5, 9}) f.b(x, 1, 5, BRANCO);
            f.b(4, 1, 5, VERMELHO);
            f.b(4, 2, 5, BRANCO);
        }
        if (f.t >= 3) {
            // Blindado pronto para sair.
            f.carro(0, 1, 4, f.par(CHAPA), 0);
            f.cx(-1, 2, 6, 1, 2, 6, ARAME);
            f.b(0, 3, 4, TORRETA);
            for (int x = -7; x <= 7; x++) if (Math.floorMod(x, 6) != 3) f.cx(x, 8, -4, x, 8, -3, PAINEL_VELHO);
            f.cx(8, 7, -4, 8, 11, -4, CERCA);
            f.b(8, 12, -4, PARA_RAIOS);
        }
    }

    // ---------------------------------------------------------------- quartel

    private static void quartel(Folha f) {
        Bloco p = f.par(f.t == 1 ? TRONCO : f.t == 2 ? SUCATA : CHAPA), viga = f.det(f.t == 3 ? BRANCO : TRONCO);
        for (int x = -10; x <= 10; x++) for (int z = -8; z <= 8; z++) f.b(x, 0, z, Math.abs(x) <= 1 && z > -3 ? CASCALHO : Ruido.acaso(x, z, 79) < 0.2 ? CASCALHO : TERRA_SECA);
        f.oco(-10, 1, -8, 10, 4, 8, p);
        for (int x = -10; x <= 10; x += 2) f.b(x, 5, 8, p);
        for (int z = -1; z <= 8; z += 2) for (int x : new int[] {-10, 10}) f.b(x, 5, z, p);
        // Portão.
        f.cx(-1, 1, 8, 1, 4, 8, AR);
        for (int x : new int[] {-2, 2}) {
            f.cx(x, 1, 8, x, 6, 8, viga);
            f.b(x, 7, 8, f.luz());
        }
        f.cx(-2, 5, 8, 2, 5, 8, TRONCO_X);
        f.cx(-1, 6, 8, 1, 6, 8, f.pano());
        alojamento(f, p, viga);
        // Bonecos de pancada.
        for (int x = -8; x <= (f.t == 1 ? -6 : -4); x += 2) {
            f.b(x, 1, 3, TRONCO_CARVALHO);
            f.b(x, 2, 3, BONECO);
        }
        // Linha de tiro.
        for (int z = 1; z <= (f.t == 1 ? 3 : 5); z += 2) {
            f.b(9, 1, z, FARDO);
            f.b(9, 2, z, ALVO);
            f.b(4, 1, z, SACO);
        }
        f.b(4, 1, 0, CERCA);
        f.b(4, 1, 2, CERCA);
        f.b(4, 1, 4, CERCA);
        // Bandeira.
        f.cx(-3, 1, 0, -3, 9, 0, CERCA);
        f.cx(-2, 8, 0, 0, 9, 0, f.pano());
        // Pista de obstáculos.
        f.cx(-9, 1, 6, -9, 1, 7, SACO);
        f.cx(-7, 1, 5, -7, 1, 7, TRONCO_Z);
        f.cx(-5, 1, 5, -5, 2, 5, TRONCO);
        if (f.t >= 2) {
            // Torres do portão.
            for (int l : new int[] {-1, 1}) guarita(f, l * 4, 7, 7, p, viga, false);
        } else f.poste(5, 7);
        if (f.t >= 3) {
            for (int l : new int[] {-1, 1}) guarita(f, l * 9, 7, 9, p, viga, true);
            // Mirante no alto do alojamento.
            f.oco(-2, 8, -7, 2, 11, -3, p);
            f.cx(-1, 8, -6, 1, 11, -4, AR);
            f.cx(-1, 10, -3, 1, 10, -3, VIDRO_CLARO);
            f.cx(-1, 10, -7, 1, 10, -7, VIDRO_CLARO);
            f.cx(-2, 12, -7, 2, 12, -3, f.det(CHAPA));
            for (int x = -2; x <= 2; x += 2) for (int z : new int[] {-7, -3}) f.b(x, 13, z, p);
            f.b(0, 13, -5, TORRETA);
            f.b(0, 11, -5, LUZ);
        }
    }

    private static void alojamento(Folha f, Bloco p, Bloco viga) {
        f.cx(-9, 0, -7, 9, 0, -3, TABUA);
        f.cx(-9, 1, -7, 9, 6, -4, AR);
        f.cx(-9, 1, -3, 9, 5, -3, p);
        for (int z : new int[] {-8, -3}) for (int x : new int[] {-10, -3, 3, 10}) f.cx(x, 1, z, x, 5, z, viga);
        f.cx(-9, 5, -8, 9, 5, -8, p);
        for (int x : new int[] {-10, 10}) {
            f.cx(x, 5, -7, x, 5, -3, p);
            f.cx(x, 6, -6, x, 6, -4, p);
            f.b(x, 7, -5, p);
        }
        f.telhadoX(-10, 10, -8, -2, 5);
        for (int x : new int[] {-7, 0, 7}) f.cx(x, 1, -3, x, 2, -3, AR);
        for (int x : new int[] {-9, -5, -2, 2, 5, 9}) f.cx(x, 2, -3, x, 3, -3, VIDRO_CLARO);
        for (int x : new int[] {-8, -5, 5, 8}) f.b(x, 3, -8, VIDRO_CLARO);
        for (int x : new int[] {-3, 3}) {
            f.cx(x, 1, -7, x, 4, -4, TABUA);
            f.cx(x, 1, -5, x, 2, -5, AR);
        }
        f.cx(-9, 6, -5, 9, 6, -5, TRONCO_X);
        for (int x : new int[] {-6, 0, 6}) {
            f.b(x, 5, -5, CORRENTE);
            f.b(x, 4, -5, LAMPIAO);
        }
        // Camas de um lado, armas do outro, a mesa do comando no meio.
        for (int x = -9; x <= (f.t == 1 ? -7 : -5); x += 2) {
            f.b(x, 1, -7, CAMA_CAB_N);
            f.b(x, 1, -6, CAMA_PE_N);
            f.b(x + 1, 1, -7, BARRIL);
        }
        f.b(-1, 1, -7, ESTANTE);
        f.b(0, 1, -7, MESA);
        f.b(0, 2, -7, REBOLO);
        f.b(1, 1, -7, ESTANTE);
        f.b(1, 2, -7, TOCHA);
        f.cx(8, 1, -7, 9, f.t, -7, BARRIL);
        f.b(7, 1, -7, FERRARIA);
        f.b(6, 1, -7, REBOLO);
        f.b(4, 1, -7, TRONCO_CARVALHO);
        f.b(4, 2, -7, BONECO);
        if (f.t >= 2) f.cx(9, 1, -6, 9, 2, -6, SACO);
    }

    /** Torre de três por três, oca, com escada por dentro. */
    private static void guarita(Folha f, int x, int z, int alto, Bloco p, Bloco viga, boolean canhao) {
        f.oco(x - 1, 1, z - 1, x + 1, alto, z + 1, p);
        for (int a : new int[] {-1, 1}) for (int c : new int[] {-1, 1}) f.cx(x + a, 1, z + c, x + a, alto + 3, z + c, viga);
        f.cx(x, 1, z - 1, x, 2, z - 1, AR);
        f.cx(x, 1, z, x, alto, z, ESCADA_N);
        for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) if ((a == 0) != (c == 0)) f.b(x + a, alto + 1, z + c, SACO);
        f.cx(x - 1, alto + 4, z - 1, x + 1, alto + 4, z + 1, f.det(CHAPA));
        f.b(x, alto + 3, z, LAMPIAO);
        if (canhao) f.b(x, alto + 5, z, TORRETA);
    }
}
