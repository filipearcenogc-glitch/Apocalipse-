package br.aquiaindacresce.jogo;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.maquinas.Blocos;
import br.aquiaindacresce.maquinas.MaquinaBlock;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Zona;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Reino;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = AquiAindaCresce.ID)
public final class Eventos {
    private Eventos() {}

    private static final ResourceKey<DamageType> AGUAS_MORTAS = ResourceKey.create(Registries.DAMAGE_TYPE, AquiAindaCresce.id("aguas_mortas"));
    private static final Map<UUID, Zona> ZONA_ATUAL = new HashMap<>();
    private static final Map<UUID, String> REINO_ATUAL = new HashMap<>();

    /** Gente da ilha sabe andar na horta: não pisoteia a plantação de que precisa. */
    @SubscribeEvent
    public static void pisoteou(net.neoforged.neoforge.event.level.BlockEvent.FarmlandTrampleEvent e) {
        if (e.getEntity() instanceof br.aquiaindacresce.gente.Sobrevivente) e.setCanceled(true);
    }

    /** Todo mundo começa no litoral sul da Zona A. */
    @SubscribeEvent
    public static void pontoInicial(LevelEvent.CreateSpawnPosition e) {
        if (!(e.getLevel() instanceof ServerLevel nivel) || !Fogueiras.naIlha(nivel)) return;
        BlockPos p = new BlockPos(Ilha.INICIO_X, Ilha.altura(Ilha.INICIO_X, Ilha.INICIO_Z) + 1, Ilha.INICIO_Z);
        e.getSettings().setSpawn(p, 180.0F);
        e.setCanceled(true);
    }

    /** Nada de phantom, saqueador ou vendedor comum: aqui só existe o que é da ilha. */
    @SubscribeEvent
    public static void servidorPronto(ServerStartedEvent e) {
        MinecraftServer s = e.getServer();
        if (!Fogueiras.naIlha(s.overworld())) return;
        GameRules r = s.getGameRules();
        r.getRule(GameRules.RULE_DOINSOMNIA).set(false, s);
        r.getRule(GameRules.RULE_DO_PATROL_SPAWNING).set(false, s);
        r.getRule(GameRules.RULE_NATURAL_REGENERATION).set(false, s); // a cura fica com os Medidores
        r.getRule(GameRules.RULE_DO_TRADER_SPAWNING).set(false, s);
    }

    @SubscribeEvent
    public static void portal(BlockEvent.PortalSpawnEvent e) {
        if (e.getLevel() instanceof ServerLevel nivel && Fogueiras.naIlha(nivel)) e.setCanceled(true);
    }

    /** Os tronos originais não saem do lugar: quem quiser um precisa tomá-lo. */
    @SubscribeEvent
    public static void quebrou(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel n) || !e.getState().is(Blocos.TRONO.get()) || e.getPlayer().isCreative() || !Fogueiras.naIlha(n)) return;
        Reino r = Estado.de(n.getServer()).em(e.getPos().getX(), e.getPos().getZ());
        if (r != null && (!r.novo() || !r.dono.equals(e.getPlayer().getStringUUID()))) e.setCanceled(true);
    }

    /** Agachado com item na mão o jogo pula o bloco; nas máquinas isso serve para abastecer com a pilha inteira. */
    @SubscribeEvent
    public static void abasteceu(PlayerInteractEvent.RightClickBlock e) {
        if (e.getEntity().isShiftKeyDown() && e.getLevel().getBlockState(e.getPos()).getBlock() instanceof MaquinaBlock m && m.tipo.aceita(e.getItemStack())) e.setUseBlock(TriState.TRUE);
    }

    @SubscribeEvent
    public static void dano(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof ServerPlayer vitima && e.getSource().getEntity() != null) Fogueiras.marcarCombate(vitima);
        if (e.getSource().getEntity() instanceof ServerPlayer autor && autor != e.getEntity()) Fogueiras.marcarCombate(autor);
    }

    @SubscribeEvent
    public static void saiu(PlayerEvent.PlayerLoggedOutEvent e) {
        ZONA_ATUAL.remove(e.getEntity().getUUID());
        if (e.getEntity() instanceof ServerPlayer j) {
            Fogueiras.esquecer(j);
            Mapas.esquecer(j);
            br.aquiaindacresce.gente.MenuDeBotoes.esquecer(j);
            br.aquiaindacresce.gente.ServoLeal.esquecer(j);
        }
    }

    @SubscribeEvent
    public static void tique(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.tickCount % 10 != 0 || !Fogueiras.naIlha(j.level())) return;
        Zona zona = Ilha.zona(j.getX(), j.getZ());
        if (ZONA_ATUAL.put(j.getUUID(), zona) != zona) {
            j.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(zona.dono).withStyle(ChatFormatting.GRAY)));
            j.connection.send(new ClientboundSetTitleTextPacket(Component.literal(zona.nome)
                    .withStyle(zona == Zona.MAR || zona == Zona.NUCLEO ? ChatFormatting.RED : ChatFormatting.GOLD)));
        }
        aguasMortas(j);
        Reino r = Estado.de(j.server).em(j.getX(), j.getZ());
        String aqui = r == null ? "" : r.id;
        if (!aqui.equals(REINO_ATUAL.put(j.getUUID(), aqui)) && r != null)
            j.displayClientMessage(Component.literal(r.nome + " | " + r.rei + " | " + r.ideologia.nome).withStyle(Estado.de(j.server).hostil(r.id, j.getStringUUID()) ? ChatFormatting.RED : ChatFormatting.GOLD), true);
    }

    /** O rio e o mar são radioativos, e o vapor também: barco, bloco empilhado ou voo não salvam. */
    private static void aguasMortas(ServerPlayer j) {
        if (j.isCreative() || j.isSpectator() || !j.isAlive()) return;
        double fundo = Ilha.profundidadeMortal(j.getX(), j.getY(), j.getZ());
        if (fundo <= 0) return;
        j.displayClientMessage(Component.translatable("aviso.aqui_ainda_cresce.aguas_mortas").withStyle(ChatFormatting.RED), true);
        j.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false));
        j.hurt(j.damageSources().source(AGUAS_MORTAS), (float) Math.min(12, 2 + fundo / 8));
    }
}
