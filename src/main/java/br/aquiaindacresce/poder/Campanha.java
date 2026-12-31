package br.aquiaindacresce.poder;

/** Um ataque em preparo. Primeiro o comandante finca o estandarte diante do inimigo; a tropa leva um dia para chegar; só então ele manda avançar. */
public final class Campanha {
    /** Dias que a tropa espera antes de cansar, e quantos soldados o inimigo perde por dia cercado. */
    public static final int PRAZO = 6, FOME = 2;
    public final String atacante, defensor;
    public final long prazo;
    /** Dia em que a tropa chega ao acampamento. Negativo enquanto o cerco não foi armado. */
    public long saida = -1;
    /** Onde está o estandarte. */
    public int x, y, z;
    /** A tropa já está lutando. Não vai para o save: quem sai do jogo no meio da batalha perde a tropa. */
    public boolean emCampo;

    public Campanha(String atacante, String defensor, long prazo) {
        this.atacante = atacante;
        this.defensor = defensor;
        this.prazo = prazo;
    }

    public boolean armado() {
        return saida >= 0;
    }

    public void armar(int x, int y, int z, long hoje) {
        this.x = x;
        this.y = y;
        this.z = z;
        saida = hoje + 1;
    }

    /** O estandarte caiu: é preciso armar outro. */
    public void desarmar() {
        saida = -1;
    }
}
