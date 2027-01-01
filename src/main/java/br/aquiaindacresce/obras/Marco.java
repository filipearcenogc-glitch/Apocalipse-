package br.aquiaindacresce.obras;

import static br.aquiaindacresce.mundo.Bloco.*;

import br.aquiaindacresce.mundo.Bloco;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.List;

/** O que os reis da ilha erguem dentro dos muros quando sobem de nível ou descobrem uma era. Cada um com os materiais da sua terra. */
public enum Marco {
    PAIOL(0, 1, 2, 4), FORNO(0, 2, 2, 11), GUINDASTE(0, 3, 3, 13), TORRE(0, 4, 2, 18),
    ESTATUA(4, 0, 2, 9), BANCA_1(4, 0, 1, 4),
    BANDEIRA_1(5, 0, 2, 9), BANDEIRA_2(5, 0, 2, 9), PIRA(5, 0, 2, 4), BANCA_2(5, 0, 1, 4);

    public final int nivel, era, lado, altura;

    Marco(int nivel, int era, int lado, int altura) {
        this.nivel = nivel;
        this.era = era;
        this.lado = lado;
        this.altura = altura;
    }

    /** Longe dos bits de {@link Vila}: uma vila tomada por jogador passa a usar os dois. */
    public int bit() {
        return 1 << 16 + ordinal();
    }

    public boolean merece(Reino r) {
        return r.nivel >= nivel && r.era >= era;
    }

    /** A cara de cada terra. */
    public record Tema(Bloco parede, Bloco detalhe, Bloco poste, Bloco pano, Bloco luz, Bloco cabeca) {}

    public static Tema tema(String reino) {
        return switch (reino) {
            case "A" -> new Tema(CARRO_AMARELO, CONCRETO, FERRO_BLOCO, LARANJA, LUZ, OURO_BLOCO);
            case "B" -> new Tema(TABUA, TRONCO, TRONCO, LA_VERDE, TOCHA, CABECA_DE_JAVALI);
            case "C" -> new Tema(TIJOLO, CHAPA, SUCATA, CARRO_VERMELHO, TOCHA, FORNALHA);
            case "D" -> new Tema(BRANCO, CONCRETO_PRETO, FERRO_BLOCO, LA_CINZA, LUZ_FRIA, LUZ);
            case "N" -> new Tema(OSSO, NETHER, OSSO, LA_VERMELHA, LUZ_FRIA, CAVEIRA);
            default -> new Tema(SUCATA, TRONCO, CERCA, LA_MARROM, TOCHA, CAVEIRA);
        };
    }

    /** Blocos em volta do ponto dado; y 0 é o chão. */
    public List<Planta.Peca> blocos(Tema t) {
        List<Planta.Peca> p = new ArrayList<>();
        switch (this) {
            case PAIOL -> {
                // Trincheira de sacos, barris de pólvora e alvo para treinar.
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                    boolean borda = Math.abs(x) == 2 || Math.abs(z) == 2, canto = Math.abs(x) == 2 && Math.abs(z) == 2;
                    if (canto) for (int y = 1; y <= 3; y++) por(p, x, y, z, t.poste);
                    else if (borda && !(z == 2 && x == 0)) por(p, x, 1, z, SACO);
                    por(p, x, 4, z, borda ? t.detalhe : t.pano);
                }
                por(p, -1, 1, -1, BARRIL);
                por(p, -1, 2, -1, BARRIL);
                por(p, 0, 1, -1, BARRIL);
                por(p, 1, 1, -1, BONECO);
                por(p, 1, 3, 1, t.luz);
            }
            case FORNO -> {
                for (int y = 1; y <= 3; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                    if (Math.abs(x) == 2 && Math.abs(z) == 2) continue;
                    por(p, x, y, z, y == 2 && (x == 0 || z == 0) && Math.abs(x) + Math.abs(z) == 2 ? MAGMA : y == 1 && z == 2 && x == 0 ? FORNALHA : y == 3 ? t.detalhe : t.parede);
                }
                for (int y = 4; y <= 9; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (Math.abs(x) + Math.abs(z) <= (y < 6 ? 2 : 1)) por(p, x, y, z, y % 3 == 0 ? t.detalhe : TIJOLO);
                por(p, 0, 10, 0, FENO);
                por(p, 0, 11, 0, BRASEIRO_ALTO);
            }
            case GUINDASTE -> {
                for (int x = -3; x <= -1; x++) for (int z = -1; z <= 1; z++) por(p, x, 1, z, t.detalhe);
                for (int y = 2; y <= 12; y++) por(p, -2, y, 0, y % 4 == 0 ? t.parede : FERRO_BLOCO);
                for (int x = -3; x <= 3; x++) por(p, x, 11, 0, x == -3 ? t.parede : CHAPA);
                por(p, -2, 13, 0, t.luz == TOCHA ? LUZ : t.luz);
                for (int y = 6; y <= 10; y++) por(p, 2, y, 0, CORRENTE);
                // O que ele está montando: um casco de carro de guerra.
                for (int z = -2; z <= 2; z++) for (int x = 1; x <= 3; x++) {
                    boolean roda = Math.abs(z) == 1 && x != 2;
                    por(p, x, 1, z, roda ? CONCRETO_PRETO : SUCATA);
                    if (Math.abs(z) < 2) por(p, x, 2, z, z == 1 ? VIDRO : CHAPA);
                }
                por(p, 2, 5, 0, FERRO_BLOCO);
                por(p, 2, 3, -1, TORRETA);
            }
            case TORRE -> {
                // Vista do outro lado do muro: é para isso que ela serve.
                for (int y = 1; y <= 15; y++) {
                    int l = y <= 3 ? 2 : y <= 11 ? 1 : 0;
                    for (int x = -l; x <= l; x++) for (int z = -l; z <= l; z++) {
                        if (l == 2 && Math.abs(x) == 2 && Math.abs(z) == 2) continue;
                        boolean quina = Math.abs(x) == l && Math.abs(z) == l;
                        por(p, x, y, z, y == 7 || y == 11 ? (quina ? t.detalhe : MAGMA) : quina ? t.detalhe : t.parede);
                    }
                }
                for (int[] c : new int[][] {{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
                    por(p, c[0], 11, c[1], t.detalhe);
                    por(p, c[0], 12, c[1], CAVEIRA);
                    por(p, c[0], 10, c[1], CORRENTE);
                    por(p, c[0], 9, c[1], LUZ_FRIA);
                }
                por(p, 0, 16, 0, MAGMA);
                por(p, 0, 17, 0, PARA_RAIOS);
            }
            case ESTATUA -> {
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) por(p, x, 0, z, t.detalhe);
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) por(p, x, 1, z, TIJOLO_PEDRA);
                por(p, 0, 2, 0, TIJOLO_PEDRA);
                for (int y = 3; y <= 5; y++) por(p, 0, y, 0, t.parede);
                por(p, -1, 5, 0, t.parede);
                por(p, 1, 5, 0, t.parede);
                por(p, 1, 6, 0, MURETA);
                por(p, 1, 7, 0, PARA_RAIOS);
                por(p, 0, 6, 0, t.cabeca);
                for (int l : new int[] {-2, 2}) for (int k : new int[] {-2, 2}) por(p, l, 1, k, t.luz);
            }
            case BANCA_1, BANCA_2 -> {
                for (int x = -1; x <= 1; x++) {
                    por(p, x, 1, 0, x == 0 ? this == BANCA_1 ? BARRIL : CALDEIRAO : TABUA);
                    for (int z = -1; z <= 1; z++) por(p, x, 4, z, x == 0 ? t.detalhe : t.pano);
                }
                for (int x : new int[] {-1, 1}) for (int y = 1; y <= 3; y++) por(p, x, y, -1, CERCA);
                por(p, 0, 3, -1, t.luz);
            }
            case BANDEIRA_1, BANDEIRA_2 -> {
                por(p, 0, 1, 0, t.detalhe);
                for (int y = 2; y <= 9; y++) por(p, 0, y, 0, CERCA);
                for (int y = 6; y <= 9; y++) for (int x = 1; x <= 2; x++) if (y > 6 || x == 1) por(p, x, y, 0, t.pano);
            }
            case PIRA -> {
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                    int d = Math.abs(x) + Math.abs(z);
                    if (d <= 2) por(p, x, 1, z, t.parede);
                    if (d <= 1) por(p, x, 2, z, d == 0 ? FENO : t.detalhe);
                }
                por(p, 0, 3, 0, BRASEIRO_ALTO);
                for (int[] c : new int[][] {{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) por(p, c[0], 2, c[1], t.luz);
            }
        }
        return p;
    }

    private static void por(List<Planta.Peca> p, int x, int y, int z, Bloco b) {
        p.removeIf(q -> q.x() == x && q.y() == y && q.z() == z);
        p.add(new Planta.Peca(x, y, z, b, false));
    }
}
