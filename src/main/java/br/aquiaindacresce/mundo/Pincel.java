package br.aquiaindacresce.mundo;

import static br.aquiaindacresce.mundo.Bloco.*;

/** Desenha uma construção com o centro em (cx, y0, cz), já girada. A frente fica para o sul quando giro = 0. */
final class Pincel {
    final Pedaco p;
    final int cx, y0, cz, giro, sal;

    Pincel(Pedaco p, int cx, int y0, int cz, int giro, int sal) {
        this.p = p;
        this.cx = cx;
        this.y0 = y0;
        this.cz = cz;
        this.giro = giro & 3;
        this.sal = sal;
    }

    /** Outro pincel, deslocado e girado em relação a este. */
    Pincel em(int dx, int dy, int dz, int maisGiro) {
        return new Pincel(p, x(dx, dz), y0 + dy, z(dx, dz), giro + maisGiro, Ruido.hash(x(dx, dz), z(dx, dz), sal));
    }

    int y0() {
        return y0;
    }

    int x(int dx, int dz) {
        return cx + switch (giro) { case 0 -> dx; case 1 -> -dz; case 2 -> -dx; default -> dz; };
    }

    int z(int dx, int dz) {
        return cz + switch (giro) { case 0 -> dz; case 1 -> dx; case 2 -> -dz; default -> -dx; };
    }

    private static final Bloco[][] RODAS = {
        {CAMA_PE_N, CAMA_PE_L, CAMA_PE_S, CAMA_PE_O}, {CAMA_CAB_N, CAMA_CAB_L, CAMA_CAB_S, CAMA_CAB_O}, {ESCADA_N, ESCADA_L, ESCADA, ESCADA_O},
        {DEGRAU_N, DEGRAU_L, DEGRAU_S, DEGRAU_O}, {TRONCO_X, TRONCO_Z, TRONCO_X, TRONCO_Z}, {GRADE_X, GRADE_Z, GRADE_X, GRADE_Z},
        {CERCA_X, CERCA_Z, CERCA_X, CERCA_Z}, {TRILHO_X, TRILHO_Z, TRILHO_X, TRILHO_Z}};
    private static final Bloco[][] RODA_DE = new Bloco[Bloco.values().length][];

    static {
        for (Bloco[] r : RODAS) for (Bloco b : r) RODA_DE[b.ordinal()] = r;
    }

    private Bloco girado(Bloco b) {
        Bloco[] r = giro == 0 ? null : RODA_DE[b.ordinal()];
        if (r == null) return b;
        for (int i = 0; i < 4; i++) if (r[i] == b) return r[i + giro & 3];
        return b;
    }

    void b(int dx, int y, int dz, Bloco b) {
        p.por(x(dx, dz), y0 + y, z(dx, dz), girado(b));
    }

    void seVazio(int dx, int y, int dz, Bloco b) {
        p.porSeVazio(x(dx, dz), y0 + y, z(dx, dz), girado(b));
    }

    /** AR quando o ponto é de outro chunk. */
    Bloco ler(int dx, int y, int dz) {
        return tem(dx, dz) ? p.ler(x(dx, dz), y0 + y, z(dx, dz)) : AR;
    }

    boolean tem(int dx, int dz) {
        return p.contem(x(dx, dz), z(dx, dz));
    }

    /** Vale a pena desenhar algo deste tamanho neste chunk? */
    boolean toca(int dx, int dz, int raio) {
        int x = x(dx, dz), z = z(dx, dz);
        return x + raio >= p.x0 && x - raio <= p.x0 + 15 && z + raio >= p.z0 && z - raio <= p.z0 + 15;
    }

    double acaso(int dx, int y, int dz, int s) {
        return Ruido.acaso(x(dx, dz), y0 + y, z(dx, dz), s);
    }

    void bau(int dx, int y, int dz, String saque) {
        p.bau(x(dx, dz), y0 + y, z(dx, dz), saque);
    }

    void caixa(int xa, int ya, int za, int xb, int yb, int zb, Bloco b) {
        for (int x = Math.min(xa, xb); x <= Math.max(xa, xb); x++)
            for (int z = Math.min(za, zb); z <= Math.max(za, zb); z++) if (tem(x, z))
                for (int y = ya; y <= yb; y++) b(x, y, z, b);
    }

    /** Só as quatro paredes. */
    void paredes(int xa, int ya, int za, int xb, int yb, int zb, Bloco b) {
        caixa(xa, ya, za, xb, yb, za, b);
        caixa(xa, ya, zb, xb, yb, zb, b);
        caixa(xa, ya, za, xa, yb, zb, b);
        caixa(xb, ya, za, xb, yb, zb, b);
    }

    /** Assenta no terreno: preenche embaixo do piso e limpa o que estiver em cima. */
    void base(int xa, int za, int xb, int zb, int limpa, Bloco piso) {
        for (int x = xa; x <= xb; x++)
            for (int z = za; z <= zb; z++) {
                if (!tem(x, z)) continue;
                int chao = Ilha.altura(x(x, z), z(x, z)) - y0;
                for (int y = Math.min(0, chao) - 1; y < 0; y++) b(x, y, z, PEDREGULHO);
                b(x, 0, z, piso);
                for (int y = 1; y <= Math.max(limpa, chao + 1); y++) b(x, y, z, AR);
            }
    }

    /** Altura do chão em relação à base. */
    int chao(int dx, int dz) {
        return Ilha.altura(x(dx, dz), z(dx, dz)) - y0;
    }

    /** Põe em cima do terreno, onde quer que ele esteja. */
    void noChao(int dx, int y, int dz, Bloco b) {
        if (tem(dx, dz)) b(dx, chao(dx, dz) + y, dz, b);
    }

    void disco(int dx, int y, int dz, double r, Bloco b) {
        int m = (int) Math.ceil(r);
        for (int x = -m; x <= m; x++) for (int z = -m; z <= m; z++) if (x * x + z * z <= r * r + 0.3) b(dx + x, y, dz + z, b);
    }

    void anel(int dx, int y, int dz, double r, double grossura, Bloco b) {
        int m = (int) Math.ceil(r);
        for (int x = -m; x <= m; x++) for (int z = -m; z <= m; z++) {
            double d = Math.hypot(x, z);
            if (d <= r + 0.3 && d > r - grossura) b(dx + x, y, dz + z, b);
        }
    }

    void tubo(int dx, int ya, int yb, int dz, double r, double grossura, Bloco b) {
        for (int y = ya; y <= yb; y++) anel(dx, y, dz, r, grossura, b);
    }

    /** Linha grossa entre dois pontos. */
    void viga(double xa, double ya, double za, double xb, double yb, double zb, Bloco b) {
        int n = (int) Math.ceil(Math.max(Math.abs(xb - xa), Math.max(Math.abs(yb - ya), Math.abs(zb - za))));
        for (int i = 0; i <= n; i++) {
            double t = n == 0 ? 0 : (double) i / n;
            b((int) Math.round(xa + (xb - xa) * t), (int) Math.round(ya + (yb - ya) * t), (int) Math.round(za + (zb - za) * t), b);
        }
    }

    /** Buraco de bomba: arranca uma esfera e espalha entulho embaixo. Nunca fura o piso. */
    void impacto(int dx, int y, int dz, double r) {
        int m = (int) Math.ceil(r);
        for (int x = -m; x <= m; x++) for (int z = -m; z <= m; z++) {
            if (!tem(dx + x, dz + z)) continue;
            double plano = Math.hypot(x, z);
            if (plano > r) continue;
            for (int k = Math.max(1, y - m); k <= y + m; k++) {
                double d = Math.sqrt(plano * plano + (k - y) * (k - y)) + acaso(dx + x, k, dz + z, 201) * 1.6;
                if (d < r) b(dx + x, k, dz + z, AR);
            }
            double e = acaso(dx + x, 0, dz + z, 202) * (1.25 - plano / r) * 2.6;
            for (int k = 1; k <= e; k++) b(dx + x, k, dz + z, acaso(dx + x, k, dz + z, 203) < 0.6 ? CONCRETO : CASCALHO);
        }
    }

    /** Várias bombas sobre uma área, na quantidade que a guerra pedir. */
    void bombardear(int xa, int za, int xb, int zb, int alt, int quantas, double r) {
        for (int i = 0; i < quantas; i++) {
            int h = Ruido.hash(cx + i * 31, cz, sal + i);
            int x = xa + Math.floorMod(h, xb - xa + 1), z = za + Math.floorMod(h >> 9, zb - za + 1);
            impacto(x, Math.floorMod(h >> 18, Math.max(1, alt)) + alt / 3, z, r * (0.7 + 0.6 * Ruido.acaso(cx + i, cz, sal)));
        }
    }

    /** Tira blocos soltos e troca alguns por sujeira do tempo. */
    void envelhecer(int xa, int za, int xb, int zb, int alt, double quanto) {
        for (int x = xa; x <= xb; x++) for (int z = za; z <= zb; z++) if (tem(x, z)) for (int y = 1; y <= alt; y++) {
            Bloco b = ler(x, y, z);
            if (b == AR || b == BARRIL || b == TRONO || b.name().startsWith("ESCADA") || b.name().startsWith("CAMA")) continue;
            double a = acaso(x, y, z, 204);
            if (a < quanto) b(x, y, z, b == VIDRO ? AR : y > 2 ? AR : b);
            else if (a > 1 - quanto * 1.5) b(x, y, z, switch (b) {
                case BRANCO, CONCRETO -> TIJOLO_PEDRA;
                case CHAPA -> SUCATA;
                case TIJOLO_PEDRA -> PEDREGULHO;
                case VIDRO -> AR;
                default -> b;
            });
        }
    }
}
