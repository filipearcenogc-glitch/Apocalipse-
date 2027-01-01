package br.aquiaindacresce.poder;

/** Dois exércitos de reis da ilha com hora e lugar para se encontrar. */
public final class Encontro {
    public final String de, contra;
    public final int x, z;
    /** Dias até a batalha. Zero é hoje. */
    public int falta;

    public Encontro(String de, String contra, int x, int z, int falta) {
        this.de = de;
        this.contra = contra;
        this.x = x;
        this.z = z;
        this.falta = falta;
    }

    public boolean envolve(String reino) {
        return de.equals(reino) || contra.equals(reino);
    }

    String salvar() {
        return String.join("\t", "encontro", de, contra, "" + x, "" + z, "" + falta);
    }

    static Encontro ler(String[] c) {
        return new Encontro(c[1], c[2], Integer.parseInt(c[3]), Integer.parseInt(c[4]), Integer.parseInt(c[5]));
    }
}
