package br.aquiaindacresce.gente;

import br.aquiaindacresce.guerra.Carro;
import br.aquiaindacresce.guerra.Guerra;
import br.aquiaindacresce.poder.Encontro;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import br.aquiaindacresce.rede.EstadoDoMapa;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.levelgen.Heightmap;

/** A guerra entre os reis da ilha, de verdade: quem chegar perto na hora vê os dois exércitos lutando e pode entrar no meio. */
public final class Frente {
    private Frente() {}

    /** Horas do dia em que se luta, distância em que começa, e segundos até o mais fraco ceder. */
    private static final int COMECO = 2000, FIM = 12500, PERTO = 90, LONGE = 420, DURA = 260, SAIDA = 12;
    /** Quantos lutam de cada lado ao mesmo tempo, e de quantos em quantos segundos entra reserva. */
    private static final int EM_CAMPO = 10, LEVA = 6;

    private static final class Campo {
        /** 0 ataca, 1 defende. */
        final List<List<Sobrevivente>> lados = List.of(new ArrayList<>(), new ArrayList<>());
        final List<Carro> carros = new ArrayList<>();
        final int[] total = new int[2], reserva = new int[2];
        /** Quantos de cada lado cada jogador derrubou. */
        final Map<UUID, int[]> maos = new HashMap<>();
        final ServerBossEvent barra = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        int segundos, saida = -1;
        /** De que lado vem quem ataca. */
        double rumo;
        /** Vencedores que ainda vão estourar o muro de quem perdeu. */
        Reino alvo;
        BlockPos muro;
    }

    private static final Map<Encontro, Campo> CAMPOS = new HashMap<>();

    public static void zerar() {
        CAMPOS.values().forEach(c -> c.barra.removeAllPlayers());
        CAMPOS.clear();
    }

    /** Os que ainda lutam de um lado: 0 ataca, 1 defende. Vazio quando a batalha não está em campo. */
    public static List<Sobrevivente> lado(Encontro e, int i) {
        Campo c = CAMPOS.get(e);
        return c == null ? List.of() : List.copyOf(c.lados.get(i));
    }

    /** A tropa vencedora ainda está a caminho do muro deste reino? */
    static boolean noMuro(Reino r) {
        for (Campo c : CAMPOS.values()) if (c.alvo == r) return true;
        return false;
    }

    private static void aoMuro(ServerLevel n, Mundo m, Campo c) {
        if (c.alvo == null) return;
        boolean chegou = false;
        for (Sobrevivente s : c.lados.get(0)) {
            if (Math.hypot(s.getX() - c.muro.getX(), s.getZ() - c.muro.getZ()) < 7) chegou = true;
            else if (s.getTarget() == null || !s.getTarget().isAlive()) s.getNavigation().moveTo(c.muro.getX(), c.muro.getY(), c.muro.getZ(), 4, 1.2);
        }
        if (!chegou && c.saida > 0) return;
        Reino r = c.alvo;
        c.alvo = null;
        br.aquiaindacresce.guerra.Brechas.pendente(n, m, r, true);
        c.saida = Math.min(c.saida, SAIDA);
    }

    static void segundo(ServerLevel n, Mundo m) {
        long h = n.getDayTime() % 24000;
        for (Encontro e : new ArrayList<>(m.encontros)) {
            if (e.falta > 0 || CAMPOS.containsKey(e)) continue;
            if (h >= FIM) {
                m.resolver(e, new Random(n.getRandom().nextLong())).forEach(x -> Poder.anunciar(n.getServer(), x.texto()));
                continue;
            }
            if (h < COMECO) continue;
            double d = Double.MAX_VALUE;
            for (ServerPlayer j : n.players()) if (!j.isSpectator()) {
                double v = Math.hypot(j.getX() - e.x, j.getZ() - e.z);
                d = Math.min(d, v);
                // Canhão ao longe: o caminho se acha de ouvido.
                if (v >= PERTO && v < LONGE && n.getRandom().nextInt(4) == 0) j.playNotifySound(SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, (float) (0.35 * (1 - v / LONGE)) + 0.05F, 0.5F + n.getRandom().nextFloat() * 0.3F);
            }
            if (d < PERTO) comecar(n, m, e);
        }
        for (Encontro e : new ArrayList<>(CAMPOS.keySet())) lutar(n, m, e, CAMPOS.get(e));
    }

    private static void comecar(ServerLevel n, Mundo m, Encontro e) {
        Reino[] r = {m.reinos.get(e.de), m.reinos.get(e.contra)};
        if (r[0] == null || r[1] == null) return;
        Campo c = new Campo();
        c.rumo = Math.atan2(r[0].z - e.z, r[0].x - e.x);
        for (int i = 0; i < 2; i++) {
            double a = c.rumo + i * Math.PI;
            int quantos = Math.min(26, 8 + r[i].forca / 2), frente = Math.min(EM_CAMPO, quantos);
            for (int k = 0; k < frente; k++) entrar(n, e, c, r[i], i, 17 + k / 5 * 4 + n.getRandom().nextInt(3), (k % 5 - 2) * 5);
            c.reserva[i] = quantos - frente;
            c.total[i] = c.lados.get(i).size() + c.reserva[i];
            if (r[i].carros < 2) continue;
            int x = (int) (e.x + Math.cos(a) * 28), z = (int) (e.z + Math.sin(a) * 28);
            BlockPos b = n.hasChunk(x >> 4, z >> 4) ? Populacao.praca(n, x, n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z, 2) : null;
            Carro q = b == null ? null : (r[i].blindado() ? Guerra.BLINDADO : Guerra.CARRO).get().create(n);
            if (q == null) continue;
            q.moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 0, 0);
            q.reino = r[i].id;
            q.tropa = true;
            n.addFreshEntity(q);
            Populacao.tripular(n, q, r[i], null);
            c.carros.add(q);
        }
        if (c.lados.get(0).size() < 3 || c.lados.get(1).size() < 3) {
            // Lugar ruim para formar linha: tenta de novo quando quem olha andar um pouco.
            for (List<Sobrevivente> l : c.lados) l.forEach(Sobrevivente::discard);
            recolher(c);
            return;
        }
        CAMPOS.put(e, c);
        n.playSound(null, new BlockPos(e.x, n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, e.x, e.z), e.z), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 40, 0.9F);
        for (ServerPlayer j : n.players()) if (Math.hypot(j.getX() - e.x, j.getZ() - e.z) < 130)
            j.sendSystemMessage(Component.literal(r[0].nome + " e " + r[1].nome + " estão se matando logo ali. Você pode ficar olhando, ou escolher um lado.").withStyle(ChatFormatting.GOLD));
    }

    /** Põe um soldado na linha, a tantos blocos do meio e tantos para o lado. */
    private static void entrar(ServerLevel n, Encontro e, Campo c, Reino r, int i, double fila, double ao) {
        double a = c.rumo + i * Math.PI;
        Sobrevivente s = Populacao.criar(n, (int) (e.x + Math.cos(a) * fila - Math.sin(a) * ao), (int) (e.z + Math.sin(a) * fila + Math.cos(a) * ao), Papel.SOLDADO, r.id);
        if (s == null) return;
        int k = c.lados.get(i).size();
        s.tropa = s.emBatalha = true;
        s.treino = r.treino((r.nivel - 1) * 2);
        s.equipar(k < r.armaduras, k < r.armas);
        s.restrictTo(new BlockPos(e.x, s.getBlockY(), e.z), 36);
        c.lados.get(i).add(s);
    }

    /** Quem está atrás entra no lugar de quem caiu. */
    private static void reforcar(ServerLevel n, Encontro e, Campo c, Reino r, int i) {
        for (int k = 0; k < 4 && c.reserva[i] > 0 && c.lados.get(i).size() < EM_CAMPO; k++) {
            c.reserva[i]--;
            entrar(n, e, c, r, i, 27 + n.getRandom().nextInt(4), (k - 1.5) * 5);
        }
    }

    /** Morteiro caindo no meio: barulho e fumaça, sem ferir ninguém. */
    private static void morteiro(ServerLevel n, Encontro e) {
        int x = e.x + n.getRandom().nextInt(45) - 22, z = e.z + n.getRandom().nextInt(45) - 22;
        if (!n.hasChunk(x >> 4, z >> 4)) return;
        int y = n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        n.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 0.5, z, 1, 0, 0, 0, 0);
        n.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, x, y + 0.5, z, 12, 0.8, 0.5, 0.8, 0.02);
        n.playSound(null, new BlockPos(x, y, z), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, 4, 0.6F + n.getRandom().nextFloat() * 0.3F);
    }

    private static void recolher(Campo c) {
        c.barra.removeAllPlayers();
        for (Carro q : c.carros) {
            // Carro que alguém tomou na confusão fica com quem tomou.
            if (!q.isAlive() || q.reino.isEmpty()) continue;
            q.getPassengers().forEach(x -> { if (x instanceof Sobrevivente) x.discard(); });
            q.ejectPassengers();
            q.discard();
        }
    }

    private static void sumir(ServerLevel n, Campo c) {
        for (List<Sobrevivente> l : c.lados) for (Sobrevivente s : l) if (s.isAlive() && !s.isRemoved() && !s.rendido && s.papel == Papel.SOLDADO) {
            n.sendParticles(ParticleTypes.POOF, s.getX(), s.getY() + 1, s.getZ(), 8, 0.3, 0.6, 0.3, 0.02);
            s.discard();
        }
        recolher(c);
    }

    private static void lutar(ServerLevel n, Mundo m, Encontro e, Campo c) {
        c.segundos++;
        for (List<Sobrevivente> l : c.lados) l.removeIf(s -> !s.isAlive() || s.isRemoved() || s.rendido || s.papel != Papel.SOLDADO);
        if (c.saida >= 0) {
            aoMuro(n, m, c);
            if (c.saida-- == 0) {
                CAMPOS.remove(e);
                sumir(n, c);
            }
            return;
        }
        Reino a = m.reinos.get(e.de), d = m.reinos.get(e.contra);
        if (a == null || d == null || !m.encontros.contains(e)) {
            CAMPOS.remove(e);
            sumir(n, c);
            return;
        }
        if (c.segundos % LEVA == 0) {
            reforcar(n, e, c, a, 0);
            reforcar(n, e, c, d, 1);
        }
        if (n.getRandom().nextInt(4) == 0) morteiro(n, e);
        int ta = c.lados.get(0).size() + c.reserva[0], td = c.lados.get(1).size() + c.reserva[1];
        double va = ta / (double) c.total[0], vd = td / (double) c.total[1];
        boolean publico = false;
        for (ServerPlayer j : n.players()) {
            double v = Math.hypot(j.getX() - e.x, j.getZ() - e.z);
            publico |= v < 150;
            if (v < 110) c.barra.addPlayer(j);
            else c.barra.removePlayer(j);
        }
        c.barra.setName(Component.literal(a.nome + " " + ta + "  x  " + td + " " + d.nome));
        c.barra.setProgress((float) (va + vd == 0 ? 0.5 : va / (va + vd)));
        if (Math.min(va, vd) <= 0.2 || c.segundos > DURA || !publico) {
            acabar(n, m, e, c, a, d, va == vd ? n.getRandom().nextBoolean() : va > vd);
            return;
        }
        for (int i = 0; i < 2; i++) for (Sobrevivente s : c.lados.get(i)) {
            if (s.getTarget() != null && s.getTarget().isAlive()) continue;
            c.lados.get(1 - i).stream().min(Comparator.comparingDouble(s::distanceToSqr)).ifPresent(s::setTarget);
        }
    }

    private static void acabar(ServerLevel n, Mundo m, Encontro e, Campo c, Reino a, Reino d, boolean venceu) {
        Reino ganhou = venceu ? a : d, perdeu = venceu ? d : a;
        m.encerrar(e, venceu, new Random(n.getRandom().nextLong())).forEach(x -> Poder.anunciar(n.getServer(), x.texto()));
        int w = venceu ? 0 : 1;
        c.maos.forEach((id, v) -> {
            ServerPlayer j = n.getServer().getPlayerList().getPlayer(id);
            // Derrubou dos dois lados: ninguém agradece.
            if (j == null || v[0] > 0 && v[1] > 0) return;
            int lado = v[1] > 0 ? 0 : 1, q = v[1 - lado];
            Reino r = lado == 0 ? a : d;
            if (q < 2 || r.dono.equals(id.toString())) return;
            boolean certo = lado == w;
            m.mudarRespeito(id.toString(), r.id, certo ? 20 : 10);
            m.fama(id.toString()).mudar(certo ? 5 : 2, 0);
            int f = certo ? Math.min(r.fichas, 8 + 4 * r.nivel) : 0;
            r.fichas -= f;
            if (f > 0) br.aquiaindacresce.armas.Bolso.dar(j, br.aquiaindacresce.armas.Armas.FICHA.get(), f);
            j.sendSystemMessage(Component.literal(certo ? r.nome + " viu de que lado você estava. " + f + " fichas e o respeito de " + r.rei + "." : r.nome + " perdeu, mas não vai esquecer quem ajudou.").withStyle(ChatFormatting.GOLD));
        });
        c.barra.removeAllPlayers();
        c.saida = SAIDA;
        if (venceu && m.estouros.containsKey(d.id)) {
            c.muro = br.aquiaindacresce.guerra.Brechas.ponto(n, d, Math.atan2(a.z - d.z, a.x - d.x));
            if (c.muro != null) {
                c.alvo = d;
                c.saida = 70;
            }
        }
        for (Sobrevivente s : c.lados.get(w)) {
            s.setTarget(null);
            s.clearRestriction();
            s.getNavigation().moveTo(ganhou.x, ganhou.y, ganhou.z, 1);
        }
        // Quem perdeu corre para casa.
        for (Sobrevivente s : c.lados.get(1 - w)) {
            s.setTarget(null);
            s.clearRestriction();
            s.getNavigation().moveTo(perdeu.x, perdeu.y, perdeu.z, 1.35);
        }
    }

    /** Alguém caiu. Se foi na batalha e pela mão de um jogador, os dois lados viram. */
    static void morreu(Sobrevivente s, ServerPlayer culpado) {
        if (culpado == null) return;
        for (Campo c : CAMPOS.values()) for (int i = 0; i < 2; i++) if (c.lados.get(i).contains(s)) c.maos.computeIfAbsent(culpado.getUUID(), k -> new int[2])[i]++;
    }

    public static void pontos(ServerPlayer j, Mundo m, List<EstadoDoMapa.Ponto> l) {
        for (Encontro e : m.encontros) {
            Reino a = m.reinos.get(e.de), d = m.reinos.get(e.contra);
            if (a != null && d != null) l.add(new EstadoDoMapa.Ponto(3, "Batalha: " + a.nome + " contra " + d.nome + (e.falta > 0 ? ", amanhã" : CAMPOS.containsKey(e) ? ", agora" : ", hoje"), e.x, br.aquiaindacresce.mundo.Ilha.altura(e.x, e.z), e.z));
        }
    }
}
