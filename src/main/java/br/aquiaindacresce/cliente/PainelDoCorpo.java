package br.aquiaindacresce.cliente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.corpo.EstadoDoCorpo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Troca corações e coxinhas por barras: vida e calor à esquerda; fome, sede e radiação à direita. */
@EventBusSubscriber(modid = AquiAindaCresce.ID, value = Dist.CLIENT)
public final class PainelDoCorpo {
    private PainelDoCorpo() {}

    private static final ResourceLocation ICONES = AquiAindaCresce.id("textures/gui/corpo.png");
    private static final int LARGURA = 81;

    @SubscribeEvent
    public static void camada(RenderGuiLayerEvent.Pre e) {
        boolean vida = e.getName().equals(VanillaGuiLayers.PLAYER_HEALTH), fome = e.getName().equals(VanillaGuiLayers.FOOD_LEVEL);
        EstadoDoCorpo c = EstadoDoCorpo.atual;
        Minecraft mc = Minecraft.getInstance();
        if (!vida && !fome || c == null || !(mc.getCameraEntity() instanceof Player j) || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
        e.setCanceled(true);
        GuiGraphics g = e.getGuiGraphics();
        int meio = g.guiWidth() / 2, base = g.guiHeight();
        boolean pisca = j.tickCount / 5 % 2 == 0;
        if (vida) {
            esfriar(g, c.calor());
            int x = meio - 91;
            barra(g, x, base - mc.gui.leftHeight, 0, j.getHealth() / j.getMaxHealth(), 0xFFB8322A, j.getHealth() <= 6 && pisca);
            mc.gui.leftHeight += 10;
            barra(g, x, base - mc.gui.leftHeight, 3, c.calor() / 100, c.calor() < 30 ? 0xFF6FB7E8 : 0xFFE08A2E, c.calor() < 30 && pisca);
            mc.gui.leftHeight += 10;
        } else {
            int x = meio + 91 - LARGURA;
            int comida = j.getFoodData().getFoodLevel();
            barra(g, x, base - mc.gui.rightHeight, 1, comida / 20F, 0xFFB5803A, comida <= 4 && pisca);
            mc.gui.rightHeight += 10;
            barra(g, x, base - mc.gui.rightHeight, 2, c.sede() / 20, 0xFF3E8FD0, c.sede() <= 4 && pisca);
            mc.gui.rightHeight += 10;
            if (c.radiacao() >= 1) {
                barra(g, x, base - mc.gui.rightHeight, 4, c.radiacao() / 100, 0xFF9BE04A, c.radiacao() >= 75 && pisca);
                mc.gui.rightHeight += 10;
            }
        }
    }

    private static void barra(GuiGraphics g, int x, int y, int icone, float parte, int cor, boolean alerta) {
        g.blit(ICONES, x, y, icone * 9, 0, 9, 9, 45, 9);
        int x0 = x + 11, x1 = x + LARGURA, cheio = Math.round((x1 - x0 - 2) * Math.max(0, Math.min(1, parte)));
        g.fill(x0, y + 1, x1, y + 8, alerta ? 0xFFFFFFFF : 0xFF14110F);
        g.fill(x0 + 1, y + 2, x1 - 1, y + 7, 0xFF3A322C);
        g.fill(x0 + 1, y + 2, x0 + 1 + cheio, y + 7, cor);
        g.fill(x0 + 1, y + 2, x0 + 1 + cheio, y + 3, 0x50FFFFFF);
    }

    /** Bordas da tela azuladas quando o corpo está gelando. */
    private static void esfriar(GuiGraphics g, float calor) {
        if (calor >= 35) return;
        int alfa = (int) ((35 - calor) / 35 * 45), w = g.guiWidth(), h = g.guiHeight();
        for (int i = 0; i < 3; i++) {
            int b = 6 + i * 8;
            int cor = alfa << 24 | 0xBFE4FF;
            g.fill(0, 0, w, b, cor);
            g.fill(0, h - b, w, h, cor);
            g.fill(0, b, b, h - b, cor);
            g.fill(w - b, b, w, h - b, cor);
        }
    }

    @SubscribeEvent
    public static void saiu(ClientPlayerNetworkEvent.LoggingOut e) {
        EstadoDoCorpo.atual = null;
    }
}
