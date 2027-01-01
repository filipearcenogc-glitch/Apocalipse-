package br.aquiaindacresce.obras;

import static br.aquiaindacresce.mundo.Bloco.*;

import br.aquiaindacresce.mundo.Bloco;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Ruido;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Transforma uma {@link Obra} na lista de blocos, já na ordem em que serão assentados. */
public final class Planta {
    private Planta() {}

    /** @param abrir limpa mato e folha em vez de pôr bloco; nunca apaga construção. */
    public record Peca(int x, int y, int z, Bloco bloco, boolean abrir) {}

    /** Quantos blocos uma unidade de material paga. */
    public static final int BLOCOS_POR_UNIDADE = 4;

    /** Prédio grande usa material misto, com entulho no meio: cada unidade rende mais. */
    public static int porUnidade(Obra o) {
        return o.projeto.predio == null ? BLOCOS_POR_UNIDADE : 14;
    }

    public static List<Peca> desenhar(Obra o) {
        List<Peca> p = new ArrayList<>();
        switch (o.projeto) {
            case MURALHA -> muralha(o, p);
            case TORRE -> torre(o, p);
            case CASA -> casa(o, p);
            case HORTA -> horta(o, p);
            case PRISAO -> prisao(o, p);
            case CAMPO -> campo(o, p);
            case FABRICA, FAZENDA, MINA, OFICINA, QUARTEL -> Industria.desenhar(o, o.projeto.predio, null, p);
        }
        return p;
    }

    public static int custo(Obra o) {
        return (int) Math.ceil(desenhar(o).stream().filter(q -> !q.abrir).count() / (double) porUnidade(o));
    }

    static Bloco parede(Obra o, int x, int y, int z) {
        return switch (o.nivel) {
            case 0 -> TRONCO;
            case 1 -> Ruido.acaso(x, y, z, 40) < 0.6 ? SUCATA : CHAPA;
            default -> Math.floorMod(x + z, 7) == 0 ? FERRO_BLOCO : CHAPA;
        };
    }

    static Bloco piso(Obra o) {
        return o.nivel == 0 ? TABUA : CHAPA;
    }

    /** A muralha guarda a altura do trono, um bloco acima do chão. */
    private static int chao(Obra o, int x, int z) {
        return o.plano ? o.projeto == Projeto.MURALHA ? o.y - 1 : o.y : Ilha.altura(x, z);
    }

    // ---------------------------------------------------------------- muralha

    private static void muralha(Obra o, List<Peca> p) {
        int r = o.tamanho, alt = 6 + o.nivel;
        List<int[]> colunas = new ArrayList<>();
        for (int dx = -r - 1; dx <= r + 1; dx++)
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                int m = Math.max(Math.abs(dx), Math.abs(dz));
                boolean canto = Math.abs(dx) >= r - 3 && Math.abs(dz) >= r - 3;
                if (canto || m == r || m == r - 1) colunas.add(new int[] {dx, dz});
            }
        // Dá a volta em vez de pular de um lado para o outro.
        colunas.sort(Comparator.comparingDouble(c -> Math.atan2(c[1], c[0])));
        for (int[] c : colunas) {
            int dx = c[0], dz = c[1], ax = Math.abs(dx), az = Math.abs(dz), m = Math.max(ax, az);
            int x = o.x + dx, z = o.z + dz, g = chao(o, x, z);
            boolean canto = ax >= r - 3 && az >= r - 3;
            int lateral = az >= r - 1 ? ax : az;
            if (canto) {
                // A torre inteira parte da mesma altura, senão a escada fica solta em terreno torto.
                int chao = g;
                g = chao(o, o.x + Integer.signum(dx) * (r - 1), o.z + Integer.signum(dz) * (r - 1));
                for (int y = Math.max(chao, g - 8) + 1; y <= g; y++) p.add(new Peca(x, y, z, PEDREGULHO, false));
                boolean casca = ax == r - 3 || az == r - 3 || ax == r + 1 || az == r + 1;
                // Entrada virada para dentro do reino, para subir pela escada.
                boolean porta = ax == r - 3 && az == r - 1;
                boolean escada = ax == r - 1 && az == r && dz < 0 || ax == r - 1 && az == r - 2 && dz > 0;
                int topo = alt + 3;
                for (int k = 1; k <= topo + 1; k++) {
                    if (casca) {
                        if (porta && k <= 2 || k == topo + 1 && Math.floorMod(dx + dz, 2) == 0) continue;
                        p.add(new Peca(x, g + k, z, parede(o, x, k, z), false));
                    } else if (escada && k <= topo) p.add(new Peca(x, g + k, z, ESCADA, false));
                    else if (k == topo) p.add(new Peca(x, g + k, z, piso(o), false));
                }
                continue;
            }
            if (m == r) {
                boolean portao = lateral <= 1, batente = lateral == 2;
                int topo = batente || portao ? alt + 2 : alt + Math.floorMod(Ruido.hash(x, z, 41), 2);
                for (int k = 1; k <= topo; k++) {
                    if (portao && k <= 4) p.add(new Peca(x, g + k, z, AR, true));
                    else p.add(new Peca(x, g + k, z, parede(o, x, k, z), false));
                }
                if (batente) p.add(new Peca(x, g + topo + 1, z, TOCHA, false));
            } else {
                // Passarela por dentro, para atirar por cima.
                if (lateral <= 1) for (int k = 1; k <= 4; k++) p.add(new Peca(x, g + k, z, AR, true));
                p.add(new Peca(x, g + alt - 1, z, piso(o), false));
            }
        }
    }

    // ---------------------------------------------------------------- construções

    /** Nivela o chão sob a construção: completa os buracos e tira o mato. */
    static void base(Obra o, List<Peca> p, int mx, int mz, int alt, Bloco chao) {
        for (int dx = -mx; dx <= mx; dx++)
            for (int dz = -mz; dz <= mz; dz++) {
                int x = o.x + dx, z = o.z + dz;
                for (int y = Math.max(o.y - 6, chao(o, x, z) + 1); y < o.y; y++) p.add(new Peca(x, y, z, PEDREGULHO, false));
                p.add(new Peca(x, o.y, z, chao, false));
                for (int k = 1; k <= alt; k++) p.add(new Peca(x, o.y + k, z, AR, true));
            }
    }

    private static void torre(Obra o, List<Peca> p) {
        base(o, p, 2, 2, 5, piso(o));
        for (int k = 1; k <= 13; k++)
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    int m = Math.max(Math.abs(dx), Math.abs(dz)), x = o.x + dx, z = o.z + dz;
                    boolean porta = dz == 2 && dx == 0 && k <= 2;
                    if (dx == 0 && dz == -1 && k <= 11) p.add(new Peca(x, o.y + k, z, ESCADA, false));
                    else if (k == 11 && m < 2) p.add(new Peca(x, o.y + k, z, piso(o), false));
                    else if (m == 2 && !porta && (k <= 12 || (dx + dz & 1) == 0)) p.add(new Peca(x, o.y + k, z, parede(o, x, k, z), false));
                }
        p.add(new Peca(o.x + 1, o.y + 12, o.z + 1, TOCHA, false));
    }

    private static void casa(Obra o, List<Peca> p) {
        int m = 4;
        base(o, p, m, m, 5, piso(o));
        for (int k = 1; k <= 4; k++)
            for (int dx = -m; dx <= m; dx++)
                for (int dz = -m; dz <= m; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != m) continue;
                    int x = o.x + dx, z = o.z + dz;
                    boolean porta = dz == m && dx == 0 && k <= 2;
                    boolean janela = k == 2 && (Math.abs(dz) == m ? Math.abs(dx) == 2 : Math.abs(dz) <= 1);
                    if (!porta) p.add(new Peca(x, o.y + k, z, janela ? VIDRO : Math.abs(dx) == m && Math.abs(dz) == m ? parede(o, x, k, z) : o.nivel == 0 ? TABUA_CARVALHO : parede(o, x, k, z), false));
                }
        for (int k = 0; k <= m + 1; k++)
            for (int dz = -m - 1; dz <= m + 1; dz++)
                for (int l : k == m + 1 ? new int[] {0} : new int[] {-1, 1}) {
                    int dx = l * (m + 1 - k);
                    p.add(new Peca(o.x + dx, o.y + 4 + k, o.z + dz, piso(o), false));
                    if (Math.abs(dz) == m && k > 1) for (int e = -(m + 1 - k) + 1; e < m + 1 - k && l == 1; e++) if (k > 0) p.add(new Peca(o.x + e, o.y + 4 + k, o.z + dz, o.nivel == 0 ? TABUA_CARVALHO : CHAPA, false));
                    if (Math.abs(dz) == m && k == 1 && l == 1) for (int e = -m + 1; e < m; e++) p.add(new Peca(o.x + e, o.y + 5, o.z + dz, o.nivel == 0 ? TABUA_CARVALHO : CHAPA, false));
                }
        p.add(new Peca(o.x - 3, o.y + 1, o.z - 3, TOCHA, false));
        p.add(new Peca(o.x + 3, o.y + 1, o.z - 3, FENO, false));
        p.add(new Peca(o.x + 2, o.y + 1, o.z - 3, FENO, false));
    }

    private static void horta(Obra o, List<Peca> p) {
        int m = 5;
        base(o, p, m, m, 2, TERRA);
        for (int dx = -m; dx <= m; dx++)
            for (int dz = -m; dz <= m; dz++) {
                int x = o.x + dx, z = o.z + dz;
                boolean borda = Math.max(Math.abs(dx), Math.abs(dz)) == m;
                if (borda) {
                    if (dz != m || Math.abs(dx) > 1) p.add(new Peca(x, o.y + 1, z, TRONCO_CARVALHO, false));
                } else if (dx == 0) p.add(new Peca(x, o.y, z, AGUA, false));
                else {
                    p.add(new Peca(x, o.y, z, TERRA_ARADA, false));
                    p.add(new Peca(x, o.y + 1, z, TRIGO, false));
                }
            }
    }

    private static void prisao(Obra o, List<Peca> p) {
        int mx = 6, mz = 4;
        base(o, p, mx, mz, 4, CONCRETO);
        for (int k = 1; k <= 4; k++)
            for (int dx = -mx; dx <= mx; dx++)
                for (int dz = -mz; dz <= mz; dz++) {
                    int x = o.x + dx, z = o.z + dz, ax = Math.abs(dx);
                    boolean fora = ax == mx || Math.abs(dz) == mz;
                    if (k == 4) p.add(new Peca(x, o.y + k, z, CHAPA, false));
                    else if (fora) {
                        if (!(dz == mz && dx == 0 && k <= 2)) p.add(new Peca(x, o.y + k, z, CONCRETO, false));
                    } else if (dz == -1 && dx != -4 && dx != 0 && dx != 4 || ax == 2 && dz < -1) p.add(new Peca(x, o.y + k, z, dz == -1 ? GRADE_X : GRADE_Z, false));
                }
        p.add(new Peca(o.x - 5, o.y + 1, o.z + 3, TOCHA, false));
        p.add(new Peca(o.x + 5, o.y + 1, o.z + 3, TOCHA, false));
    }

    private static void campo(Obra o, List<Peca> p) {
        int m = 6;
        base(o, p, m, m, 3, TERRA_SECA);
        for (int k = 1; k <= 2; k++)
            for (int dx = -m; dx <= m; dx++)
                for (int dz = -m; dz <= m; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != m || dz == m && Math.abs(dx) <= 1) continue;
                    if (k == 2 && Math.floorMod(dx + dz, 3) != 0) continue;
                    p.add(new Peca(o.x + dx, o.y + k, o.z + dz, parede(o, o.x + dx, k, o.z + dz), false));
                }
        for (int dx : new int[] {-3, 0, 3})
            for (int k = 1; k <= 2; k++) p.add(new Peca(o.x + dx, o.y + k, o.z - 4, k == 1 ? TRONCO_CARVALHO : BONECO, false));
        for (int l : new int[] {-1, 1}) p.add(new Peca(o.x + l * 5, o.y + 1, o.z + 5, TOCHA, false));
    }
}
