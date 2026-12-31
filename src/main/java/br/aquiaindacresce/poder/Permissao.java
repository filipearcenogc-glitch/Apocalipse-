package br.aquiaindacresce.poder;

/** O que um rei jogador libera para cada pessoa. Em reino de jogador vale isto, e não o cargo. */
public enum Permissao {
    BAUS("Baús", "Abrir e quebrar os baús e barris do reino"),
    ARSENAL("Arsenal", "Mandar fazer armaduras, armas, carros e canhões"),
    OBRAS("Melhorias", "Subir o nível do reino e recrutar"),
    COFRE("Cofre", "Tirar até 40 fichas por dia"),
    ATAQUE("Comandar ataques", "Espiar, marchar e cercar inimigos com a tropa"),
    POLITICA("Política", "Guerra, paz, aliança e regime");

    public final String nome, descricao;

    Permissao(String nome, String descricao) {
        this.nome = nome;
        this.descricao = descricao;
    }
}
