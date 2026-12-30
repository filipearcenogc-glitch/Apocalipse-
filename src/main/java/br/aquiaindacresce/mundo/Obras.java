package br.aquiaindacresce.mundo;

import static br.aquiaindacresce.mundo.Bloco.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Tudo que foi construído na ilha: reinos, cidades, vilas, pontes, carros e fogueiras. */
public final class Obras {
    private Obras() {}

    private interface Desenho {
        void em(Pedaco p);
    }

    private static final Map<Long, List<Desenho>> POR_CHUNK = new HashMap<>();

    public static void desenhar(Pedaco p) {
        for (Desenho d : POR_CHUNK.getOrDefault(chave(p.x0 >> 4, p.z0 >> 4), List.of())) d.em(p);
    }

    private static long chave(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
    }

    private static void registrar(int x0, int z0, int x1, int z1, Desenho d) {
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++)
                POR_CHUNK.computeIfAbsent(chave(cx, cz), k -> new ArrayList<>()).add(d);
    }

    static {
        for (Ilha.Passagem g : Ilha.PASSAGENS) if (g.ponte()) ponte(g);
        for (Ilha.Sitio s : Ilha.SITIOS) {
            switch (s.tipo()) {
                case REINO -> reino(s);
                case CIDADE_NO_CAMINHO -> cidadeNoCaminho(s);
                case VILA -> lotes(s, 20, 0.95);
                case CIDADE -> lotes(s, 28, 0.9);
                case JARDIM -> jardim(s);
            }
        }
        carrosNasEstradas();
        for (Ilha.Fogueira f : Ilha.FOGUEIRAS) fogueira(f);
    }

    // ---------------------------------------------------------------- lugares

    private static void reino(Ilha.Sitio s) {
        muralha(s, true);
        salaoDoTrono(s);
        int r = s.raio() - 14;
        for (int dx = -r; dx <= r; dx += 19)
            for (int dz = -r; dz <= r; dz += 19) {
                int x = s.x() + dx, z = s.z() + dz;
                if (Math.abs(dx) < 11 || Math.abs(dz) < 11 || (Math.abs(dx) < 24 && Math.abs(dz) < 24)) continue;
                int sal = Ruido.hash(x, z, 3);
                casa(x, z, 9 + (sal & 2), 9 + (sal >> 3 & 2), Ilha.alturaSitio(s), s.zona(), 0.02, sal);
            }
    }

    /** Muro redondo com uma única entrada, lago, plantação e a última árvore grande. */
    private static void jardim(Ilha.Sitio s) {
        int r = Ilha.JARDIM_RAIO, y0 = Ilha.alturaSitio(s);
        registrar(s.x() - r - 2, s.z() - r - 2, s.x() + r + 2, s.z() + r + 2, p -> {
            for (int dx = -r - 1; dx <= r + 1; dx++)
                for (int dz = -r - 1; dz <= r + 1; dz++) {
                    int x = s.x() + dx, z = s.z() + dz;
                    if (!p.contem(x, z)) continue;
                    double d = Math.hypot(dx, dz), a = Ruido.acaso(x, z, 100);
                    if (d >= r - 1.5 && d < r + 0.8) {
                        boolean entrada = Math.abs(dx) <= 1 && dz > 0;
                        int alt = 7 + Math.floorMod(Ruido.hash(x, z, 101), 3);
                        for (int y = 1; y <= alt; y++) p.por(x, y0 + y, z, entrada && y <= 3 ? AR : a < 0.3 ? TIJOLO_PEDRA : CONCRETO);
                        continue;
                    }
                    if (d >= r - 1.5) continue;
                    double lago = Math.hypot(dx + 11, dz - 6);
                    if (lago < 6) {
                        p.por(x, y0 + 1, z, AR);
                        p.por(x, y0, z, AGUA);
                        p.por(x, y0 - 1, z, lago < 4 ? AGUA : AREIA);
                        p.por(x, y0 - 2, z, AREIA);
                    } else if (dx >= 6 && dx <= 15 && dz >= 1 && dz <= 9) {
                        boolean vala = dx == 10;
                        p.por(x, y0, z, vala ? AGUA : TERRA_ARADA);
                        p.por(x, y0 + 1, z, vala ? AR : TRIGO);
                    } else if (Math.abs(dx) <= 1 && dz > -4) {
                        p.por(x, y0, z, CASCALHO);
                        p.por(x, y0 + 1, z, AR);
                    } else p.por(x, y0 + 1, z, a < 0.12 ? FLOR : a < 0.6 ? CAPIM : AR);
                }
            int ax = s.x(), az = s.z() - 11;
            for (int dx = -8; dx <= 8; dx++)
                for (int dz = -8; dz <= 8; dz++)
                    for (int dy = -3; dy <= 5; dy++)
                        if (dx * dx + dz * dz + dy * dy * 2.6 < 64 - Ruido.acaso(ax + dx, dy, az + dz, 102) * 14) p.porSeVazio(ax + dx, y0 + 13 + dy, az + dz, FOLHA);
            for (int k = 1; k <= 15; k++)
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) if (k < 4 || dx * dz == 0 && (k < 12 || dx == 0 && dz == 0)) p.por(ax + dx, y0 + k, az + dz, TRONCO_CARVALHO);
        });
    }

    private static void cidadeNoCaminho(Ilha.Sitio s) {
        muralha(s, false);
        for (int dx = -30; dx <= 30; dx += 20)
            for (int dz = -30; dz <= 30; dz += 15) {
                if (Math.abs(dx) < 8) continue;
                int x = s.x() + dx, z = s.z() + dz, sal = Ruido.hash(x, z, 4);
                casa(x, z, 11, 9, Ilha.alturaSitio(s), s.zona(), 0.06, sal);
            }
    }

    private static void lotes(Ilha.Sitio s, int passo, double chance) {
        boolean cidade = s.tipo() == Ilha.Tipo.CIDADE;
        double ruina = s.zona() == Zona.NUCLEO ? 0.75 : cidade ? 0.45 : 0.25;
        int n = s.raio() / passo;
        for (int i = -n; i < n; i++)
            for (int j = -n; j < n; j++) {
                // As ruas ficam nos 6 primeiros blocos de cada quadra (ver Gerador.rua).
                int x = s.x() + i * passo + 3 + passo / 2, z = s.z() + j * passo + 3 + passo / 2;
                int sal = Ruido.hash(x, z, 5);
                int w = cidade ? 13 + (sal & 6) : 9 + (sal & 4), d = cidade ? 13 + (sal >> 4 & 6) : 9 + (sal >> 4 & 2);
                double meia = Math.max(w, d) / 2.0;
                if (Ruido.acaso(x, z, 6) > chance || Ilha.costa(x, z) < 35) continue;
                if (Ilha.distEstrada(x, z) < Ilha.MEIA_ESTRADA + meia * 1.42 + 1) continue;
                if (Math.hypot(x - Ilha.CRATERA_X, z - Ilha.CRATERA_Z) < Ilha.CRATERA_RAIO + 25) continue;
                if (pertoDeFogueira(x, z, meia + 9)) continue;
                int y = Ilha.altura(x, z);
                if (cidade) {
                    int andares = 3 + (int) (Ruido.acaso(x, z, 7) * Ruido.acaso(x, z, 8) * 17);
                    predio(x, z, w, d, y, andares, ruina, sal);
                } else casa(x, z, w, d, y, s.zona(), ruina, sal);
            }
        if (cidade) for (int k = 0; k < s.raio() / 9; k++) {
            int i = Ruido.hash(s.x() + k, s.z(), 9), a = Math.floorMod(i, 2 * n) - n;
            int ao = (int) ((Ruido.acaso(s.x(), s.z() + k, 10) * 2 - 1) * (n * passo - 6));
            boolean ns = (i & 0x10000) != 0;
            carro(s.x() + (ns ? a * passo + 3 : ao), s.z() + (ns ? ao : a * passo + 3), ns, i >>> 8);
        }
    }

    private static boolean pertoDeFogueira(int x, int z, double r) {
        for (Ilha.Fogueira f : Ilha.FOGUEIRAS) if (Math.hypot(x - f.x(), z - f.z()) < r) return true;
        return false;
    }

    // ---------------------------------------------------------------- muralhas

    private static Bloco muro(Ilha.Sitio s, int x, int y, int z, int base) {
        double a = Ruido.acaso(x, y, z, 40);
        return switch (s.zona()) {
            case A, B -> TRONCO;
            case C -> a < 0.45 ? SUCATA : a < 0.8 ? CHAPA : CONCRETO;
            case D -> Math.floorMod(x + z, 9) == 0 ? FERRO_BLOCO : (y - base) % 4 == 0 ? CONCRETO : CHAPA;
            default -> Math.floorMod(x + z, 7) == 0 ? OSSO : a < 0.7 ? SUCATA : CHAPA;
        };
    }

    private static void muralha(Ilha.Sitio s, boolean quatroPortoes) {
        int r = s.raio(), base = Ilha.alturaSitio(s);
        int alt = switch (s.zona()) { case A -> 8; case B -> 9; case C -> 12; case D -> 14; default -> 11; };
        registrar(s.x() - r - 3, s.z() - r - 3, s.x() + r + 3, s.z() + r + 3, p -> {
            for (int x = Math.max(p.x0, s.x() - r - 3); x <= Math.min(p.x0 + 15, s.x() + r + 3); x++)
                for (int z = Math.max(p.z0, s.z() - r - 3); z <= Math.min(p.z0 + 15, s.z() + r + 3); z++) {
                    int dx = Math.abs(x - s.x()), dz = Math.abs(z - s.z()), m = Math.max(dx, dz);
                    boolean torre = dx >= r - 4 && dz >= r - 4;
                    if (!torre && (m < r - 2 || m > r)) continue;
                    boolean aoNorteSul = dz >= r - 2;
                    int lateral = aoNorteSul ? dx : dz;
                    boolean portao = !torre && lateral <= 3 && (aoNorteSul || quatroPortoes);
                    boolean batente = !torre && lateral >= 4 && lateral <= 6 && (aoNorteSul || quatroPortoes);
                    // Paliçada tem pontas desiguais; sucata também não termina reta.
                    int dente = s.zona() == Zona.D ? (Math.floorMod(x + z, 4) < 2 ? 1 : 0) : Math.floorMod(Ruido.hash(x, z, 41), 3);
                    int topo = torre ? alt + 5 + (dx == r + 3 || dz == r + 3 || dx == r - 4 || dz == r - 4 ? dente : 0)
                            : batente ? alt + 3 : m == r ? alt + dente : alt - 2;
                    for (int y = Math.min(base, Ilha.altura(x, z)) - 2; y <= base + topo; y++) {
                        if (portao && y > base && y <= base + 5) p.por(x, y, z, AR);
                        else if (torre && dx > r - 4 && dx < r + 3 && dz > r - 4 && dz < r + 3 && y > base && y < base + alt + 4) p.por(x, y, z, AR);
                        else p.por(x, y, z, muro(s, x, y, z, base));
                    }
                    if (batente && lateral == 5 && m == r) p.por(x, base + alt + 4, z, TOCHA);
                }
        });
    }

    private static void salaoDoTrono(Ilha.Sitio s) {
        int mx = 11, mz = 9, y0 = Ilha.alturaSitio(s), alt = 9;
        registrar(s.x() - mx - 1, s.z() - mz - 1, s.x() + mx + 1, s.z() + mz + 1, p -> {
            for (int dx = -mx; dx <= mx; dx++)
                for (int dz = -mz; dz <= mz; dz++) {
                    int x = s.x() + dx, z = s.z() + dz;
                    if (!p.contem(x, z)) continue;
                    boolean parede = Math.abs(dx) == mx || Math.abs(dz) == mz;
                    boolean pilar = Math.abs(dx) == 6 && Math.abs(dz) == 5;
                    p.por(x, y0, z, Math.abs(dx) <= 1 && dz > -mz + 3 ? LA_VERMELHA : TIJOLO_PEDRA);
                    for (int y = 1; y <= alt; y++) {
                        boolean porta = dz == mz && Math.abs(dx) <= 2 && y <= 4;
                        boolean janela = parede && !porta && y >= 4 && y <= 6 && Math.floorMod(dx + dz, 4) == 0;
                        p.por(x, y0 + y, z, porta ? AR : janela ? VIDRO : parede || pilar ? muro(s, x, y0 + y, z, y0)
                                : y == alt ? (s.zona() == Zona.D ? CHAPA : TABUA) : AR);
                    }
                }
            int t = s.z() - mz + 2;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -1; dz <= 1; dz++) p.por(s.x() + dx, y0 + 1, t + dz, TIJOLO_PEDRA);
            p.por(s.x(), y0 + 2, t, TRONO);
            for (int y = 2; y <= 4; y++) p.por(s.x(), y0 + y, t - 1, y == 4 ? OSSO : FERRO_BLOCO);
            p.por(s.x() - 1, y0 + 2, t, FERRO_BLOCO);
            p.por(s.x() + 1, y0 + 2, t, FERRO_BLOCO);
            for (int l : new int[] {-1, 1}) {
                p.por(s.x() + l * 6, y0 + 1, s.z() + 6, TOCHA);
                p.por(s.x() + l * 3, y0 + 1, t, TOCHA);
                p.bau(s.x() + l * 9, y0 + 1, s.z() - 7, "reino");
            }
        });
    }

    // ---------------------------------------------------------------- construções

    private static void casa(int cx, int cz, int w, int d, int y0, Zona zona, double ruina, int sal) {
        int mx = w / 2, mz = d / 2, alt = 4;
        Bloco parede = switch (zona) {
            case A -> (sal & 1) == 0 ? TABUA_CARVALHO : TIJOLO;
            case B -> (sal & 1) == 0 ? TABUA : PEDREGULHO;
            case C -> (sal & 1) == 0 ? TIJOLO : CHAPA;
            case D -> (sal & 1) == 0 ? CONCRETO : CHAPA;
            default -> (sal & 1) == 0 ? SUCATA : CONCRETO;
        };
        Bloco telhado = zona == Zona.A || zona == Zona.B ? TABUA : CHAPA;
        Bloco quina = zona == Zona.A || zona == Zona.B ? TRONCO_CARVALHO : CONCRETO;
        registrar(cx - mx - 1, cz - mz - 1, cx + mx + 1, cz + mz + 1, p -> {
            for (int dx = -mx - 1; dx <= mx + 1; dx++)
                for (int dz = -mz - 1; dz <= mz + 1; dz++) {
                    int x = cx + dx, z = cz + dz;
                    if (!p.contem(x, z)) continue;
                    int ax = Math.abs(dx), az = Math.abs(dz);
                    int cume = alt + 1 + (mx + 1 - ax);
                    double queda = Ruido.camadas(x, z, 5, 2, sal & 1023) * 0.5 + 0.5;
                    if (ax <= mx && az <= mz) {
                        for (int y = Math.min(y0, Ilha.altura(x, z)) - 1; y < y0; y++) p.por(x, y, z, PEDREGULHO);
                        p.por(x, y0, z, TABUA);
                        for (int y = 1; y < cume; y++) {
                            boolean borda = ax == mx || az == mz;
                            boolean empena = az == mz && y > alt;
                            boolean porta = dz == mz && dx == 0 && y <= 2;
                            boolean janela = borda && y >= 2 && y <= 3 && (az == mz ? ax == 3 : az == 2);
                            boolean caiu = queda < ruina && y > queda / Math.max(ruina, 0.01) * alt;
                            Bloco b = porta || !(borda && y <= alt || empena) ? AR
                                    : janela ? (Ruido.acaso(x, y, z, sal) < 0.5 - ruina * 0.5 ? VIDRO : AR)
                                    : ax == mx && az == mz ? quina : parede;
                            p.por(x, y0 + y, z, caiu ? AR : b);
                        }
                    }
                    if (queda >= ruina * 1.15) p.por(x, y0 + cume, z, telhado);
                }
            if (Ruido.acaso(cx, cz, sal) < 0.5) p.bau(cx - mx + 1, y0 + 1, cz - mz + 1, "ruina");
            if (ruina < 0.1) p.por(cx + mx - 1, y0 + 1, cz - mz + 1, TOCHA);
        });
    }

    private static void predio(int cx, int cz, int w, int d, int y0, int andares, double ruina, int sal) {
        int mx = w / 2, mz = d / 2, h = andares * 4;
        Bloco parede = switch (sal >> 9 & 3) { case 0 -> TIJOLO; case 1 -> TIJOLO_PEDRA; default -> CONCRETO; };
        boolean escritorio = (sal >> 12 & 1) == 0;
        registrar(cx - mx - 3, cz - mz - 3, cx + mx + 3, cz + mz + 3, p -> {
            for (int dx = -mx - 3; dx <= mx + 3; dx++)
                for (int dz = -mz - 3; dz <= mz + 3; dz++) {
                    int x = cx + dx, z = cz + dz;
                    if (!p.contem(x, z)) continue;
                    int ax = Math.abs(dx), az = Math.abs(dz);
                    if (ax > mx || az > mz) {
                        // Entulho em volta.
                        int e = (int) (Ruido.acaso(x, z, sal) * ruina * 3.2);
                        int chao = Ilha.altura(x, z);
                        for (int y = 1; y <= e; y++) p.por(x, chao + y, z, Ruido.acaso(x, y, z, 50) < 0.6 ? CONCRETO : CASCALHO);
                        continue;
                    }
                    // Até onde esta coluna ainda está de pé.
                    double corte = Ruido.camadas(x, z, 11, 3, sal & 4095) * 0.5 + 0.5;
                    double pe = Math.min(1, 1 - ruina * 1.5 * (1 - corte) * (0.6 + (dx * ((sal & 1) * 2 - 1) + mx) / (double) w));
                    int resta = Math.max(1, (int) (h * Math.max(0.1, pe)));
                    boolean borda = ax == mx || az == mz, quina = ax == mx && az == mz;
                    boolean poco = dx == -mx + 1 && dz == -mz + 1;
                    for (int y = Math.min(y0, Ilha.altura(x, z)) - 1; y <= y0; y++) p.por(x, y, z, CONCRETO);
                    for (int y = 1; y <= resta; y++) {
                        int no = y % 4;
                        Bloco b = AR;
                        if (borda) {
                            boolean vao = no == 2 || no == 3 || (escritorio && no == 1);
                            int c = az == mz ? dx : dz;
                            boolean coluna = quina || Math.floorMod(c, escritorio ? 4 : 3) == 0;
                            if (y <= 3 && dz == mz && ax <= 1) b = AR;
                            else if (coluna || !vao) b = parede;
                            else b = Ruido.acaso(x, y, z, sal) < 0.55 * (1 - ruina) ? VIDRO : AR;
                        } else if (no == 0) {
                            b = poco || Ruido.acaso(x, y, z, 51) < ruina * 0.14 ? AR : CONCRETO;
                        }
                        if (poco) b = ESCADA;
                        p.por(x, y0 + y, z, b);
                    }
                    if (borda && resta < h && Ruido.acaso(x, z, 52) < 0.25) p.por(x, y0 + resta + 1, z, SUCATA);
                }
            // Parede firme atrás da escada, senão ela não se sustenta.
            int topoEscada = 0;
            if (p.contem(cx - mx + 1, cz - mz + 1))
                for (int y = 1; y <= h; y++) if (p.ler(cx - mx + 1, y0 + y, cz - mz + 1) == ESCADA) topoEscada = y;
            for (int y = 1; y <= h; y++) {
                if (y <= topoEscada || p.contem(cx - mx + 1, cz - mz) && !p.contem(cx - mx + 1, cz - mz + 1)) p.porSeVazio(cx - mx + 1, y0 + y, cz - mz, parede);
            }
            for (int a = 0; a < andares; a++) {
                int bx = cx + Math.floorMod(sal >> a, w - 4) - mx + 2, bz = cz + Math.floorMod(sal >> (a + 3), d - 4) - mz + 2;
                if (!p.contem(bx, bz) || Ruido.acaso(cx, cz + a, 53) > 0.3) continue;
                int y = y0 + a * 4;
                if (p.ler(bx, y, bz) == CONCRETO && p.ler(bx, y + 1, bz) == AR) p.bau(bx, y + 1, bz, Ilha.zona(cx, cz) == Zona.NUCLEO ? "nucleo" : "ruina");
            }
        });
    }

    // ---------------------------------------------------------------- ponte, carros e fogueiras

    /** Altura do piso da ponte a uma distância t do começo. */
    private static int piso(int t, int comp, int h0, int h1) {
        int h = t < comp / 2 ? h0 : h1, dist = Math.min(t, comp - t) / 3, dif = 71 - h;
        return h + Math.max(-dist, Math.min(dist, dif));
    }

    private static void ponte(Ilha.Passagem g) {
        boolean ns = g.z1() - g.z0() > g.x1() - g.x0();
        int comp = ns ? g.z1() - g.z0() : g.x1() - g.x0();
        int c = ns ? (g.x0() + g.x1()) / 2 : (g.z0() + g.z1()) / 2;
        int ini = ns ? g.z0() : g.x0();
        int h0 = ns ? Ilha.altura(c, ini) : Ilha.altura(ini, c), h1 = ns ? Ilha.altura(c, ini + comp) : Ilha.altura(ini + comp, c);
        int r = 9;
        registrar(ns ? c - r : ini, ns ? ini : c - r, ns ? c + r : ini + comp, ns ? ini + comp : c + r, p -> {
            for (int t = 0; t <= comp; t++)
                for (int l = -r; l <= r; l++) {
                    int x = ns ? c + l : ini + t, z = ns ? ini + t : c + l;
                    if (!p.contem(x, z)) continue;
                    int y = piso(t, comp, h0, h1), chao = Ilha.altura(x, z), al = Math.abs(l);
                    int meio = Math.abs(t - comp / 2);
                    if (al <= 5) {
                        for (int k = 1; k <= 7; k++) p.por(x, y + k, z, AR);
                        p.por(x, y, z, al == 5 ? CONCRETO : ASFALTO);
                        p.por(x, y - 1, z, CONCRETO);
                        if (chao < y) for (int k = chao; k < y - 1; k++) if (chao > 62 || (t % 28 < 3 && al >= 2 && al <= 4)) p.por(x, k, z, CONCRETO);
                        if (al == 5 && Ruido.acaso(x, z, 60) < 0.8) p.por(x, y + 1, z, CONCRETO);
                    }
                    // Posto do pedágio, bem no meio.
                    if (meio <= 3 && al >= 5) for (int k = Math.max(chao, y - 4); k <= y + 10; k++) {
                        boolean oco = meio < 3 && al > 5 && al < 9 && k > y && k < y + 9;
                        p.por(x, k, z, oco ? AR : Ruido.acaso(x, k, z, 61) < 0.5 ? CHAPA : SUCATA);
                    }
                    if (meio == 0 && al == 5) for (int k = 1; k <= 2; k++) p.por(x, y + k, z, AR);
                    if (meio <= 1 && al <= 5) for (int k = 7; k <= 8; k++) p.por(x, y + k, z, k == 7 && Math.floorMod(l, 2) == 0 ? CARRO_AMARELO : CONCRETO_PRETO);
                    if (meio == 0 && al == 7) p.por(x, y + 1, z, TOCHA);
                    // Cancela com uma passagem aberta.
                    if (meio == 0 && l >= -4 && l <= 0) p.por(x, y + 1, z, SUCATA);
                }
        });
    }

    private static void carrosNasEstradas() {
        for (int[] e : Ilha.ESTRADAS)
            for (int i = 0; i + 3 < e.length; i += 2) {
                double comp = Math.hypot(e[i + 2] - e[i], e[i + 3] - e[i + 1]);
                boolean ns = Math.abs(e[i + 3] - e[i + 1]) > Math.abs(e[i + 2] - e[i]);
                for (int t = 25; t < comp - 20; t += 38) {
                    int x = (int) (e[i] + (e[i + 2] - e[i]) * t / comp), z = (int) (e[i + 1] + (e[i + 3] - e[i + 1]) * t / comp);
                    int s = Ruido.hash(x, z, 70);
                    if (Ruido.acaso(x, z, 71) > 0.45 || Ilha.costa(x, z) < 25) continue;
                    int l = (s & 1) == 0 ? 2 : -2;
                    carro(x + (ns ? l : 0), z + (ns ? 0 : l), ns, s >>> 4);
                }
            }
    }

    private static void carro(int cx, int cz, boolean ns, int sal) {
        if (Ilha.costa(cx, cz) < 20 || pertoDeFogueira(cx, cz, 9)) return;
        for (Ilha.Sitio s : Ilha.SITIOS)
            if ((s.tipo() == Ilha.Tipo.REINO || s.tipo() == Ilha.Tipo.CIDADE_NO_CAMINHO)
                    && Math.max(Math.abs(cx - s.x()), Math.abs(cz - s.z())) < s.raio() + 8) return;
        Bloco lata = switch (sal % 5) { case 0 -> CARRO_VERMELHO; case 1 -> CARRO_AZUL; case 2 -> CARRO_AMARELO; default -> CHAPA; };
        int y0 = Ilha.altura(cx, cz) + 1;
        registrar(cx - 3, cz - 3, cx + 3, cz + 3, p -> {
            for (int t = -3; t <= 3; t++)
                for (int l = -1; l <= 1; l++) {
                    int x = ns ? cx + l : cx + t, z = ns ? cz + t : cz + l;
                    if (!p.contem(x, z)) continue;
                    boolean roda = Math.abs(t) == 2 && l != 0;
                    for (int y = Ilha.altura(x, z) + 1; y < y0; y++) p.por(x, y, z, CASCALHO);
                    p.por(x, y0, z, roda ? CONCRETO_PRETO : Ruido.acaso(x, z, 72) < 0.2 ? SUCATA : lata);
                    if (t >= -2 && t <= 1) {
                        boolean vidro = t == -2 || t == 1 || l != 0;
                        p.por(x, y0 + 1, z, vidro ? (Ruido.acaso(x, z, 73) < 0.5 ? VIDRO : AR) : AR);
                        if (t >= -1 && t <= 0) p.por(x, y0 + 2, z, Ruido.acaso(x, z, 74) < 0.15 ? AR : lata);
                    }
                }
            if (sal % 4 == 0) p.bau(cx, y0 + 1, cz, "carro");
        });
    }

    private static void fogueira(Ilha.Fogueira f) {
        int y = Ilha.alturaFogueira(f);
        registrar(f.x() - 6, f.z() - 6, f.x() + 6, f.z() + 6, p -> {
            for (int dx = -6; dx <= 6; dx++)
                for (int dz = -6; dz <= 6; dz++) {
                    int x = f.x() + dx, z = f.z() + dz;
                    double d = Math.hypot(dx, dz);
                    if (!p.contem(x, z) || d > 6.2) continue;
                    for (int k = 1; k <= 12; k++) p.por(x, y + k, z, AR);
                    p.por(x, y, z, d < 1.5 ? BASALTO : Ruido.acaso(x, z, 80) < 0.7 ? CONCRETO : CASCALHO);
                    p.por(x, y - 1, z, PEDRA);
                    if (Math.abs(dx) == 4 && Math.abs(dz) == 4) {
                        int a = 2 + Math.floorMod(Ruido.hash(x, z, 81), 4);
                        for (int k = 1; k <= a; k++) p.por(x, y + k, z, k == a ? SUCATA : CONCRETO);
                    }
                    if (Math.abs(dx) == 3 && dz == 0) p.por(x, y + 1, z, TRONCO_MORTO);
                }
            p.por(f.x(), y + 1, f.z(), FOGUEIRA);
        });
    }
}
