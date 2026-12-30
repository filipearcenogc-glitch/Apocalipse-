package br.aquiaindacresce.mundo;

import java.util.ArrayList;
import java.util.List;

/** Um chunk em construção. Tudo que cai fora dele é ignorado, então uma obra pode ser desenhada inteira em cada chunk que toca. */
public final class Pedaco {
    public static final int MIN_Y = -64, ALTURA = 384;
    private static final Bloco[] BLOCOS = Bloco.values();

    public record Bau(int x, int y, int z, String saque) {}

    public final int x0, z0;
    public final List<Bau> baus = new ArrayList<>();
    private final byte[] dados = new byte[16 * 16 * ALTURA];

    public Pedaco(int cx, int cz) {
        x0 = cx << 4;
        z0 = cz << 4;
    }

    public boolean contem(int x, int z) {
        return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16;
    }

    private int i(int x, int y, int z) {
        return ((y - MIN_Y) << 8) | ((z - z0) << 4) | (x - x0);
    }

    public void por(int x, int y, int z, Bloco b) {
        if (contem(x, z) && y >= MIN_Y && y < MIN_Y + ALTURA) dados[i(x, y, z)] = (byte) b.ordinal();
    }

    /** Só ocupa espaço vazio. */
    public void porSeVazio(int x, int y, int z, Bloco b) {
        if (contem(x, z) && ler(x, y, z) == Bloco.AR) por(x, y, z, b);
    }

    public Bloco ler(int x, int y, int z) {
        return BLOCOS[dados[i(x, y, z)] & 255];
    }

    public void bau(int x, int y, int z, String saque) {
        if (!contem(x, z)) return;
        por(x, y, z, Bloco.BARRIL);
        baus.add(new Bau(x, y, z, saque));
    }

    public int topo(int x, int z) {
        for (int y = MIN_Y + ALTURA - 1; y >= MIN_Y; y--) if (dados[i(x, y, z)] != 0) return y;
        return MIN_Y;
    }
}
