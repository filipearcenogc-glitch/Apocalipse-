package br.aquiaindacresce.obras;

import static br.aquiaindacresce.mundo.Bloco.*;

import br.aquiaindacresce.mundo.Bloco;
import br.aquiaindacresce.mundo.Ruido;
import br.aquiaindacresce.poder.Predio;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** O desenho de cada prédio que produz, nos três tamanhos, e onde a gente fica para trabalhar. A frente olha para o sul. */
public final class Industria {
    private Industria() {}

    public static final int LADO = 4;

    /** Onde a pessoa fica e no que ela mexe, a partir do centro do chão. */
    public record Posto(int x, int z, int ax, int ay, int az) {}

    public static int altura(int nivel) {
        return 10 + nivel * 2;
    }

    public static List<Posto> postos(Predio p) {
        return switch (p) {
            case FABRICA -> List.of(new Posto(-2, 0, -2, 1, -1), new Posto(0, 3, -1, 1, 3), new Posto(2, 0, 2, 1, -1));
            case FAZENDA -> List.of(new Posto(-2, 0, -3, 1, 0), new Posto(1, 3, 2, 1, 3), new Posto(-2, 3, -3, 1, 3), new Posto(2, 0, 3, 1, 0));
            case MINA -> List.of(new Posto(0, -1, 0, 1, -3), new Posto(-2, 3, -3, 1, 3), new Posto(1, 0, 1, 2, -3));
            case OFICINA -> List.of(new Posto(-1, -2, -1, 1, -3), new Posto(-1, 2, 0, 1, 2), new Posto(3, 2, 2, 1, 2));
            case QUARTEL -> List.of(new Posto(-3, 2, -3, 2, 3), new Posto(-1, 2, -1, 2, 3), new Posto(1, 2, 1, 2, 3), new Posto(3, 2, 3, 2, 3));
        };
    }

    static void desenhar(Obra o, Predio tipo, List<Planta.Peca> saida) {
        List<Planta.Peca> p = new ArrayList<>();
        Planta.base(o, p, LADO, LADO, 6, switch (tipo) { case FAZENDA -> TERRA; case MINA -> PEDREGULHO; case QUARTEL -> TERRA_SECA; default -> CONCRETO; });
        switch (tipo) {
            case FABRICA -> fabrica(o, p);
            case FAZENDA -> fazenda(o, p);
            case MINA -> mina(o, p);
            case OFICINA -> oficina(o, p);
            case QUARTEL -> quartel(o, p);
        }
        // Um lugar, um bloco: vale o último, e ninguém derruba uma parede só para pôr outra igual.
        Map<String, Planta.Peca> cheios = new LinkedHashMap<>(), vagos = new LinkedHashMap<>();
        for (Planta.Peca q : p) (q.abrir() ? vagos : cheios).put(q.x() + "," + q.y() + "," + q.z(), q);
        vagos.keySet().removeAll(cheios.keySet());
        saida.addAll(vagos.values());
        cheios.values().stream().sorted(Comparator.comparingInt(Planta.Peca::y)).forEach(saida::add);
    }

    private static void por(Obra o, List<Planta.Peca> p, int x, int y, int z, Bloco b) {
        p.add(new Planta.Peca(o.x + x, o.y + y, o.z + z, b, false));
    }

    private static Bloco parede(Obra o, int x, int y, int z) {
        return Planta.parede(o, o.x + x, y, o.z + z);
    }

    /** Galpão aberto na frente: fundo, dois lados e telhado. */
    private static void galpao(Obra o, List<Planta.Peca> p, int ate, int alt) {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= ate; z++) {
            boolean borda = z == -4 || Math.abs(x) == 4;
            if (borda) for (int y = 1; y < alt; y++) por(o, p, x, y, z, y == alt - 2 && Math.floorMod(x + z, 3) == 0 ? VIDRO : parede(o, x, y, z));
            por(o, p, x, alt, z, Planta.piso(o));
        }
    }

    private static void chamine(Obra o, List<Planta.Peca> p, int x) {
        int topo = 7 + 2 * o.nivel;
        for (int y = 1; y <= topo; y++) for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) por(o, p, x + a, y, -3 + b, TIJOLO);
        por(o, p, x, topo + 1, -3, BRASEIRO_ALTO);
        for (int a = 0; a < 2; a++) {
            por(o, p, x + a, 1, -1, FORNALHA);
            por(o, p, x + a, 2, -1, MAGMA);
            por(o, p, x + a, 3, -1, TIJOLO);
        }
    }

    private static void fabrica(Obra o, List<Planta.Peca> p) {
        galpao(o, p, 0, 5);
        chamine(o, p, -3);
        if (o.nivel >= 1) chamine(o, p, 2);
        else {
            por(o, p, 2, 1, -1, BIGORNA);
            }
        por(o, p, 1, 1, -3, BARRIL);
        for (int z = -2; z <= 4; z++) por(o, p, 0, 1, z, TRILHO_Z);
        por(o, p, 0, 1, -3, CALDEIRAO);
        por(o, p, -1, 4, 0, CHAPA);
        Bloco[] lixo = {CARRO_VERMELHO, COBRE_VELHO, CARRO_AZUL, CONCRETO_PRETO, CARRO_AMARELO};
        for (int x = -4; x <= -1; x++) for (int z = 2; z <= 4; z++) for (int y = 1; y <= (x == -3 && z == 3 ? 3 : x < -1 && z == 3 || x == -3 ? 2 : 1); y++)
            por(o, p, x, y, z, lixo[Math.floorMod(Ruido.hash(x * 3 + y, z, 71), lixo.length)]);
        if (o.nivel >= 2) {
            for (int y = 1; y <= 8; y++) por(o, p, 4, y, 3, FERRO_BLOCO);
            for (int x = -3; x <= 4; x++) por(o, p, x, 9, 3, CHAPA);
            for (int y = 6; y <= 8; y++) por(o, p, -2, y, 3, CORRENTE);
            por(o, p, -2, 5, 3, FERRO_BLOCO);
        }
        por(o, p, 3, 1, 3, TOCHA);
    }

    private static void fazenda(Obra o, List<Planta.Peca> p) {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= -2; z++) {
            if (z == -4 || Math.abs(x) == 4) for (int y = 1; y <= 3; y++) por(o, p, x, y, z, parede(o, x, y, z));
            por(o, p, x, z == -3 ? 5 : 4, z, Planta.piso(o));
            if (z == -3 && Math.abs(x) == 4) por(o, p, x, 4, z, parede(o, x, 4, z));
        }
        por(o, p, -3, 1, -3, BARRIL);
        por(o, p, -2, 1, -3, SACO);
        por(o, p, -2, 2, -3, SACO);
        por(o, p, 1, 1, -3, SACO);
        por(o, p, 0, 1, -3, TOCHA);
        for (int z = -1; z <= 4; z++) for (int x = -4; x <= 4; x++) {
            if (Math.abs(x) == 4 || z == 4) {
                if (z < 4 || Math.abs(x) > 1) por(o, p, x, 1, z, CERCA);
            } else if (x == 0) por(o, p, x, 0, z, z == 3 || z == -1 ? TERRA : AGUA);
            else if (x != 2 || z != 1) {
                por(o, p, x, 0, z, TERRA_ARADA);
                por(o, p, x, 1, z, TRIGO);
            }
        }
        por(o, p, 2, 1, 1, CERCA);
        por(o, p, 2, 2, 1, LA_MARROM);
        por(o, p, 2, 3, 1, CABECA_DE_JAVALI);
        if (o.nivel >= 1) {
            for (int y = 1; y <= 8; y++) for (int x = 3; x <= 4; x++) for (int z = -4; z <= -3; z++) por(o, p, x, y, z, COBRE_VELHO);
            for (int x = 3; x <= 4; x++) for (int z = -4; z <= -3; z++) por(o, p, x, 9, z, LAJE);
        }
        if (o.nivel >= 2) {
            // Estufa por cima da plantação.
            for (int x = -4; x <= 4; x++) for (int z = -1; z <= 4; z++) por(o, p, x, 5, z, x == 0 ? LUZ : Math.abs(x) == 4 || z == 4 ? FERRO_BLOCO : VIDRO_LIMPO);
            for (int x : new int[] {-4, 4}) for (int z : new int[] {-1, 4}) for (int y = 1; y <= 4; y++) por(o, p, x, y, z, FERRO_BLOCO);
        }
    }

    private static void mina(Obra o, List<Planta.Peca> p) {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 0; z++) {
            int alto = (int) Math.round(5.6 + o.nivel - Math.hypot(x, (z + 3) * 1.3) * 1.15);
            for (int y = 1; y <= alto; y++) {
                if (Math.abs(x) <= 1 && y <= 3 && z > -3) continue;
                double a = Ruido.acaso(x, y, z, 72);
                por(o, p, x, y, z, a < 0.06 ? FERRO : a < 0.16 ? CARVAO : a < 0.2 ? COBRE : a < 0.5 ? PEDREGULHO : PEDRA);
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int y = 1; y <= 3 && Math.abs(x) == 2; y++) por(o, p, x, y, 0, TRONCO);
            por(o, p, x, 4, 0, TRONCO_X);
            if (Math.abs(x) < 2) for (int y = 1; y <= 3; y++) por(o, p, x, y, -3, y == 2 && x == 0 ? CARVAO : y == 1 && x == 0 ? FERRO : PEDRA);
        }
        for (int z = -2; z <= 4; z++) por(o, p, 0, 1, z, TRILHO_Z);
        por(o, p, 1, 1, -2, TOCHA);
        for (int x = -4; x <= -3; x++) for (int z = 3; z <= 4; z++) por(o, p, x, 1, z, PEDREGULHO);
        por(o, p, -4, 2, 4, PEDREGULHO);
        por(o, p, 3, 1, 4, BARRIL);
        if (o.nivel >= 1) {
            // Torre do guincho.
            int alto = 8;
            for (int x : new int[] {-3, 3}) for (int y = 1; y <= alto; y++) por(o, p, x, y, 2, y % 3 == 0 ? CHAPA : TRONCO);
            for (int x = -3; x <= 3; x++) por(o, p, x, alto, 2, TRONCO_X);
            for (int y = 5; y < alto; y++) por(o, p, 0, y, 2, CORRENTE);
            por(o, p, 0, 4, 2, CALDEIRAO);
        }
        if (o.nivel >= 2) {
            // Britador a fogo.
            for (int x = 3; x <= 4; x++) for (int z = 3; z <= 4; z++) for (int y = 1; y <= 3; y++) por(o, p, x, y, z, y == 2 ? MAGMA : FERRO_BLOCO);
            por(o, p, 4, 4, 4, BRASEIRO_ALTO);
        }
    }

    private static void oficina(Obra o, List<Planta.Peca> p) {
        galpao(o, p, -1, 5);
        por(o, p, -3, 1, -3, MESA);
        por(o, p, -1, 1, -3, BIGORNA);
        por(o, p, 1, 1, -3, FORNALHA);
        por(o, p, 2, 1, -3, FORNALHA);
        por(o, p, 3, 1, -3, CALDEIRAO);
        por(o, p, -3, 1, -1, BARRIL);
        por(o, p, -2, 1, -3, TOCHA);
        // O carro em montagem avança junto com a oficina.
        for (int x = 0; x <= 2; x++) for (int z = 0; z <= 4; z++) {
            boolean roda = x != 1 && (z == 0 || z == 4);
            por(o, p, x, 1, z, roda ? CONCRETO_PRETO : CHAPA);
            if (o.nivel >= 1 && z < 4) por(o, p, x, 2, z, z == 3 ? VIDRO : SUCATA);
        }
        if (o.nivel >= 2) {
            por(o, p, 1, 3, 1, TORRETA);
            for (int x : new int[] {-3, 4}) for (int y = 1; y <= 7; y++) por(o, p, x, y, 2, FERRO_BLOCO);
            for (int x = -3; x <= 4; x++) por(o, p, x, 8, 2, CHAPA);
            for (int y = 5; y <= 7; y++) por(o, p, 1, y, 2, CORRENTE);
        }
    }

    private static void quartel(Obra o, List<Planta.Peca> p) {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= -1; z++) {
            if (Math.abs(x) == 4 || z == -4 || z == -1) for (int y = 1; y <= 3; y++) {
                if (z == -1 && x == 0 && y <= 2) continue;
                por(o, p, x, y, z, y == 2 && Math.abs(x) == 2 ? VIDRO : parede(o, x, y, z));
            }
            por(o, p, x, 4, z, Planta.piso(o));
        }
        for (int x : new int[] {-3, -2, 2, 3}) if (o.nivel >= 1 || Math.abs(x) == 3) por(o, p, x, 1, -3, FENO);
        por(o, p, 1, 1, -3, BARRIL);
        por(o, p, -1, 1, -3, TOCHA);
        int[] alvos = o.nivel == 0 ? new int[] {-3, 1} : o.nivel == 1 ? new int[] {-3, -1, 1} : new int[] {-3, -1, 1, 3};
        for (int x : alvos) {
            por(o, p, x, 1, 3, TRONCO_CARVALHO);
            por(o, p, x, 2, 3, BONECO);
        }
        for (int z = 1; z <= 4; z++) por(o, p, -4, 1, z, SACO);
        for (int y = 1; y <= 7; y++) por(o, p, 4, y, 4, CERCA);
        for (int y = 6; y <= 7; y++) for (int x = 2; x <= 3; x++) por(o, p, x, y, 4, LA_VERMELHA);
        if (o.nivel >= 2) {
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= -1; z++) if (Math.abs(x) == 4 || z == -4 || z == -1) por(o, p, x, 5, z, SACO);
            por(o, p, 0, 5, -2, TORRETA);
        }
    }
}
