package br.aquiaindacresce.mundo;

import java.util.List;

/** O mapa fixo da ilha: forma, zonas, relevo, estradas, travessias e fogueiras. X cresce para leste e Z para sul. */
public final class Ilha {
    private Ilha() {}

    public static final int NIVEL_MAR = 63;
    public static final int INICIO_X = 850, INICIO_Z = 1760;
    public static final int CRATERA_X = 0, CRATERA_Z = -340, CRATERA_RAIO = 180;
    /** O último pedaço de terra viva, escondido no Núcleo. */
    public static final int JARDIM_X = -740, JARDIM_Z = -30, JARDIM_RAIO = 26;
    /** Quantos blocos dá para se afastar da costa antes de a água começar a matar. */
    public static final int MARGEM_SEGURA = 10;

    public enum Tipo { REINO, CIDADE_NO_CAMINHO, VILA, CIDADE, JARDIM }

    /** Lugar com chão nivelado. */
    public record Sitio(String nome, Tipo tipo, Zona zona, int x, int z, int raio) {}

    public record Fogueira(String id, String nome, Zona zona, int x, int z) {}

    /** Travessia retangular. Ponte fica suspensa; istmo é terra firme. */
    public record Passagem(String nome, boolean ponte, int x0, int z0, int x1, int z1) {
        double dist(double x, double z) {
            double dx = Math.max(x0 - x, x - x1), dz = Math.max(z0 - z, z - z1);
            return -Math.max(dx, dz);
        }
    }

    private static int[] p(int... v) {
        int[] r = new int[v.length];
        for (int i = 0; i < v.length; i += 2) {
            r[i] = (v[i] - 340) * 10;
            r[i + 1] = (v[i + 1] - 270) * 10;
        }
        return r;
    }

    private static final int[] NORTE = p(110, 60, 230, 46, 340, 40, 460, 44, 570, 60, 610, 130, 560, 190, 440, 185, 340, 165, 240, 190, 120, 195, 75, 130);
    private static final int[] POL_B = p(70, 220, 225, 215, 225, 275, 250, 345, 325, 375, 320, 470, 200, 490, 90, 450, 45, 340);
    private static final int[] POL_A = p(460, 215, 600, 215, 640, 320, 600, 440, 480, 490, 350, 470, 355, 375, 425, 350, 460, 280);
    private static final int[] POL_N = p(270, 215, 340, 190, 410, 210, 435, 270, 405, 330, 340, 350, 275, 330, 250, 270);

    public static final List<Passagem> PASSAGENS = List.of(
            new Passagem("Pedágio do Norte", true, 1905, -900, 1915, -470),
            new Passagem("Pedágio do Sul", true, -300, 1605, 240, 1615),
            new Passagem("Garganta", false, -1924, -820, -1836, -460),
            new Passagem("Portão das Cinzas", false, -44, -1120, 44, -730));

    public static final List<Sitio> SITIOS = List.of(
            new Sitio("Alfândega", Tipo.REINO, Zona.A, 2000, 440, 70),
            new Sitio("Toca Verde", Tipo.REINO, Zona.B, -2000, 740, 62),
            new Sitio("Forja", Tipo.REINO, Zona.C, -1400, -1660, 70),
            new Sitio("Covil", Tipo.REINO, Zona.D, 1400, -1660, 70),
            new Sitio("Ossário", Tipo.REINO, Zona.NUCLEO, 0, 100, 55),
            new Sitio("Garganta", Tipo.CIDADE_NO_CAMINHO, Zona.B, -1880, -640, 48),
            new Sitio("Portão das Cinzas", Tipo.CIDADE_NO_CAMINHO, Zona.NUCLEO, 0, -925, 48),
            new Sitio("Vila do Poço", Tipo.VILA, Zona.A, 1230, 1300, 75),
            new Sitio("Santa Poeira", Tipo.VILA, Zona.A, 2650, 850, 70),
            new Sitio("Curral Velho", Tipo.VILA, Zona.A, 1550, 0, 65),
            new Sitio("Posto da Estrada", Tipo.VILA, Zona.A, 2450, -160, 60),
            new Sitio("Cais Afundado", Tipo.VILA, Zona.B, -900, 1500, 70),
            new Sitio("Madeireira", Tipo.VILA, Zona.B, -2400, 60, 60),
            new Sitio("Lagoa Funda", Tipo.VILA, Zona.B, -650, 1880, 50),
            new Sitio("Distrito Norte", Tipo.CIDADE, Zona.C, -600, -1850, 130),
            new Sitio("Fornalha Fria", Tipo.CIDADE, Zona.C, -2100, -1750, 100),
            new Sitio("Terra de Ninguém", Tipo.CIDADE, Zona.C, 0, -1500, 110),
            new Sitio("Cidade Alta", Tipo.CIDADE, Zona.D, 700, -1850, 130),
            new Sitio("Torre Caída", Tipo.CIDADE, Zona.D, 2250, -1270, 110),
            new Sitio("Centro Morto", Tipo.CIDADE, Zona.NUCLEO, 480, -330, 150),
            new Sitio("Quadra Sete", Tipo.CIDADE, Zona.NUCLEO, -540, -330, 130),
            new Sitio("Marco Zero", Tipo.CIDADE, Zona.NUCLEO, 480, 120, 150),
            new Sitio("Hospital", Tipo.CIDADE, Zona.NUCLEO, -430, 260, 120),
            new Sitio("Estação", Tipo.CIDADE, Zona.NUCLEO, 30, 490, 110),
            new Sitio("Aqui Ainda Cresce", Tipo.JARDIM, Zona.NUCLEO, JARDIM_X, JARDIM_Z, JARDIM_RAIO + 4));

    public static final List<Fogueira> FOGUEIRAS = List.of(
            new Fogueira("celeiro", "Celeiro Queimado", Zona.A, 1700, 1530),
            new Fogueira("posto", "Posto da Estrada", Zona.A, 2500, -220),
            new Fogueira("clareira", "Clareira do Caçador", Zona.B, -2400, 0),
            new Fogueira("cais", "Cais Afundado", Zona.B, -900, 1530),
            new Fogueira("fornalha", "Fornalha Fria", Zona.C, -2100, -1860),
            new Fogueira("fabrica", "Distrito Norte", Zona.C, -600, -1960),
            new Fogueira("lobo", "Cidade Alta", Zona.D, 700, -2000),
            new Fogueira("torre", "Torre Caída", Zona.D, 2300, -1300),
            new Fogueira("marco", "Marco Zero", Zona.NUCLEO, 580, -120));

    public static final int[][] ESTRADAS = {
            {850, 1740, 1230, 1300, 1600, 900, 2000, 510},
            {1230, 1300, 1700, 1515},
            {2000, 370, 1950, -150, 1910, -480, 1910, -980, 1650, -1290, 1400, -1590},
            {1950, -150, 2485, -205},
            {2070, 440, 2650, 850},
            {1950, -150, 1550, 0},
            {1230, 1300, 700, 1610, 240, 1610, -300, 1610, -900, 1500, -1500, 1150, -2000, 802},
            {-900, 1500, -650, 1880},
            {-2000, 678, -1960, 60, -1880, -440, -1880, -840, -1640, -1250, -1400, -1590},
            {-1960, 60, -2385, 15},
            {-1330, -1660, -600, -1600, 0, -1500, 700, -1600, 1330, -1660},
            {-1470, -1660, -2100, -1750, -2100, -1845},
            {-600, -1600, -600, -1945},
            {700, -1600, 700, -1985},
            {1650, -1290, 2285, -1290},
            {0, -1500, 0, -720, -290, -500, -290, -150, 0, 45},
            {55, 100, 580, 60, 580, -105},
            {0, 155, 30, 490},
            {-55, 100, -430, 260},
    };
    public static final double MEIA_ESTRADA = 3.6;

    private static final int[] ALTURA_SITIO = new int[SITIOS.size()];

    static {
        for (int i = 0; i < ALTURA_SITIO.length; i++) {
            Sitio s = SITIOS.get(i);
            ALTURA_SITIO[i] = s.tipo == Tipo.CIDADE_NO_CAMINHO ? 70 : Math.max(68, (int) Math.round(relevo(s.x, s.z)));
        }
    }

    private static double distPoligono(int[] pol, double x, double z) {
        double min = Double.MAX_VALUE;
        boolean dentro = false;
        for (int i = 0, j = pol.length - 2; i < pol.length; j = i, i += 2) {
            double ax = pol[j], az = pol[j + 1], bx = pol[i], bz = pol[i + 1];
            min = Math.min(min, distSegmento(x, z, ax, az, bx, bz));
            if ((bz > z) != (az > z) && x < (ax - bx) * (z - bz) / (az - bz) + bx) dentro = !dentro;
        }
        return dentro ? min : -min;
    }

    static double distSegmento(double x, double z, double ax, double az, double bx, double bz) {
        double dx = bx - ax, dz = bz - az;
        double t = Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz)));
        return Math.hypot(x - ax - dx * t, z - az - dz * t);
    }

    /** Distância até a costa em blocos. Positivo é terra. Pontes não contam. */
    public static double costa(double x, double z) {
        return costaDe(x, z, null);
    }

    private static double costaDe(double x, double z, Zona[] qual) {
        double wx = x + Ruido.camadas(x, z, 170, 3, 11) * 55, wz = z + Ruido.camadas(x, z, 170, 3, 12) * 55;
        double n = distPoligono(NORTE, wx, wz), b = distPoligono(POL_B, wx, wz);
        double a = distPoligono(POL_A, wx, wz), c = distPoligono(POL_N, wx, wz);
        double m = Math.max(Math.max(n, b), Math.max(a, c));
        if (qual != null) {
            qual[0] = m == n ? (x < Ruido.camadas(0, z, 120, 2, 13) * 60 ? Zona.C : Zona.D) : m == b ? Zona.B : m == a ? Zona.A : Zona.NUCLEO;
        }
        for (Passagem g : PASSAGENS) if (!g.ponte) m = Math.max(m, g.dist(x, z));
        return m;
    }

    /** Zona em que o ponto está. O mar vira MAR, menos nas pontes, que pertencem à zona mais próxima. */
    public static Zona zona(double x, double z) {
        Zona[] q = new Zona[1];
        double d = costaDe(x, z, q);
        return d > -MARGEM_SEGURA || naPonte(x, z) ? q[0] : Zona.MAR;
    }

    public static boolean naPonte(double x, double z) {
        for (Passagem g : PASSAGENS) if (g.ponte && g.dist(x, z) > -3) return true;
        return false;
    }

    /** Blocos para dentro das águas mortas; 0 é lugar seguro. Passar embaixo da ponte não protege. */
    public static double profundidadeMortal(double x, double y, double z) {
        if (y >= 66 && naPonte(x, z)) return 0;
        return Math.max(0, -costa(x, z) - MARGEM_SEGURA);
    }

    private static double relevo(double x, double z) {
        Zona[] q = new Zona[1];
        double d = costaDe(x, z, q);
        double alvo = switch (q[0]) {
            case A -> 69 + Ruido.camadas(x, z, 260, 3, 21) * 5;
            case B -> 72 + Ruido.camadas(x, z, 190, 4, 22) * 17;
            case C, D -> 80 + Ruido.camadas(x, z, 330, 4, 23) * 26;
            default -> 69 + Ruido.camadas(x, z, 120, 4, 24) * 9;
        };
        for (Passagem g : PASSAGENS) if (!g.ponte) {
            double w = Ruido.suave(-140, 0, g.dist(x, z));
            alvo += (70 - alvo) * w;
        }
        if (q[0] == Zona.B && d > 40) {
            double r = Math.abs(Ruido.camadas(x, z, 520, 2, 25));
            double w = (1 - Ruido.suave(0.018, 0.075, r)) * Ruido.suave(40, 140, d);
            alvo += (57 - alvo) * w;
        }
        if (d >= 0) return 62 + (alvo - 62) * Ruido.suave(0, 70, d);
        return Math.max(34, 61 + d * 0.32 + Ruido.camadas(x, z, 60, 2, 26) * 2);
    }

    public static double distEstrada(double x, double z) {
        double m = Double.MAX_VALUE;
        for (int[] e : ESTRADAS)
            for (int i = 0; i + 3 < e.length; i += 2) {
                // Descarta rápido trechos longe do ponto.
                if (x < Math.min(e[i], e[i + 2]) - 40 || x > Math.max(e[i], e[i + 2]) + 40
                        || z < Math.min(e[i + 1], e[i + 3]) - 40 || z > Math.max(e[i + 1], e[i + 3]) + 40) continue;
                m = Math.min(m, distSegmento(x, z, e[i], e[i + 1], e[i + 2], e[i + 3]));
            }
        return m;
    }

    public static int alturaSitio(Sitio s) {
        return ALTURA_SITIO[SITIOS.indexOf(s)];
    }

    /** Altura do bloco mais alto do chão. */
    public static int altura(int x, int z) {
        double h = relevo(x, z);
        boolean terra = costa(x, z) > 0;
        double e = distEstrada(x, z);
        if (e < 12 && terra) h = Math.max(h, h + (65 - h) * (1 - Ruido.suave(MEIA_ESTRADA, 12, e)));
        for (int i = 0; i < ALTURA_SITIO.length; i++) {
            Sitio s = SITIOS.get(i);
            double dx = Math.abs(x - s.x), dz = Math.abs(z - s.z);
            if (dx > s.raio + 40 || dz > s.raio + 40) continue;
            double w = 1 - Ruido.suave(s.raio + 3, s.raio + 38, s.tipo == Tipo.REINO ? Math.hypot(dx, dz) : Math.max(dx, dz));
            if (terra || s.tipo == Tipo.REINO) h += (ALTURA_SITIO[i] - h) * w;
        }
        for (Fogueira f : FOGUEIRAS) {
            double d = Math.hypot(x - f.x, z - f.z);
            if (d < 16) h += (alturaFogueira(f) - h) * (1 - Ruido.suave(6, 16, d));
        }
        double c = Math.hypot(x - CRATERA_X, z - CRATERA_Z);
        if (c < CRATERA_RAIO + 60) {
            double t = c / CRATERA_RAIO;
            if (t < 1) h = h - 34 * (1 - t * t) + 7 * Ruido.suave(0.7, 1, t);
            else h += 7 * (1 - Ruido.suave(CRATERA_RAIO, CRATERA_RAIO + 60, c));
        }
        return (int) Math.round(h);
    }

    private static final java.util.Map<String, Integer> ALT_FOGUEIRA = new java.util.concurrent.ConcurrentHashMap<>();

    public static int alturaFogueira(Fogueira f) {
        Integer v = ALT_FOGUEIRA.get(f.id);
        if (v != null) return v;
        double h = relevo(f.x, f.z);
        for (int i = 0; i < ALTURA_SITIO.length; i++) {
            Sitio s = SITIOS.get(i);
            if (Math.max(Math.abs(f.x - s.x), Math.abs(f.z - s.z)) <= s.raio + 10) h = ALTURA_SITIO[i];
        }
        int r = Math.max(66, (int) Math.round(h));
        ALT_FOGUEIRA.put(f.id, r);
        return r;
    }
}
