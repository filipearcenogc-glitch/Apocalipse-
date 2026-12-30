package br.aquiaindacresce.mundo;

/** Ruído determinístico: o mesmo ponto dá sempre o mesmo valor, em qualquer mundo e com qualquer seed. */
public final class Ruido {
    private Ruido() {}

    public static int hash(int x, int z, int sal) {
        int h = x * 0x1F1F1F1F ^ z * 0x5F356495 ^ sal * 0x27D4EB2D;
        h = (h ^ (h >>> 15)) * 0x85EBCA6B;
        h = (h ^ (h >>> 13)) * 0xC2B2AE35;
        return h ^ (h >>> 16);
    }

    /** 0..1 */
    public static double acaso(int x, int z, int sal) {
        return (hash(x, z, sal) & 0x7FFFFFFF) / (double) 0x7FFFFFFF;
    }

    public static double acaso(int x, int y, int z, int sal) {
        return acaso(x + y * 7919, z - y * 104729, sal);
    }

    private static double valor(double x, double z, int sal) {
        int xi = (int) Math.floor(x), zi = (int) Math.floor(z);
        double fx = x - xi, fz = z - zi;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = acaso(xi, zi, sal), b = acaso(xi + 1, zi, sal);
        double c = acaso(xi, zi + 1, sal), d = acaso(xi + 1, zi + 1, sal);
        return (a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz;
    }

    /** -1..1, várias camadas. */
    public static double camadas(double x, double z, double escala, int n, int sal) {
        double soma = 0, amp = 1, total = 0;
        x /= escala;
        z /= escala;
        for (int i = 0; i < n; i++) {
            soma += (valor(x, z, sal + i * 31) * 2 - 1) * amp;
            total += amp;
            amp *= 0.5;
            x *= 2.03;
            z *= 2.03;
        }
        return soma / total;
    }

    public static double suave(double a, double b, double v) {
        double t = Math.max(0, Math.min(1, (v - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }
}
