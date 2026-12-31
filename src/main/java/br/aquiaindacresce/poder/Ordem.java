package br.aquiaindacresce.poder;

/** O que um servo pode mandar fazer em nome do rei. As grandes só podem ser dadas uma vez por dia. */
public enum Ordem {
    ATAQUE(Cargo.CAPITAO, 15, true), RECRUTAR(Cargo.CAPITAO, 10, false), MURALHA(Cargo.CAPITAO, 10, false), EVOLUIR(Cargo.CAPITAO, 10, false), ARMAR(Cargo.CAPITAO, 10, false),
    GUERRA(Cargo.GENERAL, 25, true), PAZ(Cargo.GENERAL, 25, true), ALIANCA(Cargo.GENERAL, 25, true), REGIME(Cargo.MAO, 35, true), COFRE(Cargo.MAO, 35, false);

    public final Cargo cargo;
    public final int respeito;
    public final boolean grande;

    Ordem(Cargo cargo, int respeito, boolean grande) {
        this.cargo = cargo;
        this.respeito = respeito;
        this.grande = grande;
    }
}
