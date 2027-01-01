package br.aquiaindacresce.cliente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Lugares;
import br.aquiaindacresce.mundo.Zona;
import br.aquiaindacresce.rede.EstadoDoMapa;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A ilha inteira, com o que o jogador já encontrou. Arrastar move, a roda aproxima. */
public final class TelaDoMapa extends Screen {
    private static final ResourceLocation PAPEL = AquiAindaCresce.id("textures/gui/mapa.png");
    static final int X0 = -3100, Z0 = -2450, LARGURA = 6300, ALTURA = 4848, PW = 1024, PH = 788;
    private double cx, cz, zoom;
    private int ex, ey, ew, eh;
    private String dica;
    private double dicaD;

    TelaDoMapa() {
        super(Component.literal("Mapa da ilha"));
    }

    @Override
    protected void init() {
        ex = 10;
        ey = 24;
        ew = width - 20;
        eh = height - 46;
        double min = Math.min(ew / (double) LARGURA, eh / (double) ALTURA);
        if (zoom == 0) {
            zoom = min;
            cx = X0 + LARGURA / 2.0;
            cz = Z0 + ALTURA / 2.0;
        }
    }

    private double minimo() {
        return Math.min(ew / (double) LARGURA, eh / (double) ALTURA);
    }

    private int px(double wx) {
        return (int) Math.round(ex + ew / 2.0 + (wx - cx) * zoom);
    }

    private int pz(double wz) {
        return (int) Math.round(ey + eh / 2.0 + (wz - cz) * zoom);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float p) {
        g.fill(0, 0, width, height, 0xB0000000);
        Painel.chapa(g, ex - 4, ey - 20, ew + 8, eh + 40);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float parcial) {
        super.render(g, mx, my, parcial);
        g.drawString(font, title, ex + 2, ey - 13, Painel.LARANJA);
        g.fill(ex, ey, ex + ew, ey + eh, 0xFF232B22);
        g.enableScissor(ex, ey, ex + ew, ey + eh);
        g.pose().pushPose();
        g.pose().translate(ex + ew / 2.0 + (X0 - cx) * zoom, ey + eh / 2.0 + (Z0 - cz) * zoom, 0);
        float s = (float) (LARGURA * zoom / PW);
        g.pose().scale(s, s, 1);
        g.blit(PAPEL, 0, 0, 0, 0, PW, PH, 1024, 1024);
        g.pose().popPose();
        dica = null;
        dicaD = 64;
        boolean perto = zoom > 0.11;
        EstadoDoMapa e = EstadoDoMapa.atual;
        if (zoom < 0.2) for (Object[] z : new Object[][] {{Zona.A, 1900, 900}, {Zona.B, -1900, 1000}, {Zona.C, -1500, -1250}, {Zona.D, 1500, -1250}, {Zona.NUCLEO, 0, 420}})
            meio(g, ((Zona) z[0]).nome.toUpperCase(), px((int) z[1]), pz((int) z[2]), 0xFFC8B890);
        for (Ilha.Sitio c : Ilha.SITIOS) if (c.tipo() != Ilha.Tipo.REINO) {
            ponto(g, mx, my, c.x(), c.z(), 2, 0xFFB8AC98, c.nome());
            if (perto) meio(g, c.nome(), px(c.x()), pz(c.z()) + 5, 0xFFD8CCB8);
        }
        if (e != null) {
            for (int i : e.lugares()) {
                Lugares.Lugar l = Lugares.TODOS.get(i);
                boolean apagado = e.apagados().contains(i);
                ponto(g, mx, my, l.x(), l.z(), perto ? 2 : 1, l.tipo().bandido() ? apagado ? 0xFF6B4A44 : 0xFFE0402E : l.tipo().amigo() ? 0xFF7FD069 : 0xFFD9C9A4, l.nome() + (apagado ? " (vazio por enquanto)" : ""));
                if (zoom > 0.3) meio(g, l.nome(), px(l.x()), pz(l.z()) + 4, 0xFFE8DCC8);
            }
            for (Ilha.Fogueira f : Ilha.FOGUEIRAS) if (e.fogueiras().contains(f.id())) {
                int x = px(f.x()), y = pz(f.z());
                g.fill(x - 2, y - 1, x + 3, y + 3, 0xFFE0702A);
                g.fill(x - 1, y - 4, x + 2, y + 1, 0xFFFFB940);
                ponto(g, mx, my, f.x(), f.z(), 0, 0, "Fogueira: " + f.nome());
            }
            for (EstadoDoMapa.Reino r : e.reinos()) {
                int x = px(r.x()), y = pz(r.z()), cor = switch (r.relacao()) { case 2 -> 0xFFFFD24A; case 1 -> 0xFF6FD0E8; case -1 -> 0xFFE0402E; default -> 0xFFF0E6D2; };
                g.fill(x - 5, y - 4, x + 6, y + 5, 0xFF14110F);
                g.fill(x - 4, y, x + 5, y + 4, cor);
                for (int k = -4; k <= 4; k += 4) g.fill(x + k, y - 3, x + k + 1, y, cor);
                ponto(g, mx, my, r.x(), r.z(), 0, 0, r.nome() + ", de " + r.rei() + (r.relacao() == 2 ? " (seu)" : r.relacao() == 1 ? " (mesma bandeira)" : r.relacao() == -1 ? " (inimigo)" : ""));
                meio(g, r.nome(), x, y + 7, cor);
            }
            boolean pisca = System.currentTimeMillis() / 400 % 2 == 0;
            for (EstadoDoMapa.Ponto p : e.pontos()) {
                int x = px(p.x()), y = pz(p.z()), cor = p.tipo() == 1 ? 0xFFFF3B2A : 0xFFFFC83A;
                if (p.tipo() == 2) {
                    g.fill(x - 2, y - 2, x + 3, y + 3, 0xFF14110F);
                    g.fill(x - 1, y - 1, x + 2, y + 2, 0xFF6FC8E8);
                } else if (p.tipo() == 3) {
                    // Duas lâminas cruzadas.
                    for (int k = -5; k <= 5; k++) for (int l : new int[] {k, -k}) g.fill(x + k - 1, y + l - 1, x + k + 2, y + l + 2, 0xFF14110F);
                    for (int k = -5; k <= 5; k++) for (int l : new int[] {k, -k}) g.fill(x + k, y + l, x + k + 1, y + l + 1, pisca ? 0xFFFFE0A0 : 0xFFE0402E);
                    meio(g, "Batalha", x, y + 8, 0xFFFF8A5A);
                } else if (p.tipo() == 4) {
                    // Uma carroça: caixa, lona e duas rodas.
                    g.fill(x - 5, y - 4, x + 6, y + 3, 0xFF14110F);
                    g.fill(x - 4, y - 3, x + 5, y, 0xFFE8D6A8);
                    g.fill(x - 4, y, x + 5, y + 1, 0xFF8A5A30);
                    g.fill(x - 3, y + 1, x - 1, y + 3, 0xFFFFC83A);
                    g.fill(x + 2, y + 1, x + 4, y + 3, 0xFFFFC83A);
                } else if (p.tipo() == 5) {
                    // A cara dele, com os olhos acesos.
                    g.fill(x - 7, y - 7, x + 8, y + 8, pisca ? 0xFF9BE03A : 0xFF14110F);
                    g.fill(x - 6, y - 6, x + 7, y + 7, 0xFF4A3A34);
                    g.fill(x - 4, y - 3, x - 1, y, 0xFFB8FF4A);
                    g.fill(x + 2, y - 3, x + 5, y, 0xFFB8FF4A);
                    g.fill(x - 4, y + 3, x + 5, y + 5, 0xFF14110F);
                    meio(g, "Colosso", x, y + 10, 0xFFB8FF4A);
                } else if (pisca || p.tipo() == 0) {
                    g.fill(x - 1, y - 9, x + 2, y - 3, 0xFF14110F);
                    g.fill(x, y - 8, x + 1, y - 4, cor);
                    g.fill(x - 1, y - 2, x + 2, y + 1, cor);
                    g.renderOutline(x - 5, y - 11, 11, 14, cor);
                }
                ponto(g, mx, my, p.x(), p.z(), 0, 0, p.texto());
            }
        }
        if (minecraft.player != null) {
            g.pose().pushPose();
            g.pose().translate(px(minecraft.player.getX()), pz(minecraft.player.getZ()), 5);
            g.pose().mulPose(Axis.ZP.rotationDegrees(minecraft.player.getYRot() + 180));
            for (int i = 0; i < 6; i++) g.fill(-i / 2 - 1, i - 4, i / 2 + 2, i - 3, 0xFF14110F);
            for (int i = 0; i < 5; i++) g.fill(-i / 2, i - 3, i / 2 + 1, i - 2, 0xFFFFFFFF);
            g.pose().popPose();
        }
        g.disableScissor();
        String onde = minecraft.player == null ? "" : "Você: " + minecraft.player.getBlockX() + ", " + minecraft.player.getBlockZ();
        g.drawString(font, onde, ex + ew - font.width(onde) - 2, ey - 13, Painel.APAGADO);
        int lx = ex + 2, ly = ey + eh + 6;
        for (Object[] o : new Object[][] {{0xFF7FD069, "Acampamento"}, {0xFFE0402E, "Bandidos"}, {0xFFD9C9A4, "Ruína"}, {0xFFFFB940, "Fogueira"}, {0xFFF0E6D2, "Reino"}, {0xFF6FC8E8, "Serviço"}, {0xFFFFC83A, "Missão"}, {0xFFFF3B2A, "Socorro"}, {0xFFE8D6A8, "Caravana"}, {0xFFB8FF4A, "Colosso"}}) {
            if (lx + font.width((String) o[1]) + 12 > ex + ew) break;
            g.fill(lx, ly + 1, lx + 5, ly + 6, (int) o[0]);
            g.drawString(font, (String) o[1], lx + 8, ly, Painel.APAGADO);
            lx += font.width((String) o[1]) + 16;
        }
        String ajuda = "Roda: zoom. Arraste: mover";
        if (lx + font.width(ajuda) < ex + ew) g.drawString(font, ajuda, ex + ew - font.width(ajuda) - 2, ly, 0xFF6F6458);
        if (dica != null) g.renderTooltip(font, List.of(Component.literal(dica)), java.util.Optional.empty(), mx, my);
    }

    private void ponto(GuiGraphics g, int mx, int my, double wx, double wz, int r, int cor, String nome) {
        int x = px(wx), y = pz(wz);
        if (r > 0) {
            g.fill(x - r - 1, y - r - 1, x + r + 2, y + r + 2, 0xC014110F);
            g.fill(x - r, y - r, x + r + 1, y + r + 1, cor);
        }
        double d = (mx - x) * (mx - x) + (my - y) * (my - y);
        if (d <= dicaD && Painel.em(mx, my, ex, ey, ew, eh)) {
            dicaD = d;
            dica = nome;
        }
    }

    private void meio(GuiGraphics g, String s, int x, int y, int cor) {
        g.pose().pushPose();
        g.pose().translate(x, y, 1);
        g.pose().scale(0.75F, 0.75F, 1);
        g.fill(-font.width(s) / 2 - 3, -2, font.width(s) / 2 + 3, 10, 0xA8100D0B);
        g.drawString(font, s, -font.width(s) / 2, 0, cor);
        g.pose().popPose();
    }

    @Override
    public boolean mouseDragged(double mx, double my, int botao, double dx, double dy) {
        cx -= dx / zoom;
        cz -= dy / zoom;
        limitar();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double a, double b) {
        aproximar(b > 0 ? 1.3 : 1 / 1.3, mx, my);
        return true;
    }

    void aproximar(double fator, double mx, double my) {
        double wx = cx + (mx - ex - ew / 2.0) / zoom, wz = cz + (my - ey - eh / 2.0) / zoom;
        zoom = Math.max(minimo(), Math.min(1, zoom * fator));
        cx = wx - (mx - ex - ew / 2.0) / zoom;
        cz = wz - (my - ey - eh / 2.0) / zoom;
        limitar();
    }

    private void limitar() {
        double mw = ew / 2.0 / zoom, mh = eh / 2.0 / zoom;
        cx = mw * 2 >= LARGURA ? X0 + LARGURA / 2.0 : Math.max(X0 + mw, Math.min(X0 + LARGURA - mw, cx));
        cz = mh * 2 >= ALTURA ? Z0 + ALTURA / 2.0 : Math.max(Z0 + mh, Math.min(Z0 + ALTURA - mh, cz));
    }

    @Override
    public boolean keyPressed(int tecla, int varredura, int mods) {
        if (Teclas.MAPA.matches(tecla, varredura) || minecraft.options.keyInventory.matches(tecla, varredura)) {
            onClose();
            return true;
        }
        return super.keyPressed(tecla, varredura, mods);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
