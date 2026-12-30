package br.aquiaindacresce.jogo;

import br.aquiaindacresce.geracao.GeradorDaIlha;
import br.aquiaindacresce.mundo.Ilha;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Descoberta e viagem entre as fogueiras mundiais. Cada jogador só vê as que ele mesmo encontrou. */
public final class Fogueiras {
    private Fogueiras() {}

    private static final String CHAVE = "AquiAindaCresceFogueiras";
    private static final int COMBATE = 20 * 12;
    private static final Map<UUID, Long> ULTIMO_COMBATE = new HashMap<>();

    public static boolean naIlha(Level nivel) {
        return nivel instanceof ServerLevel s && s.getChunkSource().getGenerator() instanceof GeradorDaIlha;
    }

    public static Ilha.Fogueira em(Level nivel, BlockPos pos) {
        if (!naIlha(nivel)) return null;
        for (Ilha.Fogueira f : Ilha.FOGUEIRAS)
            if (f.x() == pos.getX() && f.z() == pos.getZ() && Ilha.alturaFogueira(f) + 1 == pos.getY()) return f;
        return null;
    }

    /** O que fica em PERSISTED_NBT_TAG sobrevive à morte do jogador. */
    public static CompoundTag dados(ServerPlayer j) {
        CompoundTag raiz = j.getPersistentData();
        if (!raiz.contains(Player.PERSISTED_NBT_TAG)) raiz.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag fixo = raiz.getCompound(Player.PERSISTED_NBT_TAG);
        if (!fixo.contains(CHAVE)) fixo.put(CHAVE, new CompoundTag());
        return fixo.getCompound(CHAVE);
    }

    public static boolean conhece(ServerPlayer j, Ilha.Fogueira f) {
        return dados(j).getBoolean(f.id());
    }

    /** Devolve true se era a primeira vez. */
    public static boolean descobrir(ServerPlayer j, Ilha.Fogueira f) {
        if (conhece(j, f)) return false;
        dados(j).putBoolean(f.id(), true);
        return true;
    }

    public static void marcarCombate(ServerPlayer j) {
        ULTIMO_COMBATE.put(j.getUUID(), j.serverLevel().getGameTime());
    }

    public static boolean emCombate(ServerPlayer j) {
        Long luta = ULTIMO_COMBATE.get(j.getUUID());
        return luta != null && j.serverLevel().getGameTime() - luta < COMBATE;
    }

    /** Devolve true só na primeira vez que este jogador recebe a marca. */
    public static boolean marcarUmaVez(ServerPlayer j, String marca) {
        CompoundTag d = dados(j);
        if (d.getBoolean(marca)) return false;
        d.putBoolean(marca, true);
        return true;
    }

    public static void esquecer(ServerPlayer j) {
        ULTIMO_COMBATE.remove(j.getUUID());
    }

    public static void viajar(ServerPlayer j, Ilha.Fogueira destino) {
        ServerLevel nivel = j.serverLevel();
        if (!naIlha(nivel) || !conhece(j, destino)) return;
        if (br.aquiaindacresce.gente.EntreJogadores.cativo(j)) {
            j.displayClientMessage(Component.literal("Prisioneiro não viaja"), true);
            return;
        }
        if (emCombate(j)) {
            j.displayClientMessage(Component.translatable("fogueira.aqui_ainda_cresce.combate"), true);
            return;
        }
        if (j.isPassenger()) j.stopRiding();
        nivel.playSound(null, j.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 0.8F);
        j.teleportTo(nivel, destino.x() + 0.5, Ilha.alturaFogueira(destino) + 1, destino.z() + 2.5, 180.0F, 0.0F);
        nivel.playSound(null, j.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 0.8F);
    }
}
