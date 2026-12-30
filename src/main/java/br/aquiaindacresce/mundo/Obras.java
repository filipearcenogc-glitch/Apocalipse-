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
        for (Lugares.Lugar l : Lugares.TODOS) {
            int r = l.tipo().raio + 12;
            registrar(l.x() - r, l.z() - r, l.x() + r, l.z() + r, p -> Lugares.desenhar(p, l));
        }
        guerraNasEstradas();
        carrosNasEstradas();
        for (Ilha.Fogueira f : Ilha.FOGUEIRAS) fogueira(f);
    }

    // ---------------------------------------------------------------- lugares

    private static void reino(Ilha.Sitio s) {
        int r = s.raio() + 10, y = Ilha.alturaSitio(s);
        registrar(s.x() - r, s.z() - r, s.x() + r, s.z() + r, p -> Reinos.desenhar(new Pincel(p, s.x(), y, s.z(), 0, 7), s));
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
        barreira(s);
        int y = Ilha.alturaSitio(s);
        boolean mata = s.zona() == Zona.B;
        for (int i = 0; i < 9; i++) {
            double a = i * 0.698 + 0.35;
            int r = 27 + i % 3 * 4, x = s.x() + (int) (Math.cos(a) * r), z = s.z() + (int) (Math.sin(a) * r), k = i;
            if (Math.abs(x - s.x()) < 13) continue;
            registrar(x - 13, z - 13, x + 13, z + 13, p -> {
                Pincel q = new Pincel(p, x, y, z, Math.cos(a) > 0 ? 1 : 3, Ruido.hash(x, z, 4));
                if (k % 3 == 1) {
                    if (mata) Moldes.oca(q, 5, TRONCO, FENO);
                    else {
                        Moldes.galpaoCurvo(q, 5, 6, SUCATA, false);
                        Moldes.beliches(q, 5, 6);
                    }
                } else if (k == 5) Moldes.torreDeVigia(q, 14, mata ? TRONCO : CHAPA, mata ? FENO : SUCATA);
                else Moldes.casa(q, s.zona(), 0.08, "ruina");
            });
        }
        registrar(s.x() - 12, s.z() - 12, s.x() + 12, s.z() + 12, p -> {
            Pincel q = new Pincel(p, s.x(), y, s.z(), 0, 6);
            Moldes.fogueirinha(q.em(8, 0, 0, 0));
            Moldes.fogueirinha(q.em(-8, 0, 3, 0));
        });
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
                int w = cidade ? 13 + (sal & 6) : 11, d = cidade ? 13 + (sal >> 4 & 6) : 11;
                double meia = Math.max(w, d) / 2.0;
                if (Ruido.acaso(x, z, 6) > chance || Ilha.costa(x, z) < 35) continue;
                if (Ilha.distEstrada(x, z) < Ilha.MEIA_ESTRADA + meia * 1.42 + 1) continue;
                if (Math.hypot(x - Ilha.CRATERA_X, z - Ilha.CRATERA_Z) < Ilha.CRATERA_RAIO + 25) continue;
                if (pertoDeFogueira(x, z, meia + 9)) continue;
                int y = Ilha.altura(x, z), sorte = sal >>> 20 & 15, giro = sal >>> 26 & 3;
                if (cidade && sorte > 2) {
                    int andares = 3 + (int) (Ruido.acaso(x, z, 7) * Ruido.acaso(x, z, 8) * 17);
                    predio(x, z, w, d, y, andares, ruina, sal);
                } else registrar(x - 14, z - 14, x + 14, z + 14, p -> {
                    Pincel q = new Pincel(p, x, y, z, giro, sal);
                    if (cidade) quadraAberta(q, sorte, s.zona(), ruina);
                    else if (sorte < 13) Moldes.casa(q.em(-2, 0, 0, 0), s.zona(), ruina + (sorte == 0 ? 0.4 : 0), "ruina");
                    else if (sorte == 13) Moldes.torreDeAgua(q, 9);
                    else if (sorte == 14) Moldes.estufa(q, 4, 5);
                    else {
                        Moldes.cratera(q, 6, true);
                        Moldes.carro(q.em(5, 1, 6, 0), sal);
                    }
                });
            }
        for (int k = 0; k < s.raio() / (cidade ? 9 : 14); k++) {
            int i = Ruido.hash(s.x() + k, s.z(), 9), a = Math.floorMod(i, 2 * n) - n;
            int ao = (int) ((Ruido.acaso(s.x(), s.z() + k, 10) * 2 - 1) * (n * passo - 6));
            boolean ns = (i & 0x10000) != 0;
            int cx = s.x() + (ns ? a * passo + 3 : ao), cz = s.z() + (ns ? ao : a * passo + 3);
            if (cidade && k % 5 == 4) sinal(cx, cz, 9, q -> Moldes.tanque(q));
            else if (k % 5 == 2) sinal(cx, cz, 9, q -> Moldes.onibus(q, (i & 32) == 0 ? CARRO_AMARELO : CARRO_AZUL));
            else if (k % 5 == 1) sinal(cx, cz, 8, q -> Moldes.cratera(q, 3 + (i >>> 4 & 3), (i & 64) == 0));
            else carro(cx, cz, ns, i >>> 8);
        }
    }

    /** Praça bombardeada, mercadinho ou estacionamento no meio dos prédios. */
    private static void quadraAberta(Pincel q, int sorte, Zona zona, double ruina) {
        if (sorte == 0) {
            q.disco(0, 0, 0, 9, CONCRETO);
            q.anel(0, 1, 0, 4, 1, LAJE);
            for (int y = 1; y <= 5; y++) q.disco(0, y, 0, y < 3 ? 1 : 0, QUARTZO);
            for (int[] c : new int[][] {{6, 6}, {-6, 6}, {-6, -6}}) q.caixa(c[0], 1, c[1], c[0], 4 + (c[0] & 2), c[1], TRONCO_MORTO);
            Moldes.cratera(q.em(4, 0, -3, 0), 4, false);
        } else if (sorte == 1) Moldes.casa(q, zona, ruina * 0.8, "ruina");
        else {
            q.disco(0, 0, 0, 10, ASFALTO);
            for (int i = 0; i < 3; i++) Moldes.carro(q.em(-5 + i * 5, 1, -3, 1), q.sal >> i * 3);
            Moldes.enfermaria(q.em(0, 0, 6, 1));
        }
    }

    /** Um resto de guerra solto na paisagem, assentado no chão. */
    private static void sinal(int x, int z, int r, java.util.function.Consumer<Pincel> d) {
        if (Ilha.costa(x, z) < 20 || pertoDeFogueira(x, z, r + 8)) return;
        for (Ilha.Sitio s : Ilha.SITIOS)
            if ((s.tipo() == Ilha.Tipo.REINO || s.tipo() == Ilha.Tipo.CIDADE_NO_CAMINHO) && Math.max(Math.abs(x - s.x()), Math.abs(z - s.z())) < s.raio() + r + 6) return;
        int sal = Ruido.hash(x, z, 11), y = Ilha.altura(x, z) + 1;
        registrar(x - r, z - r, x + r, z + r, p -> d.accept(new Pincel(p, x, y, z, sal & 3, sal)));
    }

    /** Barricadas, crateras, postes caídos e tanques ao longo do asfalto. */
    private static void guerraNasEstradas() {
        for (int[] e : Ilha.ESTRADAS)
            for (int i = 0; i + 3 < e.length; i += 2) {
                double comp = Math.hypot(e[i + 2] - e[i], e[i + 3] - e[i + 1]), ux = (e[i + 2] - e[i]) / comp, uz = (e[i + 3] - e[i + 1]) / comp;
                for (int t = 35; t < comp - 30; t += 24) {
                    int s = Ruido.hash((int) (e[i] + ux * t), (int) (e[i + 1] + uz * t), 75);
                    int lado = (s & 1) == 0 ? 1 : -1, k = s >>> 8 & 15, longe = k == 0 ? 0 : 8 + (s >>> 14 & 3);
                    int x = (int) (e[i] + ux * t - uz * lado * longe), z = (int) (e[i + 1] + uz * t + ux * lado * longe);
                    if (Ilha.naPonte(x, z) || Ilha.costa(x, z) < 25) continue;
                    switch (k) {
                        case 0 -> sinal(x, z, 5, q -> {
                            for (int a = -3; a <= 3; a++) if (a != 0 && a != 1) q.noChao(a, 1, 0, a % 2 == 0 ? SACO : ARAME);
                        });
                        case 1, 2 -> sinal(x, z, 7, q -> Moldes.cratera(q, 3 + (s >>> 18 & 1), k == 1));
                        case 3, 4, 5, 6 -> sinal(x, z, 9, q -> Moldes.poste(q, k > 4));
                        case 7 -> sinal(x, z, 8, q -> Moldes.placa(q.em(0, -1, 0, 0), new Bloco[] {BRANCO, VERDE, VERMELHO, CARRO_AMARELO}[s >>> 20 & 3]));
                        case 8 -> sinal(x + (int) (-uz * lado * 3), z + (int) (ux * lado * 3), 9, Moldes::tanque);
                        case 9 -> sinal(x + (int) (-uz * lado * 3), z + (int) (ux * lado * 3), 9, q -> Moldes.onibus(q, CARRO_AMARELO));
                        case 10, 11 -> sinal(x, z, 4, Moldes::ossada);
                        default -> { }
                    }
                }
            }
    }

    private static boolean pertoDeFogueira(int x, int z, double r) {
        for (Ilha.Fogueira f : Ilha.FOGUEIRAS) if (Math.hypot(x - f.x(), z - f.z()) < r) return true;
        return false;
    }

    // ---------------------------------------------------------------- muralhas

    /** Cidade no caminho: barreira torta que fecha a passagem, com portão ao norte e ao sul. */
    private static void barreira(Ilha.Sitio s) {
        int r = s.raio(), base = Ilha.alturaSitio(s);
        boolean mata = s.zona() == Zona.B;
        registrar(s.x() - r - 4, s.z() - r - 4, s.x() + r + 4, s.z() + r + 4, p -> {
            Pincel q = new Pincel(p, s.x(), base, s.z(), 0, 5);
            for (int dx = -r - 2; dx <= r + 2; dx++) for (int dz = -r - 2; dz <= r + 2; dz++) {
                if (!q.tem(dx, dz)) continue;
                double a = Math.atan2(dz, dx), m = r * 0.95 + Ruido.camadas(Math.cos(a) * 4, Math.sin(a) * 4, 1, 2, r + (mata ? 1 : 0)) * 4, t = Math.hypot(dx, dz) - m;
                if (Math.abs(t) > (mata ? 1.1 : 1.8) || Math.abs(dx) <= 4) continue;
                int h = Ruido.hash(dx, dz, 41), alt = mata ? 8 + Math.floorMod(h, 4) : 9 + (int) (Ruido.camadas(a * 9, 3, 1, 2, 41) * 4);
                for (int y = Math.min(0, q.chao(dx, dz)) - 1; y <= alt; y++) {
                    double b = q.acaso(dx, y, dz, 40);
                    q.b(dx, y, dz, mata ? TRONCO : b < 0.35 ? SUCATA : b < 0.6 ? CONCRETO : b < 0.85 ? CHAPA : OSSO);
                }
                if (!mata && (h & 3) == 0) q.b(dx, alt + 1, dz, ARAME);
            }
            for (int k : new int[] {-1, 1}) {
                int z = (int) (k * r * 0.95);
                for (int l : new int[] {-1, 1}) {
                    q.caixa(l * 5, 1, z - 1, l * 7, 13, z + 1, mata ? TRONCO_CARVALHO : SUCATA);
                    q.b(l * 4, 6, z, TOCHA);
                    q.b(l * 6, 14, z, mata ? CABECA_DE_JAVALI : CAVEIRA);
                }
                q.caixa(-7, 9, z, 7, 10, z, mata ? TRONCO_X : CHAPA);
                q.b(0, 8, z, CAVEIRA);
            }
        });
    }

    // ---------------------------------------------------------------- construções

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
