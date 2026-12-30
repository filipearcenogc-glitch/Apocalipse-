package br.aquiaindacresce.obras;

public enum Material {
    MADEIRA("madeira"), SUCATA("sucata"), METAL("metal");

    public final String nome;

    Material(String nome) {
        this.nome = nome;
    }
}
