package br.aquiaindacresce.poder;

import java.util.Random;

/** Um caçador que escolheu um jogador. Foge quando está perdendo, aprende com o que quase o matou e volta. */
public final class Rival {
    /** O que quase o matou, a marca que ficou, e como passam a chamá-lo. */
    public enum Marca {
        FOGO("o Queimado", "Lembra do fogo? Eu lembro toda noite."),
        EXPLOSAO("Braço de Ferro", "Você ficou com o meu braço. Este aqui bate mais forte."),
        BALA("Olho de Vidro", "Você errou por um dedo. Eu não vou errar."),
        LAMINA("Queixo de Lata", "Olha o que a sua lâmina fez com o meu rosto. Olha bem."),
        QUEDA("Perna de Pau", "Voltei mancando. Mas voltei."),
        BICHO("o Mordido", "Me deixou para os infectados. Nem eles me quiseram.");

        public final String apelido, lembranca;

        Marca(String apelido, String lembranca) {
            this.apelido = apelido;
            this.lembranca = lembranca;
        }
    }

    public static final int NIVEL_MAXIMO = 6, FUGAS = 3, FAMA = 20;

    public String nome;
    /** O mesmo rosto em toda volta. */
    public int rosto;
    public int nivel = 1;
    /** Um bit para cada {@link Marca}. */
    public int marcas;
    /** -1 enquanto ninguém o machucou. */
    public int ultima = -1;
    public int fugas, vitorias;
    /** O último encontro terminou com a presa no chão. */
    public boolean ganhouPorUltimo;
    /** Dia em que ele volta a caçar. */
    public long volta;
    /** De quem ele veio se vingar. Vazio para o primeiro. */
    public String irmao = "";

    public static Rival novo(Random a, long hoje, Rival antes) {
        Rival r = new Rival();
        r.nome = Mundo.nomeNovo(a);
        r.rosto = a.nextInt(1 << 20);
        r.volta = hoje + 1 + a.nextInt(2);
        if (antes != null) {
            // Quem vem vingar outro já sabe com quem está mexendo.
            r.irmao = antes.nome;
            r.nivel = 3;
            r.volta = hoje + 8 + a.nextInt(4);
        }
        return r;
    }

    public boolean tem(Marca m) {
        return (marcas & 1 << m.ordinal()) != 0;
    }

    public String apelido() {
        return ultima < 0 ? nome : nome + ", " + Marca.values()[ultima].apelido;
    }

    /** Da quarta vez não há mais para onde correr. */
    public boolean foge() {
        return fugas < FUGAS;
    }

    public void escapou(Marca m, long hoje, Random a) {
        fugas++;
        marcas |= 1 << m.ordinal();
        ultima = m.ordinal();
        nivel = Math.min(NIVEL_MAXIMO, nivel + 1);
        volta = hoje + 3 + a.nextInt(3);
    }

    public void venceu(long hoje, Random a) {
        vitorias++;
        nivel = Math.min(NIVEL_MAXIMO, nivel + 1);
        volta = hoje + 4 + a.nextInt(3);
    }

    /** O que já quase o matou machuca menos da próxima vez. */
    public double couro(Marca m) {
        return tem(m) ? 0.6 : 1;
    }

    public int bando() {
        return Math.min(4, nivel - 1);
    }

    /** A primeira frase de cada encontro. O que houve da última vez vem antes de tudo. */
    public String fala(String presa, String reino, boolean voltouDeVitoria) {
        if (voltouDeVitoria) return "De pé de novo, " + presa + "? Da outra vez foi fácil.";
        if (ultima >= 0) return Marca.values()[ultima].lembranca;
        if (!irmao.isEmpty()) return irmao + " era meu irmão. Agora é comigo.";
        if (!reino.isEmpty()) return "Rei de " + reino + "? Sangra igual a todo mundo.";
        return "Estão falando de você, " + presa + ". Vim ver se é verdade.";
    }

    String salvar(String uuid) {
        return String.join("\t", "rival", uuid, nome.replace('\t', ' '), "" + rosto, "" + nivel, "" + marcas, "" + ultima, "" + fugas, "" + vitorias, "" + volta, irmao.replace('\t', ' '), ganhouPorUltimo ? "1" : "0");
    }

    static Rival ler(String[] c) {
        Rival r = new Rival();
        r.nome = c[2];
        r.rosto = Integer.parseInt(c[3]);
        r.nivel = Integer.parseInt(c[4]);
        r.marcas = Integer.parseInt(c[5]);
        r.ultima = Integer.parseInt(c[6]);
        r.fugas = Integer.parseInt(c[7]);
        r.vitorias = Integer.parseInt(c[8]);
        r.volta = Long.parseLong(c[9]);
        r.irmao = c.length > 10 ? c[10] : "";
        r.ganhouPorUltimo = c.length > 11 && c[11].equals("1");
        return r;
    }
}
