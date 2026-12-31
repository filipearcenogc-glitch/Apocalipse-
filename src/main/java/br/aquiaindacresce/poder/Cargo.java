package br.aquiaindacresce.poder;

/** Os degraus de quem serve um rei. O mérito abre o degrau; quem promove é o rei. */
public enum Cargo {
    SERVO("Servo", 0, 3, 0, 0, "Entra e sai livre e recebe do cofre todo dia"),
    SOLDADO("Soldado", 15, 5, 0, 10, "Ganha armadura do reino e 10% de desconto. Inimigo do reino vira seu inimigo"),
    SARGENTO("Sargento", 40, 8, 2, 10, "Anda com até 2 soldados de escolta"),
    CAPITAO("Capitão", 80, 12, 4, 15, "Comanda ataques e propõe melhorias. Escolta de 4"),
    GENERAL("General", 140, 16, 6, 20, "Pede guerra, paz e aliança em nome do rei. Escolta de 6"),
    MAO("Mão do Rei", 220, 20, 8, 25, "Muda o regime, usa o cofre e herda o trono se o rei cair. Escolta de 8");

    public final String nome, poder;
    /** desconto é em por cento, na loja do reino. */
    public final int merito, salario, escolta, desconto;

    Cargo(String nome, int merito, int salario, int escolta, int desconto, String poder) {
        this.nome = nome;
        this.merito = merito;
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
