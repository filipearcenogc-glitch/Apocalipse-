package br.aquiaindacresce.gente;

public enum Papel {
    SOLDADO("Soldado"), REI("Rei"), COBRADOR("Cobrador"), COMERCIANTE("Comerciante"), ANDARILHO("Andarilho"), SAQUEADOR("Saqueador"), COLETOR("Coletor"),
    ALIADO("Aliado"), PRISIONEIRO("Prisioneiro"),
    /** Guarda as coisas do rei e de quem o rei confia. Nunca trai. */
    SERVO_LEAL("Servo leal"),
    /** Só mora: planta, conversa e tem medo. */
    MORADOR("Morador"),
    // Quem mora nos acampamentos.
    LIDER("Líder"), MEDICO("Médico"), ARMEIRO("Armeiro"), CACADOR("Caçador"), VIGIA("Vigia"), DESERTOR("Desertor"), CHEFE("Chefe do bando"), REFEM("Refém"), PERDIDO("Perdido");

    public final String nome;

    Papel(String nome) {
        this.nome = nome;
    }

    public boolean bandido() {
        return this == SAQUEADOR || this == COLETOR || this == CHEFE;
    }

    public boolean deReino() {
        return this == SOLDADO || this == REI || this == COBRADOR || this == COMERCIANTE || this == SERVO_LEAL || this == MORADOR;
    }

    public boolean pacato() {
        return this == PRISIONEIRO || this == MORADOR || this == COMERCIANTE || this == SERVO_LEAL || this == MEDICO || this == REFEM || this == PERDIDO;
    }
}
