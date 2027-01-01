package br.aquiaindacresce.poder;

import br.aquiaindacresce.mundo.Estradas;
import br.aquiaindacresce.mundo.Ilha;

/** Uma carroça na estrada: sai de um reino, troca o que leva na feira de uma vila e volta com o que foi buscar. */
public final class Caravana {
    /** Blocos por segundo, com gente olhando ou não. */
    public static final double PASSO = 2.6;
    public static final int CABE = 60, MAX_GUARDAS = 6, PRECO_DO_GUARDA = 3;

    public enum Carga {
        COMIDA("comida", 1), SUCATA("sucata", 1.5), METAL("metal", 4), FICHAS("fichas", 3);

        public final String nome;
        public final double valor;

        Carga(String nome, double valor) {
            this.nome = nome;
            this.valor = valor;
        }

        public int tem(Reino r) {
            return switch (this) { case COMIDA -> r.comida; case SUCATA -> r.sucata; case METAL -> r.metal; case FICHAS -> r.fichas; };
        }

        public void por(Reino r, int q) {
            switch (this) {
                case COMIDA -> r.comida += q;
                case SUCATA -> r.sucata += q;
                case METAL -> r.metal += q;
                case FICHAS -> r.fichas += q;
            }
        }
    }

    public final int numero;
    public final String de, vila;
    /** O que vai na carroça agora. */
    public Carga carga;
    public int quanto;
    /** O que foi buscar. Depois da troca é igual a {@link #carga}. */
    public final Carga quer;
    public int guardas;
    /** Blocos andados, contando ida e volta. */
    public double feito;
    public boolean trocou;
    /** Em que ponto da viagem alguém espera por ela. Negativo quando ninguém espera, ou quando já passou. */
    public double emboscada = -1;
    public int bando;
    /** Reino que mandou a emboscada. Vazio quando são bandidos. */
    public String mandante = "";
    private Estradas.Rota rota;
    private boolean tracada;

    public Caravana(int numero, String de, String vila, Carga carga, int quanto, Carga quer, int guardas) {
        this.numero = numero;
        this.de = de;
        this.vila = vila;
        this.carga = carga;
        this.quanto = quanto;
        this.quer = quer;
        this.guardas = guardas;
    }

    static Ilha.Sitio sitio(String vila) {
        for (Ilha.Sitio s : Ilha.SITIOS) if (s.nome().equals(vila)) return s;
        return null;
    }

    static Estradas.Rota rota(Mundo m, Reino r, String vila) {
        Ilha.Sitio s = sitio(vila);
        double[] p = r == null || s == null ? null : Estradas.porta(r.x, r.z, r.raio);
        return p == null ? null : Estradas.rota(p[0], p[1], s.x(), s.z(), m.lotes());
    }

    public Estradas.Rota rota(Mundo m) {
        if (!tracada) {
            tracada = true;
            rota = rota(m, m.reinos.get(de), vila);
        }
        return rota;
    }

    /** {x, z} depois de tantos blocos de viagem: ida até a vila, e a volta pelo mesmo caminho. */
    public double[] em(Mundo m, double d) {
        Estradas.Rota r = rota(m);
        return r.em(d <= r.tamanho() ? d : 2 * r.tamanho() - d);
    }

    public double[] onde(Mundo m) {
        return em(m, feito);
    }

    /** Quanto a vila paga a mais por ter vindo de longe. */
    public static double agio(double caminho) {
        return Math.min(1.7, 1.15 + caminho / 9000);
    }

    public static int rende(Carga leva, int q, Carga traz, double caminho) {
        return (int) Math.floor(q * leva.valor * agio(caminho) / traz.valor);
    }

    String salvar() {
        return String.join("\t", "caravana", "" + numero, de, vila, carga.name(), "" + quanto, quer.name(), "" + guardas, "" + Math.round(feito), "" + trocou, "" + Math.round(emboscada), "" + bando, mandante, ".");
    }

    static Caravana ler(String[] c) {
        Caravana k = new Caravana(Integer.parseInt(c[1]), c[2], c[3], Carga.valueOf(c[4]), Integer.parseInt(c[5]), Carga.valueOf(c[6]), Integer.parseInt(c[7]));
        k.feito = Long.parseLong(c[8]);
        k.trocou = Boolean.parseBoolean(c[9]);
        k.emboscada = Long.parseLong(c[10]);
        k.bando = Integer.parseInt(c[11]);
        k.mandante = c[12];
        return k;
    }
}
