package br.aquiaindacresce.poder;

import br.aquiaindacresce.mundo.Estradas;
import br.aquiaindacresce.mundo.Ilha;

/** O maior dos infectados. Sai da cratera, anda pela ilha de reino em reino e só para quando alguém o derruba. */
public final class Colosso {
    public static final double PASSO = 1.7;
    public static final int VIDA = 650, MAIS_VIDA = 130, CERCOS = 5;

    public float vida;
    public final float cheio;
    /** Quantos já tinham caído antes dele. */
    public final int vez;
    public double x, z;
    /** Reino para onde vai. Vazio quando está voltando para a cratera. */
    public String alvo = "";
    public double feito;
    /** Reinos que já pisou nesta saída. */
    public int cercos;
    /** Segundos parado antes de escolher outro rumo. */
    public int descanso;
    private double ox, oz;
    private Estradas.Rota rota;
    private boolean tracada;

    public Colosso(int vez, double x, double z) {
        this.vez = vez;
        cheio = VIDA + MAIS_VIDA * Math.min(5, vez);
        vida = cheio;
        this.x = ox = x;
        this.z = oz = z;
    }

    public void rumar(String reino, double deX, double deZ) {
        alvo = reino;
        ox = x = deX;
        oz = z = deZ;
        feito = 0;
        tracada = false;
    }

    public Estradas.Rota rota(Mundo m) {
        if (!tracada) {
            tracada = true;
            Reino r = m.reinos.get(alvo);
            if (r == null) rota = Estradas.rota(ox, oz, Ilha.CRATERA_X, Ilha.CRATERA_Z, m.lotes());
            else {
                double[] p = Estradas.porta(r.x, r.z, r.raio + 6);
                rota = p == null ? null : Estradas.rota(ox, oz, p[0], p[1], m.lotes());
            }
        }
        return rota;
    }

    public double falta(Mundo m) {
        Estradas.Rota r = rota(m);
        return r == null ? 0 : r.tamanho() - feito;
    }

    String salvar() {
        return String.join("\t", "colosso", "" + vez, "" + vida, "" + Math.round(x), "" + Math.round(z), alvo, "" + Math.round(feito), "" + Math.round(ox), "" + Math.round(oz), "" + cercos, "" + descanso);
    }

    static Colosso ler(String[] c) {
        Colosso k = new Colosso(Integer.parseInt(c[1]), Double.parseDouble(c[3]), Double.parseDouble(c[4]));
        k.vida = Float.parseFloat(c[2]);
        k.alvo = c[5];
        k.feito = Double.parseDouble(c[6]);
        k.ox = Double.parseDouble(c[7]);
        k.oz = Double.parseDouble(c[8]);
        k.cercos = Integer.parseInt(c[9]);
        k.descanso = Integer.parseInt(c[10]);
        return k;
    }
}
