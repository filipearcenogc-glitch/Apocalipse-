package br.aquiaindacresce.poder;

/** O serviço de um jogador a um rei. Os dias são os do {@link Mundo}. */
public final class Carreira {
    /** O que se pode ganhar de mérito por dia só entregando coisas: serviço vale mais que doação. */
    public static final int DOACAO_POR_DIA = 6;
    /** Missões que o rei dá por dia. Confiança leva tempo. */
    public static final int MISSOES_POR_DIA = 2;

    public final String reino;
    public Cargo cargo = Cargo.SERVO;
    public int merito, doado, missoes;
    public long diaDoado = -1, diaOrdem = -1, diaCofre = -1, diaMissao = -1;

    public Carreira(String reino) {
        this.reino = reino;
    }

    String salvar(String uuid) {
        return String.join("\t", "carreira", uuid, reino, cargo.name(), "" + merito, "" + doado, "" + diaDoado, "" + diaOrdem, "" + diaCofre, "" + missoes, "" + diaMissao);
    }

    static Carreira ler(String[] c) {
        Carreira k = new Carreira(c[2]);
        k.cargo = Cargo.valueOf(c[3]);
        k.merito = Integer.parseInt(c[4]);
        k.doado = Integer.parseInt(c[5]);
        k.diaDoado = Long.parseLong(c[6]);
        k.diaOrdem = Long.parseLong(c[7]);
        k.diaCofre = Long.parseLong(c[8]);
        if (c.length > 10) {
            k.missoes = Integer.parseInt(c[9]);
            k.diaMissao = Long.parseLong(c[10]);
        }
        return k;
    }
}
