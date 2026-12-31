package br.aquiaindacresce.poder;

/** O que um servo pode mandar fazer em nome do rei. As grandes só podem ser dadas uma vez por dia. */
public enum Ordem {
    ATAQUE(Cargo.CAPITAO, 35, true, Permissao.ATAQUE), RECRUTAR(Cargo.CAPITAO, 30, false, Permissao.OBRAS), MURALHA(Cargo.CAPITAO, 30, false, Permissao.OBRAS), EVOLUIR(Cargo.CAPITAO, 30, false, Permissao.OBRAS), ARMAR(Cargo.CAPITAO, 30, false, Permissao.ARSENAL),
    GUERRA(Cargo.GENERAL, 45, true, Permissao.POLITICA), PAZ(Cargo.GENERAL, 45, true, Permissao.POLITICA), ALIANCA(Cargo.GENERAL, 45, true, Permissao.POLITICA), REGIME(Cargo.MAO, 65, true, Permissao.POLITICA), COFRE(Cargo.MAO, 65, false, Permissao.COFRE);

    public final Cargo cargo;
    public final int respeito;
    public final boolean grande;
    /** O que vale no lugar do cargo quando o rei é um jogador. */
    public final Permissao permissao;

    Ordem(Cargo cargo, int respeito, boolean grande, Permissao permissao) {
        this.cargo = cargo;
        this.respeito = respeito;
        this.grande = grande;
        this.permissao = permissao;
    }
}
