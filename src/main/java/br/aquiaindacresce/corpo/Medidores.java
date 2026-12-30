package br.aquiaindacresce.corpo;

import br.aquiaindacresce.mundo.Zona;

/** Sede, calor e radiação de um sobrevivente. Conta em segundos e não depende do Minecraft, para poder ser testado fora do jogo. */
public final class Medidores {
    public static final float MAX_SEDE = 20, MAX_CALOR = 100, MAX_RADIACAO = 100;

    public float sede, calor, radiacao;
    /** Segundos acumulados para dano e cura; não precisam ser salvos. */
    private int relogioDano, relogioCura;

    /**
     * @param agasalho quantos graus de frio a roupa segura
     * @param filtro   parte da radiação que a máscara barra, de 0 a 1
     * @param fonte    radiação por segundo vinda da cratera ou de resíduos próximos
     */
    public record Ambiente(Zona zona, boolean noite, boolean molhado, boolean chuva, boolean abrigo, boolean fogo,
            boolean correndo, int agasalho, double filtro, double fonte) {}

    /** O que o corpo sofre neste segundo. */
    public record Efeito(float danoSede, float danoFrio, float danoRadiacao, float cura) {}

    public Medidores(float sede, float calor, float radiacao) {
        this.sede = limitar(sede, MAX_SEDE);
        this.calor = limitar(calor, MAX_CALOR);
        this.radiacao = limitar(radiacao, MAX_RADIACAO);
    }

    public static Medidores novo() {
        return new Medidores(MAX_SEDE, MAX_CALOR, 0);
    }

    private static float limitar(float v, float max) {
        return Math.max(0, Math.min(max, v));
    }

    /** Quanto frio faz, em graus de agasalho necessários para aguentar. */
    public static int frio(Ambiente a) {
        int f = switch (a.zona) {
            case A -> a.noite ? 2 : 0;
            case B, NUCLEO, MAR -> a.noite ? 3 : 0;
            case C, D -> a.noite ? 6 : 3;
        };
        if (a.molhado) f += 3;
        else if (a.chuva) f += 1;
        if (a.abrigo) f -= 1;
        return Math.max(0, f);
    }

    public Efeito segundo(Ambiente a, float comida, boolean emCombate) {
        double gasto = 1 / 75.0;
        if (a.correndo) gasto *= 2.2;
        if (a.zona == Zona.NUCLEO) gasto *= 1.5;
        sede = limitar((float) (sede - gasto), MAX_SEDE);

        int falta = Math.max(0, frio(a) - a.agasalho);
        double dc = a.fogo ? 4 : falta > 0 ? -0.12 * falta : 1;
        calor = limitar((float) (calor + dc), MAX_CALOR);

        double fonte = (a.zona == Zona.NUCLEO ? 0.15 : 0) + a.fonte;
        double dr = fonte > 0 ? fonte * (1 - a.filtro) : -0.02;
        radiacao = limitar((float) (radiacao + dr), MAX_RADIACAO);

        relogioDano++;
        float ds = sede <= 0 && relogioDano % 4 == 0 ? 1 : 0;
        float df = calor <= 0 && relogioDano % 2 == 0 ? 1 : 0;
        float dn = radiacao >= MAX_RADIACAO && relogioDano % 3 == 0 ? 1 : 0;

        // O corpo só se recupera alimentado, hidratado, aquecido e fora de luta. Perto do fogo é mais rápido.
        float cura = 0;
        if (!emCombate && comida >= 12 && sede >= 10 && calor >= 50 && radiacao < 50) {
            if (++relogioCura >= (a.fogo ? 3 : 9)) {
                relogioCura = 0;
                cura = 1;
            }
        } else relogioCura = 0;
        return new Efeito(ds, df, dn, cura);
    }

    public void beber(float v) {
        sede = limitar(sede + v, MAX_SEDE);
    }

    public void irradiar(float v) {
        radiacao = limitar(radiacao + v, MAX_RADIACAO);
    }

    /** Pontos de vida máxima perdidos: um coração a cada 25 de radiação. */
    public int vidaPerdida() {
        return (int) (radiacao / 25) * 2;
    }
}
