package br.aquiaindacresce.poder;

/** Um ataque que espera o comandante chegar. Se ele não aparecer até o prazo, o exército vai sozinho. */
public final class Campanha {
    public static final int PRAZO = 3;

    public final String atacante, defensor;
    public final long prazo;
    /** Os soldados já estão com o comandante. Não é salvo: quem sai do jogo no meio da batalha recua. */
    public boolean emCampo;

    public Campanha(String atacante, String defensor, long prazo) {
        this.atacante = atacante;
        this.defensor = defensor;
        this.prazo = prazo;
    }
}
