package br.aquiaindacresce.gente;

import br.aquiaindacresce.guerra.Carro;
import br.aquiaindacresce.guerra.Guerra;
import br.aquiaindacresce.maquinas.Blocos;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** Um ataque de verdade ao reino de um jogador: vem em duas colunas, arromba porta, saqueia o cofre se chegar ao trono e foge se perder gente demais. */
public final class Defesa {
    private Defesa() {}

    /** Segundos que a leva insiste antes de desistir do muro, e que precisa segurar o trono para saquear. */
    private static final int PACIENCIA = 360, SAQUE = 25;

    private static final class Onda {
        final String de;
        final List<Sobrevivente> gente = new ArrayList<>();
        final List<Carro> carros = new ArrayList<>();
        final ServerBossEvent barra = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        int total, segundos, noTrono;
        /** Quem leva a carga, onde, quantos já tentaram, e os segundos do pavio. */
        Sobrevivente sapador;
        BlockPos muro;
        int tentativas, prazo, pavio = -1;

        Onda(String de) {
            this.de = de;
        }
    }

    private static final Map<String, Onda> ONDAS = new HashMap<>();

    public static void zerar() {
        ONDAS.values().forEach(o -> o.barra.removeAllPlayers());
        ONDAS.clear();
    }

    public static boolean sobAtaque(Reino r) {
        return ONDAS.containsKey(r.id);
    }

    /** Põe a leva em campo. Devolve quantos vieram. */
    public static int comecar(ServerLevel n, Reino de, Reino alvo, ServerPlayer j) {
        if (ONDAS.containsKey(alvo.id)) return 0;
        Onda o = new Onda(de.id);
        double lado = n.getRandom().nextDouble() * Math.PI * 2;
        int total = Poder.leva(de);
        for (int i = 0; i < total; i++) {
            // Metade vem de frente, metade dá a volta.
            double a = lado + (i % 2 == 0 ? 0 : 1.9) + (n.getRandom().nextDouble() - 0.5) * 0.4, d = alvo.raio + 20 + n.getRandom().nextInt(8);
            Sobrevivente s = Populacao.criar(n, (int) (alvo.x + Math.cos(a) * d), (int) (alvo.z + Math.sin(a) * d), Papel.SOLDADO, de.id);
            if (s == null) continue;
            s.tropa = true;
            s.treino = Math.min(10, (de.nivel - 1) * 2 - 1 + Math.min(de.era, alvo.nivel + 1));
            s.restrictTo(new BlockPos(alvo.x, alvo.y + 1, alvo.z), 10);
            s.equipar(o.gente.size() < de.armaduras, o.gente.size() < de.armas, alvo.nivel + 1);
            s.setTarget(j);
            o.gente.add(s);
        }
        if (o.gente.isEmpty()) return 0;
        // Carro só sai da garagem para bater em reino que já vale a pena.
        for (int i = 0; i < Math.min(alvo.nivel - 2, Math.min(3, de.carros / 2 + (de.carros > 0 ? 1 : 0))); i++) {
            double a = lado + i * 1.9;
            int x = (int) (alvo.x + Math.cos(a) * (alvo.raio + 30)), z = (int) (alvo.z + Math.sin(a) * (alvo.raio + 30));
            if (!n.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos b = Populacao.praca(n, x, n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z, 2);
            Carro q = b == null ? null : (i == 0 && de.blindado() && alvo.nivel >= 4 ? Guerra.BLINDADO : Guerra.CARRO).get().create(n);
            if (q == null) continue;
            q.moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 0, 0);
            q.reino = de.id;
            q.tropa = true;
            n.addFreshEntity(q);
            Populacao.tripular(n, q, de, null);
            o.carros.add(q);
        }
        // O Ossário solta a praga do outro lado, para dividir quem defende. Acampamento eles nem gastam isca.
        if (de.sabe(br.aquiaindacresce.poder.Ramo.VENENO, 3) && alvo.nivel >= 2) for (int i = 0; i < 1 + de.era; i++) {
            double a = lado + 4 + i * 0.12, d = alvo.raio + 18;
            BlockPos b = Populacao.achar(n, (int) (alvo.x + Math.cos(a) * d), alvo.y + 1, (int) (alvo.z + Math.sin(a) * d));
            Infectado f = b == null ? null : Gentes.INFECTADO.get().create(n);
            if (f == null) continue;
            f.moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 0, 0);
            f.finalizeSpawn(n, n.getCurrentDifficultyAt(b), net.minecraft.world.entity.MobSpawnType.EVENT, null);
            f.setTarget(j);
            n.addFreshEntity(f);
        }
        o.total = o.gente.size();
        ONDAS.put(alvo.id, o);
        n.playSound(null, j.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 40, 0.8F);
        j.sendSystemMessage(Component.literal(de.nome + " chegou com " + o.total + " soldados" + (o.carros.isEmpty() ? "" : " e " + o.carros.size() + (o.carros.size() == 1 ? " carro" : " carros")) + ". Vêm por dois lados. Não deixe que cheguem ao trono!").withStyle(ChatFormatting.RED));
        tocarSino(n, alvo, j);
        return o.total;
    }

    /** Chama todos os aliados que estão no reino para perto do trono. Devolve quantos ouviram. */
    static int tocarSino(ServerLevel n, Reino r, ServerPlayer j) {
        n.playSound(null, new BlockPos(r.x, r.y + 2, r.z), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 6, 0.9F);
        List<Sobrevivente> l = n.getEntitiesOfClass(Sobrevivente.class, new AABB(r.x, r.y, r.z, r.x, r.y, r.z).inflate(r.raio + 30, 30, r.raio + 30), s -> s.papel == Papel.ALIADO && !s.traidor && s.senhor != null && s.senhor.toString().equals(r.dono) && !s.seguindo);
        for (int i = 0; i < l.size(); i++) {
            Sobrevivente s = l.get(i);
            s.construtor = false;
            double a = i * 2.39996;
            BlockPos b = Populacao.achar(n, r.x + (int) Math.round(Math.cos(a) * 6), r.y, r.z + (int) Math.round(Math.sin(a) * 6));
            if (b == null) continue;
            s.restrictTo(b, 8);
            s.getNavigation().moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 1.2);
        }
        return l.size();
    }

    static void segundo(ServerLevel n, Mundo m) {
        for (Map.Entry<String, Onda> e : new ArrayList<>(ONDAS.entrySet())) {
            Onda o = e.getValue();
            Reino r = m.reinos.get(e.getKey()), de = m.reinos.get(o.de);
            ServerPlayer j = r == null || !r.deJogador() ? null : n.getServer().getPlayerList().getPlayer(java.util.UUID.fromString(r.dono));
            o.gente.removeIf(s -> !s.isAlive() || s.isRemoved() || s.rendido || s.papel != Papel.SOLDADO);
            if (r == null || de == null || j == null || j.level() != n) {
                // Sem rei para defender não há batalha: a conta do dia resolve o resto.
                acabar(e.getKey(), o);
                continue;
            }
            o.segundos++;
            o.barra.setName(Component.literal("Ataque de " + de.nome + ": " + o.gente.size() + " de " + o.total));
            o.barra.setProgress(Math.max(0, Math.min(1, o.gente.size() / (float) o.total)));
            for (ServerPlayer p : n.players()) if (Math.hypot(p.getX() - r.x, p.getZ() - r.z) < r.raio + 60) o.barra.addPlayer(p);
            else o.barra.removePlayer(p);
            if (o.gente.size() <= o.total / 5) {
                vencer(n, m, r, de, o, j);
                continue;
            }
            if (o.segundos > PACIENCIA) {
                acabar(r.id, o);
                r.tensao = Math.max(0, r.tensao - 5);
                if (de == m.livres()) {
                    Coroa.ondaVencida(n, m, r, j);
                    continue;
                }
                Poder.anunciar(n.getServer(), de.nome + " cansou diante dos muros de " + r.nome + " e foi embora");
                continue;
            }
            sapar(n, m, r, de, o, j);
            int perto = 0;
            for (Sobrevivente s : o.gente) {
                if (s.sapador) continue;
                if (s.distanceToSqr(r.x, r.y, r.z) < 81) perto++;
                else if (o.segundos % 3 == 0) avancar(n, s, r);
            }
            boolean guardado = j.isAlive() && j.distanceToSqr(r.x, r.y, r.z) < 144;
            o.noTrono = perto >= 3 && !guardado ? o.noTrono + 1 : 0;
            if (o.noTrono > 0) j.displayClientMessage(Component.literal("Eles estão no seu trono! Volte em " + (SAQUE - o.noTrono) + " s ou levam tudo").withStyle(ChatFormatting.RED), true);
            if (o.noTrono >= SAQUE) saquear(n, m, r, de, o, j);
        }
    }

    /** Um deles corre até o muro com a carga. Derrubado antes do estouro, a carga se perde; eles trouxeram três. */
    private static void sapar(ServerLevel n, Mundo m, Reino r, Reino de, Onda o, ServerPlayer j) {
        if (r.brecha || r.grau() < 0 || de.carga() < r.grau()) return;
        if (o.sapador != null && !o.gente.contains(o.sapador)) {
            o.sapador = null;
            o.pavio = -1;
            o.prazo = o.segundos + 15;
            j.sendSystemMessage(Component.literal("O sapador caiu antes do estouro." + (o.tentativas < 3 ? " Eles têm outra carga." : " Era a última carga deles.")).withStyle(ChatFormatting.GREEN));
        }
        if (o.sapador == null) {
            if (o.tentativas >= 3 || o.segundos < Math.max(12, o.prazo)) return;
            for (Sobrevivente s : o.gente) {
                if (s.isPassenger()) continue;
                o.muro = br.aquiaindacresce.guerra.Brechas.ponto(n, r, Math.atan2(s.getZ() - r.z, s.getX() - r.x));
                if (o.muro == null) return;
                o.sapador = s;
                break;
            }
            if (o.sapador == null) return;
            o.tentativas++;
            o.prazo = o.segundos + 60;
            o.sapador.sapador = true;
            o.sapador.clearRestriction();
            o.sapador.setTarget(null);
            o.sapador.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TNT));
            o.sapador.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 1200, 0, false, false));
            j.sendSystemMessage(Component.literal("Um deles corre para a muralha com uma carga. Derrube-o antes que ela estoure!").withStyle(ChatFormatting.RED));
        }
        Sobrevivente s = o.sapador;
        double d = Math.hypot(s.getX() - o.muro.getX() - 0.5, s.getZ() - o.muro.getZ() - 0.5);
        if (o.pavio < 0) {
            // Reino no alto: do pé do barranco não se sobe, e a carga vai dali mesmo.
            var c = s.getNavigation().getPath();
            boolean barranco = d < 10 && s.onGround() && s.getY() < o.muro.getY() - 2 && s.getNavigation().isDone() && c != null && !c.canReach();
            if (d > 3.5 && !barranco) {
                s.getNavigation().moveTo(o.muro.getX() + 0.5, o.muro.getY(), o.muro.getZ() + 0.5, 3, 1.25);
                if (o.segundos > o.prazo) soltar(o);
                return;
            }
            o.pavio = 6;
        }
        s.getNavigation().stop();
        s.swing(net.minecraft.world.InteractionHand.OFF_HAND);
        n.playSound(null, o.muro, SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 3, 0.8F + (6 - o.pavio) * 0.12F);
        n.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, s.getX(), s.getY() + 1, s.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
        if (o.pavio-- > 0) return;
        BlockPos muro = o.muro;
        soltar(o);
        if (br.aquiaindacresce.guerra.Brechas.estourar(n, m, r, muro, true) > 0)
            j.sendSystemMessage(Component.literal("Abriram uma brecha na muralha! Segure o buraco. Depois, conserte em Obras ou com as próprias mãos.").withStyle(ChatFormatting.RED));
    }

    private static void soltar(Onda o) {
        o.sapador.sapador = false;
        o.sapador.removeEffect(net.minecraft.world.effect.MobEffects.GLOWING);
        o.sapador.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        o.sapador = null;
        o.pavio = -1;
        o.prazo = o.segundos + 15;
    }

    /** Quem está indo estourar o muro deste reino agora. Nulo quando ninguém. */
    public static Sobrevivente sapador(Reino r) {
        Onda o = ONDAS.get(r.id);
        return o == null ? null : o.sapador;
    }

    /** Quem não tem ninguém para atirar anda para o trono, e porta fechada não segura ninguém. */
    private static void avancar(ServerLevel n, Sobrevivente s, Reino r) {
        LivingEntity alvo = s.getTarget();
        if (alvo == null || !s.getSensing().hasLineOfSight(alvo)) s.getNavigation().moveTo(r.x + 0.5, r.y, r.z + 0.5, 1.05);
        BlockPos b = s.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(b.offset(-1, 0, -1), b.offset(1, 1, 1))) {
            BlockState q = n.getBlockState(p);
            if (!(q.getBlock() instanceof DoorBlock) && !(q.getBlock() instanceof FenceGateBlock) && !q.is(Blocos.BARRICADA.get())) continue;
            if (s.getRandom().nextInt(4) == 0) n.destroyBlock(p.immutable(), true, s);
            else n.playSound(null, p, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 1, 0.8F);
            s.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            return;
        }
    }

    private static void acabar(String reino, Onda o) {
        ONDAS.remove(reino);
        o.barra.removeAllPlayers();
        for (Sobrevivente s : o.gente) s.discard();
        for (Carro q : o.carros) {
            // O carro que você tomou no meio da briga fica com você.
            if (!q.isAlive() || q.reino.isEmpty()) continue;
            q.getPassengers().forEach(x -> { if (x instanceof Sobrevivente) x.discard(); });
            q.ejectPassengers();
            q.discard();
        }
    }

    private static void vencer(ServerLevel n, Mundo m, Reino r, Reino de, Onda o, ServerPlayer j) {
        acabar(r.id, o);
        if (de == m.livres()) {
            n.playSound(null, j.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 30, 1.3F);
            Coroa.ondaVencida(n, m, r, j);
            return;
        }
        int f = Math.min(de.fichas, 12 + 6 * de.nivel), s = 10 * de.nivel;
        de.fichas -= f;
        r.fichas += f;
        r.sucata += s;
        r.tensao = Math.max(0, r.tensao - 15);
        m.fama(r.dono).mudar(6, 0);
        n.playSound(null, j.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 30, 1.3F);
        Poder.anunciar(n.getServer(), r.nome + " segurou o ataque de " + de.nome);
        j.sendSystemMessage(Component.literal("Os que sobraram fugiram. O que deixaram para trás foi para o cofre: " + f + " fichas e " + s + " de sucata.").withStyle(ChatFormatting.GOLD));
    }

    private static void saquear(ServerLevel n, Mundo m, Reino r, Reino de, Onda o, ServerPlayer j) {
        acabar(r.id, o);
        int c = r.comida / 3, s = r.sucata / 3, f = r.fichas / 3;
        r.comida -= c;
        r.sucata -= s;
        r.fichas -= f;
        de.comida += c;
        de.sucata += s;
        de.fichas += f;
        r.tensao = Math.min(100, r.tensao + 20);
        Poder.anunciar(n.getServer(), de.nome + " saqueou " + r.nome);
        if (de == m.livres()) Coroa.perdeu(n, m, r, j);
        j.sendSystemMessage(Component.literal("Levaram " + c + " de comida, " + s + " de sucata e " + f + " fichas do cofre. O povo viu o rei falhar.").withStyle(ChatFormatting.RED));
    }
}
