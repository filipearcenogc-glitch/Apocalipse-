package br.aquiaindacresce.poder;

/** Os degraus de quem serve um rei. Mérito e confiança abrem o degrau; quem promove é o rei. */
public enum Cargo {
    SERVO("Servo", 0, 0, 3, 0, 0, "Entra e sai livre e recebe do cofre todo dia"),
    SOLDADO("Soldado", 20, 8, 5, 0, 10, "Ganha armadura do reino e 10% de desconto. Inimigo do reino vira seu inimigo"),
    SARGENTO("Sargento", 60, 20, 8, 2, 10, "Anda com até 2 soldados de escolta"),
    CAPITAO("Capitão", 130, 35, 12, 4, 15, "Comanda ataques e propõe melhorias. Escolta de 4"),
    GENERAL("General", 220, 50, 16, 6, 20, "Exige joelhos e rompe juramentos em nome do rei. Escolta de 6"),
    MAO("Mão do Rei", 340, 70, 20, 8, 25, "Muda o regime, usa o cofre e herda o trono se o rei cair. Escolta de 8");

    public final String nome, poder;
    /** desconto é em por cento, na loja do reino. */
    public final int merito, confianca, salario, escolta, desconto;

    Cargo(String nome, int merito, int confianca, int salario, int escolta, int desconto, String poder) {
        this.nome = nome;
        this.merito = merito;
        this.confianca = confianca;
        this.salario = salario;
        this.escolta = escolta;
        this.desconto = desconto;
        this.poder = poder;
    }

    /** Nulo no topo. */
    public Cargo proximo() {
        return this == MAO ? null : values()[ordinal() + 1];
    }
}
