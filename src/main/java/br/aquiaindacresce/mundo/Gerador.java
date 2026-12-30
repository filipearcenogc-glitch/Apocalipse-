package br.aquiaindacresce.mundo;

import static br.aquiaindacresce.mundo.Bloco.*;

/** Monta um chunk completo da ilha: solo, minérios, água, vegetação e construções. */
public final class Gerador {
    private Gerador() {}

    private static final int CELULA = 9, POCO_RESIDUO = 43;

    public static Pedaco gerar(int cx, int cz) {
        Pedaco p = new Pedaco(cx, cz);
        for (int x = p.x0; x < p.x0 + 16; x++)
            for (int z = p.z0; z < p.z0 + 16; z++) coluna(p, x, z);
        for (int gx = Math.floorDiv(p.x0 - 5, CELULA); gx <= Math.floorDiv(p.x0 + 20, CELULA); gx++)
            for (int gz = Math.floorDiv(p.z0 - 5, CELULA); gz <= Math.floorDiv(p.z0 + 20, CELULA); gz++) arvore(p, gx, gz);
        Obras.desenhar(p);
        return p;
    }

    private static void coluna(Pedaco p, int x, int z) {
        int h = Ilha.altura(x, z);
        double costa = Ilha.costa(x, z);
        Zona zona = Ilha.zona(x, z);
        double cratera = Math.hypot(x - Ilha.CRATERA_X, z - Ilha.CRATERA_Z);
        boolean naCratera = cratera < Ilha.CRATERA_RAIO;
        Bloco topo = superficie(x, z, h, costa, zona, cratera);
        Bloco meio = zona == Zona.NUCLEO ? (naCratera ? BASALTO : TERRA_SECA) : topo == AREIA || topo == CASCALHO ? topo : TERRA;
        for (int y = Pedaco.MIN_Y; y <= h; y++) {
            Bloco b;
            if (y == Pedaco.MIN_Y || y < Pedaco.MIN_Y + 4 && Ruido.acaso(x, y, z, 1) < 0.5) b = ROCHA_MATRIZ;
            else if (y == h) b = topo;
            else if (y > h - 4) b = meio;
            else b = subsolo(x, y, z, zona);
            p.por(x, y, z, b);
        }
        if (naCratera) for (int y = h + 1; y <= POCO_RESIDUO; y++) p.por(x, y, z, RESIDUO);
        else for (int y = h + 1; y <= Ilha.NIVEL_MAR; y++) p.por(x, y, z, AGUA);

        if (h > Ilha.NIVEL_MAR && !naCratera) {
            double a = Ruido.acaso(x, z, 30);
            boolean verde = topo == GRAMA || topo == PODZOL;
            if (verde && a < (zona == Zona.B ? 0.3 : 0.12)) p.por(x, h + 1, z, CAPIM);
            else if (topo == TERRA_SECA && a > 0.975) p.por(x, h + 1, z, ARBUSTO_MORTO);
        }
    }

    private static Bloco superficie(int x, int z, int h, double costa, Zona zona, double cratera) {
        double a = Ruido.acaso(x, z, 31);
        if (h < Ilha.NIVEL_MAR && zona != Zona.NUCLEO || zona == Zona.MAR) return a < 0.6 ? CASCALHO : AREIA;
        if (Ilha.distEstrada(x, z) < Ilha.MEIA_ESTRADA && costa > 0) return a < 0.86 ? ASFALTO : CASCALHO;
        for (Ilha.Sitio s : Ilha.SITIOS) {
            int dx = x - s.x(), dz = z - s.z(), m = Math.max(Math.abs(dx), Math.abs(dz));
            if (m > s.raio() || costa < 15) continue;
            switch (s.tipo()) {
                case CIDADE -> {
                    if (rua(dx, 28) || rua(dz, 28)) return a < 0.82 ? ASFALTO : CASCALHO;
                    if (a < 0.35) return CONCRETO;
                }
                case JARDIM -> {
                    return Math.hypot(dx, dz) < Ilha.JARDIM_RAIO ? GRAMA : CINZA;
                }
                case VILA -> {
                    if (rua(dx, 20) || rua(dz, 20)) return a < 0.6 ? TERRA_SECA : CASCALHO;
                }
                default -> {
                    if (Math.min(Math.abs(dx), Math.abs(dz)) <= 3) return a < 0.7 ? CASCALHO : PEDREGULHO;
                    if (Math.hypot(dx, dz) < s.raio() * 0.9 && Ruido.camadas(x, z, 14, 2, 38) + a * 0.3 > 0) return TERRA_SECA;
                }
            }
        }
        if (costa < 16 + Ruido.camadas(x, z, 30, 2, 32) * 10) return zona == Zona.C || zona == Zona.D || zona == Zona.NUCLEO ? CASCALHO : AREIA;
        double n = Ruido.camadas(x, z, 45, 3, 33);
        return switch (zona) {
            case A -> campo(x, z) ? (Math.floorMod(z, 4) == 0 ? CASCALHO : TERRA_SECA) : n > 0.22 ? TERRA_SECA : GRAMA;
            case B -> n > 0.12 ? PODZOL : GRAMA;
            case C, D -> n > 0.38 ? PEDRA : NEVE;
            default -> cratera < Ilha.CRATERA_RAIO + 50 ? (a < 0.02 ? MAGMA : a < 0.35 ? CINZA : BASALTO) : n > 0.3 ? TERRA_SECA : n < -0.35 ? BASALTO : CINZA;
        };
    }

    static boolean rua(int d, int passo) {
        return Math.floorMod(d, passo) < 6;
    }

    /** Lavouras abandonadas da Zona A. */
    private static boolean campo(int x, int z) {
        int gx = Math.floorDiv(x, 70), gz = Math.floorDiv(z, 52);
        int lx = Math.floorMod(x, 70), lz = Math.floorMod(z, 52);
        return Ruido.acaso(gx, gz, 34) < 0.2 && lx > 4 && lx < 64 && lz > 4 && lz < 46;
    }

    private static Bloco subsolo(int x, int y, int z, Zona zona) {
        Bloco rocha = y < 0 + (Ruido.hash(x, z, 35) & 3) ? ARDOSIA : PEDRA;
        int gx = Math.floorDiv(x, 5), gy = Math.floorDiv(y, 5), gz = Math.floorDiv(z, 5);
        double t = Ruido.acaso(gx, gy, gz, 36);
        if (t > 0.12 || Math.floorMod(x, 5) > 2 || Math.floorMod(y, 5) > 2 || Math.floorMod(z, 5) > 2 || Ruido.acaso(x, y, z, 37) > 0.4) return rocha;
        t /= 0.12;
        boolean industrial = zona == Zona.C || zona == Zona.D;
        if (y < 0) {
            if (t < 0.05 && zona == Zona.NUCLEO) return DIAMANTE;
            if (t < 0.18 && (industrial || zona == Zona.NUCLEO)) return OURO;
            if (t < 0.4 && industrial) return REDSTONE;
            return rocha;
        }
        if (t < 0.4) return CARVAO;
        if (t < (industrial || zona == Zona.B ? 0.8 : 0.5)) return FERRO;
        return t > 0.85 ? COBRE : rocha;
    }

    // ---------------------------------------------------------------- vegetação

    private static void arvore(Pedaco p, int gx, int gz) {
        int x = gx * CELULA + 1 + Math.floorMod(Ruido.hash(gx, gz, 90), CELULA - 2);
        int z = gz * CELULA + 1 + Math.floorMod(Ruido.hash(gx, gz, 91), CELULA - 2);
        double a = Ruido.acaso(gx, gz, 92);
        if (a > 0.72 || Ilha.costa(x, z) < 22) return;
        Zona zona = Ilha.zona(x, z);
        double viva = switch (zona) { case A -> 0.03; case B -> 0.72; case C, D -> 0.15; default -> 0; };
        double morta = switch (zona) { case A -> 0.05; case B -> 0; case C, D -> 0.2; default -> 0.08; };
        if (a > Math.max(viva, morta) || Ilha.distEstrada(x, z) < 8 || zona == Zona.A && campo(x, z)) return;
        for (Ilha.Sitio s : Ilha.SITIOS) if (Math.max(Math.abs(x - s.x()), Math.abs(z - s.z())) < s.raio() + 6) return;
        for (Ilha.Fogueira f : Ilha.FOGUEIRAS) if (Math.hypot(x - f.x(), z - f.z()) < 11) return;
        for (Lugares.Lugar l : Lugares.perto(x, z)) if (Math.hypot(x - l.x(), z - l.z()) < l.tipo().raio + 5) return;
        if (Math.hypot(x - Ilha.CRATERA_X, z - Ilha.CRATERA_Z) < Ilha.CRATERA_RAIO + 40) return;
        int y = Ilha.altura(x, z);
        if (y <= Ilha.NIVEL_MAR) return;
        int s = Ruido.hash(gx, gz, 93);
        if (a > viva) morta(p, x, y, z, s);
        else if (zona == Zona.C || zona == Zona.D || zona == Zona.B && (s & 3) == 0) pinheiro(p, x, y, z, s);
        else carvalho(p, x, y, z, s);
    }

    private static void carvalho(Pedaco p, int x, int y, int z, int s) {
        int alt = 6 + (s >>> 4 & 3) + (s >>> 7 & 3), r = 3 + (s >>> 10 & 1);
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++)
                for (int dy = -2; dy <= 3; dy++)
                    if (dx * dx + dz * dz + dy * dy * 1.7 < r * r + 0.8 - Ruido.acaso(x + dx, dy, z + dz, 94) * 3) p.porSeVazio(x + dx, y + alt + dy, z + dz, FOLHA);
        for (int k = 1; k <= alt; k++) p.por(x, y + k, z, TRONCO_CARVALHO);
    }

    private static void pinheiro(Pedaco p, int x, int y, int z, int s) {
        int alt = 10 + (s >>> 4 & 7);
        for (int k = 3; k <= alt + 1; k++) {
            double r = Math.min(3.6, (alt + 2 - k) * 0.42) * (k % 2 == 0 ? 1 : 0.6);
            int m = (int) Math.ceil(r);
            for (int dx = -m; dx <= m; dx++) for (int dz = -m; dz <= m; dz++) if (dx * dx + dz * dz <= r * r + 0.2) p.porSeVazio(x + dx, y + k, z + dz, PINHO);
        }
        for (int k = 1; k <= alt; k++) p.por(x, y + k, z, TRONCO);
    }

    private static void morta(Pedaco p, int x, int y, int z, int s) {
        int alt = 4 + (s >>> 4 & 3);
        for (int k = 1; k <= alt; k++) p.por(x, y + k, z, TRONCO_MORTO);
        int dx = (s & 1) == 0 ? 1 : -1, dz = (s & 2) == 0 ? 1 : -1;
        p.por(x + dx, y + alt - 1, z, TRONCO_MORTO);
        p.por(x + 2 * dx, y + alt, z, TRONCO_MORTO);
        p.por(x, y + alt - 2, z + dz, TRONCO_MORTO);
    }
}
