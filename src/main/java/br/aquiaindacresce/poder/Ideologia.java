package br.aquiaindacresce.poder;

/** O jeito de governar muda o reino de verdade: golpes, dano dos soldados, consumo de comida, renda e saques atraídos. */
public enum Ideologia {
    TIRANIA("Tirania", "Obediência pelo medo. Golpes são mais comuns.", 1.6, 1.0, 1.0, 1.0, 1.0),
    MILITARISMO("Militarismo", "Soldados mais fortes, que comem mais.", 1.0, 1.35, 1.5, 0.8, 1.0),
    COMERCIO("Comércio", "Muita riqueza, muitos saqueadores.", 0.9, 0.9, 1.0, 1.8, 2.0),
    IRMANDADE("Irmandade", "Menos golpes, menos renda, menos medo.", 0.8, 0.95, 0.9, 0.75, 1.0);

    public final String nome, descricao;
    public final double golpe, dano, fome, renda, saque;

    Ideologia(String nome, String descricao, double golpe, double dano, double fome, double renda, double saque) {
        this.nome = nome;
        this.descricao = descricao;
        this.golpe = golpe;
        this.dano = dano;
        this.fome = fome;
        this.renda = renda;
        this.saque = saque;
    }

    public Ideologia proxima() {
        return values()[(ordinal() + 1) % values().length];
    }
}
