package br.aquiaindacresce.poder;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** O que um jogador já fez com as próprias mãos. É isto, e não só sucata, que deixa alguém reinar. */
public final class Feitos {
    /** Quanto é preciso para ter um reino de cada nível. A primeira posição não é usada; a segunda é fundar. */
    private static final int[] COVIS = {0, 2, 3, 5, 8, 12}, MISSOES = {0, 3, 6, 10, 15, 20}, RUINAS = {0, 5, 8, 12, 16, 20};

    public int covis, missoes;
    public final Set<Integer> ruinas = new TreeSet<>();
    public final Set<Encomenda> projetos = EnumSet.noneOf(Encomenda.class);

    /** Vazio quando já fez o bastante para um reino deste nível. */
    public String falta(int nivel) {
        List<String> l = new ArrayList<>();
        int c = COVIS[nivel] - covis, m = MISSOES[nivel] - missoes, r = RUINAS[nivel] - ruinas.size();
        if (c > 0) l.add("derrubar mais " + c + (c == 1 ? " covil" : " covis"));
        if (m > 0) l.add("cumprir mais " + m + (m == 1 ? " missão" : " missões"));
        if (r > 0) l.add("explorar mais " + r + (r == 1 ? " ruína" : " ruínas"));
        return String.join(", ", l);
    }

    String salvar(String uuid) {
        StringBuilder r = new StringBuilder(), p = new StringBuilder();
        for (int i : ruinas) r.append(r.isEmpty() ? "" : ",").append(i);
        for (Encomenda e : projetos) p.append(p.isEmpty() ? "" : ",").append(e.name());
        return "feitos\t" + uuid + "\t" + covis + "\t" + missoes + "\t" + r + "\t" + p;
    }

    static Feitos ler(String[] c) {
        Feitos f = new Feitos();
        f.covis = Integer.parseInt(c[2]);
        f.missoes = Integer.parseInt(c[3]);
        if (c.length > 4) for (String s : c[4].split(",")) if (!s.isEmpty()) f.ruinas.add(Integer.parseInt(s));
        if (c.length > 5) for (String s : c[5].split(",")) if (!s.isEmpty()) f.projetos.add(Encomenda.valueOf(s));
        return f;
    }
}
