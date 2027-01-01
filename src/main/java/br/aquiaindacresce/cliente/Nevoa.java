package br.aquiaindacresce.cliente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.rede.Neblina;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** A neblina da noite de terror: desce devagar, fica a poucos passos do rosto e vai embora com o sol. */
@EventBusSubscriber(modid = AquiAindaCresce.ID, value = Dist.CLIENT)
public final class Nevoa {
    private Nevoa() {}

    private static final float LONGE = 24;
    private static float grau;

    /** Nada que está longe aparece mais. */
    static boolean densa() {
        return grau > 0.4F;
    }

    @SubscribeEvent
    public static void tique(ClientTickEvent.Post e) {
        if (Minecraft.getInstance().isPaused()) return;
        grau = Mth.clamp(grau + (Neblina.atual ? 0.006F : -0.01F), 0, 1);
    }

    @SubscribeEvent
    public static void saiu(ClientPlayerNetworkEvent.LoggingOut e) {
        Neblina.atual = false;
        grau = 0;
    }

    @SubscribeEvent
    public static void distancia(ViewportEvent.RenderFog e) {
        if (grau == 0 || e.getType() != FogType.NONE) return;
        float g = 1 - (1 - grau) * (1 - grau);
        e.setFarPlaneDistance(Mth.lerp(g, e.getFarPlaneDistance(), LONGE));
        e.setNearPlaneDistance(Mth.lerp(g, e.getNearPlaneDistance(), 1));
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void cor(ViewportEvent.ComputeFogColor e) {
        if (grau == 0 || e.getCamera().getFluidInCamera() != FogType.NONE) return;
        e.setRed(Mth.lerp(grau, e.getRed(), 0.13F));
        e.setGreen(Mth.lerp(grau, e.getGreen(), 0.1F));
        e.setBlue(Mth.lerp(grau, e.getBlue(), 0.1F));
    }
}
