package br.aquiaindacresce.poder;

/** O que se diz de um jogador pela ilha. */
public final class Fama {
    public String nome = "?";
    public int forca, crueldade;

    public void mudar(int f, int c) {
        forca = Math.max(0, Math.min(100, forca + f));
        crueldade = Math.max(0, Math.min(100, crueldade + c));
    }

    public String titulo() {
        if (forca >= 80) return crueldade >= 60 ? "Flagelo da ilha" : "Senhor da guerra";
        if (forca >= 50) return crueldade >= 60 ? "Carrasco" : "Temido";
        if (forca >= 25) return "Perigoso";
        return crueldade >= 40 ? "Covarde cruel" : "Ninguém";
    }
}
