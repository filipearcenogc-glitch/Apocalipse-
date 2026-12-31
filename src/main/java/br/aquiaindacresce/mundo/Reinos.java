package br.aquiaindacresce.mundo;

import static br.aquiaindacresce.mundo.Bloco.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Os cinco reinos, cada um com a cara de quem manda. Em todos eles o trono fica em (0, -7), o rei em (0, -3) e o comerciante em (6, 16),
 * porque o resto do mod conta com isso; todo o resto muda.
 */
public final class Reinos {
    private Reinos() {}

    /** Lados com estrada: norte, leste, sul, oeste. */
    private static boolean[] portoes(Zona z) {
        return switch (z) {
            case A -> new boolean[] {true, true, true, false};
            case B -> new boolean[] {true, false, true, false};
            case C -> new boolean[] {false, true, true, true};
            case D -> new boolean[] {false, false, true, true};
            default -> new boolean[] {true, true, true, true};
        };
    }

    /** O sítio original deste ponto central, ou nulo quando não é um dos cinco. */
    public static Ilha.Sitio sitio(int x, int z) {
        for (Ilha.Sitio s : Ilha.SITIOS) if (s.tipo() == Ilha.Tipo.REINO && s.x() == x && s.z() == z) return s;
        return null;
    }

    /** Quanto falta (negativo) ou sobra (positivo) para a muralha, saindo do centro. */
    public static double alemDoMuro(Ilha.Sitio s, double x, double z) {
        return Math.hypot(x - s.x(), z - s.z()) - muro(s, Math.atan2(z - s.z(), x - s.x()));
    }

    /** Portões deste reino: {x, z, para fora em x, para fora em z, lado}, em blocos do mundo. */
    public static List<int[]> entradas(Ilha.Sitio s) {
        List<int[]> l = new ArrayList<>();
        for (int i = 0; i < 4; i++) if (portoes(s.zona())[i]) {
            int r = (int) Math.round(muro(s, Math.atan2(LADO[i][1], LADO[i][0])));
            l.add(new int[] {s.x() + LADO[i][0] * r, s.z() + LADO[i][1] * r, LADO[i][0], LADO[i][1], i});
        }
        return l;
    }

    /** Pontos da muralha onde fica um vigia, longe dos portões: {x, z} no eixo do muro. */
    public static List<double[]> ameias(Ilha.Sitio s, int quantas) {
        List<double[]> l = new ArrayList<>();
        for (int i = 0; i < quantas; i++) {
            double a = (i + 0.5) * 2 * Math.PI / quantas + 0.13;
            // Ninguém fica pendurado no vão do portão: anda de lado até achar muro.
            for (int k = 0; k < 12; k++, a += 0.05) {
                double r = muro(s, a);
                if (!noPortao(s.zona(), (int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r), 9)) break;
            }
            l.add(new double[] {a, muro(s, a)});
        }
        return l;
    }

    /** Tira as pontas do hexágono de cima das estradas. */
    private static final double GIRO_DO_COVIL = 0.26;
    private static final int[][] LADO = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    /** Distância do centro até a muralha em cada direção. Nenhuma é redonda nem quadrada. */
    static double muro(Ilha.Sitio s, double ang) {
        double r = s.raio();
        if (s.zona() == Zona.D) {
            double fatia = Math.PI / 3, a = Math.abs(((ang + GIRO_DO_COVIL) % fatia + fatia) % fatia - fatia / 2);
            return r * 0.9 * Math.cos(fatia / 2) / Math.cos(fatia / 2 - a);
        }
        double n = Ruido.camadas(Math.cos(ang) * 3 + 9, Math.sin(ang) * 3 + 9, s.zona() == Zona.C ? 0.8 : 1.6, 2, s.x() & 255);
        return r * (0.87 + n * (s.zona() == Zona.B ? 0.12 : 0.09));
    }

    /** Onde cada soldado fica, em relação ao centro. Sempre os mesmos lugares. */
    public static List<int[]> postos(Ilha.Sitio s) {
        List<int[]> l = new ArrayList<>(List.of(new int[] {4, 1}, new int[] {-4, 1}));
        boolean[] p = portoes(s.zona());
        for (int i = 0; i < 4; i++) if (p[i]) {
            int d = (int) muro(s, Math.atan2(LADO[i][1], LADO[i][0])) - 7;
            l.add(new int[] {LADO[i][0] * d + LADO[i][1] * 5, LADO[i][1] * d + LADO[i][0] * 5});
            if (l.size() < 9) l.add(new int[] {LADO[i][0] * d - LADO[i][1] * 5, LADO[i][1] * d - LADO[i][0] * 5});
        }
        for (int k = 0; l.size() < 13; k++) {
            double a = 0.4 + k * 2.39996;
            int r = 22 + k * 5 % 8;
            l.add(new int[] {(int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r)});
        }
        return l;
    }

    static void desenhar(Pincel q, Ilha.Sitio s) {
        muralha(q, s);
        switch (s.zona()) {
            case A -> alfandega(q, s);
            case B -> tocaVerde(q, s);
            case C -> forja(q, s);
            case D -> covil(q, s);
            default -> ossario(q, s);
        }
        // Lugar de gente fica sempre livre e com chão.
        for (int[] c : postos(s)) livre(q, c[0], c[1], 1);
        livre(q, 6, 16, 1);
        livre(q, 0, -3, 1);
        livre(q, 0, 2, 1);
    }

    private static void livre(Pincel q, int x, int z, int r) {
        for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) {
            q.caixa(x + a, 1, z + b, x + a, 3, z + b, AR);
            if (q.tem(x + a, z + b) && (q.ler(x + a, 0, z + b) == AR || q.ler(x + a, 0, z + b) == AGUA)) q.b(x + a, 0, z + b, TERRA_SECA);
        }
    }

    // ---------------------------------------------------------------- muralhas

    private static boolean noPortao(Zona zona, int dx, int dz, int meia) {
        boolean[] p = portoes(zona);
        return Math.abs(dx) <= meia && p[dz < 0 ? 0 : 2] || Math.abs(dz) <= meia && p[dx > 0 ? 1 : 3];
    }

    private static final Bloco[] CORES = {CARRO_VERMELHO, CARRO_AZUL, CARRO_AMARELO, LARANJA, VERDE, AZUL, SUCATA};

    private static void muralha(Pincel q, Ilha.Sitio s) {
        int m = s.raio() + 8;
        Zona zona = s.zona();
        for (int dx = -m; dx <= m; dx++) for (int dz = -m; dz <= m; dz++) {
            if (!q.tem(dx, dz)) continue;
            double d = Math.hypot(dx, dz);
            if (d < s.raio() * 0.68 || d > m) continue;
            double ang = Math.atan2(dz, dx), t = d - muro(s, ang);
            if (Math.abs(t) > 7 || noPortao(zona, dx, dz, 4)) continue;
            double arco = ang * s.raio();
            int fundo = Math.min(0, q.chao(dx, dz)) - 1, sorte = Ruido.hash(s.x() + dx, s.z() + dz, 41);
            switch (zona) {
                case A -> {
                    // Contêineres empilhados, um andar desencontrado do outro.
                    if (Math.abs(t) > 1.7) continue;
                    int altos = 2 + Math.floorMod(Ruido.hash((int) Math.floor(arco / 7), 1, 42), 2);
                    for (int y = fundo; y <= 0; y++) q.b(dx, y, dz, CONCRETO);
                    for (int y = 1; y <= altos * 3; y++) {
                        int andar = (y - 1) / 3;
                        double a = arco + andar * 3.5;
                        int id = (int) Math.floor(a / 7);
                        boolean junta = a - id * 7 < 1.1;
                        q.b(dx, y, dz, junta ? CONCRETO_PRETO : (y - 1) % 3 == 1 && (sorte & 3) == 0 ? CHAPA : CORES[Math.floorMod(Ruido.hash(id, andar, 43), CORES.length)]);
                    }
                    if (t > 0 && (sorte & 3) == 0) q.b(dx, altos * 3 + 1, dz, ARAME);
                }
                case B -> {
                    if (Math.abs(t) <= 0.75) for (int y = fundo; y <= 6 + Math.floorMod(sorte, 5); y++) q.b(dx, y, dz, TRONCO);
                    else if (t < -0.7 && t > -2.8) {
                        q.b(dx, 5, dz, LAJE_TABUA);
                        if (Math.floorMod(sorte, 9) == 0) q.caixa(dx, 1, dz, dx, 4, dz, TRONCO);
                    } else if (t > 2 && t < 5.5) {
                        // Fosso com estacas.
                        for (int y = Math.max(0, q.chao(dx, dz)) + 1; y > -3; y--) q.b(dx, y, dz, AR);
                        q.b(dx, -3, dz, PODZOL);
                        if (Math.floorMod(sorte, 4) == 0) q.caixa(dx, -2, dz, dx, -1 + (sorte >> 5 & 1), dz, CERCA);
                    }
                }
                case C -> {
                    double grosso = 2.4 + Ruido.camadas(arco, 0, 6, 2, 44);
                    if (Math.abs(t) > grosso) continue;
                    int alt = (int) (8 + Ruido.camadas(arco, 5, 9, 2, 45) * 5 - Math.abs(t));
                    boolean cano = Math.floorMod((int) Math.floor(arco), 11) == 0;
                    for (int y = fundo; y <= alt + (cano ? 5 : 0); y++) {
                        double a = q.acaso(dx, y, dz, 46);
                        q.b(dx, y, dz, cano && t > -0.8 ? COBRE_VELHO : a < 0.42 ? SUCATA : a < 0.72 ? CHAPA : a < 0.85 ? TIJOLO : a < 0.89 ? MAGMA : CONCRETO_PRETO);
                    }
                    if (!cano && (sorte & 3) == 0) q.b(dx, alt + 1, dz, CERCA);
                }
                case D -> {
                    double base = 3.2;
                    for (int y = fundo; y <= 12; y++) {
                        double meia = Math.max(1.6, base - Math.max(0, y) * 0.3);
                        if (t > meia || t < -1.6) continue;
                        q.b(dx, y, dz, y == 9 && t > meia - 1.1 && Math.floorMod((int) Math.floor(arco), 7) < 3 ? LUZ : y == 8 || y == 10 ? CONCRETO_PRETO : y >= 11 ? (t > 0.6 ? CONCRETO : AR) : BRANCO);
                    }
                    if (t > 0.6 && t <= 1.6) q.b(dx, 13, dz, Math.floorMod(sorte, 5) == 0 ? PARA_RAIOS : GRADE_X);
                }
                default -> {
                    if (Math.abs(t) > 1.6) continue;
                    int alt = 3 + Math.floorMod(sorte, 3);
                    for (int y = fundo; y <= alt; y++) {
                        double a = q.acaso(dx, y, dz, 47);
                        q.b(dx, y, dz, a < 0.4 ? OSSO : a < 0.7 ? CONCRETO : a < 0.9 ? CINZA : NETHER);
                    }
                    if (Math.floorMod(sorte, 6) == 0) q.b(dx, alt + 1, dz, CAVEIRA);
                }
            }
        }
        if (zona == Zona.D) for (int i = 0; i < 6; i++) {
            // Bastiões nas pontas do hexágono.
            double a = i * Math.PI / 3 + Math.PI / 6 - GIRO_DO_COVIL, r = muro(s, a) - 1;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            if (!q.toca(x, z, 9)) continue;
            for (int y = -2; y <= 15; y++) q.anel(x, y, z, 5 + Math.max(0, 5 - y) * 0.35, y > 0 && y < 14 && y != 9 ? 1.4 : 9, y == 12 ? LUZ : y == 14 ? CONCRETO_PRETO : BRANCO);
            q.anel(x, 16, z, 5, 1, GRADE_X);
            q.b(x, 16, z, TORRETA);
        }
        if (zona == Zona.NUCLEO) for (int i = 0; i < 40; i++) {
            // Costelas gigantes que se fecham por cima do muro.
            double a = i * Math.PI / 20 + 0.08, r = muro(s, a);
            if (noPortao(zona, (int) (Math.cos(a) * r), (int) (Math.sin(a) * r), 6)) continue;
            int alt = 11 + Math.floorMod(Ruido.hash(i, 3, 48), 6);
            for (int y = 0; y <= alt; y++) {
                double d = r + 2.5 * Math.sin(y * Math.PI / alt * 0.9) - (double) (y * y) / (alt * alt) * 7;
                int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
                q.b(x, y, z, OSSO);
                if (y < alt * 0.6) q.b((int) Math.round(Math.cos(a) * (d + 1)), y, (int) Math.round(Math.sin(a) * (d + 1)), OSSO);
            }
        }
        for (int i = 0; i < 4; i++) if (portoes(zona)[i]) {
            int r = (int) Math.round(muro(s, Math.atan2(LADO[i][1], LADO[i][0])));
            if (q.toca(LADO[i][0] * r, LADO[i][1] * r, 16)) portao(q.em(LADO[i][0] * r, 0, LADO[i][1] * r, i + 2), zona);
        }
    }

    /** O sul do pincel aponta para fora do reino. */
    private static void portao(Pincel q, Zona zona) {
        q.caixa(-4, 1, -4, 4, 5, 6, AR);
        q.caixa(-4, 0, -4, 4, 0, 6, zona == Zona.D ? CONCRETO : ASFALTO);
        switch (zona) {
            case A -> {
                // Praça de pedágio: cabines, cobertura iluminada e placa.
                for (int l : new int[] {-1, 1}) {
                    q.caixa(l * 6, 1, -2, l * 8, 3, 2, BRANCO);
                    q.caixa(l * 5, 1, -2, l * 5, 1, 2, VERMELHO);
                    q.caixa(l * 5, 2, -2, l * 5, 3, 2, VIDRO_LIMPO);
                    q.caixa(l * 6, 1, 0, l * 7, 2, 1, AR);
                    q.caixa(l * 8, 1, 4, l * 8, 7, 4, CARRO_AMARELO);
                    q.caixa(l * 8, 1, -4, l * 8, 7, -4, CARRO_AMARELO);
                    q.caixa(l * 4, 1, 3, l * 4, 1, 3, FERRO_BLOCO);
                }
                q.caixa(-10, 8, -6, 10, 8, 6, CARRO_AMARELO);
                q.caixa(-10, 9, 6, 10, 10, 6, CONCRETO_PRETO);
                for (int x = -9; x <= 9; x += 3) {
                    q.b(x, 7, 0, LUZ);
                    q.b(x, 9, 6, OURO_BLOCO);
                }
                q.caixa(-4, 2, 4, -1, 2, 4, VERMELHO);
            }
            case B -> {
                for (int l : new int[] {-1, 1}) {
                    for (int y = -2; y <= 14; y++) q.disco(l * 6, y, 0, y < 3 ? 1.8 : 1.2, TRONCO_CARVALHO);
                    q.viga(l * 6, 12, 0, l * 1, 9, 4, TRONCO);
                    q.b(l * 5, 5, 1, CABECA_DE_JAVALI);
                    q.b(l * 4, 6, 2, TOCHA);
                }
                q.caixa(-6, 8, 0, 6, 8, 0, TRONCO_X);
                q.caixa(-7, 9, -1, 7, 9, 1, TABUA);
                q.caixa(-7, 10, 1, 7, 10, 1, CERCA);
                for (int x = -3; x <= 3; x += 2) q.b(x, 7, 0, x % 4 == 0 ? CAVEIRA : CORRENTE);
            }
            case C -> {
                // Boca de fornalha com engrenagens dos dois lados.
                for (int l : new int[] {-1, 1}) {
                    q.caixa(l * 5, 1, -3, l * 8, 12, 3, TIJOLO);
                    q.caixa(l * 5, 4, 0, l * 5, 6, 0, MAGMA);
                    engrenagem(q, l * 9, 8, 4, 5);
                    Moldes.chamine(q.em(l * 7, 11, 0, 0), 10, 2);
                }
                q.caixa(-5, 7, -3, 5, 11, 3, SUCATA);
                q.caixa(-4, 8, 4, 4, 9, 4, MAGMA);
                for (int x = -4; x <= 4; x += 2) q.b(x, 6, 3, GRADE_X);
            }
            case D -> {
                for (int l : new int[] {-1, 1}) {
                    q.caixa(l * 5, 1, -4, l * 8, 15, 4, BRANCO);
                    q.caixa(l * 5, 2, 5, l * 5, 13, 5, LUZ_FRIA);
                    q.caixa(l * 6, 14, 5, l * 7, 14, 5, LUZ);
                    q.b(l * 6, 16, 0, TORRETA);
                }
                q.caixa(-5, 8, -4, 5, 13, 4, CONCRETO_PRETO);
                q.caixa(-4, 7, 0, 4, 7, 0, FERRO_BLOCO);
                q.caixa(-4, 10, 5, 4, 10, 5, LUZ);
            }
            default -> {
                // Mandíbula aberta.
                for (int l : new int[] {-1, 1}) {
                    q.viga(l * 6, 0, 2, l * 7, 9, 3, OSSO);
                    q.viga(l * 7, 0, 1, l * 8, 9, 2, OSSO);
                    q.viga(l * 7, 9, 3, 0, 13, 5, OSSO);
                    q.viga(l * 7, 10, 2, 0, 14, 4, OSSO);
                }
                for (int x = -5; x <= 5; x++) if (x % 2 == 0) q.caixa(x, 8 - (Math.abs(x) == 4 ? 1 : 0), 4, x, 12 - Math.abs(x) / 2, 4, QUARTZO);
                q.b(-5, 1, 6, BRASEIRO);
                q.b(5, 1, 6, BRASEIRO);
            }
        }
    }

    private static void engrenagem(Pincel q, int x, int y, int z, int r) {
        for (int a = -r - 1; a <= r + 1; a++) for (int b = -r - 1; b <= r + 1; b++) {
            double d = Math.hypot(a, b), t = Math.atan2(b, a) * 8 / (2 * Math.PI);
            boolean dente = d > r - 0.5 && d < r + 1.4 && Math.abs(t - Math.round(t)) < 0.25;
            if (d <= r + 0.2 && d > r - 1.6 || dente || d < 1.4 || (Math.abs(a) < 1 || Math.abs(b) < 1) && d < r) q.b(x + a, y + b, z, d < 1.4 ? COBRE_VELHO : CHAPA);
        }
    }

    // ---------------------------------------------------------------- comum

    private static void trono(Pincel q, Bloco degrau, Bloco encosto) {
        for (int k = 2; k >= 1; k--) q.caixa(-1 - k, k == 2 ? 0 : 1, -8, 1 + k, k == 2 ? 0 : 1, -7 + k, degrau);
        q.b(0, 2, -7, TRONO);
        q.caixa(0, 2, -8, 0, 5, -8, encosto);
        q.caixa(-1, 2, -8, -1, 4, -8, encosto);
        q.caixa(1, 2, -8, 1, 4, -8, encosto);
    }

    private static int quadrante(double a) {
        // Frente da casa virada para o centro do reino.
        int k = (int) Math.floorMod(Math.round(a / (Math.PI / 2)), 4L);
        return switch (k) { case 0 -> 1; case 1 -> 2; case 2 -> 3; default -> 0; };
    }

    private interface Morada {
        void por(Pincel q, int i);
    }

    /** Moradias em volta, longe dos portões, a uma distância que varia. */
    private static void moradas(Pincel q, Ilha.Sitio s, int quantas, int recuo, int folga, Morada m) {
        for (int i = 0; i < quantas; i++) {
            double a = (i + 0.5) * 2 * Math.PI / quantas + (Ruido.acaso(i, s.x(), 49) - 0.5) * 0.25;
            double r = muro(s, a) - recuo - Ruido.acaso(i, s.z(), 50) * 4;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            if (Math.min(Math.abs(x), Math.abs(z)) < folga || !q.toca(x, z, 16)) continue;
            m.por(q.em(x, 0, z, quadrante(a)), i);
        }
    }

    // ---------------------------------------------------------------- A: o império do pedágio

    private static void alfandega(Pincel q, Ilha.Sitio s) {
        // O cofre do Barão: redondo, de quartzo e ouro, com cúpula de vidro.
        q.disco(0, 0, 0, 20, CONCRETO);
        q.disco(0, 0, 0, 14, QUARTZO);
        for (int y = 1; y <= 8; y++) q.anel(0, y, 0, 14, 1.3, y == 1 || y == 8 ? OURO_BLOCO : BRANCO);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + 0.26;
            int x = (int) Math.round(Math.cos(a) * 14.6), z = (int) Math.round(Math.sin(a) * 14.6);
            q.caixa(x, 1, z, x, 9, z, QUARTZO);
        }
        for (int dx = -14; dx <= 14; dx++) for (int dz = -14; dz <= 14; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > 14.3) continue;
            int h = (int) Math.round(Math.sqrt(Math.max(0, 205 - d * d)) * 0.62), h2 = (int) Math.round(Math.sqrt(Math.max(0, 205 - (d + 1) * (d + 1))) * 0.62);
            boolean nervura = Math.abs(dx) < 1 || Math.abs(dz) < 1 || Math.abs(dx) == Math.abs(dz);
            for (int y = Math.min(h, h2 + 1); y <= h; y++) q.b(dx, 8 + y, dz, nervura || d < 2 ? OURO_BLOCO : VIDRO_LIMPO);
        }
        q.caixa(0, 18, 0, 0, 21, 0, OURO_BLOCO);
        q.caixa(-2, 1, 11, 2, 5, 16, AR);
        q.caixa(-3, 1, 14, -3, 6, 15, OURO_BLOCO);
        q.caixa(3, 1, 14, 3, 6, 15, OURO_BLOCO);
        q.caixa(-3, 6, 14, 3, 6, 15, OURO_BLOCO);
        q.caixa(-1, 0, -5, 1, 0, 20, LA_VERMELHA);
        // Porta redonda do cofre, aberta para o lado.
        for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) if (a * a + b * b <= 10) q.b(-7, 4 + b, 17 + a, a * a + b * b < 2 ? OURO_BLOCO : FERRO_BLOCO);
        trono(q, OURO_BLOCO, QUARTZO);
        for (int l : new int[] {-1, 1}) {
            for (int k = 0; k < 3; k++) q.disco(l * 9, 1 + k, 3, 2.6 - k, OURO_BLOCO);
            q.disco(l * 10, 1, -3, 1.5, OURO_BLOCO);
            q.bau(l * 8, 1, -8, "reino");
            q.b(l * 5, 1, -9, LUZ);
            for (int z = -6; z <= 8; z += 7) q.caixa(l * 6, 1, z, l * 6, 9, z, QUARTZO);
        }
        for (int x : new int[] {-5, 5}) q.caixa(x, 8, 0, x, 13, 0, CORRENTE);
        for (int x : new int[] {-5, 5}) q.b(x, 7, 0, LUZ);
        // Feira de bancas coloridas em meia-lua.
        Bloco[] pano = {LA_VERMELHA, LA_BRANCA, LA_VERDE, LARANJA, CARRO_AMARELO, LA_CINZA};
        for (int i = 0; i < 9; i++) {
            double a = 0.35 + i * 0.36;
            if (i == 3 || i == 4) continue;
            banca(q.em((int) Math.round(Math.cos(a) * 31), 0, (int) Math.round(Math.sin(a) * 29), quadrante(a)), pano[i % 6], i);
        }
        banca(q.em(6, 0, 16, 2), OURO_BLOCO, 1);
        // Moradores em contêineres empilhados.
        moradas(q, s, 11, 11, 9, (c, i) -> {
            if (i == 2) {
                Moldes.torreDeAgua(c, 12);
                return;
            }
            c.base(-4, -4, 5, 4, 10, CONCRETO);
            for (int k = 0; k < 2 + i % 2; k++) {
                Pincel d = c.em(k == 1 ? 1 : -2, 0, 0, 0);
                Moldes.conteiner(d, 1 + k * 3, CORES[(i + k * 3) % 7], true);
                Moldes.conteiner(c.em(k == 1 ? -2 : 2, 0, k, 0), 1 + k * 3, CORES[(i * 2 + k + 1) % 7], i % 3 != 0);
            }
            c.caixa(4, 1, 4, 4, 4 + i % 2 * 3, 4, ESCADA);
            c.caixa(4, 1, 3, 4, 4 + i % 2 * 3, 3, CHAPA);
            c.b(-4, 1, 4, TOCHA);
        });
        Moldes.guindaste(q.em(-36, 0, 26, 3), 24, 18);
        Moldes.caminhao(q.em(-24, 1, -30, 0), CARRO_AZUL, true);
        Moldes.caminhao(q.em(13, 1, -40, 1), CARRO_VERMELHO, false);
        Moldes.onibus(q.em(33, 1, 14, 1), CARRO_AMARELO);
        for (int i = 0; i < 4; i++) q.b(-28 + i * 2, 1, -20, PAINEL);
        varalDeLuz(q, 20, 32, 8);
    }

    private static void banca(Pincel q, Bloco pano, int i) {
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-1, 2}) q.caixa(x, 1, z, x, 3, z, CERCA);
        for (int x = -3; x <= 3; x++) for (int z = -2; z <= 3; z++) q.b(x, z == 3 ? 3 : 4, z, x % 2 == 0 ? pano : LA_BRANCA);
        q.caixa(-2, 1, 2, 2, 1, 2, LAJE_TABUA);
        q.b(-1, 2, 2, i % 2 == 0 ? CAVEIRA : VASO);
        q.b(2, 1, -1, BARRIL);
        q.b(0, 3, 0, TOCHA);
    }

    private static void varalDeLuz(Pincel q, int dentro, int fora, int n) {
        for (int i = 0; i < n; i++) {
            double a = (i + 0.5) * 2 * Math.PI / n;
            int x = (int) Math.round(Math.cos(a) * fora), z = (int) Math.round(Math.sin(a) * fora), u = (int) Math.round(Math.cos(a) * dentro), v = (int) Math.round(Math.sin(a) * dentro);
            q.caixa(x, 1, z, x, 7, z, CERCA);
            for (int k = 0; k <= 10; k++) {
                int px = u + (x - u) * k / 10, pz = v + (z - v) * k / 10, py = 7 - (int) (Math.sin(k * Math.PI / 10) * 2);
                q.seVazio(px, py, pz, k % 3 == 0 ? TOCHA : CORRENTE);
            }
        }
    }

    // ---------------------------------------------------------------- B: a árvore-mãe

    private static void tocaVerde(Pincel q, Ilha.Sitio s) {
        for (int y = -2; y <= 34; y++) {
            for (int dx = -17; dx <= 17; dx++) for (int dz = -17; dz <= 17; dz++) {
                if (!q.tem(dx, dz)) continue;
                double a = Math.atan2(dz, dx), d = Math.hypot(dx, dz);
                double lobo = Math.sin(a * 5 + 0.7) * 1.3 + Math.sin(a * 9) * 0.6;
                double r = (y < 5 ? 12.5 + (5 - y) * 0.7 * (1 + Math.sin(a * 5 + 0.7)) : 12.5 - (y - 5) * 0.27) + lobo * Math.max(0.3, 1 - y / 30.0);
                double oco = y >= 1 && y <= 9 ? 10.2 - Math.max(0, y - 5) * 1.6 : 0;
                if (d < oco) q.b(dx, y, dz, AR);
                else if (d <= r) q.b(dx, y, dz, q.acaso(dx, y, dz, 230) < 0.08 ? MUSGO : TRONCO_CARVALHO);
            }
        }
        q.disco(0, 0, 0, 10, MUSGO);
        for (int[] c : new int[][] {{0, 38, 0, 17}, {11, 34, 6, 10}, {-12, 33, 4, 11}, {3, 35, -13, 11}, {-7, 41, -8, 11}, {8, 42, -4, 10}}) copa(q, c[0], c[1], c[2], c[3]);
        for (int i = 0; i < 5; i++) {
            double a = 0.3 + i * 1.257;
            q.viga(Math.cos(a) * 5, 26, Math.sin(a) * 5, Math.cos(a) * 14, 33, Math.sin(a) * 14, TRONCO_CARVALHO);
        }
        for (int y = 1; y <= 6; y++) q.caixa(-3 + y / 3, y, 7, 3 - y / 3, y, 18, AR);
        q.b(-4, 5, 14, TOCHA);
        q.b(4, 5, 14, TOCHA);
        trono(q, MUSGO, TRONCO_MORTO);
        for (int l : new int[] {-1, 1}) {
            q.viga(l * 2, 4, -8, l * 5, 8, -7, OSSO);
            q.bau(l * 7, 1, -5, "reino");
            q.b(l * 5, 1, 4, BRASEIRO);
            q.b(l * 8, 1, 2, FENO);
            q.b(l * 8, 2, 2, CABECA_DE_JAVALI);
            q.caixa(l * 4, 6, 0, l * 4, 7, 0, CORRENTE);
            q.b(l * 4, 5, 0, TOCHA);
        }
        banca(q.em(6, 0, 16, 2), LA_VERDE, 0);
        // Casas nas árvores, ligadas por pontes de corda.
        int[][] arv = {{30, -24}, {33, 15}, {13, 36}, {-22, 32}, {-35, 6}, {-26, -26}};
        for (int i = 0; i < arv.length; i++) {
            int x = arv[i][0], z = arv[i][1], px = arv[(i + 1) % 6][0], pz = arv[(i + 1) % 6][1];
            if (i != 5) ponteDeCorda(q, x, z, px, pz, 12);
            if (q.toca(x, z, 14)) casaNaArvore(q.em(x, 0, z, 0), i);
        }
        moradas(q, s, 12, 9, 8, (c, i) -> {
            if (i % 4 == 3) horta(c);
            else Moldes.oca(c, 4 + i % 2, i % 2 == 0 ? TRONCO : TABUA, i % 3 == 0 ? LA_MARROM : FENO);
        });
        for (int[] f : new int[][] {{16, -16}, {-15, 20}}) {
            Moldes.fogueirinha(q.em(f[0], 0, f[1], 0));
            totem(q, f[0] + 5, f[1]);
        }
        totem(q, -6, 24);
        totem(q, 7, 25);
        for (int i = 0; i < 30; i++) {
            double a = i * 2.4;
            q.seVazio((int) (Math.cos(a) * (18 + i * 0.8)), 1, (int) (Math.sin(a) * (18 + i * 0.8)), i % 3 == 0 ? FLOR : CAPIM);
        }
    }

    private static void copa(Pincel q, int cx, int cy, int cz, int r) {
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (q.tem(cx + x, cz + z)) for (int y = -r / 2; y <= r / 2; y++)
            if (x * x + z * z + y * y * 3.6 < r * r - q.acaso(cx + x, cy + y, cz + z, 231) * r * 6) q.seVazio(cx + x, cy + y, cz + z, FOLHA);
    }

    private static void casaNaArvore(Pincel q, int i) {
        for (int y = -1; y <= 24; y++) q.disco(0, y, 0, y < 4 ? 2.8 : y < 14 ? 2.1 : 1.3, TRONCO_CARVALHO);
        copa(q, 0, 25, 0, 9);
        q.anel(0, 12, 0, 6.5, 4.5, TABUA);
        q.anel(0, 13, 0, 6.5, 1, CERCA);
        // Cabana encostada no tronco.
        q.caixa(-3, 13, -6, 3, 16, -2, i % 2 == 0 ? TABUA : TRONCO_X);
        q.caixa(-2, 13, -5, 2, 15, -3, AR);
        q.caixa(-4, 17, -7, 4, 17, -1, FENO);
        q.caixa(-3, 18, -6, 3, 18, -2, FENO);
        q.caixa(3, 13, -4, 3, 14, -4, AR);
        q.b(0, 14, -6, VIDRO);
        q.b(-2, 13, -5, CAMA_CAB_N);
        q.b(-2, 13, -4, CAMA_PE_N);
        q.b(2, 13, -5, BARRIL);
        q.b(0, 15, -3, TOCHA);
        q.caixa(0, 1, 3, 0, 13, 3, ESCADA);
        q.caixa(0, 4, 2, 0, 12, 2, TRONCO_CARVALHO);
        for (int k = 0; k < 6; k++) {
            q.b(0, 13, 4, AR);
            q.b(0, 13, 6, CERCA);
        }
    }

    private static void ponteDeCorda(Pincel q, int xa, int za, int xb, int zb, int y) {
        double d = Math.hypot(xb - xa, zb - za), ux = (xb - xa) / d, uz = (zb - za) / d;
        for (double t = 5; t <= d - 5; t += 0.5) {
            int h = y - (int) Math.round(Math.sin(t / d * Math.PI) * 3);
            for (int l = -1; l <= 1; l++) {
                int x = (int) Math.round(xa + ux * t - uz * l), z = (int) Math.round(za + uz * t + ux * l);
                q.b(x, h, z, TABUA);
                q.caixa(x, h + 1, z, x, h + 2, z, AR);
            }
            for (int l : new int[] {-2, 2}) q.seVazio((int) Math.round(xa + ux * t - uz * l), h + 1, (int) Math.round(za + uz * t + ux * l), CERCA);
        }
    }

    private static void totem(Pincel q, int x, int z) {
        q.caixa(x, 1, z, x, 4, z, TRONCO);
        q.b(x, 3, z, CABECA_DE_JAVALI);
        q.b(x, 5, z, CAVEIRA);
        q.b(x - 1, 4, z, OSSO);
        q.b(x + 1, 4, z, OSSO);
    }

    private static void horta(Pincel q) {
        for (int x = -5; x <= 5; x++) for (int z = -4; z <= 4; z++) {
            double d = x * x / 25.0 + z * z / 16.0;
            if (d > 1.1) continue;
            q.b(x, 0, z, z == 0 ? AGUA : TERRA_ARADA);
            q.b(x, 1, z, z == 0 ? AR : TRIGO);
        }
        q.caixa(6, 1, 0, 6, 3, 0, CERCA);
        q.b(6, 3, 0, FENO);
        q.b(6, 4, 0, CABECA_DE_JAVALI);
    }

    // ---------------------------------------------------------------- C: a máquina que não para

    private static void forja(Pincel q, Ilha.Sitio s) {
        q.disco(0, 0, 0, 22, CONCRETO);
        // Fundição em oito lados com telhado em dentes de serra.
        for (int dx = -17; dx <= 17; dx++) for (int dz = -17; dz <= 17; dz++) {
            double o = Math.max(Math.max(Math.abs(dx), Math.abs(dz)), (Math.abs(dx) + Math.abs(dz)) * 0.7072);
            if (o > 15.5) continue;
            boolean borda = o > 14.2;
            int teto = 12 + Math.floorMod(dz, 6);
            q.b(dx, 0, dz, Math.floorMod(dx + dz, 5) == 0 ? CHAPA : TIJOLO_PEDRA);
            if (borda) for (int y = 1; y <= teto; y++) {
                boolean janela = y >= 5 && y <= 9 && Math.floorMod(dx + dz * 2, 5) < 2;
                q.b(dx, y, dz, janela ? LARANJA : y % 4 == 0 ? FERRO_BLOCO : TIJOLO);
            } else q.b(dx, teto, dz, Math.floorMod(dz, 6) == 0 ? VIDRO : CHAPA);
            if (!borda && Math.floorMod(dz, 6) == 0) for (int y = 13; y < 17; y++) q.b(dx, y, dz, VIDRO);
        }
        q.caixa(-3, 1, 12, 3, 6, 17, AR);
        q.caixa(-4, 7, 15, 4, 8, 16, CONCRETO_PRETO);
        // Boca do alto-forno atrás do trono e canais de metal derretido.
        q.caixa(-7, 1, -14, 7, 11, -10, NETHER);
        for (int x = -5; x <= 5; x++) for (int y = 3; y <= 9; y++) if (Math.hypot(x, (y - 5) * 1.2) < 5) q.b(x, y, -10, MAGMA);
        for (int l : new int[] {-1, 1}) {
            q.caixa(l * 7, 0, -9, l * 8, 0, 11, MAGMA);
            q.caixa(l * 6, 1, -9, l * 6, 1, 11, LAJE);
            q.caixa(l * 9, 1, -9, l * 9, 1, 11, LAJE);
            for (int z = -6; z <= 8; z += 7) q.caixa(l * 6, 1, z, l * 6, 12, z, FERRO_BLOCO);
            q.bau(l * 11, 1, -6, "reino");
            q.b(l * 11, 1, 2, BIGORNA);
            q.b(l * 11, 1, 5, FORNALHA);
            q.b(l * 12, 1, 5, FORNALHA);
            // Panela de fundição pendurada.
            q.caixa(l * 8, 8, 1, l * 8, 13, 1, CORRENTE);
            q.tubo(l * 8, 5, 7, 1, 1.5, 1, CONCRETO_PRETO);
            q.b(l * 8, 6, 1, MAGMA);
        }
        trono(q, NETHER, FERRO_BLOCO);
        engrenagem(q, -9, 9, 16, 5);
        engrenagem(q, 10, 10, 16, 4);
        banca(q.em(6, 0, 18, 2), CHAPA, 1);
        for (int[] c : new int[][] {{-19, -13, 34}, {19, -14, 28}, {-22, 6, 24}, {22, 7, 31}}) {
            Moldes.chamine(q.em(c[0], 0, c[1], 0), c[2], 3.4);
            q.disco(c[0], c[2] - 1, c[1], 1.5, FENO);
            q.b(c[0], c[2], c[1], BRASEIRO_ALTO);
        }
        for (int l : new int[] {-1, 1}) for (int y : new int[] {5, 8}) q.caixa(l * 15, y, -13, l * 19, y, -13, COBRE_VELHO);
        // Trilho em volta da fundição, com vagões de minério.
        for (int i = 0; i < 360; i++) {
            double a = Math.toRadians(i);
            int x = (int) Math.round(Math.cos(a) * 28), z = (int) Math.round(Math.sin(a) * 28);
            q.b(x, 0, z, CASCALHO);
            q.b(x, 1, z, Math.abs(Math.sin(a)) > 0.7 ? TRILHO_X : TRILHO_Z);
        }
        for (int i = 0; i < 5; i++) {
            double a = 0.6 + i * 1.2;
            int x = (int) Math.round(Math.cos(a) * 28), z = (int) Math.round(Math.sin(a) * 28);
            q.paredes(x - 1, 1, z - 1, x + 1, 2, z + 1, CHAPA);
            q.b(x, 2, z, i % 2 == 0 ? CARVAO : FERRO);
        }
        moradas(q, s, 10, 12, 10, (c, i) -> {
            if (i % 5 == 1) {
                for (int k = 0; k < 5; k++) c.disco(0, 1 + k, 0, 5 - k * 1.1, i == 1 ? CARVAO : CONCRETO_PRETO);
            } else if (i % 5 == 3) Moldes.torreDeAgua(c, 10);
            else {
                Moldes.galpaoCurvo(c, 5, 7, i % 2 == 0 ? CHAPA : SUCATA, false);
                Moldes.beliches(c, 5, 7);
                c.caixa(-5, 1, -4, -5, 9, -4, COBRE_VELHO);
            }
        });
        Moldes.guindaste(q.em(-34, 0, -30, 1), 20, 14);
    }

    // ---------------------------------------------------------------- D: a base que ainda funciona

    private static double hex(double x, double z) {
        x = Math.abs(x);
        z = Math.abs(z);
        return Math.max(x * 0.866 + z * 0.5, z);
    }

    private static void covil(Pincel q, Ilha.Sitio s) {
        for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) {
            if (!q.tem(dx, dz)) continue;
            double h = hex(dx, dz);
            if (h < 23) q.b(dx, 0, dz, h > 21.5 ? CONCRETO_PRETO : CONCRETO);
            // Três andares, cada um menor; o vidro acende por dentro.
            int[][] nivel = {{0, 9, 15}, {9, 15, 10}, {15, 20, 6}};
            for (int[] n : nivel) for (int y = n[0] + 1; y <= n[1]; y++) {
                double r = n[2] + (y == n[1] ? 1 : 0);
                if (h > r) continue;
                boolean casca = h > r - 1.3 || y == n[1];
                boolean faixa = y == n[0] + 5 || y == n[0] + 6 && n[2] == 15;
                q.b(dx, y, dz, !casca ? AR : y == n[1] ? CONCRETO_PRETO : faixa ? VIDRO_LIMPO : y == n[0] + 1 ? CONCRETO_PRETO : BRANCO);
            }
        }
        for (int k = 1; k <= 8; k++) q.caixa(-2, k, 11, 2, k, 17, k <= 5 ? AR : k == 6 ? LUZ : CONCRETO_PRETO);
        q.caixa(-3, 1, 15, -3, 6, 16, CONCRETO_PRETO);
        q.caixa(3, 1, 15, 3, 6, 16, CONCRETO_PRETO);
        for (int z = -5; z <= 14; z++) {
            q.b(-2, 0, z, z % 3 == 0 ? LUZ : CONCRETO_PRETO);
            q.b(2, 0, z, z % 3 == 0 ? LUZ : CONCRETO_PRETO);
        }
        trono(q, CONCRETO_PRETO, FERRO_BLOCO);
        // Parede de monitores e mesa de comando.
        for (int x = -7; x <= 7; x++) for (int y = 3; y <= 6; y++) if (Math.abs(x) > 1) q.b(x, y, -11, x % 4 == 0 || y == 6 ? CONCRETO_PRETO : (x * 3 + y) % 5 == 0 ? LUZ : VIDRO_LIMPO);
        for (int l : new int[] {-1, 1}) {
            q.caixa(l * 7, 1, -4, l * 7, 1, 3, QUARTZO);
            for (int z = -4; z <= 3; z += 2) q.b(l * 7, 2, z, z % 4 == 0 ? VIDRO_LIMPO : ALCAPAO);
            q.bau(l * 9, 1, -6, "reino");
            q.b(l * 4, 8, 0, LUZ);
            q.b(l * 4, 8, 7, LUZ);
            q.caixa(l * 10, 1, 5, l * 10, 4, 5, LUZ_FRIA);
        }
        Moldes.torreDeRadio(q.em(0, 20, 0, 0), 14);
        Moldes.antena(q.em(9, 9, -8, 1), 3, 4);
        banca(q.em(6, 0, 18, 2), CONCRETO_PRETO, 1);
        Moldes.antena(q.em(33, 0, -26, 0), 9, 9);
        // Heliporto.
        q.disco(-33, 0, -20, 11, CONCRETO_PRETO);
        q.anel(-33, 0, -20, 10, 1, CARRO_AMARELO);
        q.caixa(-36, 0, -23, -36, 0, -17, BRANCO);
        q.caixa(-30, 0, -23, -30, 0, -17, BRANCO);
        q.caixa(-36, 0, -20, -30, 0, -20, BRANCO);
        Moldes.helicoptero(q.em(-33, 1, -20, 0));
        // Usina solar em leque.
        for (int i = 0; i < 5; i++) for (int k = 0; k < 8; k++) {
            q.b(24 + i * 4, 1, 14 + k, CONCRETO);
            q.b(24 + i * 4, 2, 14 + k, PAINEL);
        }
        // Míssil no silo aberto.
        q.tubo(28, 1, 2, 32, 5, 1.2, CONCRETO);
        for (int y = 0; y <= 18; y++) q.disco(28, y, 32, y > 15 ? 1.9 - (y - 15) * 0.6 : 1.9, y > 14 ? VERMELHO : y % 6 == 0 ? CONCRETO_PRETO : BRANCO);
        Moldes.tanque(q.em(-20, 1, 31, 3));
        Moldes.tanque(q.em(-13, 1, 38, 3));
        Moldes.estufa(q.em(-34, 0, 14, 1), 5, 7);
        moradas(q, s, 9, 14, 13, (c, i) -> {
            if (i != 0 && i != 5 && i != 6) return;
            Moldes.galpaoCurvo(c, 5, 8, BRANCO, false);
            Moldes.beliches(c, 5, 8);
        });
        Moldes.galpaoCurvo(q.em(10, 0, -36, 0), 6, 8, CONCRETO, true);
        Moldes.galpaoCurvo(q.em(-9, 0, -38, 0), 5, 8, BRANCO, false);
        Moldes.beliches(q.em(-9, 0, -38, 0), 5, 8);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.5;
            int x = (int) Math.round(Math.cos(a) * 25), z = (int) Math.round(Math.sin(a) * 25);
            q.caixa(x, 1, z, x, 6, z, FERRO_BLOCO);
            q.b(x, 7, z, LUZ);
        }
    }

    // ---------------------------------------------------------------- Núcleo: o crânio

    private static void ossario(Pincel q, Ilha.Sitio s) {
        q.disco(0, 0, 0, 19, CINZA);
        for (int dx = -15; dx <= 15; dx++) for (int dz = -16; dz <= 17; dz++) {
            if (!q.tem(dx, dz)) continue;
            for (int y = 1; y <= 21; y++) {
                double ex = dx / 13.5, ez = (dz + 1) / 14.5, ey = (y - 9) / 11.5;
                double testa = y < 7 ? 1 + (7 - y) * 0.035 : 1, d = Math.sqrt(ex * ex * testa * testa + ez * ez + ey * ey);
                if (d > 1.02 || y == 1 && d > 0.98) continue;
                boolean casca = d > 0.86;
                Bloco b = casca ? q.acaso(dx, y, dz, 240) < 0.12 ? QUARTZO : OSSO : AR;
                if (dz > 4) {
                    double olho = Math.hypot(Math.abs(dx) - 5.2, (y - 11) * 1.05);
                    if (casca && olho < 3.4) b = olho < 1.4 ? MAGMA : CONCRETO_PRETO;
                    if (Math.abs(dx) <= (9 - y) / 1.5 + 0.4 && y >= 7 && y <= 9) b = AR;
                    if (y <= 5 && Math.abs(dx) <= 6) b = casca && (y == 5 || Math.abs(dx) > 3) && Math.floorMod(dx, 2) == 0 ? QUARTZO : AR;
                }
                q.b(dx, y, dz, b);
            }
        }
        // Rachadura no alto do crânio.
        for (int z = -9; z <= 6; z++) q.caixa((int) Math.round(Math.sin(z * 0.9) * 1.6) - 3, 16, z, (int) Math.round(Math.sin(z * 0.9) * 1.6) - 3, 21, z, AR);
        q.caixa(-3, 1, 9, 3, 4, 17, AR);
        trono(q, NETHER, OSSO);
        for (int l : new int[] {-1, 1}) {
            q.viga(l * 2, 4, -8, l * 5, 9, -6, OSSO);
            q.b(l * 5, 1, -7, BRASEIRO);
            q.bau(l * 7, 1, -4, "reino");
            q.b(l * 8, 1, 3, CAVEIRA);
            q.b(l * 7, 1, 5, CALDEIRAO);
            q.b(l * 4, 12, 0, LUZ_FRIA);
            q.caixa(l * 4, 13, 0, l * 4, 19, 0, CORRENTE);
        }
        banca(q.em(6, 0, 19, 2), LA_MARROM, 0);
        // Laboratório do Professor: cobaias em tubos.
        for (int i = 0; i < 6; i++) {
            double a = 3.5 + i * 0.36;
            int x = (int) Math.round(Math.cos(a) * 25), z = (int) Math.round(Math.sin(a) * 25);
            q.disco(x, 0, z, 2, FERRO_BLOCO);
            q.tubo(x, 1, 5, z, 1.5, 1, VIDRO_LIMPO);
            q.caixa(x, 1, z, x, 4, z, i % 2 == 0 ? RESIDUO : LUZ_FRIA);
            q.disco(x, 6, z, 1.8, CHAPA);
        }
        // Costelas menores em espiral saindo do trono.
        for (int i = 0; i < 26; i++) {
            double a = i * 0.42, r = 18 + i * 0.85;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r), alt = 4 + i % 4;
            if (Math.min(Math.abs(x), Math.abs(z)) < 6) continue;
            for (int y = 1; y <= alt; y++) q.b((int) Math.round(Math.cos(a) * (r - y * y * 0.12)), y, (int) Math.round(Math.sin(a) * (r - y * y * 0.12)), OSSO);
        }
        moradas(q, s, 11, 9, 7, (c, i) -> {
            switch (i % 4) {
                case 0 -> Moldes.gaiola(c.em(0, 1, 0, 0));
                case 1 -> Moldes.tenda(c, LA_MARROM);
                case 2 -> Moldes.oca(c, 4, OSSO, LA_CINZA);
                default -> {
                    c.caixa(-1, 1, -1, 1, 9 + i, 1, CONCRETO);
                    c.envelhecer(-1, -1, 1, 1, 9 + i, 0.25);
                    c.b(0, 1, 3, BRASEIRO);
                }
            }
        });
        for (int[] c : new int[][] {{-16, 24}, {18, 26}, {-24, 16}}) Moldes.gaiola(q.em(c[0], 1, c[1], 0));
        q.b(14, 1, 22, BRASEIRO);
        q.b(-12, 1, 21, BRASEIRO);
    }
}
