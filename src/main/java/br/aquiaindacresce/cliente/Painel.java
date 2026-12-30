package br.aquiaindacresce.cliente;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** A cara das telas do mod: chapa escura, rebites e fita laranja. */
final class Painel {
    private Painel() {}

    static final int LARANJA = 0xFFE08A2E, TEXTO = 0xFFE8DCC8, APAGADO = 0xFF9C8F7E, ESCURO = 0xFF14110F, VERMELHO = 0xFFD0483A;

    static void chapa(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF0A0807);
        g.fillGradient(x, y, x + w, y + h, 0xF22A2420, 0xF21B1715);
        g.fill(x, y, x + w, y + 1, 0xFF5E4C3C);
        g.fill(x, y, x + 1, y + h, 0xFF4A3C30);
        g.fill(x, y + h - 1, x + w, y + h, 0xFF0F0C0A);
        g.fill(x + w - 1, y, x + w, y + h, 0xFF0F0C0A);
        // Ferrugem e rebites.
        for (int i = 0; i < w * h / 260; i++) {
            int k = i * 7919 + w * 31, a = Math.floorMod(k * 131, w - 4) + 2, b = Math.floorMod(k * 57, h - 4) + 2;
            g.fill(a + x, b + y, a + x + 1 + (k & 3), b + y + 1, (k & 4) == 0 ? 0x307A4526 : 0x28000000);
        }
        for (int[] r : new int[][] {{4, 4}, {w - 6, 4}, {4, h - 6}, {w - 6, h - 6}}) {
            g.fill(x + r[0], y + r[1], x + r[0] + 2, y + r[1] + 2, 0xFF8A7460);
            g.fill(x + r[0] + 1, y + r[1] + 1, x + r[0] + 2, y + r[1] + 2, 0xFF3A3028);
        }
    }

    static void fita(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 2, LARANJA);
        for (int i = 0; i < w; i += 8) g.fill(x + i, y, Math.min(x + w, x + i + 4), y + 2, ESCURO);
    }

    static void botao(GuiGraphics g, int x, int y, int w, int h, boolean sobre) {
        g.fill(x, y, x + w, y + h, sobre ? 0xFF4B3826 : 0xFF2E2722);
        g.fill(x, y, x + w, y + 1, sobre ? 0xFF8A6840 : 0xFF463A30);
        g.fill(x, y + h - 1, x + w, y + h, 0xFF120F0D);
        g.fill(x, y, x + 3, y + h, sobre ? LARANJA : 0xFF7A4B22);
    }

    static String cortar(Font f, String s, int w) {
        return f.width(s) <= w ? s : f.plainSubstrByWidth(s, w - f.width("...")) + "...";
    }

    static boolean em(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    static void clique() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WOODEN_BUTTON_CLICK_ON, 0.8F));
    }
}
