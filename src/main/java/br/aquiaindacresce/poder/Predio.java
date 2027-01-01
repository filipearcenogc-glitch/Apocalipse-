package br.aquiaindacresce.poder;

/** O que faz um reino produzir. Cada um tem três tamanhos, e o reino precisa ter crescido para aguentar o próximo. */
public enum Predio {
    FABRICA("Fábrica de sucata", "Derrete carro velho"), FAZENDA("Fazenda", "Planta, colhe e guarda"), MINA("Mina", "Tira metal do chão"),
    OFICINA("Oficina", "Faz armadura, arma e carro"), QUARTEL("Quartel", "Treina e alista gente");

    public static final int MAXIMO = 3;

    public final String nome, descricao;

    Predio(String nome, String descricao) {
        this.nome = nome;
        this.descricao = descricao;
    }

    /** Nível que o reino precisa ter para este tamanho. */
    public static int pede(int tamanho) {
        return tamanho + 1;
    }

    /** O que sai daqui por dia. */
    public String rende(int t) {
        return switch (this) {
            case FABRICA -> 12 * t + " de sucata por dia";
            case FAZENDA -> 20 * t + " de comida por dia";
            case MINA -> 5 * t + " de metal por dia";
            case OFICINA -> "Até " + t + (t == 1 ? " armadura ou arma" : " armaduras ou armas") + " por dia" + (t == MAXIMO ? ", e às vezes um carro" : "") + ". Armadura gasta 4 de metal, arma gasta 12 de sucata";
            case QUARTEL -> "Aliados treinam até " + treino(t) + ", guarda +" + t + ", e recrutas chegam " + (t == 1 ? "de vez em quando" : t == 2 ? "com frequência" : "quase todo dia");
        };
    }

    /** Até onde quem mora no reino treina sozinho. */
    public static int treino(int t) {
        return t == 0 ? 0 : 1 + 3 * t;
    }

    /** O tamanho a que um rei da ilha já chegou, pelo que ele viveu. */
    public int alvo(Reino r) {
        boolean tem = switch (this) {
            case FABRICA, FAZENDA -> true;
            case MINA, OFICINA -> r.era >= 1 || r.nivel >= 4;
            case QUARTEL -> r.era >= 2 || r.nivel >= 4;
        };
        return tem ? 1 + (r.nivel >= 4 ? 1 : 0) + (r.nivel >= 5 || r.era >= Ramo.ULTIMA ? 1 : 0) : 0;
    }
}
