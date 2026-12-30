package br.aquiaindacresce.gente;

/** O que a ilha fez com o corpo de cada um. Peso é a chance de aparecer. */
public enum Fisico {
    NORMAL(40, 1, 0, 0.30, 1, 0),
    SEM_BRACO(12, 0.95, 0, 0.31, 1, 0),
    BRACO_DE_METAL(12, 1.1, 1.5, 0.30, 1, 0.1),
    PERNA_DE_METAL(10, 1, 0, 0.27, 1, 0.1),
    MAGRELO(11, 0.8, -0.5, 0.335, 0.96, 0),
    BRUTAMONTES(15, 1.7, 3, 0.255, 1.16, 0.6);

    private static final Fisico[] TODOS = values();
    public final double vida, dano, passo, tamanho, firmeza;
    private final int peso;

    Fisico(int peso, double vida, double dano, double passo, double tamanho, double firmeza) {
        this.peso = peso;
        this.vida = vida;
        this.dano = dano;
        this.passo = passo;
        this.tamanho = tamanho;
        this.firmeza = firmeza;
    }

    public static Fisico de(int i) {
        return TODOS[Math.floorMod(i, TODOS.length)];
    }

    /** Sorteia pelo peso; o número pode ser qualquer um. */
    public static Fisico sortear(int n) {
        int total = 0;
        for (Fisico f : TODOS) total += f.peso;
        n = Math.floorMod(n, total);
        for (Fisico f : TODOS) if ((n -= f.peso) < 0) return f;
        return NORMAL;
    }
}
