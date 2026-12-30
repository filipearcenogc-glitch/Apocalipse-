package br.aquiaindacresce.poder;

/** O que passa pela cabeça de um aliado. O jogador nunca vê estes números, só os sinais. */
public final class Lealdade {
    public int medo, ambicao, fome;

    public Lealdade(int medo, int ambicao, int fome) {
        this.medo = medo;
        this.ambicao = ambicao;
        this.fome = fome;
    }

    private static int lim(int v) {
        return Math.max(0, Math.min(100, v));
    }

    /** Um dia sob um chefe. O medo se desgasta quando o chefe não mostra força. */
    public void dia(boolean comeu, Ideologia i, Fama chefe) {
        fome = lim(comeu ? fome - 40 : fome + 25);
        int alvo = chefe.forca / 2 + chefe.crueldade / 3 + (i == Ideologia.TIRANIA ? 25 : i == Ideologia.IRMANDADE ? -5 : 5);
        medo = lim(medo + Integer.compare(alvo, medo) * Math.min(6, Math.abs(alvo - medo)));
        ambicao = lim(ambicao + (i == Ideologia.IRMANDADE ? -1 : 1));
    }

    /** 0 a 100. */
    public int risco(Ideologia i) {
        return lim((int) ((ambicao * 0.7 + fome * 0.6 - medo * 0.5) * i.golpe));
    }

    public boolean trai(Ideologia i, double acaso) {
        int r = risco(i);
        return r > 45 && acaso < (r - 45) / 220.0;
    }
}
