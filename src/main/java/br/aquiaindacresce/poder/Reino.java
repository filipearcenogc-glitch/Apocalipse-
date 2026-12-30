package br.aquiaindacresce.poder;

/** Um reino da ilha, de gangue ou de jogador. */
public final class Reino {
    public static final int FORCA_MAXIMA = 40;

    public final String id;
    public String nome, rei;
    /** UUID do jogador que manda aqui. Vazio quando o rei é da ilha. */
    public String dono = "";
    public Ideologia ideologia;
    public final int x, y, z, raio;
    public int forca, comida, sucata, fichas, madeira, metal;
    /** Casas e hortas erguidas pelos construtores. */
    public int casas, hortas;
    /** 0 madeira, 1 sucata, 2 metal. A muralha construída alcança este valor aos poucos. */
    public int muralha, muralhaPronta;
    /** Quanto os súditos querem ver o rei morto, de 0 a 100. */
    public int tensao;

    public Reino(String id, String nome, String rei, Ideologia ideologia, int x, int y, int z, int raio, int forca, int muralha) {
        this.id = id;
        this.nome = nome;
        this.rei = rei;
        this.ideologia = ideologia;
        this.x = x;
        this.y = y;
        this.z = z;
        this.raio = raio;
        this.forca = forca;
        this.muralha = this.muralhaPronta = muralha;
        this.comida = 120;
        this.sucata = 60;
        this.fichas = 60;
    }

    public boolean deJogador() {
        return !dono.isEmpty();
    }

    /** Devolve false, sem gastar nada, se não houver o bastante. */
    public boolean gastar(br.aquiaindacresce.obras.Material m, int q) {
        int tem = switch (m) { case MADEIRA -> madeira; case SUCATA -> sucata; case METAL -> metal; };
        if (tem < q) return false;
        switch (m) {
            case MADEIRA -> madeira -= q;
            case SUCATA -> sucata -= q;
            case METAL -> metal -= q;
        }
        return true;
    }

    public boolean contem(double px, double pz) {
        return Math.max(Math.abs(px - x), Math.abs(pz - z)) <= raio;
    }

    /** Fundado por jogador, e não um dos cinco originais. */
    public boolean novo() {
        return id.length() > 1;
    }
}
