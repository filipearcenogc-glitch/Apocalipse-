package br.aquiaindacresce.poder;

/** Alguém seu morando dentro de um reino inimigo. Quanto mais ele faz, mais gente ouve o que ele diz, e mais gente desconfia. */
public final class Infiltrado {
    public enum Modo {
        QUIETO("Ficar quieto", "Quase não ganha influência, mas esfria a suspeita"),
        AMIGOS("Fazer amigos", "Ganha influência aos poucos. Levanta um pouco de suspeita"),
        SUBORNO("Comprar guardas", "Gasta " + SUBORNO_POR_DIA + " fichas do cofre por dia. Influência rápida, suspeita também");

        public final String nome, efeito;

        Modo(String nome, String efeito) {
            this.nome = nome;
            this.efeito = efeito;
        }
    }

    public static final int CUSTO = 60, SUBORNO_POR_DIA = 20, PARA_PORTAO = 25, PARA_SABOTAR = 35, PARA_ROUBO = 60, PARA_CANHAO = 45, PARA_GOLPE = 80;

    /** De quem saiu o dinheiro, e onde ele está. */
    public final String de, alvo;
    public final String nome;
    public Modo modo = Modo.AMIGOS;
    public int influencia, suspeita;
    /** Dia do último serviço arriscado: um por dia. */
    public long servico = -1;

    public Infiltrado(String de, String alvo, String nome) {
        this.de = de;
        this.alvo = alvo;
        this.nome = nome;
    }

    /** Chance por cento de ser descoberto hoje. Quem fica quieto e sem suspeita quase nunca cai. */
    public int risco(Reino r) {
        return Math.max(1, Math.min(90, suspeita * (8 + r.nivel) / 30 + (modo == Modo.QUIETO ? 0 : 2)));
    }

    /** Chance por cento de o golpe dar certo. */
    public int chanceDoGolpe(Reino r) {
        return Math.max(10, Math.min(90, influencia - r.nivel * 6 + r.tensao / 4 - suspeita / 4));
    }

    String salvar(String uuid) {
        return String.join("\t", "infiltrado", uuid, de, alvo, nome, modo.name(), "" + influencia, "" + suspeita, "" + servico);
    }

    static Infiltrado ler(String[] c) {
        Infiltrado i = new Infiltrado(c[2], c[3], c[4]);
        i.modo = Modo.valueOf(c[5]);
        i.influencia = Integer.parseInt(c[6]);
        i.suspeita = Integer.parseInt(c[7]);
        i.servico = Long.parseLong(c[8]);
        return i;
    }
}
