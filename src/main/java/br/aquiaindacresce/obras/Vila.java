package br.aquiaindacresce.obras;

import static br.aquiaindacresce.mundo.Bloco.*;

import br.aquiaindacresce.mundo.Bloco;
import java.util.ArrayList;
import java.util.List;

/** O que aparece em volta do trono quando o reino cresce, sem ninguém mandar. Cada coisa tem o nível em que surge, o meio lado e a altura. */
public enum Vila {
    BARRACA_1(1, 2, 3), BARRACA_2(1, 2, 3), FOGO(1, 1, 2),
    POSTE_1(2, 0, 4), POSTE_2(2, 0, 4), POSTE_3(2, 0, 4), POSTE_4(2, 0, 4),
    OFICINA(3, 3, 9), BANCA_1(3, 1, 4), BANCA_2(3, 1, 4),
    ESTATUA(4, 2, 8), POSTE_5(4, 0, 4), POSTE_6(4, 0, 4),
    BANDEIRA_1(5, 0, 7), BANDEIRA_2(5, 0, 7), BANCA_3(5, 1, 4);

    public final int nivel, lado, altura;

    Vila(int nivel, int lado, int altura) {
        this.nivel = nivel;
        this.lado = lado;
        this.altura = altura;
    }

    public int bit() {
        return 1 << ordinal();
    }

    /** Blocos em volta do ponto dado; y 1 é o primeiro acima do chão e 0 é o próprio chão. A cabeça da estátua é posta no jogo, porque tem o rosto do dono. */
    public List<Planta.Peca> blocos() {
        List<Planta.Peca> p = new ArrayList<>();
        switch (this) {
            case BARRACA_1, BARRACA_2 -> {
                Bloco pano = this == BARRACA_1 ? LA_MARROM : LA_CINZA;
                for (int z = -2; z <= 2; z++) for (int l : new int[] {-1, 1}) {
                    por(p, l * 2, 1, z, pano);
                    por(p, l, 2, z, pano);
                }
                for (int z = -2; z <= 2; z++) por(p, 0, 3, z, pano);
                por(p, 0, 1, -2, CERCA);
                por(p, 0, 2, -2, CERCA);
                // Sem feno: feno é cama, e quem tem casa dorme em casa.
                por(p, 0, 1, -1, TAPETE);
                por(p, 1, 1, -1, this == BARRACA_1 ? BARRIL : CALDEIRAO);
            }
            case FOGO -> {
                por(p, 0, 1, 0, BRASEIRO);
                por(p, -1, 1, 0, TRONCO_Z);
                por(p, 1, 1, 0, TRONCO_Z);
            }
            case OFICINA -> {
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                    boolean borda = Math.abs(x) == 3 || Math.abs(z) == 3, canto = Math.abs(x) == 3 && Math.abs(z) == 3;
                    por(p, x, 0, z, PEDREGULHO);
                    for (int y = 1; y <= 3; y++) {
                        boolean aberta = z == 3 && Math.abs(x) < 3;
                        if (canto) por(p, x, y, z, TRONCO);
                        else if (borda && !aberta) por(p, x, y, z, y == 2 && x == -3 && Math.abs(z) < 2 ? VIDRO : (x * 3 + y + z * 5) % 3 == 0 ? CHAPA : SUCATA);
                    }
                    por(p, x, 4, z, x == 0 && z == -2 ? TIJOLO : CHAPA);
                }
                // Chaminé: a fumaça se vê da estrada.
                for (int y = 2; y <= 7; y++) por(p, 0, y, -2, TIJOLO);
                por(p, 0, 8, -2, BRASEIRO_ALTO);
                por(p, 0, 1, -2, FORNALHA);
                por(p, -1, 1, -2, FORNALHA);
                por(p, 1, 1, -2, BARRIL);
                por(p, 1, 1, 0, BIGORNA);
                por(p, -2, 1, 1, MESA);
                por(p, 2, 3, 2, TOCHA);
            }
            case BANCA_1, BANCA_2, BANCA_3 -> {
                Bloco pano = this == BANCA_1 ? LA_VERMELHA : this == BANCA_2 ? LA_VERDE : LA_BRANCA;
                for (int x = -1; x <= 1; x++) {
                    por(p, x, 1, 0, x == 0 ? BARRIL : TABUA);
                    for (int z = -1; z <= 1; z++) por(p, x, 4, z, (x & 1) == 0 ? pano : LA_BRANCA == pano ? LA_CINZA : LA_BRANCA);
                }
                for (int x : new int[] {-1, 1}) for (int y = 1; y <= 3; y++) por(p, x, y, -1, CERCA);
                por(p, 0, 3, -1, TOCHA);
            }
            case ESTATUA -> estatua(p, TIJOLO_PEDRA, BASALTO, MURETA);
            case BANDEIRA_1, BANDEIRA_2 -> {
                for (int y = 1; y <= 7; y++) por(p, 0, y, 0, y == 1 ? PEDREGULHO : CERCA);
            }
            default -> {
                por(p, 0, 1, 0, MURETA);
                por(p, 0, 2, 0, CERCA);
                por(p, 0, 3, 0, CERCA);
                por(p, 0, 4, 0, TOCHA);
            }
        }
        return p;
    }

    /** Quem é coroado ganha a mesma estátua em ouro. */
    public static List<Planta.Peca> estatuaDeOuro() {
        List<Planta.Peca> p = new ArrayList<>();
        estatua(p, NETHER, OURO_BLOCO, OURO_BLOCO);
        return p;
    }

    private static void estatua(List<Planta.Peca> p, Bloco base, Bloco corpo, Bloco arma) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) por(p, x, 0, z, CONCRETO);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) por(p, x, 1, z, base);
        por(p, 0, 2, 0, base);
        // Pernas, tronco com braços abertos e a arma erguida.
        por(p, 0, 3, 0, corpo);
        por(p, 0, 4, 0, corpo);
        for (int x = -1; x <= 1; x++) por(p, x, 5, 0, corpo);
        por(p, 1, 6, 0, arma);
        por(p, 1, 7, 0, PARA_RAIOS);
        for (int l : new int[] {-2, 2}) for (int k : new int[] {-2, 2}) por(p, l, 1, k, TOCHA);
    }

    private static void por(List<Planta.Peca> p, int x, int y, int z, Bloco b) {
        // O último vence: a chaminé fura o telhado.
        p.removeIf(q -> q.x() == x && q.y() == y && q.z() == z);
        p.add(new Planta.Peca(x, y, z, b, false));
    }
}
