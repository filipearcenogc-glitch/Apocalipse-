package br.aquiaindacresce.gente;

public enum Papel {
    SOLDADO("Soldado"), REI("Rei"), COBRADOR("Cobrador"), COMERCIANTE("Comerciante"), ANDARILHO("Andarilho"), SAQUEADOR("Saqueador"), COLETOR("Coletor"),
    ALIADO("Aliado"), PRISIONEIRO("Prisioneiro");

    public final String nome;

    Papel(String nome) {
        this.nome = nome;
    }

    public boolean bandido() {
        return this == SAQUEADOR || this == COLETOR;
    }

    public boolean deReino() {
        return this == SOLDADO || this == REI || this == COBRADOR || this == COMERCIANTE;
    }
}
