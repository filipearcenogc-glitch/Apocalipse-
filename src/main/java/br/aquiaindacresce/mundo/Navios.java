package br.aquiaindacresce.mundo;

import static br.aquiaindacresce.mundo.Bloco.*;

/** Cargueiros e barcos de guerra que encalharam e tombaram na costa, com o convés virado para a terra. */
final class Navios {
    private Navios() {}

    static final int METADE = 27;

    static void desenhar(Pincel q, int s) {
        boolean guerra = s % 3 == 0, partido = (s >> 3 & 1) == 0;
        double tomba = Math.toRadians(38 + (s >> 5 & 15) * 1.6), cos = Math.cos(tomba), sen = Math.sin(tomba);
        Bloco casco = guerra ? CONCRETO : new Bloco[] {CARRO_VERMELHO, CARRO_AZUL, CONCRETO_PRETO, VERDE}[s >> 9 & 3];
        for (int t = -METADE - 1; t <= METADE + 1; t++) for (int z = -16; z <= 24; z++) {
            if (!q.tem(t, z)) continue;
            for (int y = -13; y <= 26; y++) {
                // A popa partida afunda um pouco e abre um vão por onde se entra.
                double corte = t - 3 - Ruido.camadas(y, z, 5, 2, s & 255) * 3, desce = partido && corte > 0 ? 2.5 : 0;
                if (partido && Math.abs(corte) < 1.6) continue;
                double alto = (y + desce) * cos + z * sen, lado = -(y + desce) * sen + z * cos;
                Bloco b = parte(t, alto, lado, guerra, casco, s);
                if (b == null) continue;
                if (b == AR) {
                    if (y + q.y0() > Ilha.NIVEL_MAR) q.b(t, y, z, AR);
                    continue;
                }
                double velho = q.acaso(t, y, z, 340);
                if (velho < 0.06) continue;
                q.b(t, y, z, velho < 0.24 && b != VIDRO && b != ARAME ? velho < 0.15 ? SUCATA : CHAPA : b);
            }
        }
        // Rombos no convés, do lado da praia.
        q.impacto(-6, 3, 5, 3.4);
        q.impacto(12, 3, 5, 3.6);
        String carga = guerra ? "militar" : "navio";
        for (int[] c : new int[][] {{-9, 0}, {-3, 2}, {9, 1}, {16, 0}}) assentar(q, c[0], c[1], c == null || c[0] == -3 && !guerra ? "militar" : carga);
        // Carga espalhada pela areia.
        Bloco[] cores = {CARRO_VERMELHO, CARRO_AZUL, CARRO_AMARELO, VERDE, LARANJA, SUCATA};
        if (!guerra) for (int i = 0; i < 3; i++) {
            int x = -14 + i * 13 + (s >> i * 2 & 3), z = 19 + (s >> i + 7 & 3);
            Moldes.conteiner(q.em(x, q.chao(x, z), z, i & 1), 1, cores[(s >> i * 3 & 7) % 6], true);
        }
        for (int i = 0; i < 5; i++) Moldes.ossada(q.em(-16 + i * 8, 0, 16 + i % 3 * 3, i));
        q.bau(0, q.chao(0, 18) + 1, 18, carga);
    }

    /** O navio em pé: t da proa à popa, alto a partir da linha d'água, lado para bombordo. Nulo é fora dele. */
    private static Bloco parte(int t, double alto, double lado, boolean guerra, Bloco casco, int s) {
        double a = Math.abs(lado);
        if (alto <= 4.5) {
            if (alto < -7.5) return null;
            double afina = t > 10 ? 1 - Math.pow((t - 10) / 18.0, 2) : t < -20 ? 1 - Math.pow((-t - 20) / 14.0, 2) : 1;
            double larg = 7.4 * afina * Math.sqrt(Math.min(1, (alto + 8.2) / 6));
            if (a > larg || larg < 0.6) return null;
            if (alto > 3.5) return a > larg - 1.1 ? casco : null;
            if (a > larg - 1.25 || alto < -6.4 || alto > 2.5) return alto > 2.5 && a <= larg - 1.25 ? guerra ? CHAPA : TABUA : alto < -1 ? CARRO_VERMELHO : alto < 0 ? BRANCO : casco;
            if (Math.abs(alto + 2) < 0.5) return Math.floorMod(t, 9) < 2 ? AR : TABUA;
            return Math.floorMod(t, 11) == 0 && a > 1.2 ? CHAPA : AR;
        }
        if (guerra) {
            // Torre de comando em degraus, mastro de radar e dois canhões.
            double meia = 5 - Math.floor((alto - 4.5) / 3.5);
            if (alto < 15 && Math.abs(t + 5) <= meia + 2 && a <= meia - 0.6) {
                boolean borda = Math.abs(t + 5) > meia + 1 || a > meia - 1.7;
                return !borda ? AR : alto % 3.5 < 1 ? VIDRO : CONCRETO;
            }
            if (alto < 23 && t == -5 && a < 0.6 || Math.abs(alto - 19) < 0.5 && t == -5 && a < 4) return FERRO_BLOCO;
            for (int c : new int[] {10, -18}) {
                if (Math.hypot(t - c, lado) < 3.2 && alto < 7.5) return CHAPA;
                if (Math.abs(alto - 6.6) < 0.6 && Math.abs(a - 1) < 0.6 && t * Integer.signum(c) > Math.abs(c) && t * Integer.signum(c) < Math.abs(c) + 9) return CONCRETO_PRETO;
            }
            return null;
        }
        // Cargueiro: casa de comando atrás e pilhas de contêineres no convés.
        if (t >= -23 && t <= -15 && a <= 6 && alto < 15) {
            boolean borda = t == -23 || t == -15 || a > 5 || alto > 14;
            return !borda ? alto % 4 < 1 ? CONCRETO : AR : alto % 4 > 1.5 && alto % 4 < 2.8 && t % 2 != 0 ? VIDRO : BRANCO;
        }
        if (Math.hypot(t + 20, lado) < 2 && alto < 20) return alto > 17 ? CONCRETO_PRETO : VERMELHO;
        if (t >= -12 && t <= 15 && a < 5.9) {
            int k = Math.floorDiv(t + 12, 7), f = lado > 0 ? 1 : 0, n = (int) ((alto - 4.5) / 3);
            int h = Ruido.hash(k * 3 + f, n, s);
            if (Math.floorMod(t + 12, 7) == 6 || a < 0.5 || n > 2 || (h & 3) < n || n > 0 && (Ruido.hash(k * 3 + f, 0, s) & 3) == 0) return null;
            boolean borda = Math.floorMod(t + 12, 7) % 5 == 0 || a > 4.9 || a < 1.5 || (alto - 4.5) % 3 < 1 || (alto - 4.5) % 3 > 2;
            return borda ? new Bloco[] {CARRO_VERMELHO, CARRO_AZUL, CARRO_AMARELO, VERDE, LARANJA, BRANCO, SUCATA, CHAPA}[h >> 4 & 7] : AR;
        }
        return null;
    }

    /** Desce até achar apoio dentro do porão, para o baú não ficar no ar. */
    private static void assentar(Pincel q, int x, int z, String saque) {
        if (!q.tem(x, z)) return;
        for (int y = 5; y > -4; y--) if (q.ler(x, y, z) == AR && q.ler(x, y - 1, z) != AR && y + q.y0() > Ilha.NIVEL_MAR) {
            q.bau(x, y, z, saque);
            return;
        }
    }
}
