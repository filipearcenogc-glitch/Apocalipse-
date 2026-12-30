package br.aquiaindacresce.mundo;

public enum Zona {
    MAR("Águas Mortas", "Ninguém volta daqui", "aguas_mortas"),
    A("Zona A", "Terra dos Cobradores", "campos_secos"),
    B("Zona B", "Território dos Caçadores", "mata_fechada"),
    C("Zona C", "Domínio dos Fornalhas", "cidade_gelada"),
    D("Zona D", "Domínio dos Lobos", "cidade_gelada"),
    NUCLEO("O Núcleo", "Lar dos Carniceiros", "nucleo");

    public final String nome, dono, bioma;

    Zona(String nome, String dono, String bioma) {
        this.nome = nome;
        this.dono = dono;
        this.bioma = bioma;
    }
}
