package br.aquiaindacresce.cliente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Arma;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Arma no olho: a visão fecha, a mão vai para o meio da tela e os rifles mostram a luneta. */
@EventBusSubscriber(modid = AquiAindaCresce.ID, value = Dist.CLIENT)
public final class Mira {
    private Mira() {}

    private static float ergue, antes;

    private static Arma arma() {
        LocalPlayer j = Minecraft.getInstance().player;
        return j != null && Arma.mirando(j) ? (Arma) j.getUseItem().getItem() : null;
    }

    /** A luneta só aparece quando a arma já chegou ao olho, e só em primeira pessoa. */
    private static boolean naLuneta() {
        Arma a = arma();
        return a != null && a.luneta() && ergue > 0.85F && Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    @SubscribeEvent
    public static void tique(ClientTickEvent.Post e) {
        antes = ergue;
        ergue = Mth.clamp(ergue + (arma() != null ? 0.25F : -0.34F), 0, 1);
    }

    @SubscribeEvent
    public static void visao(ComputeFovModifierEvent e) {
        if (e.getPlayer().isUsingItem() && e.getPlayer().getUseItem().getItem() instanceof Arma a) e.setNewFovModifier(e.getNewFovModifier() * a.aproxima());
    }

    /** Com a visão fechada, o mesmo movimento do mouse anda menos. */
    @SubscribeEvent
    public static void virar(CalculatePlayerTurnEvent e) {
        Arma a = arma();
        if (a != null) e.setMouseSensitivity(e.getMouseSensitivity() * (a.luneta() ? 0.55 : 0.8));
    }

    @SubscribeEvent
    public static void mao(RenderHandEvent e) {
        if (naLuneta()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void camada(RenderGuiLayerEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (!e.getName().equals(VanillaGuiLayers.CROSSHAIR) || mc.player == null || !(mc.player.getMainHandItem().getItem() instanceof Arma a) || !mc.options.getCameraType().isFirstPerson()) return;
        e.setCanceled(true);
        GuiGraphics g = e.getGuiGraphics();
        if (naLuneta()) luneta(g);
        else cruz(g, a, mc.player);
    }

    /** Quatro traços que fecham conforme o tiro fica firme. */
    private static void cruz(GuiGraphics g, Arma a, LocalPlayer j) {
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
        double solto = j.isSprinting() ? 2.5 : j.isShiftKeyDown() ? 0.9 : 1.3;
        int abre = 2 + (int) Math.round(Math.min(34, a.f.espalha() * 260 * Mth.lerp(ergue, solto, a.f.projeteis() > 1 ? 0.6 : 0.2)));
        int cor = j.getCooldowns().isOnCooldown(a) ? 0xB0B0A090 : 0xE0F4EBD8, sombra = 0x70000000;
        for (int k = 0; k < 2; k++) {
            int d = k == 0 ? 1 : 0, c = k == 0 ? sombra : cor;
            g.fill(x - abre - 5 + d, y + d, x - abre + d, y + 1 + d, c);
            g.fill(x + abre + 1 + d, y + d, x + abre + 6 + d, y + 1 + d, c);
            g.fill(x + d, y + abre + 1 + d, x + 1 + d, y + abre + 6 + d, c);
            if (ergue < 0.5F) g.fill(x + d, y - abre - 5 + d, x + 1 + d, y - abre + d, c);
        }
        if (ergue >= 0.5F) g.fill(x, y, x + 1, y + 1, 0xFFE0402E);
    }

    private static void luneta(GuiGraphics g) {
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2, raio = (int) (h * 0.46);
        for (int y = 0; y < h; y++) {
            int d = y - cy, meia = Math.abs(d) >= raio ? 0 : (int) Math.sqrt(raio * raio - d * d);
            g.fill(0, y, cx - meia, y + 1, 0xFF050505);
            g.fill(cx + meia, y, w, y + 1, 0xFF050505);
            // Borda de vidro: escurece perto do aro.
            for (int k = 0; k < 4 && meia > 12; k++) {
                g.fill(cx - meia + k * 2, y, cx - meia + k * 2 + 2, y + 1, (0x90 - k * 0x22) << 24);
                g.fill(cx + meia - k * 2 - 2, y, cx + meia - k * 2, y + 1, (0x90 - k * 0x22) << 24);
            }
        }
        int fio = 0xC0101010;
        g.fill(cx - raio, cy, cx - 5, cy + 1, fio);
        g.fill(cx + 6, cy, cx + raio, cy + 1, fio);
        g.fill(cx, cy + 6, cx + 1, cy + raio, fio);
        g.fill(cx, cy - raio, cx + 1, cy - 5, fio);
        g.fill(cx - raio, cy - 1, cx - raio / 2, cy + 2, fio);
        g.fill(cx + raio / 2, cy - 1, cx + raio, cy + 2, fio);
        g.fill(cx - 1, cy + raio / 2, cx + 2, cy + raio, fio);
        for (int k = 1; k <= 3; k++) g.fill(cx - 4 + k, cy + k * raio / 8, cx + 5 - k, cy + k * raio / 8 + 1, fio);
        g.fill(cx, cy, cx + 1, cy + 1, 0xFFE0402E);
    }

    /** Traz a arma da lateral para o meio, na altura do olho. */
    static void erguer(PoseStack p, LocalPlayer j, HumanoidArm braco, ItemStack s, float parcial) {
        if (j.getMainHandItem() != s) return;
        float k = Mth.lerp(parcial, antes, ergue), lado = braco == HumanoidArm.RIGHT ? 1 : -1;
        k = k * k * (3 - 2 * k);
        p.translate(-0.66F * lado * k, 0.05F * k, 0.1F * k);
    }
}
