package br.aquiaindacresce.obras;

/** O que os sobreviventes sabem construir. */
public enum Projeto {
    MURALHA("Muralha", "Cerca o trono, com quatro portões, torres e passarela"),
    TORRE("Torre de vigia", "Doze blocos de altura, com escada"),
    CASA("Casa", "Acalma o povo e atrai gente nova"),
    HORTA("Horta", "Rende 14 de comida por dia"),
    PRISAO("Prisão", "Três celas com grade"),
    CAMPO("Campo de treino", "Três bonecos: os aliados treinam sozinhos");

    public final String nome, descricao;

    Projeto(String nome, String descricao) {
        this.nome = nome;
        this.descricao = descricao;
    }
}
