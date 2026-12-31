package br.aquiaindacresce.poder;

import java.util.EnumSet;
import java.util.Set;

/** O trato entre um rei jogador e uma pessoa: o que ela pode, quantos soldados leva e o que espera resposta. */
public final class Acesso {
    public static final int MAXIMO_DE_SOLDADOS = 12;

    public final Set<Permissao> pode = EnumSet.noneOf(Permissao.class);
    public int soldados;
    /** Missões cumpridas que o rei ainda não julgou. */
    public int provas;
    public boolean querMissao, querCargo;

    /** Mundo anterior às permissões: quem já tinha cargo continua podendo o que podia. */
    static Acesso doCargo(Cargo c) {
        Acesso a = new Acesso();
        a.soldados = c.escolta;
        if (c.ordinal() >= Cargo.CAPITAO.ordinal()) a.pode.addAll(Set.of(Permissao.BAUS, Permissao.ARSENAL, Permissao.OBRAS, Permissao.ATAQUE));
        if (c.ordinal() >= Cargo.GENERAL.ordinal()) a.pode.add(Permissao.POLITICA);
        if (c == Cargo.MAO) a.pode.add(Permissao.COFRE);
        return a;
    }

    String salvar(String chave) {
        return String.join("\t", "acesso", chave, "" + soldados, "" + provas, querMissao ? "1" : "0", querCargo ? "1" : "0", String.join(",", pode.stream().map(Enum::name).toList()));
    }

    static Acesso ler(String[] c) {
        Acesso a = new Acesso();
        a.soldados = Integer.parseInt(c[2]);
        a.provas = Integer.parseInt(c[3]);
        a.querMissao = c[4].equals("1");
        a.querCargo = c[5].equals("1");
        for (String s : c[6].split(",")) if (!s.isEmpty()) a.pode.add(Permissao.valueOf(s));
        return a;
    }
}
