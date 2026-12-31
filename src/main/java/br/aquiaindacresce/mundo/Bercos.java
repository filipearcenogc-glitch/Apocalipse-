package br.aquiaindacresce.mundo;

import java.util.ArrayList;
import java.util.List;

/** Lugares onde alguém acorda na ilha. Cada jogador fica com um, longe de todos os outros, para fazer o próprio caminho. */
public final class Bercos {
    private Bercos() {}

    public static final int LONGE = 520;
    /** O primeiro é a praia de sempre; cada um dos seguintes é o ponto mais longe dos anteriores. */
    public static final List<int[]> TODOS = new ArrayList<>();

    static {
        List<int[]> l = new ArrayList<>();
        for (int x = -2900; x <= 3000; x += 60) for (int z = -2300; z <= 2250; z += 60) if (serve(x, z)) l.add(new int[] {x, z});
        TODOS.add(new int[] {Ilha.INICIO_X, Ilha.INICIO_Z});
        while (true) {
            int[] b = maisLonge(l, TODOS);
            if (b == null || folga(b, TODOS) < LONGE) break;
            TODOS.add(b);
        }
    }

    /** Chão firme, fora de reino e de estrada, sem covil nem ruína ao lado. */
    private static boolean serve(int x, int z) {
        Zona zona = Ilha.zona(x, z);
        if (zona == Zona.MAR || zona == Zona.NUCLEO || Ilha.costa(x, z) < 16 || Ilha.altura(x, z) < Ilha.NIVEL_MAR + 2) return false;
        for (int[] d : new int[][] {{6, 0}, {-6, 0}, {0, 6}, {0, -6}}) if (Math.abs(Ilha.altura(x + d[0], z + d[1]) - Ilha.altura(x, z)) > 3) return false;
        for (Ilha.Sitio s : Ilha.SITIOS) if (Math.hypot(s.x() - x, s.z() - z) < s.raio() + (s.tipo() == Ilha.Tipo.REINO ? 220 : 70)) return false;
        for (Lugares.Lugar q : Lugares.TODOS) if (Math.hypot(q.x() - x, q.z() - z) < (q.tipo().bandido() ? 140 : q.tipo().raio + 45)) return false;
        return true;
    }

    private static double folga(int[] b, List<int[]> outros) {
        double d = Double.MAX_VALUE;
        for (int[] o : outros) d = Math.min(d, Math.hypot(o[0] - b[0], o[1] - b[1]));
        return d;
    }

    private static int[] maisLonge(List<int[]> l, List<int[]> outros) {
        int[] melhor = null;
        for (int[] b : l) if (melhor == null || folga(b, outros) > folga(melhor, outros)) melhor = b;
        return melhor;
    }

    /** @param gente onde já há alguém. O primeiro de todos fica com a praia. */
    public static int[] escolher(List<int[]> gente) {
        return gente.isEmpty() ? TODOS.get(0) : maisLonge(TODOS, gente);
    }

    /** Perto do berço de alguém os bichos não fazem toca. */
    public static boolean perto(double x, double z, double d) {
        for (int[] b : TODOS) if (Math.hypot(b[0] - x, b[1] - z) < d) return true;
        return false;
    }
}
