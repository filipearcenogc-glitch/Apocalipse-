package br.aquiaindacresce.gente;

import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import br.aquiaindacresce.poder.Rival;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** O {@link Rival} em carne e osso: segue, fala, luta, foge ferido e volta. */
public final class Rivalidade {
    private Rivalidade() {}

    /** Segundos entre o aviso e ele aparecer, e até desistir da caçada. */
    private static final int AVISO = 12, PACIENCIA = 300;

    private static final class Cacada {
        Sobrevivente chefe;
        final List<Sobrevivente> bando = new ArrayList<>();
        int segundos;
        boolean falou;
    }

    private static final Map<UUID, Cacada> CACADAS = new HashMap<>();

    public static void zerar() {
        CACADAS.clear();
    }

    /** O rival que está em campo atrás deste jogador, ou nulo. */
    public static Sobrevivente emCampo(ServerPlayer j) {
        Cacada c = CACADAS.get(j.getUUID());
        return c == null ? null : c.chefe;
    }

    static void dia(ServerPlayer j, Mundo m) {
        Rival r = m.novoRival(j.getStringUUID(), new Random(j.getRandom().nextLong()));
        if (r != null) j.sendSystemMessage(Component.literal("Um caçador chamado " + r.nome + " anda perguntando por você nas estradas.").withStyle(ChatFormatting.DARK_RED));
    }

    static void segundo(ServerLevel n, Mundo m) {
        for (ServerPlayer j : n.players()) {
            Rival r = m.rivais.get(j.getStringUUID());
            if (r == null || CACADAS.containsKey(j.getUUID()) || r.volta > m.ultimoDia || !naEstrada(j, m) || n.getRandom().nextInt(90) != 0) continue;
            comecar(j);
        }
        for (UUID id : new ArrayList<>(CACADAS.keySet())) tocar(n, m, id, CACADAS.get(id));
    }

    /** Ele ataca longe de muro e de testemunha: nunca dentro de um reino, nem em noite de terror. */
    private static boolean naEstrada(ServerPlayer j, Mundo m) {
        return j.isAlive() && !j.isCreative() && !j.isSpectator() && m.em(j.getX(), j.getZ()) == null && !Terror.ativo() && !Jardim.dentro(j.getBlockX(), j.getBlockZ());
    }

    /** O aviso vem antes do tiro. */
    public static void comecar(ServerPlayer j) {
        if (CACADAS.containsKey(j.getUUID())) return;
        CACADAS.put(j.getUUID(), new Cacada());
        j.sendSystemMessage(Component.literal("Os pássaros calaram. Alguém está seguindo você.").withStyle(ChatFormatting.DARK_RED));
        j.playNotifySound(SoundEvents.AMBIENT_CAVE.value(), SoundSource.HOSTILE, 1, 0.7F);
    }

    private static void tocar(ServerLevel n, Mundo m, UUID id, Cacada c) {
        ServerPlayer j = n.getServer().getPlayerList().getPlayer(id);
        Rival r = m.rivais.get(id.toString());
        c.segundos++;
        if (r == null || j == null || j.level() != n || c.chefe != null && (c.chefe.isRemoved() || j.distanceTo(c.chefe) > 110)) {
            sumir(n, id, c);
            return;
        }
        if (c.chefe == null) {
            if (c.segundos >= AVISO && (!chegar(n, j, r, c) && c.segundos > AVISO + 20)) CACADAS.remove(id);
            return;
        }
        if (!j.isAlive()) return;
        if (c.segundos > PACIENCIA && j.distanceTo(c.chefe) > 20) {
            r.volta = m.ultimoDia + 1;
            j.sendSystemMessage(Component.literal(r.nome + " perdeu o seu rastro. Por hoje.").withStyle(ChatFormatting.GRAY));
            sumir(n, id, c);
            return;
        }
        if (!c.falou && j.distanceTo(c.chefe) < 40 && c.chefe.getSensing().hasLineOfSight(j)) {
            c.falou = true;
            Reino meu = m.reinoDe(id.toString());
            dizer(j, r, r.fala(j.getGameProfile().getName(), meu == null ? "" : meu.nome, r.vitorias > 0 && r.ganhouPorUltimo));
        }
        for (Sobrevivente s : com(c)) {
            if (!s.isAlive() || s.rendido || s.presa == null) continue;
            if (!(s.getTarget() instanceof ServerPlayer) && (s.getTarget() == null || s == c.chefe) && s.inimigo(j)) s.setTarget(j);
            if (!s.getSensing().hasLineOfSight(j)) s.getNavigation().moveTo(j, 1.1);
        }
    }

    private static List<Sobrevivente> com(Cacada c) {
        List<Sobrevivente> l = new ArrayList<>(c.bando);
        if (c.chefe != null) l.add(c.chefe);
        return l;
    }

    private static void dizer(ServerPlayer j, Rival r, String t) {
        j.sendSystemMessage(Component.literal(r.apelido() + ": ").withStyle(ChatFormatting.DARK_RED).append(Component.literal(t).withStyle(ChatFormatting.GRAY)));
    }

    /** Surge atrás de quem está olhando para a frente. */
    private static boolean chegar(ServerLevel n, ServerPlayer j, Rival r, Cacada c) {
        for (int t = 0; t < 24 && c.chefe == null; t++) {
            double a = Math.toRadians(j.getYRot() - 90 + (n.getRandom().nextDouble() - 0.5) * (60 + t * 14)), d = 30 + n.getRandom().nextInt(14);
            c.chefe = nascer(n, j, r, (int) (j.getX() + Math.cos(a) * d), (int) (j.getZ() + Math.sin(a) * d));
        }
        if (c.chefe == null) return false;
        for (int i = 0; i < r.bando(); i++) {
            Sobrevivente s = Populacao.criar(n, c.chefe.getBlockX() + n.getRandom().nextInt(7) - 3, c.chefe.getBlockZ() + n.getRandom().nextInt(7) - 3, Papel.SAQUEADOR, "");
            if (s == null) continue;
            s.cacar(j);
            c.bando.add(s);
        }
        return true;
    }

    /** O rival deste jogador, de pé em um lugar. Nulo quando não há chão. */
    static Sobrevivente nascer(ServerLevel n, ServerPlayer j, Rival r, int x, int z) {
        if (Math.abs(n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - j.getY()) > 16) return null;
        Sobrevivente s = Populacao.criar(n, x, z, Papel.SAQUEADOR, "");
        if (s == null) return null;
        s.virarRival(r, j);
        return s;
    }

    private static void sumir(ServerLevel n, UUID id, Cacada c) {
        CACADAS.remove(id);
        for (Sobrevivente s : com(c)) if (s.isAlive() && s.presa != null) s.discard();
    }

    static Rival.Marca marca(DamageSource d) {
        if (d.is(DamageTypeTags.IS_EXPLOSION)) return Rival.Marca.EXPLOSAO;
        if (d.is(DamageTypeTags.IS_FIRE)) return Rival.Marca.FOGO;
        if (d.is(DamageTypeTags.IS_FALL)) return Rival.Marca.QUEDA;
        if (d.getEntity() instanceof Monster) return Rival.Marca.BICHO;
        return d.is(Arma.BALA) || d.is(DamageTypeTags.IS_PROJECTILE) ? Rival.Marca.BALA : Rival.Marca.LAMINA;
    }

    static Rival de(Sobrevivente s) {
        return s.rival && s.presa != null ? s.mundo().rivais.get(s.presa.toString()) : null;
    }

    /** Fumaça no chão, e quando ela baixa não há mais ninguém. */
    static void fugir(Sobrevivente s, DamageSource d) {
        Rival r = de(s);
        ServerLevel n = (ServerLevel) s.level();
        if (r == null) return;
        Rival.Marca q = marca(d);
        r.ganhouPorUltimo = false;
        r.escapou(q, s.mundo().ultimoDia, new Random(s.getRandom().nextLong()));
        n.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, s.getX(), s.getY() + 1, s.getZ(), 60, 0.8, 0.9, 0.8, 0.02);
        n.sendParticles(ParticleTypes.LARGE_SMOKE, s.getX(), s.getY() + 1, s.getZ(), 80, 0.9, 0.9, 0.9, 0.03);
        n.playSound(null, s.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 2, 0.6F);
        ServerPlayer j = n.getServer().getPlayerList().getPlayer(s.presa);
        if (j != null) {
            dizer(j, r, r.foge() ? "Isto não acabou!" : "Da próxima vez, um de nós fica no chão.");
            j.sendSystemMessage(Component.literal(r.nome + " escapou na fumaça. Ele vai voltar, e vai voltar mais forte.").withStyle(ChatFormatting.YELLOW));
            s.mundo().fama(j.getStringUUID()).mudar(3, 0);
        }
        Cacada c = CACADAS.get(s.presa);
        if (c != null && c.chefe == s) {
            CACADAS.remove(s.presa);
            for (Sobrevivente b : c.bando) if (b.isAlive()) b.debandar();
        }
        s.discard();
    }

    /** Dessa vez não houve fumaça. */
    static void morreu(Sobrevivente s, DamageSource d) {
        Rival r = de(s);
        if (r == null) return;
        ServerLevel n = (ServerLevel) s.level();
        Mundo m = s.mundo();
        String id = s.presa.toString();
        s.spawnAtLocation(new ItemStack(Armas.FICHA.get(), 20 + 8 * r.nivel));
        s.spawnAtLocation(new ItemStack(Armas.PECA.get(), 2 + r.nivel / 2));
        s.spawnAtLocation(new ItemStack(Diversos.PEDACO_DE_MAPA.get()));
        String nome = m.fama(id).nome;
        m.rivalMorreu(id, new Random(s.getRandom().nextLong()));
        Poder.anunciar(n.getServer(), r.apelido() + ", o caçador que perseguia " + nome + ", está morto");
        ServerPlayer j = n.getServer().getPlayerList().getPlayer(s.presa);
        if (j != null) j.sendSystemMessage(Component.literal("A arma dele é sua. Dizem que ele tinha um irmão.").withStyle(ChatFormatting.GOLD));
        Cacada c = CACADAS.get(s.presa);
        if (c != null && c.chefe == s) {
            CACADAS.remove(s.presa);
            for (Sobrevivente b : c.bando) if (b.isAlive()) b.debandar();
        }
    }

    /** A presa caiu. Se foi com ele por perto, a conta é dele. */
    static void presaMorreu(ServerPlayer j, Mundo m) {
        Cacada c = CACADAS.get(j.getUUID());
        Rival r = m.rivais.get(j.getStringUUID());
        if (c == null || r == null || c.chefe == null || !c.chefe.isAlive()) return;
        r.ganhouPorUltimo = true;
        r.venceu(m.ultimoDia, new Random(j.getRandom().nextLong()));
        dizer(j, r, "Levanta, " + j.getGameProfile().getName() + ". Ainda quero brincar mais.");
        m.fama(j.getStringUUID()).mudar(-5, 0);
        Poder.anunciar(j.server, r.apelido() + " deixou " + j.getGameProfile().getName() + " no chão");
        sumir(j.serverLevel(), j.getUUID(), c);
    }
}
