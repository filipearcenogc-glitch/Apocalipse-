package br.aquiaindacresce.poder;

/** Um ataque com data marcada: a tropa leva um dia para marchar e espera o comandante. Se ele não aparecer até o prazo, vai sozinha. */
public final class Campanha {
    public static final int PRAZO = 4;

    public final String atacante, defensor;
    /** Dia em que a tropa chega ao inimigo, e dia em que cansa de esperar. */
    public final long saida, prazo;
    /** Os soldados já estão com o comandante. Não é salvo: quem sai do jogo no meio da batalha recua. */
    public boolean emCampo;

    public Campanha(String atacante, String defensor, long saida, long prazo) {
        this.atacante = atacante;
        this.defensor = defensor;
        this.saida = saida;
        this.prazo = prazo;
    }
}
