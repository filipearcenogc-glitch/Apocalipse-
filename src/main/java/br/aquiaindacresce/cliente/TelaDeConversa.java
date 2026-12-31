package br.aquiaindacresce.cliente;

import br.aquiaindacresce.rede.AbrirConversa;
import br.aquiaindacresce.rede.Escolha;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

/** Quem fala à esquerda, o que diz no alto, e as respostas em botões. */
public final class TelaDeConversa extends Screen {
    public final AbrirConversa c;
    private final LivingEntity quem;
    private int x, y, w, h, bx, by, bw, bh, alto, colunas, rola, tempo;
    private List<FormattedCharSequence> frase = List.of();
    private boolean respondeu;

    private TelaDeConversa(AbrirConversa c) {
        super(Component.literal(c.titulo()));
        this.c = c;
        quem = Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(c.quem()) instanceof LivingEntity e ? e : null;
    }

    static void mostrar(AbrirConversa c) {
        Minecraft mc = Minecraft.getInstance();
        if (c.opcoes().isEmpty()) {
            if (mc.screen instanceof TelaDeConversa t) {
                t.respondeu = true;
                mc.setScreen(null);
            }
            return;
        }
        if (mc.screen instanceof TelaDeConversa t) t.respondeu = true;
        TelaDeConversa nova = new TelaDeConversa(c);
        // Comprar não devolve a lista para o começo.
        if (mc.screen instanceof TelaDeConversa t && t.c.titulo().equals(c.titulo()) && t.c.opcoes().size() > 8) nova.rola = t.rola;
        mc.setScreen(nova);
    }

    private boolean loja() {
        return c.opcoes().stream().filter(o -> !o.icone().isEmpty()).count() > 3;
    }

    @Override
    protected void init() {
        w = Math.min(width - 24, loja() ? 420 : 380);
        boolean retrato = quem != null || !c.dados().isEmpty();
        int lado = retrato ? 104 : 0;
        bw = w - lado - 24;
        bx = 12 + lado;
        frase = font.split(Component.literal(c.frase()), bw - 8);
        colunas = loja() ? 2 : 1;
        alto = 22;
        int linhas = (c.opcoes().size() + colunas - 1) / colunas, topo = 30 + frase.size() * 10 + 12;
        int info = quem == null ? 38 : 130;
        for (String d : c.dados()) info += 10 * font.split(Component.literal(d.startsWith("#") ? d.substring(1) : d), lado - 8).size();
        h = Math.min(height - 16, Math.max(topo + linhas * (alto + 2) + 10, retrato ? Math.max(130, info) : 90));
        x = (width - w) / 2;
        y = (height - h) / 2;
        bx += x;
        by = y + topo;
        bh = h - topo - 8;
        rola = Math.max(0, Math.min(rola, maximo()));
    }

    private int maximo() {
        return Math.max(0, (c.opcoes().size() + colunas - 1) / colunas * (alto + 2) - 2 - bh);
    }

    @Override
    public void tick() {
        tempo++;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float p) {
        g.fillGradient(0, 0, width, height, 0x50000000, 0xA0000000);
        Painel.chapa(g, x, y, w, h);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float p) {
        super.render(g, mx, my, p);
        g.drawString(font, title, x + 12, y + 9, Painel.LARANJA);
        Painel.fita(g, x + 12, y + 20, w - 24);
        int lado = bx - x - 12, dy = y + 28;
        if (lado > 0) {
            if (quem != null) {
                g.fill(x + 12, dy, x + 12 + lado - 8, dy + 86, 0xFF100D0B);
                g.fillGradient(x + 13, dy + 1, x + 11 + lado - 8, dy + 85, 0xFF3A322B, 0xFF1C1815);
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 13, dy + 1, x + 11 + lado - 8, dy + 85, 38, 0.06F, mx, my, quem);
                dy += 92;
            }
            for (String s : c.dados()) {
                boolean nome = s.startsWith("#");
                for (FormattedCharSequence l : font.split(Component.literal(nome ? s.substring(1) : s), lado - 8)) {
                    if (dy + 9 > y + h - 6) break;
                    g.drawString(font, l, x + 12, dy, nome ? Painel.TEXTO : Painel.APAGADO);
                    dy += 10;
                }
            }
        }
        // A fala aparece aos poucos.
        int mostra = tempo * 3 + 6, yy = y + 30;
        for (FormattedCharSequence l : frase) {
            int[] n = {0};
            int resta = mostra;
            FormattedCharSequence parte = s -> l.accept((i, e, k) -> n[0]++ >= resta || s.accept(i, e, k));
            g.drawString(font, parte, bx + 4, yy, Painel.TEXTO);
            int[] total = {0};
            l.accept((i, e, k) -> {
                total[0]++;
                return true;
            });
            mostra -= total[0];
            yy += 10;
            if (mostra <= 0) break;
        }
        int cw = (bw - (colunas - 1) * 4) / colunas, sobre = em(mx, my);
        g.enableScissor(bx, by, bx + bw, by + bh);
        for (int i = 0; i < c.opcoes().size(); i++) {
            AbrirConversa.Opcao o = c.opcoes().get(i);
            int ox = bx + i % colunas * (cw + 4), oy = by + i / colunas * (alto + 2) - rola;
            if (oy > by + bh || oy + alto < by) continue;
            Painel.botao(g, ox, oy, cw, alto, i == sobre);
            int tx = ox + 9;
            if (!o.icone().isEmpty()) {
                g.renderItem(o.icone(), ox + 6, oy + 3);
                g.renderItemDecorations(font, o.icone(), ox + 6, oy + 3);
                tx += 18;
            }
            boolean detalhe = !o.detalhe().isEmpty();
            g.drawString(font, Painel.cortar(font, o.texto(), ox + cw - tx - 4), tx, oy + (detalhe ? 3 : 7), i == sobre ? 0xFFFFFFFF : Painel.TEXTO);
            if (detalhe) {
                g.pose().pushPose();
                g.pose().translate(tx, oy + 13, 0);
                g.pose().scale(0.75F, 0.75F, 1);
                g.drawString(font, Painel.cortar(font, o.detalhe(), (int) ((ox + cw - tx - 4) / 0.75F)), 0, 0, Painel.APAGADO);
                g.pose().popPose();
            }
        }
        g.disableScissor();
        int max = maximo();
        if (max > 0) {
            int tam = Math.max(12, bh * bh / (bh + max)), sy = by + (bh - tam) * rola / max;
            g.fill(x + w - 7, by, x + w - 4, by + bh, 0xFF0F0C0A);
            g.fill(x + w - 7, sy, x + w - 4, sy + tam, Painel.LARANJA);
        }
        if (sobre >= 0 && !c.opcoes().get(sobre).icone().isEmpty()) g.renderTooltip(font, c.opcoes().get(sobre).icone(), mx, my);
    }

    private int em(double mx, double my) {
        if (!Painel.em(mx, my, bx, by, bw, bh)) return -1;
        int cw = (bw - (colunas - 1) * 4) / colunas, col = (int) ((mx - bx) / (cw + 4)), lin = (int) ((my - by + rola) / (alto + 2)), i = lin * colunas + col;
        return i < c.opcoes().size() && col < colunas ? i : -1;
    }

    public void escolher(int i) {
        if (respondeu) return;
        respondeu = true;
        Painel.clique();
        PacketDistributor.sendToServer(new Escolha(c.id(), i));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int botao) {
        int i = em(mx, my);
        if (i < 0) return super.mouseClicked(mx, my, botao);
        escolher(i);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        rola = Math.max(0, Math.min(maximo(), rola - (int) (dy * (alto + 2))));
        return true;
    }

    /** Teclas 1 a 9 também respondem. */
    @Override
    public boolean keyPressed(int tecla, int varredura, int mods) {
        int i = tecla - 49;
        if (i >= 0 && i < 9 && i < c.opcoes().size()) {
            escolher(i);
            return true;
        }
        if (minecraft.options.keyInventory.matches(tecla, varredura)) {
            onClose();
            return true;
        }
        return super.keyPressed(tecla, varredura, mods);
    }

    @Override
    public void removed() {
        if (!respondeu && minecraft.getConnection() != null) PacketDistributor.sendToServer(new Escolha(c.id(), -1));
        respondeu = true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
