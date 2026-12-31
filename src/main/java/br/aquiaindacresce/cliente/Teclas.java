package br.aquiaindacresce.cliente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.corpo.EstadoDoCorpo;
import br.aquiaindacresce.corpo.Manual;
import br.aquiaindacresce.rede.EstadoDoMapa;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid = AquiAindaCresce.ID, value = Dist.CLIENT)
public final class Teclas {
    private Teclas() {}

    public static final KeyMapping MAPA = new KeyMapping("key.aqui_ainda_cresce.mapa", InputConstants.KEY_M, "key.categories.aqui_ainda_cresce");

    static void ligar(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(MAPA));
        Manual.abrir = () -> Minecraft.getInstance().setScreen(new TelaDoManual());
        AquiAindaCresce.mostrarConversa = TelaDeConversa::mostrar;
    }

    @SubscribeEvent
    public static void tique(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (dirigindo(mc) && mc.screen == null && mc.options.keyAttack.isDown()) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new br.aquiaindacresce.rede.Gatilho());
        while (MAPA.consumeClick()) if (mc.player != null && mc.screen == null && EstadoDoCorpo.atual != null) mc.setScreen(new TelaDoMapa());
    }

    private static boolean dirigindo(Minecraft mc) {
        return mc.player != null && mc.player.getVehicle() instanceof br.aquiaindacresce.guerra.Carro c && c.getFirstPassenger() == mc.player;
    }

    /** Ao volante, o botão de bater é o gatilho do carro. */
    @SubscribeEvent
    public static void clicou(net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered e) {
        if (!e.isAttack() || !dirigindo(Minecraft.getInstance())) return;
        e.setSwingHand(false);
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void saiu(ClientPlayerNetworkEvent.LoggingOut e) {
        EstadoDoMapa.atual = null;
    }
}
