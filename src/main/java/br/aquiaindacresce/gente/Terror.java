package br.aquiaindacresce.gente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.guerra.Guerra;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import br.aquiaindacresce.rede.Neblina;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** A noite em que a neblina desce e eles vêm juntos. Seguem luz e barulho: quem fica quieto no escuro eles não acham. */
@EventBusSubscriber(modid = AquiAindaCresce.ID)
public final class Terror {
    private Terror() {}

    private static final int POR_PESSOA = 18, LEVA = 4, INTERVALO = 20;

    private static boolean ativo;
    private static int segundos;
    /** Quem está de pé desde o começo desta noite. */
    private static final Set<UUID> DE_PE = new HashSet<>();
    private static final List<Infectado> HORDA = new ArrayList<>();

    public static boolean ativo() {
        return ativo;
    }

    public static List<Infectado> horda() {
        HORDA.removeIf(i -> !i.isAlive() || i.isRemoved());
        return HORDA;
    }

    public static void zerar() {
        ativo = false;
        segundos = 0;
        DE_PE.clear();
        HORDA.clear();
    }

    /** O rádio avisa de manhã: dá um dia para se preparar. */
    static void dia(MinecraftServer s, Mundo m) {
        m.marcarNoite(new java.util.Random(s.overworld().getRandom().nextLong()));
        if (m.terrorHoje()) Poder.anunciar(s, "Atenção. A neblina sai da cratera esta noite e eles vêm com ela. Apaguem as luzes, tranquem as portas, não façam barulho. Quem puder, atrás de um muro");
        else if (m.noiteDeTerror == m.ultimoDia + 1) Poder.anunciar(s, "Os bichos estão fugindo da cratera. Amanhã a noite vai ser longa");
    }

    static void segundo(ServerLevel n, Mundo m) {
        boolean agora = m.terrorHoje() && Vigilancia.noite(n);
        if (agora != ativo) {
            if (agora) comecar(n);
            else amanhecer(n, m);
        }
        if (n.getServer().getTickCount() % 60 == 0) for (ServerPlayer j : n.getServer().getPlayerList().getPlayers()) enviar(j);
        if (!ativo) return;
        segundos++;
        if (segundos % 110 == 0) sirene(n, 0.6F);
        boolean paz = n.getDifficulty() == Difficulty.PEACEFUL;
        List<Infectado> h = horda();
        if (!paz && segundos >= 15 && segundos % INTERVALO == 15) for (ServerPlayer j : n.players()) if (cacavel(j)) leva(n, m, j, h);
        for (Infectado i : h) guiar(n, i);
    }

    static void enviar(ServerPlayer j) {
        PacketDistributor.sendToPlayer(j, new Neblina(ativo && Fogueiras.naIlha(j.level())));
    }

    private static boolean cacavel(ServerPlayer j) {
        return j.isAlive() && !j.isCreative() && !j.isSpectator();
    }

    private static void sirene(ServerLevel n, float volume) {
        for (ServerPlayer j : n.players()) j.playNotifySound(Guerra.SIRENE.get(), SoundSource.AMBIENT, volume, 1);
    }

    private static void comecar(ServerLevel n) {
        zerar();
        ativo = true;
        for (ServerPlayer j : n.players()) {
            if (cacavel(j)) DE_PE.add(j.getUUID());
            enviar(j);
            j.sendSystemMessage(Component.literal("A neblina chegou. Eles seguem luz e barulho. Agachado no escuro, você é só mais uma sombra.").withStyle(ChatFormatting.DARK_RED));
        }
        sirene(n, 1);
    }

    private static void amanhecer(ServerLevel n, Mundo m) {
        for (Infectado i : horda()) {
            n.sendParticles(ParticleTypes.LARGE_SMOKE, i.getX(), i.getY() + 1, i.getZ(), 14, 0.3, 0.7, 0.3, 0.02);
            i.discard();
        }
        for (ServerPlayer j : n.players()) if (DE_PE.contains(j.getUUID()) && j.isAlive()) {
            m.fama(j.getStringUUID()).mudar(5, 0);
            j.sendSystemMessage(Component.literal("O sol nasceu e você ainda está de pé. Essa noite vão contar por aí.").withStyle(ChatFormatting.GOLD));
        }
        zerar();
        for (ServerPlayer j : n.getServer().getPlayerList().getPlayers()) enviar(j);
    }

    static void caiu(ServerPlayer j) {
        DE_PE.remove(j.getUUID());
    }

    private static void leva(ServerLevel n, Mundo m, ServerPlayer j, List<Infectado> h) {
        int perto = 0;
        for (Infectado i : h) if (i.distanceToSqr(j) < 70 * 70) perto++;
        // A noite engrossa com as horas.
        int quantos = Math.min(POR_PESSOA - perto, LEVA + segundos / 150);
        Reino r = m.em(j.getX(), j.getZ());
        double lado = n.getRandom().nextDouble() * Math.PI * 2;
        for (int k = 0; k < quantos; k++) for (int t = 0; t < 6; t++) {
            double a = lado + (n.getRandom().nextDouble() - 0.5) * (1 + t), d = 32 + n.getRandom().nextInt(14);
            int x = (int) (j.getX() + Math.cos(a) * d), z = (int) (j.getZ() + Math.sin(a) * d);
            // Dentro do muro ninguém brota do chão.
            if (r != null && r.muralha > 0 && Math.max(Math.abs(x - r.x), Math.abs(z - r.z)) <= r.muralha + 2) continue;
            if (r != null && !r.novo() && r.contem(x, z) || !n.hasChunk(x >> 4, z >> 4) || Ilha.costa(x, z) < 2) continue;
            BlockPos b = new BlockPos(x, n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(b.getY() - j.getY()) > 20 || n.getBrightness(LightLayer.BLOCK, b) > 7 || !n.isPositionEntityTicking(b) || !n.getBlockState(b.below()).isFaceSturdy(n, b.below(), net.minecraft.core.Direction.UP)) continue;
            Infectado i = Gentes.INFECTADO.get().create(n);
            if (i == null) return;
            i.moveTo(x + 0.5, b.getY(), z + 0.5, n.getRandom().nextFloat() * 360, 0);
            i.finalizeSpawn(n, n.getCurrentDifficultyAt(b), MobSpawnType.EVENT, null);
            i.daHorda = true;
            n.addFreshEntity(i);
            h.add(i);
            break;
        }
    }

    /** A que distância esta pessoa chama a horda. Zero é ninguém. */
    public static double chama(ServerPlayer j) {
        if (Vigilancia.fezBarulho(j)) return 64;
        boolean luz = j.level().getBrightness(LightLayer.BLOCK, j.blockPosition()) >= 8;
        if (luz) return j.isShiftKeyDown() ? 26 : 40;
        return j.isShiftKeyDown() ? 3 : j.isSprinting() ? 30 : 14;
    }

    private static void guiar(ServerLevel n, Infectado i) {
        if (i.getTarget() instanceof ServerPlayer j) {
            // Porta fechada eles não derrubam, mas você vai ouvir.
            if (i.distanceToSqr(j) < 100 && !i.getSensing().hasLineOfSight(j) && i.getRandom().nextInt(4) == 0) for (BlockPos p : BlockPos.betweenClosed(i.blockPosition().offset(-1, 0, -1), i.blockPosition().offset(1, 1, 1)))
                if (n.getBlockState(p).getBlock() instanceof DoorBlock) {
                    n.playSound(null, p, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 1.2F, 0.7F);
                    break;
                }
            if (!i.getSensing().hasLineOfSight(j) && i.distanceTo(j) > chama(j) + 4) i.setTarget(null);
            return;
        }
        if (i.getTarget() != null) return;
        ServerPlayer alvo = null;
        double melhor = Double.MAX_VALUE;
        for (ServerPlayer j : n.players()) {
            double d = i.distanceTo(j);
            if (cacavel(j) && d < melhor && d < chama(j)) {
                melhor = d;
                alvo = j;
            }
        }
        if (alvo != null) i.setTarget(alvo);
        else if (i.getNavigation().isDone() && i.getRandom().nextInt(3) == 0) {
            // Sem nada para seguir, a horda vaga por onde há gente, às cegas.
            Player p = n.getNearestPlayer(i, 80);
            if (p == null) return;
            double x = (i.getX() + p.getX()) / 2 + i.getRandom().nextInt(41) - 20, z = (i.getZ() + p.getZ()) / 2 + i.getRandom().nextInt(41) - 20;
            i.getNavigation().moveTo(x, n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) x, (int) z), z, 0.9);
        }
    }

    /** O olho da horda também só vê quem se deixa ver. */
    @SubscribeEvent
    public static void visibilidade(LivingEvent.LivingVisibilityEvent e) {
        if (ativo && e.getEntity() instanceof ServerPlayer j && e.getLookingEntity() instanceof Infectado) e.modifyVisibility(Math.min(1, chama(j) / 24));
    }

    @SubscribeEvent
    public static void dormir(CanPlayerSleepEvent e) {
        if (!ativo || !Fogueiras.naIlha(e.getEntity().level())) return;
        e.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
        e.getEntity().displayClientMessage(Component.literal("Ninguém dorme esta noite").withStyle(ChatFormatting.RED), true);
    }
}
