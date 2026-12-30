package br.aquiaindacresce.cliente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.corpo.EstadoDoCorpo;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.rede.EstadoDoMapa;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/** Escolhe a música pelo que está acontecendo: luta, trono, fogueira, noite ou estrada. */
@EventBusSubscriber(modid = AquiAindaCresce.ID, value = Dist.CLIENT)
public final class Trilha {
    private Trilha() {}

    private static final Music EXPLORAR = musica("explorar", 1200, 4800, false), NOITE = musica("noite", 600, 3000, false), COMBATE = musica("combate", 0, 20, true),
            REINO = musica("reino", 200, 1800, true), FOGO = musica("fogo", 100, 1200, true), MENU = musica("fogo", 20, 200, true);
    private static long luta = -1000, olhou = -1000;

    private static Music musica(String nome, int min, int max, boolean troca) {
        return new Music(Holder.direct(SoundEvent.createVariableRangeEvent(AquiAindaCresce.id("musica." + nome))), min, max, troca);
    }

    @SubscribeEvent
    public static void escolher(SelectMusicEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            if (mc.screen instanceof TitleScreen) e.setMusic(MENU);
            return;
        }
        if (EstadoDoCorpo.atual == null) return;
        long agora = mc.level.getGameTime();
        // Outro mundo recomeça a contagem.
        if (agora < luta || agora < olhou) luta = olhou = agora - 1000;
        if (agora - olhou >= 20) {
            olhou = agora;
            if (mc.level.getEntitiesOfClass(Mob.class, mc.player.getBoundingBox().inflate(26, 10, 26), m -> m.isAlive() && m.isAggressive()).size() >= 2 || mc.player.hurtTime > 0) luta = agora;
        }
        double x = mc.player.getX(), z = mc.player.getZ();
        if (agora - luta < 300) e.setMusic(COMBATE);
        else if (EstadoDoMapa.atual != null && EstadoDoMapa.atual.reinos().stream().anyMatch(r -> Math.hypot(r.x() - x, r.z() - z) < 75)) e.setMusic(REINO);
        else if (Ilha.FOGUEIRAS.stream().anyMatch(f -> Math.hypot(f.x() - x, f.z() - z) < 28)) e.setMusic(FOGO);
        else {
            long h = mc.level.getDayTime() % 24000;
            e.setMusic(h > 13000 && h < 23000 ? NOITE : EXPLORAR);
        }
    }
}
