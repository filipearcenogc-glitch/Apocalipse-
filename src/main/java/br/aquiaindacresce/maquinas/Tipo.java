package br.aquiaindacresce.maquinas;

public enum Tipo {
    GERADOR("Gerador", 0), SOLAR("Painel solar", 0), FABRICA("Fábrica de munição", 2), HOLOFOTE("Holofote", 1), CERCA("Cerca elétrica", 1), TORRETA("Torreta", 2);

    public final String nome;
    /** Energia que consome. Gerador fornece 8 e painel fornece 2. */
    public final int gasto;

    Tipo(String nome, int gasto) {
        this.nome = nome;
        this.gasto = gasto;
    }

    public boolean fonte() {
        return this == GERADOR || this == SOLAR;
    }
}
