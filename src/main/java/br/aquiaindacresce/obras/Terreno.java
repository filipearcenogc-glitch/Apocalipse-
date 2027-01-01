package br.aquiaindacresce.obras;

import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Lugares;
import br.aquiaindacresce.poder.Reino;

/** A área plana em volta de um trono fundado: até onde ela vai e que altura cada ponto deve ter. */
public final class Terreno {
    private Terreno() {}

    /** Metade do lado da área plana, e a rampa que a liga ao terreno em volta. */
    public static final int MAXIMO = 40, MINIMO = 18, BORDA = 8;

    /** @param motivo o que impediu a área de ser maior; vazio quando ela saiu inteira. */
    public record Limite(int raio, String motivo) {}

    /** A maior área que não encosta em nada que já é da ilha. */
    public static Limite limite(int x, int z) {
        String motivo = "";
        int r = MAXIMO;
        while (r > 0) {
            String m = estorvo(x, z, r);
            if (m == null) break;
            motivo = m;
            r--;
        }
        return new Limite(r, motivo);
    }

    private static boolean toca(int x, int z, int r, double ox, double oz, double raio) {
        return Math.hypot(Math.max(0, Math.abs(ox - x) - r - BORDA), Math.max(0, Math.abs(oz - z) - r - BORDA)) < raio + 1;
    }

    private static String estorvo(int x, int z, int r) {
        for (Ilha.Sitio s : Ilha.SITIOS) if (Math.max(Math.abs(s.x() - x), Math.abs(s.z() - z)) < s.raio() + r + BORDA + 3) return s.nome();
        for (Lugares.Lugar l : Lugares.aoRedor(x, z, 120)) if (toca(x, z, r, l.x(), l.z(), l.tipo().raio + 2)) return l.nome();
        for (Ilha.Fogueira f : Ilha.FOGUEIRAS) if (toca(x, z, r, f.x(), f.z(), 9)) return "Fogueira: " + f.nome();
        if (toca(x, z, r, Ilha.INICIO_X, Ilha.INICIO_Z, 14)) return "a praia da chegada";
        if (toca(x, z, r, Ilha.CRATERA_X, Ilha.CRATERA_Z, Ilha.CRATERA_RAIO + 10)) return "a cratera";
        int f = r + BORDA;
        for (int k = -f; k <= f; k += 4)
            for (int[] q : new int[][] {{k, -f}, {k, f}, {-f, k}, {f, k}}) {
                if (Ilha.costa(x + q[0], z + q[1]) < 3) return "a água";
                if (Ilha.naPonte(x + q[0], z + q[1])) return "a ponte";
            }
        return null;
    }

    /** O bloco mais alto do chão depois da limpeza. */
    public static int altura(Reino r, int x, int z) {
        int n = Ilha.altura(x, z), g = r.y - 1, d = Math.max(Math.abs(x - r.x), Math.abs(z - r.z));
        if (r.plano == 0 || d > r.plano + BORDA) return n;
        if (d <= r.plano) return g;
        double t = (d - r.plano) / (BORDA + 1.0);
        return (int) Math.round(g + (n - g) * t);
    }

    public static int colunas(Reino r) {
        int lado = 2 * (r.plano + BORDA) + 1;
        return r.plano == 0 ? 0 : lado * lado;
    }

    public static boolean pendente(Reino r) {
        return r.limpos < colunas(r);
    }

    /** A coluna de número i, contando do trono para fora, em anéis. */
    public static int[] coluna(Reino r, int i) {
        if (i == 0) return new int[] {r.x, r.z};
        int d = (int) Math.ceil((Math.sqrt(i + 1.0) - 1) / 2);
        int k = i - (2 * d - 1) * (2 * d - 1), lado = k / (2 * d), p = k % (2 * d);
        return switch (lado) {
            case 0 -> new int[] {r.x - d + p, r.z - d};
            case 1 -> new int[] {r.x + d, r.z - d + p};
            case 2 -> new int[] {r.x + d - p, r.z + d};
            default -> new int[] {r.x - d, r.z + d - p};
        };
    }

    /** Cabe uma construção de 13 blocos aqui sem ficar metade na rampa? Fora da área limpa vale o terreno da ilha. */
    public static String recusa(Reino r, int x, int z, int chao) {
        return recusa(r, x, z, chao, 6, 6);
    }

    /** O mesmo, para um lote com estes meios lados. */
    public static String recusa(Reino r, int x, int z, int chao, int lx, int lz) {
        int dx = Math.abs(x - r.x), dz = Math.abs(z - r.z);
        if (r.plano > 0 && Math.max(dx + lx, dz + lz) <= r.plano) return chao == r.y - 1 ? null : "Escolha um lugar no chão plano";
        if (r.plano > 0 && Math.max(dx - lx, dz - lz) <= r.plano + BORDA) return "Aqui é a rampa. Chegue mais perto do trono";
        return Math.abs(chao - Ilha.altura(x, z)) > 4 ? "Escolha um lugar no chão" : null;
    }
}
