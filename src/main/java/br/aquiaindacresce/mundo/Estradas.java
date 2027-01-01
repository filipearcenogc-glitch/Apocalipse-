package br.aquiaindacresce.mundo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A malha de estradas da ilha: o caminho mais curto entre dois pontos, e onde se está depois de andar tanto nele. */
public final class Estradas {
    private Estradas() {}

    /** Um caminho já traçado: os pontos por onde passa e quanto se andou até cada um. */
    public static final class Rota {
        public final double[][] pontos;
        private final double[] ate;

        Rota(List<double[]> l) {
            pontos = l.toArray(double[][]::new);
            ate = new double[pontos.length];
            for (int i = 1; i < ate.length; i++) ate[i] = ate[i - 1] + Math.hypot(pontos[i][0] - pontos[i - 1][0], pontos[i][1] - pontos[i - 1][1]);
        }

        public double tamanho() {
            return ate[ate.length - 1];
        }

        /** {x, z} depois de andar d blocos. */
        public double[] em(double d) {
            d = Math.max(0, Math.min(tamanho(), d));
            int i = 1;
            while (i < ate.length - 1 && ate[i] < d) i++;
            double t = ate[i] == ate[i - 1] ? 0 : (d - ate[i - 1]) / (ate[i] - ate[i - 1]);
            double[] a = pontos[i - 1], b = pontos[i];
            return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
        }
    }

    private static final List<double[]> NOS = new ArrayList<>();
    private static final List<List<Integer>> VIZINHOS = new ArrayList<>();
    private static final Map<Long, Integer> QUAL = new HashMap<>();
    /** Trechos de estrada de verdade: {nó, nó}. O anel em volta dos reinos não entra. */
    private static final List<int[]> TRECHOS = new ArrayList<>();

    /** Do raio do reino para fora: rente ao muro, folgado, e por fora dos lotes de {@code obras/Crescimento}. */
    private static final int[] ANEIS = {-1, 14, 36, 58, 80};

    static {
        for (int[] e : Ilha.ESTRADAS) for (int i = 0; i + 3 < e.length; i += 2) {
            int a = no(e[i], e[i + 1]), b = no(e[i + 2], e[i + 3]);
            ligar(a, b);
            TRECHOS.add(new int[] {a, b});
        }
        // Quem só está de passagem dá a volta por fora do muro.
        int estradas = NOS.size();
        for (Ilha.Sitio s : Ilha.SITIOS) if (s.tipo() == Ilha.Tipo.REINO) {
            // Vários anéis: onde um rei ergueu fazenda ou fábrica do lado de fora, o caminho passa para o anel de dentro ou o de fora.
            int n = 32;
            int[] antes = null;
            for (int mais : ANEIS) {
                int[] anel = new int[n];
                for (int i = 0; i < n; i++) {
                    double c = Math.cos(i * 2 * Math.PI / n), q = Math.sin(i * 2 * Math.PI / n), d = s.raio() + mais;
                    // O muro não é redondo: onde ele avança, o anel de dentro avança junto.
                    d = Math.max(d, d - Reinos.alemDoMuro(s, s.x() + c * d, s.z() + q * d) + 3.5);
                    anel[i] = no(s.x() + (int) Math.round(c * d), s.z() + (int) Math.round(q * d));
                }
                for (int i = 0; i < n; i++) {
                    volta(anel[i], anel[(i + 1) % n]);
                    if (antes != null) volta(antes[i], anel[i]);
                }
                for (int i = 0; i < estradas; i++) if (Math.hypot(NOS.get(i)[0] - s.x(), NOS.get(i)[1] - s.z()) < s.raio() + 24) {
                    int perto = anel[0];
                    for (int q : anel) if (dist(i, q) < dist(i, perto)) perto = q;
                    if (mais <= 14) volta(i, perto);
                }
                antes = anel;
            }
        }
    }

    private static void volta(int a, int b) {
        double[] p = NOS.get(a), q = NOS.get(b);
        if (a != b && !VIZINHOS.get(a).contains(b) && seco(p[0], p[1], q[0], q[1])) ligar(a, b);
    }

    /** O trecho passa por dentro de algum lote {x0, z0, x1, z1}? */
    private static boolean cruza(double[] a, double[] b, List<int[]> lotes) {
        for (int[] l : lotes) {
            double de = 0, ate = 1;
            for (int k = 0; k < 2; k++) {
                double d = b[k] - a[k];
                if (Math.abs(d) < 1e-6) {
                    if (a[k] < l[k] || a[k] > l[k + 2]) ate = -1;
                    continue;
                }
                double u = (l[k] - a[k]) / d, v = (l[k + 2] - a[k]) / d;
                de = Math.max(de, Math.min(u, v));
                ate = Math.min(ate, Math.max(u, v));
            }
            if (de <= ate) return true;
        }
        return false;
    }

    private static int no(int x, int z) {
        return QUAL.computeIfAbsent(((long) x << 32) ^ (z & 0xffffffffL), k -> {
            NOS.add(new double[] {x, z});
            VIZINHOS.add(new ArrayList<>());
            return NOS.size() - 1;
        });
    }

    private static void ligar(int a, int b) {
        VIZINHOS.get(a).add(b);
        VIZINHOS.get(b).add(a);
    }

    private static double dist(int a, int b) {
        return Math.hypot(NOS.get(a)[0] - NOS.get(b)[0], NOS.get(a)[1] - NOS.get(b)[1]);
    }

    private record Entrada(double x, double z, double longe, int[] trecho) {}

    private static boolean seco(double x0, double z0, double x1, double z1) {
        double d = Math.hypot(x1 - x0, z1 - z0);
        for (double t = 0; t <= d; t += 6) {
            double x = x0 + (x1 - x0) * t / d, z = z0 + (z1 - z0) * t / d;
            if (Ilha.costa(x, z) < 3 && !Ilha.naPonte(x, z)) return false;
        }
        return true;
    }

    /** O ponto de estrada mais próximo a que se chega por terra. Nulo quando não há. */
    private static Entrada entrada(double x, double z) {
        List<Entrada> l = new ArrayList<>();
        for (int[] t : TRECHOS) {
            double[] a = NOS.get(t[0]), b = NOS.get(t[1]);
            double dx = b[0] - a[0], dz = b[1] - a[1], k = Math.max(0, Math.min(1, ((x - a[0]) * dx + (z - a[1]) * dz) / (dx * dx + dz * dz)));
            double px = a[0] + dx * k, pz = a[1] + dz * k;
            l.add(new Entrada(px, pz, Math.hypot(px - x, pz - z), t));
        }
        l.sort(java.util.Comparator.comparingDouble(Entrada::longe));
        for (Entrada e : l) if (e.longe < 2 || seco(x, z, e.x, e.z)) return e;
        return null;
    }

    /** O caminho mais curto pelas estradas. Sai direto do ponto dado até a estrada. Nulo quando a água não deixa. */
    public static Rota rota(double x0, double z0, double x1, double z1) {
        return rota(x0, z0, x1, z1, List.of());
    }

    /** O mesmo, sem passar por dentro dos lotes dados, cada um {x0, z0, x1, z1}. */
    public static Rota rota(double x0, double z0, double x1, double z1, List<int[]> lotes) {
        Entrada a = entrada(x0, z0), b = entrada(x1, z1);
        if (a == null || b == null) return null;
        List<double[]> l = new ArrayList<>();
        por(l, x0, z0);
        por(l, a.x, a.z);
        if (a.trecho != b.trecho) {
            int n = NOS.size();
            double[] d = new double[n];
            int[] de = new int[n];
            boolean[] feito = new boolean[n];
            Arrays.fill(d, Double.MAX_VALUE);
            Arrays.fill(de, -1);
            var fila = new java.util.PriorityQueue<double[]>(java.util.Comparator.comparingDouble(q -> q[0]));
            for (int i : a.trecho) {
                d[i] = Math.hypot(NOS.get(i)[0] - a.x, NOS.get(i)[1] - a.z);
                fila.add(new double[] {d[i], i});
            }
            while (!fila.isEmpty() && !(feito[b.trecho[0]] && feito[b.trecho[1]])) {
                int m = (int) fila.poll()[1];
                if (feito[m]) continue;
                feito[m] = true;
                for (int v : VIZINHOS.get(m)) {
                    double ate = d[m] + dist(m, v);
                    if (feito[v] || ate >= d[v] || cruza(NOS.get(m), NOS.get(v), lotes)) continue;
                    d[v] = ate;
                    de[v] = m;
                    fila.add(new double[] {ate, v});
                }
            }
            int fim = -1;
            double melhor = Double.MAX_VALUE;
            for (int i : b.trecho) {
                double v = d[i] == Double.MAX_VALUE ? d[i] : d[i] + Math.hypot(NOS.get(i)[0] - b.x, NOS.get(i)[1] - b.z);
                if (v < melhor) {
                    melhor = v;
                    fim = i;
                }
            }
            // Cercado de prédios por todos os lados: passa por onde der.
            if (fim < 0) return lotes.isEmpty() ? null : rota(x0, z0, x1, z1);
            List<double[]> meio = new ArrayList<>();
            for (int i = fim; i >= 0; i = de[i]) meio.add(0, NOS.get(i));
            for (double[] p : meio) por(l, p[0], p[1]);
        }
        por(l, b.x, b.z);
        por(l, x1, z1);
        if (l.size() < 2) l.add(new double[] {x1 + 0.1, z1});
        return new Rota(l);
    }

    private static void por(List<double[]> l, double x, double z) {
        if (l.isEmpty() || Math.hypot(l.get(l.size() - 1)[0] - x, l.get(l.size() - 1)[1] - z) > 0.5) l.add(new double[] {x, z});
    }

    /** O pedaço de estrada mais próximo de um reino, do lado de fora do muro. */
    public static double[] porta(int x, int z, int raio) {
        Entrada e = entrada(x, z);
        if (e == null) return null;
        double d = e.longe, fora = raio + 4;
        // Reino no meio do mato: a viagem começa fora do cercado e segue reto até a estrada.
        return d >= fora ? new double[] {x + (e.x - x) * fora / d, z + (e.z - z) * fora / d} : new double[] {e.x, e.z};
    }
}
