package br.aquiaindacresce.poder;

/** Um reino da ilha, de gangue ou de jogador. */
public final class Reino {
    public static final int NIVEL_MAXIMO = 5;
    private static final String[] NIVEIS = {"", "Acampamento", "Vila", "Fortaleza", "Cidade", "Império"};
    private static final int[] TETO = {0, 12, 24, 40, 50, 60}, SUCATA = {0, 0, 80, 160, 320, 600}, FICHAS = {0, 0, 40, 100, 220, 450};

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
    /** De 1 a 5. Os reinos originais já começam no 3. */
    public int nivel;
    /** Dia do último ataque ordenado por um jogador. */
    public long ultimoAtaque = -1;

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
        this.nivel = nivelInicial();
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

    private int nivelInicial() {
        return novo() ? 1 : 3;
    }

    public String nomeDoNivel() {
        return NIVEIS[nivel];
    }

    public String proximoNivel() {
        return nivel >= NIVEL_MAXIMO ? null : NIVEIS[nivel + 1];
    }

    /** Quantos soldados cabem. */
    public int teto() {
        return TETO[nivel];
    }

    public void somarForca(int q) {
        forca = Math.max(forca, Math.min(teto(), forca + q));
    }

    /** Colheita, renda e força em combate crescem com o que o reino subiu desde que nasceu. */
    public double porte() {
        return 1 + 0.12 * (nivel - nivelInicial());
    }

    public int sucataParaSubir() {
        return SUCATA[Math.min(NIVEL_MAXIMO, nivel + 1)];
    }

    public int fichasParaSubir() {
        return FICHAS[Math.min(NIVEL_MAXIMO, nivel + 1)];
    }

    /** Só quem governa constrói: do rei da ilha não se cobram casas e hortas. */
    public int casasParaSubir() {
        return deJogador() ? nivel + 1 - nivelInicial() : 0;
    }

    public int hortasParaSubir() {
        return Math.max(0, casasParaSubir() - 1);
    }

    public int muralhaParaSubir() {
        return novo() ? hortasParaSubir() : 0;
    }

    /** O que ainda falta para subir de nível. Vazio quando já dá, nulo quando não há mais o que subir. */
    public String faltaParaSubir() {
        if (nivel >= NIVEL_MAXIMO) return null;
        java.util.List<String> l = new java.util.ArrayList<>();
        if (sucata < sucataParaSubir()) l.add(sucataParaSubir() - sucata + " de sucata");
        if (fichas < fichasParaSubir()) l.add(fichasParaSubir() - fichas + " fichas");
        if (casas < casasParaSubir()) l.add(casasParaSubir() - casas + (casasParaSubir() - casas == 1 ? " casa" : " casas"));
        if (hortas < hortasParaSubir()) l.add(hortasParaSubir() - hortas + (hortasParaSubir() - hortas == 1 ? " horta" : " hortas"));
        if (muralha < muralhaParaSubir()) l.add("muralha de " + (muralhaParaSubir() == 1 ? "madeira" : muralhaParaSubir() == 2 ? "sucata" : "metal"));
        return String.join(", ", l);
    }

    /** Devolve false, sem gastar nada, se ainda faltar algo. */
    public boolean subir() {
        if (!"".equals(faltaParaSubir())) return false;
        sucata -= sucataParaSubir();
        fichas -= fichasParaSubir();
        nivel++;
        tensao = Math.max(0, tensao - 20);
        // Nos reinos originais a muralha é refeita à vista de todos.
        if (!novo()) muralha = Math.min(2, muralha + 1);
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
