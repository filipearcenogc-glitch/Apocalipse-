package br.aquiaindacresce.obras;

import br.aquiaindacresce.poder.Predio;

/** O que os sobreviventes sabem construir. */
public enum Projeto {
    MURALHA("Muralha", "Cerca o trono, com quatro portões, torres e passarela"),
    TORRE("Torre de vigia", "Doze blocos de altura, com escada"),
    CASA("Casa", "Acalma o povo e atrai gente nova"),
    HORTA("Horta", "Rende 14 de comida por dia"),
    PRISAO("Prisão", "Três celas com grade"),
    CAMPO("Campo de treino", "Três bonecos: os aliados treinam sozinhos"),
    FABRICA(Predio.FABRICA), FAZENDA(Predio.FAZENDA), MINA(Predio.MINA), OFICINA(Predio.OFICINA), QUARTEL(Predio.QUARTEL);

    public final String nome, descricao;
    /** O prédio de produção que esta obra ergue. Nulo nas outras. */
    public final Predio predio;

    Projeto(Predio p) {
        nome = p.nome;
        descricao = p.descricao;
        predio = p;
    }

    public static Projeto de(Predio p) {
        return valueOf(p.name());
    }

    Projeto(String nome, String descricao) {
        this.nome = nome;
        this.descricao = descricao;
        predio = null;
    }
}
