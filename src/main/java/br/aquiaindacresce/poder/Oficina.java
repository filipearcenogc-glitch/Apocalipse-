package br.aquiaindacresce.poder;

import java.util.HashMap;
import java.util.Map;

/** Material de guerra não se acha no chão nem se faz em qualquer bancada: cada coisa pede um reino de certo nível. */
public final class Oficina {
    private Oficina() {}

    /** Munição que um mercador vende por dia a cada pessoa, em lotes. */
    public static final int LOTES_POR_DIA = 2;

    private static final Map<String, Integer> NIVEL = new HashMap<>();

    static {
        por(1, "municao_leve", "submetralhadora", "granada", "gancho_de_escalada", "kit_de_sabotagem");
        por(2, "cartucho", "espingarda", "carga_de_demolicao", "armadilha_de_vergalhao", "carro_de_guerra");
        por(3, "municao_pesada", "carabina", "fuzil", "carga_perfurante", "canhao_de_defesa");
        por(4, "foguete", "rifle_de_precisao", "metralhadora_pesada", "lanca_foguetes", "carga_termica", "blindado");
        for (String p : new String[] {"capacete_", "peitoral_", "perneiras_", "botas_"}) {
            por(2, p + "alfandega", p + "cacador", p + "ossos");
            por(3, p + "forja", p + "militar");
        }
    }

    private static void por(int n, String... itens) {
        for (String i : itens) NIVEL.put(i, n);
    }

    /** Nível de reino que o item pede. Zero para o que qualquer um faz em qualquer lugar. */
    public static int nivel(String item) {
        return NIVEL.getOrDefault(item, 0);
    }

    public static boolean municao(String item) {
        return item.equals("municao_leve") || item.equals("municao_pesada") || item.equals("cartucho");
    }

    /** Por que esta pessoa não faz isto aqui. Nulo quando faz. O reino é aquele onde ela está, ou nulo. */
    public static String recusa(String item, Reino r, Mundo m, String quem) {
        int n = nivel(item);
        if (n == 0) return null;
        String onde = "Só na oficina do seu reino, a partir de " + Reino.nomeDoNivel(n);
        if (r == null || !r.deJogador() || !r.dono.equals(quem) && m.servindo(quem) != r) return onde;
        return r.nivel >= n ? null : onde;
    }

    /** O cargo que um rei da ilha cobra para vender isto aos seus. */
    public static Cargo cargo(int nivel) {
        return nivel <= 2 ? Cargo.SOLDADO : nivel == 3 ? Cargo.SARGENTO : Cargo.CAPITAO;
    }

    /** Por que o mercador não vende. Munição leve ele vende a qualquer um, contada. */
    public static String recusaVenda(String item, Reino r, Mundo m, String quem) {
        int n = nivel(item);
        if (n == 0 || item.equals("municao_leve")) return null;
        if (r == null) return "Isso só sai de um reino";
        if (r.deJogador()) return r.nivel >= n ? null : "Só a partir de " + Reino.nomeDoNivel(n);
        Cargo c = cargo(n);
        return m.servindo(quem) == r && m.carreira(quem).cargo.ordinal() >= c.ordinal() ? null : "Só para " + c.nome + " daqui";
    }

    /** Tempo, em tiques, que a fábrica de munição leva em cada carga. */
    public static int lote(int nivel) {
        return 280 - 40 * Math.max(1, Math.min(Reino.NIVEL_MAXIMO, nivel));
    }

    /** O material mais forte que um trabalho paga: de aldeia, coisa simples; de rei, sobe com o cargo. */
    public static int espolio(Cargo c) {
        return c == null || c == Cargo.SERVO ? 1 : c == Cargo.SOLDADO ? 2 : c == Cargo.SARGENTO ? 3 : 4;
    }
}
