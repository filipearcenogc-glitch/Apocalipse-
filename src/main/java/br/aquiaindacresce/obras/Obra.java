package br.aquiaindacresce.obras;

/** Uma construção encomendada. A planta é recalculada a partir destes dados, então só o progresso precisa ser salvo. */
public final class Obra {
    public final String reino;
    public final Projeto projeto;
    /** 0 madeira, 1 sucata, 2 metal. */
    public final int nivel;
    /** Distância do trono à muralha. Só vale para muralha. */
    public final int tamanho;
    public final int x, y, z;
    public int feito, pagos;
    /** Fica na área aplainada do reino: o chão ali tem a altura do trono, e não a da ilha. */
    public boolean plano;

    public Obra(String reino, Projeto projeto, int nivel, int tamanho, int x, int y, int z) {
        this.reino = reino;
        this.projeto = projeto;
        this.nivel = nivel;
        this.tamanho = tamanho;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /** Meia largura e meia profundidade do lote. Nas construções comuns, com a folga de sempre. */
    public int lx() {
        return projeto.predio == null ? 6 : Industria.lx(projeto.predio);
    }

    public int lz() {
        return projeto.predio == null ? 6 : Industria.lz(projeto.predio);
    }

    /** O lote encosta neste outro, de centro e meios lados dados? */
    public boolean encosta(int ox, int oz, int olx, int olz) {
        return Math.abs(x - ox) < lx() + olx + 1 && Math.abs(z - oz) < lz() + olz + 1;
    }

    public Material material() {
        return projeto == Projeto.HORTA ? Material.MADEIRA : projeto == Projeto.PRISAO ? Material.METAL : Material.values()[nivel];
    }

    public String nome() {
        return projeto.nome + (projeto.predio != null ? " " + (nivel + 1) : projeto == Projeto.HORTA || projeto == Projeto.PRISAO ? "" : " de " + material().nome);
    }

    public String salvar() {
        return String.join("\t", "obra", reino, projeto.name(), "" + nivel, "" + tamanho, "" + x, "" + y, "" + z, "" + feito, "" + pagos, plano ? "1" : "0");
    }

    public static Obra ler(String[] c) {
        int[] v = new int[7];
        for (int i = 0; i < 7; i++) v[i] = Integer.parseInt(c[i + 3]);
        Obra o = new Obra(c[1], Projeto.valueOf(c[2]), v[0], v[1], v[2], v[3], v[4]);
        o.feito = v[5];
        o.pagos = v[6];
        o.plano = c.length > 10 && c[10].equals("1");
        return o;
    }
}
