package br.aquiaindacresce.poder;

/** O que a oficina de guerra de um reino sabe fazer com o que há no cofre. */
public enum Encomenda {
    ARMADURAS("Forjar 5 armaduras", 60, 0, 5), ARMAS("Montar 5 armas pesadas", 50, 25, 5), CARRO("Montar um carro de guerra", 120, 60, 1), DEFESA("Erguer um canhão de defesa", 90, 30, 1);

    public final String nome;
    public final int sucata, fichas, quantos;

    Encomenda(String nome, int sucata, int fichas, int quantos) {
        this.nome = nome;
        this.sucata = sucata;
        this.fichas = fichas;
        this.quantos = quantos;
    }
}
