package br.aquiaindacresce.poder;

/** O caminho de pesquisa de um reino. Cada um dos cinco nasce com o seu; quem funda um reino escolhe. */
public enum Ramo {
    MERCENARIOS("Mercenários", "Mais fichas por dia e gente contratada na guerra",
            "Casa da Moeda", "Contratos de Sangue", "Companhia Livre", "Exército de Aluguel"),
    EMBOSCADA("Emboscada", "Tiro que atrasa, e ataque com um só dia de aviso",
            "Flechas com Peso", "Trilhas Escondidas", "Marcha Muda", "Caça ao Homem"),
    BLINDADOS("Blindados", "Mais carros, e blindado antes de todo mundo",
            "Oficina de Motores", "Chapa Dupla", "Linha de Montagem", "Coluna de Ferro"),
    ARTILHARIA("Artilharia", "Mais canhões, bem mais duros, e rifles na guarda",
            "Luneta de Campanha", "Canhão Reforçado", "Bateria Pesada", "Chuva de Aço"),
    VENENO("Veneno", "Bala que envenena, e infectados soltos no ataque",
            "Balas Untadas", "Laboratório", "Isca de Infectado", "Praga");

    /** Do primeiro dia ao fim da pesquisa. */
    public static final String[] ERAS = {"Era da Sucata", "Era da Pólvora", "Era do Aço", "Era das Máquinas", "Era do Terror"};
    public static final int ULTIMA = ERAS.length - 1;
    private static final int[] PEDE = {70, 85, 100, 120};

    public final String nome, efeito;
    private final String[] descobertas;

    Ramo(String nome, String efeito, String... descobertas) {
        this.nome = nome;
        this.efeito = efeito;
        this.descobertas = descobertas;
    }

    /** O que se descobre ao entrar nesta era, de 1 a 4. */
    public String descoberta(int era) {
        return descobertas[era - 1];
    }

    /** Pontos de pesquisa para sair desta era. */
    public static int pede(int era) {
        return PEDE[Math.min(era, ULTIMA - 1)];
    }

    /** Nulo para reino fundado por jogador: ali quem escolhe é ele. */
    static Ramo doReino(String id) {
        return switch (id) {
            case "A" -> MERCENARIOS;
            case "B" -> EMBOSCADA;
            case "C" -> BLINDADOS;
            case "D" -> ARTILHARIA;
            case "N" -> VENENO;
            default -> id.startsWith("V") ? values()[Math.floorMod(id.hashCode(), 5)] : null;
        };
    }
}
