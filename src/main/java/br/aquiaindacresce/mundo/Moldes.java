package br.aquiaindacresce.mundo;

import static br.aquiaindacresce.mundo.Bloco.*;

/** Peças prontas da ilha: casas com mobília, veículos, tendas, torres. Todas usam {@link Pincel}, com a frente para o sul. */
final class Moldes {
    private Moldes() {}

    // ---------------------------------------------------------------- mobília

    static void quarto(Pincel q, int x, int z, int s) {
        boolean l = (s & 1) == 0;
        q.b(x, 1, z, CAMA_CAB_N);
        q.b(x, 1, z + 1, CAMA_PE_N);
        q.b(x + (l ? 1 : -1), 1, z, (s & 2) == 0 ? ESTANTE : BARRIL);
        if ((s & 4) == 0) q.b(x + (l ? 1 : -1), 2, z, VASO);
    }

    static void cozinha(Pincel q, int x, int z, int n) {
        for (int i = 0; i < n; i++) q.b(x + i, 1, z, i == 0 ? QUARTZO : i == 1 ? FORNALHA : i == 2 ? CALDEIRAO : LAJE);
        q.b(x, 2, z, QUARTZO);
    }

    static void mesa(Pincel q, int x, int z) {
        q.b(x, 1, z, CERCA);
        q.b(x, 2, z, TAPETE);
        q.b(x - 1, 1, z, DEGRAU_O);
        q.b(x + 1, 1, z, DEGRAU_L);
    }

    static void sofa(Pincel q, int x, int z) {
        for (int i = 0; i < 3; i++) q.b(x + i, 1, z, DEGRAU_N);
        q.b(x + 1, 1, z + 3, CONCRETO_PRETO);
        q.b(x + 1, 2, z + 3, CONCRETO_PRETO);
    }

    // ---------------------------------------------------------------- casas

    /** Casa de família: planta em L, cômodos, um ou dois andares, varanda, chaminé e garagem. Cada sorteio dá uma casa diferente. */
    static void casa(Pincel q, Zona zona, double ruina, String saque) {
        int s = q.sal;
        int mx = 4 + (s & 1) + (s >> 1 & 1), mz = 4 + (s >> 2 & 1), andares = (s >> 3 & 3) == 0 ? 2 : 1;
        boolean ala = (s >> 5 & 1) == 0, varanda = (s >> 6 & 1) == 0, garagem = !ala && (s >> 7 & 1) == 0, plano = (s >> 8 & 3) == 0, queimada = (s >> 10 & 7) == 0 && ruina > 0.15;
        Bloco parede = queimada ? CONCRETO_PRETO : switch (zona) {
            case A -> new Bloco[] {TABUA_CARVALHO, TIJOLO, BRANCO, CARRO_AMARELO}[s >> 13 & 3];
            case B -> new Bloco[] {TABUA, PEDREGULHO, TRONCO_X, VERDE}[s >> 13 & 3];
            case C, D -> new Bloco[] {TIJOLO, CONCRETO, CARRO_AZUL, TIJOLO_PEDRA}[s >> 13 & 3];
            default -> new Bloco[] {CONCRETO, TIJOLO_PEDRA, SUCATA, TIJOLO}[s >> 13 & 3];
        };
        Bloco telha = queimada ? CONCRETO_PRETO : new Bloco[] {TABUA, CARRO_VERMELHO, CHAPA, LA_CINZA}[s >> 15 & 3], quina = zona == Zona.A || zona == Zona.B ? TRONCO_CARVALHO : CONCRETO;
        int alt = 4 * andares, frente = mz + (varanda ? 3 : 0);
        int ax = mx + 6;
        q.base(-mx, -mz, ala ? ax : garagem ? ax : mx, mz, alt + 9, TABUA);
        if (varanda) q.base(-mx, mz + 1, mx, frente, alt + 4, LAJE);
        corpo(q, -mx, -mz, mx, mz, alt, parede, quina);
        if (ala) corpo(q, mx, -mz, ax, 0, 4, parede, quina);
        if (garagem) {
            corpo(q, mx, -mz, ax, mz - 1, 4, parede, quina);
            q.caixa(mx + 2, 1, mz - 1, ax - 1, 3, mz - 1, AR);
            carro(q.em(mx + 3, 1, 0, 1), s >> 4);
        }
        // Piso de cima, com escada, e paredes de dentro.
        if (andares == 2) {
            q.caixa(-mx + 1, 4, -mz + 1, mx - 1, 4, mz - 1, TABUA);
            q.caixa(mx - 1, 1, mz - 1, mx - 1, 4, mz - 1, ESCADA_O);
            q.caixa(-1, 5, -mz + 1, -1, 7, mz - 1, parede);
            q.caixa(-1, 5, 0, -1, 6, 0, AR);
            quarto(q.em(0, 4, 0, 0), -mx + 1, -mz + 1, s >> 2);
            quarto(q.em(0, 4, 0, 0), 1, -mz + 1, s >> 5);
        }
        q.caixa(0, 1, -mz + 1, 0, 3, 0, parede);
        q.caixa(0, 1, -1, 0, 2, -1, AR);
        quarto(q, -mx + 1, -mz + 1, s);
        cozinha(q, 1, -mz + 1, Math.min(4, mx - 1));
        if (mz > 3) sofa(q, -mx + 1, mz - 4 < 1 ? 1 : mz - 4);
        mesa(q, mx - 2, 1);
        if (ala) {
            q.b(mx, 1, -mz + 2, AR);
            q.b(mx, 2, -mz + 2, AR);
            quarto(q, ax - 2, -mz + 1, s >> 7);
        }
        q.caixa(0, 1, mz, 0, 2, mz, AR);
        // Telhado.
        if (plano) {
            q.caixa(-mx, alt + 1, -mz, mx, alt + 1, mz, telha);
            q.paredes(-mx, alt + 2, -mz, mx, alt + 2, mz, LAJE);
        } else duasAguas(q, -mx - 1, -mz - 1, mx + 1, mz + 1, alt + 1, telha, parede);
        if (ala || garagem) q.caixa(mx + 1, 5, -mz - (ala ? 1 : 0), ax + 1, 5, ala ? 1 : mz, telha);
        if (varanda) {
            for (int x : new int[] {-mx, 0 - 2, 2, mx}) q.caixa(x, 1, frente, x, 3, frente, quina);
            q.caixa(-mx, 4, mz + 1, mx, 4, frente, telha);
            q.b(-mx + 1, 1, mz + 1, DEGRAU_N);
        }
        if ((s >> 17 & 1) == 0) q.caixa(-mx - 1, 1, 0, -mx - 1, alt + 6, 0, TIJOLO);
        if (saque != null && (s >> 18 & 3) != 0) q.bau(-mx + 1, 1, mz - 1, saque);
        if (saque != null && andares == 2) q.bau(mx - 2, 5, mz - 1, saque);
        int fim = ala || garagem ? ax + 1 : mx + 1;
        if (ruina > 0) {
            q.bombardear(-mx, -mz, fim, mz, alt + 4, (int) Math.round(ruina * 5), 3.4);
            q.envelhecer(-mx - 1, -mz - 1, fim, frente + 1, alt + 8, ruina * 0.22);
        }
        if (ruina > 0.2) for (int i = 0; i < 3; i++) q.seVazio(-mx + 1 + i * 2, 3, mz - 1 - i, TEIA);
    }

    private static void corpo(Pincel q, int xa, int za, int xb, int zb, int alt, Bloco parede, Bloco quina) {
        q.paredes(xa, 1, za, xb, alt, zb, parede);
        for (int x : new int[] {xa, xb}) for (int z : new int[] {za, zb}) q.caixa(x, 1, z, x, alt, z, quina);
        for (int a = 0; a < alt; a += 4) {
            for (int x = xa + 2; x < xb - 1; x += 3) for (int z : new int[] {za, zb}) q.caixa(x, a + 2, z, x + ((q.sal >> 4 & 1) == 0 ? 1 : 0), a + 3, z, q.acaso(x, a, z, 210) < 0.45 ? VIDRO : AR);
            for (int z = za + 2; z < zb - 1; z += 4) for (int x : new int[] {xa, xb}) q.caixa(x, a + 2, z, x, a + 3, z, q.acaso(x, a, z, 211) < 0.45 ? VIDRO : AR);
        }
    }

    private static void duasAguas(Pincel q, int xa, int za, int xb, int zb, int y, Bloco telha, Bloco empena) {
        boolean emX = xb - xa > zb - za;
        for (int x = xa; x <= xb; x++) for (int z = za; z <= zb; z++) {
            int k = emX ? Math.min(z - za, zb - z) : Math.min(x - xa, xb - x);
            q.b(x, y + k, z, telha);
            if (emX ? x == xa + 1 || x == xb - 1 : z == za + 1 || z == zb - 1) for (int h = 0; h < k; h++) q.b(x, y + h, z, empena);
        }
    }

    /** Cabana redonda de caçador, com telhado de palha em cone. */
    static void oca(Pincel q, int r, Bloco parede, Bloco telha) {
        q.base(-r, -r, r, r, r * 2 + 5, TERRA_SECA);
        q.disco(0, 0, 0, r, TABUA);
        q.tubo(0, 1, 3, 0, r, 1, parede);
        for (int k = 0; k <= r + 1; k++) q.anel(0, 4 + k, 0, r + 1 - k, 1.5, telha);
        q.b(0, 5 + r, 0, CERCA);
        q.caixa(-1, 1, r - 1, 1, 2, r, AR);
        q.b(-r + 1, 2, 0, AR);
        q.b(r - 1, 2, 0, AR);
        q.b(0, 1, 0, BRASEIRO);
        quarto(q, -1, -r + 2, q.sal);
    }

    /** Alojamento em meio cilindro de chapa. */
    static void galpaoCurvo(Pincel q, int r, int comp, Bloco lata, boolean aberto) {
        q.base(-r, -comp, r, comp, r + 2, CONCRETO);
        for (int z = -comp; z <= comp; z++) for (int x = -r; x <= r; x++) {
            int h = (int) Math.round(Math.sqrt(Math.max(0, r * r - x * x)));
            boolean ponta = z == -comp || z == comp && !aberto;
            int de = ponta ? 1 : Math.max(1, Math.abs(x) == r ? 1 : (int) Math.round(Math.sqrt(Math.max(0, r * r - (Math.abs(x) + 1) * (Math.abs(x) + 1)))));
            for (int y = de; y <= Math.max(1, h); y++) q.b(x, y, z, ponta ? CONCRETO : z % 4 == 0 ? FERRO_BLOCO : lata);
        }
        if (!aberto) q.caixa(-1, 1, comp, 1, 3, comp, AR);
        q.b(0, r - 1, 0, LUZ);
    }

    static void beliches(Pincel q, int r, int comp) {
        for (int z = -comp + 2; z < comp - 2; z += 3) for (int l : new int[] {-1, 1}) {
            q.b(l * (r - 2), 1, z, CAMA_CAB_N);
            q.b(l * (r - 2), 1, z + 1, CAMA_PE_N);
        }
    }

    static void conteiner(Pincel q, int alt, Bloco cor, boolean aberto) {
        q.caixa(-1, alt, -3, 1, alt + 2, 3, AR);
        for (int z = -3; z <= 3; z++) for (int x = -1; x <= 1; x++) for (int y = 0; y <= 2; y++) {
            boolean casca = Math.abs(x) == 1 || y != 1 || z == -3 || z == 3 && !aberto;
            if (casca) q.b(x, alt + y, z, Math.floorMod(z, 3) == 0 && q.acaso(x, y, z, 212) < 0.5 ? CHAPA : cor);
        }
        if (aberto) q.b(0, alt + 1, 3, AR);
    }

    static void tenda(Pincel q, Bloco pano) {
        for (int z = -3; z <= 3; z++) for (int x = -3; x <= 3; x++) {
            int c = 3 - Math.abs(x);
            q.b(x, c + 1, z, pano);
            for (int y = 1; y <= c; y++) q.b(x, y, z, z == -3 ? pano : AR);
            q.b(x, 0, z, TERRA_SECA);
        }
        q.b(0, 3, 0, TOCHA);
        quarto(q, -1, -2, q.sal);
    }

    /** Barraca grande de hospital de campanha. */
    static void enfermaria(Pincel q) {
        q.base(-5, -8, 5, 8, 7, CONCRETO);
        for (int z = -8; z <= 8; z++) for (int x = -5; x <= 5; x++) {
            int c = 3 + (5 - Math.abs(x)) / 2;
            boolean cruz = Math.abs(x) <= 2 && Math.abs(z) <= 2 && (x == 0 || z == 0);
            q.b(x, c, z, cruz ? LA_VERMELHA : LA_BRANCA);
            if (Math.abs(x) == 5) q.caixa(x, 1, z, x, 2, z, LA_BRANCA);
            if (z == -8) q.caixa(x, 1, z, x, c, z, LA_BRANCA);
        }
        for (int z = -6; z <= 4; z += 3) for (int l : new int[] {-3, 3}) {
            q.b(l, 1, z, CAMA_CAB_N);
            q.b(l, 1, z + 1, CAMA_PE_N);
            q.b(l + (l > 0 ? 1 : -1), 1, z, CALDEIRAO);
        }
        q.b(0, 4, 0, LUZ);
        q.bau(0, 1, -7, "hospital");
        q.envelhecer(-5, -8, 5, 8, 7, 0.1);
    }

    // ---------------------------------------------------------------- veículos

    static void carro(Pincel q, int s) {
        Bloco lata = new Bloco[] {CARRO_VERMELHO, CARRO_AZUL, CARRO_AMARELO, CHAPA, BRANCO, CONCRETO_PRETO}[Math.floorMod(s, 6)];
        for (int t = -3; t <= 3; t++) for (int l = -1; l <= 1; l++) {
            boolean roda = Math.abs(t) == 2 && l != 0;
            q.b(t, 0, l, roda ? CONCRETO_PRETO : q.acaso(t, 0, l, 213) < 0.2 ? SUCATA : lata);
            if (t >= -2 && t <= 1) {
                q.b(t, 1, l, t == -2 || t == 1 || l != 0 ? q.acaso(t, 1, l, 214) < 0.5 ? VIDRO : AR : AR);
                if (t == -1 || t == 0) q.b(t, 2, l, lata);
            }
        }
    }

    static void onibus(Pincel q, Bloco lata) {
        for (int t = -6; t <= 6; t++) for (int l = -1; l <= 2; l++) for (int y = 0; y <= 3; y++) {
            boolean lado = l == -1 || l == 2 || Math.abs(t) == 6;
            boolean janela = y == 2 && lado && Math.floorMod(t, 3) != 0;
            Bloco b = y == 0 ? (Math.abs(t) == 4 && (l == -1 || l == 2) ? CONCRETO_PRETO : lata) : y == 3 ? lata : !lado ? AR : janela ? q.acaso(t, y, l, 215) < 0.4 ? VIDRO : AR : lata;
            q.b(t, y, l, b);
        }
        for (int t = -4; t <= 3; t += 2) q.b(t, 1, 0, DEGRAU_L);
        q.caixa(5, 1, 2, 5, 2, 2, AR);
        q.envelhecer(-6, -1, 6, 2, 3, 0.08);
    }

    static void caminhao(Pincel q, Bloco lata, boolean bau) {
        for (int t = -6; t <= 6; t++) for (int l = -1; l <= 1; l++) {
            q.b(t, 0, l, (t == -5 || t == -4 || t == 1 || t == 4) && l != 0 ? CONCRETO_PRETO : SUCATA);
            if (t >= 3 && t <= 5) for (int y = 1; y <= 3; y++) q.b(t, y, l, y == 3 || t == 3 ? lata : y == 2 && (l != 0 || t == 5) ? VIDRO : t == 4 && l == 0 ? AR : lata);
            if (t <= 1) for (int y = 1; y <= 4; y++) q.b(t, y, l, y == 4 || y == 1 || l != 0 || t == -6 && !bau ? (y == 4 || y == 1 || l != 0 ? CHAPA : AR) : AR);
        }
        if (bau) q.bau(-2, 2, 0, "militar");
        q.envelhecer(-6, -1, 6, 1, 4, 0.1);
    }

    static void tanque(Pincel q) {
        for (int t = -4; t <= 4; t++) for (int l = -2; l <= 2; l++) {
            boolean esteira = Math.abs(l) == 2;
            q.b(t, 0, l, esteira ? CONCRETO_PRETO : SUCATA);
            q.b(t, 1, l, esteira ? t % 2 == 0 ? CONCRETO_PRETO : SUCATA : VERDE);
            if (Math.abs(t) < 3 && Math.abs(l) < 2) q.b(t, 2, l, VERDE);
            if (t > -2 && t < 2 && Math.abs(l) < 2) q.b(t, 3, l, t == 0 && l == 0 ? ALCAPAO : VERDE);
        }
        for (int t = 3; t <= 7; t++) q.b(t, 3, 0, t == 7 ? CONCRETO_PRETO : FERRO_BLOCO);
        q.impacto(-3, 2, 1, 2);
    }

    static void helicoptero(Pincel q) {
        for (int t = -3; t <= 3; t++) for (int l = -2; l <= 2; l++) for (int y = 1; y <= 4; y++) {
            double d = t * t / 12.0 + l * l / 4.4 + (y - 2.5) * (y - 2.5) / 3.2;
            if (d > 1.1) continue;
            q.b(t, y, l, d < 0.55 ? AR : t >= 2 && y >= 2 ? VIDRO : VERDE);
        }
        for (int t = 4; t <= 9; t++) q.b(-t, 3, 0, VERDE);
        q.caixa(-9, 3, 0, -9, 5, 0, VERDE);
        for (int t = -7; t <= 7; t++) {
            if (q.acaso(t, 5, 0, 216) > 0.15) q.b(t, 5, 0, FERRO_BLOCO);
            if (Math.abs(t) < 5 && t != 0) q.b(0, 5, t, FERRO_BLOCO);
        }
        for (int t = -3; t <= 3; t++) for (int l : new int[] {-2, 2}) q.b(t, 0, l, CONCRETO_PRETO);
        q.bau(0, 2, 0, "militar");
    }

    /** Avião de carga partido em dois, com rastro de terra revirada. */
    static void aviao(Pincel q) {
        for (int t = -26; t <= 22; t++) {
            if (t == 3 || t == 4 || t == 5) continue;
            double r = t > 16 ? 3.4 - (t - 16) * 0.45 : t < -14 ? 3.4 - (-14 - t) * 0.2 : 3.4;
            int torto = t > 5 ? 2 : 0;
            for (int l = -4; l <= 4; l++) for (int y = -1; y <= 7; y++) {
                double d = Math.hypot(l, y - 3);
                if (d > r + 0.4) continue;
                boolean casca = d > r - 0.9 || t == 22 || t == -26;
                boolean janela = casca && y == 4 && Math.floorMod(t, 3) == 0;
                q.b(t, y, l + torto, casca ? janela ? VIDRO : y == 2 ? VERMELHO : BRANCO : y <= 0 ? CHAPA : AR);
            }
        }
        for (int l = 4; l <= 17; l++) for (int t = -l / 3 - 3; t <= 3 - l / 3; t++) {
            q.b(t, 2, -l, l % 5 == 0 ? CHAPA : BRANCO);
            if (l < 12) q.b(t - 1, 2, l, l % 5 == 0 ? CHAPA : BRANCO);
        }
        for (int l : new int[] {-9, 9}) for (int t = -2; t <= 2; t++) q.anel(0, 1, 0, 0, 0, AR);
        q.caixa(-4, 0, -10, 0, 1, -9, SUCATA);
        q.caixa(-5, 0, 9, -1, 1, 10, SUCATA);
        for (int k = 0; k <= 7; k++) q.caixa(-26 + k / 2, 6 + k, 0, -22 + k / 3, 6 + k, 0, k > 4 ? VERMELHO : BRANCO);
        for (int l = -6; l <= 6; l++) q.b(-24, 6, l, BRANCO);
        for (int t = -12; t <= -2; t += 2) for (int l : new int[] {-2, 2}) q.b(t, 1, l, DEGRAU_L);
        q.bau(-14, 1, 0, "militar");
        q.bau(12, 1, 2, "nucleo");
        q.bau(-8, 1, 0, "ruina");
        q.bombardear(-20, -4, 14, 6, 6, 4, 2.6);
        for (int t = 23; t < 40; t++) for (int l = -3; l <= 3; l++) if (q.acaso(t, 0, l, 217) < 0.7) q.noChao(t, 0, l, q.acaso(t, 0, l, 218) < 0.5 ? TERRA_SECA : CINZA);
    }

    static void trator(Pincel q) {
        q.caixa(-2, 0, -1, 2, 0, 1, CONCRETO_PRETO);
        q.caixa(-2, 1, -1, -1, 1, 1, CONCRETO_PRETO);
        q.caixa(-1, 1, 0, 2, 1, 0, VERMELHO);
        q.b(-1, 2, 0, DEGRAU_L);
        q.b(1, 2, 0, CORRENTE);
    }

    static void barco(Pincel q, int comp, Bloco casco) {
        for (int t = -comp; t <= comp; t++) {
            int w = t > comp - 3 ? comp - t : 2;
            for (int l = -w; l <= w; l++) {
                q.b(t, 0, l, casco);
                q.b(t, 1, l, Math.abs(l) == w || t == -comp ? casco : AR);
            }
        }
        q.caixa(-comp + 1, 1, -1, -comp + 3, 3, 1, TABUA_CARVALHO);
        q.caixa(-comp + 2, 1, 0, -comp + 3, 2, 0, AR);
        q.b(-comp + 3, 2, 1, VIDRO);
        q.bombardear(-comp, -2, comp, 2, 1, 1, 1.8);
    }

    // ---------------------------------------------------------------- torres e máquinas

    static void torreDeRadio(Pincel q, int alt) {
        q.base(-3, -3, 3, 3, 4, CONCRETO);
        for (int y = 1; y <= alt; y++) {
            int r = Math.max(0, 2 - y * 2 / alt);
            Bloco b = y / 4 % 2 == 0 ? VERMELHO : BRANCO;
            for (int x : new int[] {-r, r}) for (int z : new int[] {-r, r}) q.b(x, y, z, r == 0 ? FERRO_BLOCO : b);
            if (y % 4 == 0) q.paredes(-r, y, -r, r, y, r, CHAPA);
            if (r > 0) {
                q.b(0, y, -r, CHAPA);
                q.b(0, y, -r + 1, ESCADA);
            }
        }
        q.caixa(-2, alt / 2, -2, 2, alt / 2, 2, CHAPA);
        q.b(0, alt / 2, -2 + 1, ESCADA);
        q.b(0, alt + 1, 0, PARA_RAIOS);
    }

    static void antena(Pincel q, int alt, double prato) {
        q.tubo(0, 1, alt, 0, 1.2, 1.2, CONCRETO);
        int m = (int) Math.ceil(prato);
        for (int x = -m; x <= m; x++) for (int z = -m; z <= m; z++) {
            double d = Math.hypot(x, z);
            if (d <= prato) q.b(x, alt + 1 + (int) Math.round(d * d / prato * 0.55 + z * 0.5 + prato * 0.45), z, d > prato - 1 ? FERRO_BLOCO : BRANCO);
        }
        q.caixa(0, alt + 2, 0, 0, alt + (int) prato + 2, 0, PARA_RAIOS);
    }

    static void torreDeAgua(Pincel q, int alt) {
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-2, 2}) for (int y = Math.min(0, q.chao(x, z)); y <= alt; y++) q.b(x, y, z, CHAPA);
        q.tubo(0, alt + 1, alt + 5, 0, 3.4, 1, SUCATA);
        q.disco(0, alt + 1, 0, 3, CHAPA);
        q.disco(0, alt + 3, 0, 2.2, AGUA);
        q.disco(0, alt + 2, 0, 2.2, AGUA);
        for (int k = 0; k < 4; k++) q.disco(0, alt + 6 + k, 0, 3.6 - k, CHAPA);
        q.caixa(0, 1, -2, 0, alt, -2, CHAPA);
        q.caixa(0, 1, -1, 0, alt, -1, ESCADA);
    }

    static void chamine(Pincel q, int alt, double r) {
        for (int y = 1; y <= alt; y++) q.anel(0, y, 0, r - y * 0.6 / alt * r * 0.5, 1.2, y % 9 == 0 ? CHAPA : y > alt - 3 ? CONCRETO_PRETO : TIJOLO);
        q.disco(0, 1, 0, r - 1, MAGMA);
    }

    static void silo(Pincel q, int alt) {
        q.base(-3, -3, 3, 3, alt + 4, CONCRETO);
        for (int y = 1; y <= alt; y++) q.anel(0, y, 0, 3, 1, y % 3 == 0 ? FERRO_BLOCO : CHAPA);
        for (int k = 0; k < 4; k++) q.disco(0, alt + 1 + k, 0, 3 - k, CHAPA);
        q.caixa(0, 1, 3, 0, 2, 3, AR);
        q.disco(0, 1, 0, 1, FENO);
        q.bombardear(-3, -3, 3, 3, alt, 1, 2.8);
    }

    static void guindaste(Pincel q, int alt, int braco) {
        for (int y = 1; y <= alt; y++) {
            for (int x : new int[] {-1, 1}) for (int z : new int[] {-1, 1}) q.b(x, y, z, CARRO_AMARELO);
            if (y % 3 == 0) q.paredes(-1, y, -1, 1, y, 1, CARRO_AMARELO);
        }
        q.caixa(-1, alt + 1, -1, 1, alt + 3, 1, VIDRO);
        q.caixa(-1, alt + 4, -1, 1, alt + 4, 1, CARRO_AMARELO);
        for (int t = -7; t <= braco; t++) {
            q.b(t, alt + 5, 0, CARRO_AMARELO);
            if (Math.floorMod(t, 2) == 0) q.b(t, alt + 6, 0, CARRO_AMARELO);
        }
        q.caixa(-8, alt + 4, -1, -6, alt + 5, 1, CONCRETO);
        for (int y = alt - 8; y <= alt + 4; y++) q.b(braco - 2, y, 0, CORRENTE);
        conteiner(q.em(braco - 2, alt - 11, 0, 0), 0, CARRO_AZUL, false);
    }

    static void gaiola(Pincel q) {
        q.caixa(-2, 0, -2, 2, 0, 2, CHAPA);
        q.caixa(-2, 1, -2, 2, 3, -2, GRADE_X);
        q.caixa(-2, 1, 2, 2, 3, 2, GRADE_X);
        q.caixa(-2, 1, -1, -2, 3, 1, GRADE_Z);
        q.caixa(2, 1, -1, 2, 3, 1, GRADE_Z);
        q.caixa(-2, 4, -2, 2, 4, 2, CHAPA);
        q.caixa(0, 1, 2, 0, 2, 2, AR);
        q.b(-1, 1, -1, CAVEIRA);
    }

    static void estufa(Pincel q, int mx, int mz) {
        q.base(-mx, -mz, mx, mz, 6, TERRA_ARADA);
        q.paredes(-mx, 1, -mz, mx, 3, mz, VIDRO_LIMPO);
        for (int x = -mx; x <= mx; x++) q.caixa(x, 4 + (mx - Math.abs(x)) / 2, -mz, x, 4 + (mx - Math.abs(x)) / 2, mz, x % 3 == 0 ? FERRO_BLOCO : VIDRO_LIMPO);
        for (int x = -mx + 1; x < mx; x++) for (int z = -mz + 1; z < mz; z++) if (x == 0) {
            q.b(x, 0, z, z % 4 == 0 ? LUZ : CASCALHO);
        } else if (Math.abs(x) == mx - 1) q.b(x, 0, z, AGUA);
        else q.b(x, 1, z, TRIGO);
        q.caixa(0, 1, mz, 0, 2, mz, AR);
    }

    static void torreDeVigia(Pincel q, int alt, Bloco pau, Bloco teto) {
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-2, 2}) for (int y = Math.min(0, q.chao(x, z)); y <= alt + 3; y++) q.b(x, y, z, pau);
        q.caixa(-3, alt, -3, 3, alt, 3, TABUA);
        q.paredes(-3, alt + 1, -3, 3, alt + 1, 3, CERCA);
        q.caixa(0, 1, -2, 0, alt, -2, pau);
        q.caixa(0, 1, -1, 0, alt, -1, ESCADA);
        for (int k = 0; k < 3; k++) q.caixa(-3 + k, alt + 4 + k, -3 + k, 3 - k, alt + 4 + k, 3 - k, teto);
        q.b(1, alt + 1, 1, TOCHA);
    }

    // ---------------------------------------------------------------- sinais de guerra

    /** Buraco de bomba no chão. */
    static void cratera(Pincel q, int r, boolean fogo) {
        for (int x = -r - 1; x <= r + 1; x++) for (int z = -r - 1; z <= r + 1; z++) {
            if (!q.tem(x, z)) continue;
            double d = Math.hypot(x, z) + q.acaso(x, 0, z, 220) * 0.8;
            int c = q.chao(x, z);
            if (d < r) {
                int f = (int) Math.round((1 - d * d / (r * r)) * r * 0.55);
                for (int y = c - f + 1; y <= c + 2; y++) q.b(x, y, z, AR);
                q.b(x, c - f, z, q.acaso(x, 1, z, 221) < 0.4 ? CINZA : q.acaso(x, 2, z, 221) < 0.5 ? TERRA_SECA : BASALTO);
            } else if (d < r + 1.2 && q.acaso(x, 3, z, 221) < 0.6) q.b(x, c + 1, z, TERRA_SECA);
        }
        if (fogo && q.tem(0, 0)) q.b(0, q.chao(0, 0) - (int) Math.round(r * 0.55) + 1, 0, BRASEIRO);
    }

    /** Vala com sacos dos dois lados, seguindo o terreno. */
    static void trincheira(Pincel q, int comp) {
        for (int t = -comp; t <= comp; t++) {
            int o = (int) Math.round(Math.sin(t * 0.35) * 2);
            for (int l = -2; l <= 2; l++) {
                int z = o + l;
                if (!q.tem(t, z)) continue;
                int c = q.chao(t, z);
                if (Math.abs(l) == 2) {
                    q.b(t, c + 1, z, SACO);
                    if (q.acaso(t, 1, z, 222) < 0.4) q.b(t, c + 2, z, SACO);
                } else {
                    for (int y = c - 1; y <= c + 2; y++) q.b(t, y, z, AR);
                    q.b(t, c - 2, z, Math.floorMod(t, 3) == 0 ? TABUA : TERRA_SECA);
                }
            }
        }
    }

    static void ossada(Pincel q) {
        q.noChao(0, 1, 0, CAVEIRA);
        if (q.sal % 3 == 0) q.noChao(1, 1, 0, OSSO);
    }

    static void poste(Pincel q, boolean caido) {
        if (!q.tem(0, 0) && !caido) return;
        if (caido) for (int t = 0; t < 8; t++) q.noChao(t, 1, 0, TRONCO_X);
        else {
            int c = q.chao(0, 0);
            for (int y = 1; y <= 8; y++) q.b(0, c + y, 0, TRONCO);
        }
        if (!caido) for (int l = -2; l <= 2; l++) q.b(0, q.chao(0, 0) + 7, l, TRONCO_Z);
    }

    static void placa(Pincel q, Bloco cor) {
        for (int x : new int[] {-4, 4}) for (int y = Math.min(1, q.chao(x, 0)); y <= 4; y++) q.b(x, y, 0, CHAPA);
        for (int x = -5; x <= 5; x++) for (int y = 5; y <= 9; y++) if (q.acaso(x, y, 0, 223) > 0.12) q.b(x, y, 0, y == 5 || y == 9 || Math.abs(x) == 5 ? CHAPA : (x + y * 2) % 5 == 0 ? CONCRETO_PRETO : cor);
    }

    static void fogueirinha(Pincel q) {
        q.noChao(0, 1, 0, BRASEIRO);
        for (int[] d : new int[][] {{2, 0}, {-2, 0}, {0, 2}}) q.noChao(d[0], 1, d[1], d[1] == 0 ? TRONCO_Z : TRONCO_X);
    }
}
