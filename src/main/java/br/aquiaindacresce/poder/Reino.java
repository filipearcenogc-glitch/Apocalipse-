package br.aquiaindacresce.poder;

/** Um reino da ilha, de gangue ou de jogador. */
public final class Reino {
    public static final int NIVEL_MAXIMO = 5;
    private static final String[] NIVEIS = {"", "Acampamento", "Vila", "Fortaleza", "Cidade", "Império"};
    private static final int[] TETO = {0, 12, 24, 40, 50, 60}, SUCATA = {0, 0, 80, 160, 320, 600}, FICHAS = {0, 0, 40, 100, 220, 450},
            CARROS = {0, 0, 1, 3, 5, 7}, DEFESAS = {0, 1, 2, 4, 5, 6};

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
    /** O que já foi erguido para produzir: tamanho de 1 a 3, e onde fica o centro do chão. */
    public final java.util.Map<Predio, int[]> predios = new java.util.EnumMap<>(Predio.class);

    /** Quanto deste prédio o reino tem. Rei da ilha segue o que já viveu, mesmo sem ninguém por perto para ver a obra. */
    public int tamanho(Predio p) {
        return deJogador() ? predios.containsKey(p) ? predios.get(p)[0] : 0 : p.alvo(this);
    }

    /** O que o prédio soma. Nos reis da ilha o primeiro tamanho já está na conta de sempre. */
    public int soma(Predio p) {
        return deJogador() ? tamanho(p) : Math.max(0, tamanho(p) - 1);
    }

    /** Há um buraco na muralha: a tropa entra por ele e não precisa de carros para romper. */
    public boolean brecha;
    /** De 1 a 5. Os reinos originais já começam no 3. */
    public int nivel;
    /** Dia do último ataque ordenado por um jogador. */
    public long ultimoAtaque = -1;
    /** O arsenal: conjuntos de armadura, armas pesadas, carros de guerra e canhões de defesa. Peça solta espera até fechar um conjunto de 4. */
    public int armaduras, pecas, armas, carros, defesas;
    /** Metade do lado da área aplainada em volta do trono, 0 quando não há, e quantas colunas dela já foram limpas. */
    public int plano, limpos;
    /** O que já surgiu em volta do trono, um bit para cada coisa. */
    public int vila;
    /** De 0 a 4: o que o reino já descobriu. O nível diz o tamanho; a era diz a qualidade. */
    public int era;
    /** Pontos juntados para a próxima era, e dias que a pesquisa ainda fica parada depois de uma sabotagem. */
    public int pesquisa, atraso;
    /** Nulo enquanto o dono de um reino fundado não escolher. */
    public Ramo ramo;
    /** Último dia em que o dono pôs dinheiro na pesquisa, e quantas vezes. */
    public long diaPago = -1;
    public int pagos;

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
        this.ramo = Ramo.doReino(id);
        this.comida = 120;
        this.sucata = 60;
        this.fichas = 60;
        int[] a = switch (id) {
            case "A" -> new int[] {8, 10, 1, 3};
            case "B" -> new int[] {6, 8, 0, 2};
            case "C" -> new int[] {7, 8, 1, 3};
            case "D" -> new int[] {8, 9, 2, 4};
            case "N" -> new int[] {10, 6, 1, 4};
            default -> new int[] {forca / 3, forca / 3, 0, forca > 0 ? 1 : 0};
        };
        armaduras = a[0];
        armas = a[1];
        carros = a[2];
        defesas = a[3];
    }

    // ---------------------------------------------------------------- arsenal

    public int tetoDeCarros() {
        return CARROS[nivel] + maisDoRamo(Ramo.BLINDADOS);
    }

    public int tetoDeDefesas() {
        return DEFESAS[nivel] + maisDoRamo(Ramo.ARTILHARIA);
    }

    // ---------------------------------------------------------------- pesquisa

    public static final int CUSTO_SUCATA = 30, CUSTO_FICHAS = 15, PAGA = 12, PAGOS_POR_DIA = 2;

    /** Tem este ramo e já chegou nesta era. */
    public boolean sabe(Ramo qual, int desde) {
        return ramo == qual && era >= desde;
    }

    private int maisDoRamo(Ramo qual) {
        return (sabe(qual, 2) ? 1 : 0) + (sabe(qual, 4) ? 1 : 0);
    }

    public String nomeDaEra() {
        return Ramo.ERAS[era];
    }

    /** O nível segura a era: acampamento não vira potência só com pesquisa. */
    public int eraMaxima() {
        return Math.min(Ramo.ULTIMA, nivel);
    }

    /** Uma linha para os menus. */
    public String situacaoDaPesquisa() {
        if (ramo == null) return nomeDaEra() + ". Nenhum caminho escolhido";
        if (era >= Ramo.ULTIMA) return nomeDaEra() + ". " + ramo.nome + ", tudo descoberto";
        return nomeDaEra() + ". " + ramo.nome + ": " + pesquisa * 100 / Ramo.pede(era) + "% para " + ramo.descoberta(era + 1) + (atraso > 0 ? " (parada por " + atraso + (atraso == 1 ? " dia)" : " dias)") : "")
                + (era >= eraMaxima() ? ". Só passa quando o reino for " + NIVEIS[nivel + 1] : "");
    }

    /** Quanto a pesquisa anda sozinha num dia. */
    public int ritmo() {
        return deJogador() && novo() ? 1 + nivel : 7 + nivel;
    }

    /** O que impede o dono de investir hoje. Nulo quando dá. */
    public String recusaPesquisa(long hoje) {
        if (ramo == null) return "Escolha primeiro um caminho";
        if (era >= Ramo.ULTIMA) return "Não há mais o que descobrir";
        if (pesquisa >= Ramo.pede(era) && era >= eraMaxima()) return "O reino precisa ser " + NIVEIS[nivel + 1];
        if (atraso > 0) return "A oficina ainda conserta o que foi sabotado";
        if (diaPago == hoje && pagos >= PAGOS_POR_DIA) return "Por hoje a oficina não rende mais";
        return sucata < CUSTO_SUCATA || fichas < CUSTO_FICHAS ? "Custa " + CUSTO_SUCATA + " de sucata e " + CUSTO_FICHAS + " fichas. O cofre não tem" : null;
    }

    public boolean investir(long hoje) {
        if (recusaPesquisa(hoje) != null) return false;
        sucata -= CUSTO_SUCATA;
        fichas -= CUSTO_FICHAS;
        pagos = diaPago == hoje ? pagos + 1 : 1;
        diaPago = hoje;
        pesquisa += PAGA;
        return true;
    }

    /** Passa de era se já juntou o bastante. O que sobra fica para a próxima. */
    public boolean avancar() {
        if (ramo == null || era >= eraMaxima()) {
            if (era < Ramo.ULTIMA) pesquisa = Math.min(pesquisa, Ramo.pede(era));
            return false;
        }
        if (pesquisa < Ramo.pede(era)) return false;
        pesquisa -= Ramo.pede(era);
        era++;
        if (era >= Ramo.ULTIMA) pesquisa = 0;
        return true;
    }

    /** Treino da guarda e da tropa, com o que a era ensinou. */
    public int treino(int base) {
        return Math.min(10, base + era + soma(Predio.QUARTEL));
    }

    /** Já põe blindado na estrada? */
    public boolean blindado() {
        return nivel >= 4 && era >= 1 || sabe(Ramo.BLINDADOS, 2);
    }

    /** Gente de fora que marcha junto sem gastar o arsenal. */
    public int mercenarios() {
        return ramo == Ramo.MERCENARIOS && era >= 2 ? era - 1 : 0;
    }

    /** Dias entre verem a tropa na estrada e ela chegar. */
    public int aviso() {
        return sabe(Ramo.EMBOSCADA, 3) ? 1 : Mundo.DIAS_DE_AVISO;
    }

    /** Quanto a era multiplica a força em combate. */
    public double doutrina() {
        return 1 + 0.08 * era;
    }

    /** Quantos marcham num ataque. Reino fundado por jogador manda milícia conforme o nível; os aliados dele vão por fora. */
    public int tropa() {
        return novo() && deJogador() ? nivel < 2 ? 0 : nivel * 3 - 1 : Math.min(12, 2 + forca / 3);
    }

    public int comidaDaMarcha() {
        return tropa() * 4;
    }

    /** Carros que é preciso ter para romper a muralha deste reino. */
    public int carrosParaRomper() {
        return brecha ? 0 : 1 + muralha;
    }

    /** O material da muralha de pé: -1 nenhuma, 0 madeira, 1 sucata, 2 metal. Em reino fundado a conta começa do zero, sem muro. */
    public int grau() {
        return novo() ? muralha - 1 : muralhaPronta;
    }

    /** A melhor carga que este reino fabrica: abre muralha até este grau. */
    public int carga() {
        return Math.min(2, nivel - 2);
    }

    /** Ninguém toma um reino maior que o seu. */
    public int nivelParaTomar() {
        return Math.max(2, nivel);
    }

    /** O que este reino ainda precisa juntar para marchar contra o alvo. Vazio quando está pronto. */
    public String faltaParaAtacar(Reino alvo) {
        java.util.List<String> l = new java.util.ArrayList<>();
        if (nivel < alvo.nivelParaTomar()) l.add("ser " + NIVEIS[alvo.nivelParaTomar()]);
        int t = tropa();
        if (armaduras < t) l.add(t - armaduras + (t - armaduras == 1 ? " armadura" : " armaduras"));
        if (armas < t) l.add(t - armas + (t - armas == 1 ? " arma pesada" : " armas pesadas"));
        int c = alvo.carrosParaRomper() - carros;
        if (c > 0) l.add(c + (c == 1 ? " carro de guerra" : " carros de guerra"));
        if (comida < comidaDaMarcha()) l.add(comidaDaMarcha() - comida + " de comida");
        return String.join(", ", l);
    }

    /** O que um olheiro conta. */
    public String relatorio() {
        return forca + " soldados, " + armaduras + " de armadura e " + armas + " com arma pesada. " + carros + (carros == 1 ? " carro" : " carros") + ", " + defesas + (defesas == 1 ? " canhão" : " canhões") + " e muralha de "
                + nomeDaMuralha() + (brecha ? ", com uma brecha aberta" : "") + ". " + situacaoDaPesquisa();
    }

    public String nomeDaMuralha() {
        int g = novo() ? muralha - 1 : muralha;
        return g < 0 ? "nada" : g == 0 ? "madeira" : g == 1 ? "sucata" : "metal";
    }

    /** Peças de armadura achadas por aí. Quatro vestem um soldado. Devolve quantas couberam. */
    public int guardarPecas(int q) {
        q = Math.max(0, Math.min(q, (teto() - armaduras) * 4 - pecas));
        pecas += q;
        armaduras += pecas / 4;
        pecas %= 4;
        return q;
    }

    /** Nulo quando dá para fazer; senão, o que impede. */
    public String recusaEncomenda(Encomenda e) {
        int tem = switch (e) { case ARMADURAS -> armaduras; case ARMAS -> armas; case CARRO -> carros; case DEFESA -> defesas; };
        int cabe = switch (e) { case ARMADURAS, ARMAS -> teto(); case CARRO -> tetoDeCarros(); case DEFESA -> tetoDeDefesas(); };
        if (tem >= cabe) return nivel >= NIVEL_MAXIMO ? "Não cabe mais nada no arsenal" : cabe == 0 ? "Só a partir de " + NIVEIS[nivel + 1] : NIVEIS[nivel] + " só comporta " + cabe + ". Suba o reino de nível";
        if (sucata < e.sucata || fichas < e.fichas) return "Custa " + e.sucata + " de sucata" + (e.fichas > 0 ? " e " + e.fichas + " fichas" : "") + ". O cofre não tem";
        return null;
    }

    /** Devolve false, sem gastar nada, se não der. */
    public boolean encomendar(Encomenda e) {
        if (recusaEncomenda(e) != null) return false;
        sucata -= e.sucata;
        fichas -= e.fichas;
        switch (e) {
            case ARMADURAS -> armaduras = Math.min(teto(), armaduras + e.quantos);
            case ARMAS -> armas = Math.min(teto(), armas + e.quantos);
            case CARRO -> carros++;
            case DEFESA -> defesas++;
        }
        return true;
    }

    /** Um soldado equipado morreu, e o que ele vestia ficou no chão. */
    public void perderEquipamento() {
        armaduras = Math.max(0, armaduras - 1);
        armas = Math.max(0, armas - 1);
    }

    /** Quanto o equipamento multiplica a força da tropa: de 1 (trapos) a 1,5 (todo mundo armado e vestido). */
    public double equipado() {
        double n = Math.max(1, forca);
        return 1 + 0.25 * Math.min(1, armaduras / n) + 0.25 * Math.min(1, armas / n);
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

    public static String nomeDoNivel(int n) {
        return NIVEIS[n];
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
