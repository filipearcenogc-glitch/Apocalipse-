package br.aquiaindacresce.gente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bomba;
import br.aquiaindacresce.guerra.Brechas;
import br.aquiaindacresce.guerra.Carro;
import br.aquiaindacresce.guerra.Guerra;
import br.aquiaindacresce.guerra.Maquina;
import br.aquiaindacresce.guerra.PortaoBlock;
import br.aquiaindacresce.maquinas.Blocos;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Reinos;
import br.aquiaindacresce.poder.Campanha;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Infiltrado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** A segurança dos cinco reinos: vigias na muralha, carros na frente, portões que se fecham, quem entra armado, quem é visto e o alarme. */
@EventBusSubscriber(modid = AquiAindaCresce.ID)
public final class Vigilancia {
    private Vigilancia() {}

    private static final int DIA = 24000, ALARME = 1800, PRAZO = 12;
    /** Reino → até quando dura o alarme. Portão → até quando fica aberto; quanto ainda aguenta. */
    private static final Map<String, Long> ALARMES = new HashMap<>(), ABERTOS = new HashMap<>();
    private static final Map<String, Float> LATARIA = new HashMap<>();
    /** Segundos de aviso que cada um já gastou dentro dos muros com arma na mão. */
    private static final Map<UUID, Integer> AVISOS = new HashMap<>();
    /** Quem acabou de fazer barulho, e até quando. */
    private static final Map<UUID, Long> BARULHO = new HashMap<>();

    @SubscribeEvent
    public static void parou(ServerStoppedEvent e) {
        zerar();
    }

    public static void zerar() {
        for (Map<?, ?> m : List.of(ALARMES, ABERTOS, LATARIA, AVISOS, BARULHO)) m.clear();
        Moradores.zerar();
        Defesa.zerar();
        Rivalidade.zerar();
        Frente.zerar();
        Terror.zerar();
        Coroa.zerar();
        Caravanas.zerar();
        Rastro.zerar();
        br.aquiaindacresce.obras.Crescimento.zerar();
    }

    private static void avisar(ServerPlayer j, String t, ChatFormatting c) {
        j.displayClientMessage(Component.literal(t).withStyle(c), true);
    }

    public static boolean noite(ServerLevel n) {
        long h = n.getDayTime() % DIA;
        return h >= 13000 && h < 23000;
    }

    // ---------------------------------------------------------------- um segundo num reino com gente por perto

    static void segundo(ServerLevel n, Mundo m, Reino r) {
        Ilha.Sitio s = r.novo() ? null : Reinos.sitio(r.x, r.z);
        if (s == null) return;
        Brechas.consertar(n, m, r);
        List<int[]> l = Reinos.entradas(s);
        for (int i = 0; i < l.size(); i++) portao(n, m, r, s, l.get(i), i);
        String c = "r:" + r.id + ":";
        vigias(n, m, r, s, c);
        frente(n, m, r, l, c);
    }

    // ---------------------------------------------------------------- vigias

    private static void vigias(ServerLevel n, Mundo m, Reino r, Ilha.Sitio s, String c) {
        List<double[]> l = Reinos.ameias(s, 4 + 2 * r.nivel);
        // Os treze primeiros soldados guardam o chão. O muro fica com os que sobram.
        for (int i = 0; i < Math.min(l.size(), r.forca - 10); i++) {
            String k = c + "m" + i;
            if (!Populacao.aberta(n, m, k)) continue;
            BlockPos b = ameia(n, r, s, l.get(i));
            if (b == null) continue;
            boolean armadura = 13 + i < r.armaduras;
            Populacao.ocupar(n, m, k, b.getX(), b.getY(), b.getZ(), 1, m.vagas.containsKey(k) ? 14 : 0, Gentes.SOBREVIVENTE.get(), g -> {
                g.treino = r.treino(r.nivel * 2 - 2);
                g.preparar(Papel.SOLDADO, r.id);
                g.vigiar(armadura, r.nivel);
            });
        }
    }

    /** O ponto mais alto da muralha onde cabe alguém de pé, perto desta direção. */
    private static BlockPos ameia(ServerLevel n, Reino r, Ilha.Sitio s, double[] a) {
        BlockPos melhor = null;
        double nota = 0;
        for (double t = -2.5; t <= 2; t += 0.5) {
            int x = (int) Math.round(r.x + Math.cos(a[0]) * (a[1] + t)), z = (int) Math.round(r.z + Math.sin(a[0]) * (a[1] + t));
            if (!n.isLoaded(new BlockPos(x, r.y, z))) return null;
            for (int y = r.y + 18; y >= r.y + 4; y--) {
                BlockPos b = new BlockPos(x, y, z);
                BlockState em = n.getBlockState(b);
                // Grade e arame em cima do muro cegam o vigia: ali vira ameia.
                boolean grade = em.is(Blocks.IRON_BARS) || em.is(Blocks.SPRUCE_FENCE) || em.is(Blocks.COBWEB);
                if (!grade && em.getCollisionShape(n, b).isEmpty()) continue;
                BlockPos pe = grade ? b : b.above();
                if (!n.getBlockState(pe.below()).isFaceSturdy(n, pe.below(), net.minecraft.core.Direction.UP) || !n.getBlockState(pe.above()).isAir() || !grade && !n.getBlockState(pe).isAir()) break;
                double v = pe.getY() - r.y + t * 0.3;
                if (pe.getY() >= r.y + 4 && v > nota) {
                    nota = v;
                    melhor = pe;
                }
                break;
            }
        }
        if (melhor != null && !n.getBlockState(melhor).isAir()) n.setBlock(melhor, Blocks.AIR.defaultBlockState(), 2);
        return melhor;
    }

    /** Um carro de guarda diante de cada portão, enquanto houver carros. Reino rico põe blindado. */
    private static void frente(ServerLevel n, Mundo m, Reino r, List<int[]> portoes, String c) {
        for (int i = 0; i < Math.min(portoes.size(), r.carros); i++) {
            String k = c + "frente" + i;
            if (!Populacao.aberta(n, m, k)) continue;
            int[] p = portoes.get(i);
            int x = p[0] + p[2] * 12 + p[3] * 9, z = p[1] + p[3] * 12 + p[2] * 9;
            if (!n.isLoaded(new BlockPos(x, r.y, z))) continue;
            BlockPos b = Populacao.praca(n, x, n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z, 2);
            boolean pesado = r.blindado() && i % 2 == 0;
            Carro q = b == null ? null : Populacao.ocupar(n, m, k, b.getX(), b.getY(), b.getZ(), 6, m.vagas.containsKey(k) ? 24 : 0, pesado ? Guerra.BLINDADO.get() : Guerra.CARRO.get(), v -> v.reino = r.id);
            if (q == null) continue;
            float giro = (float) Math.toDegrees(Math.atan2(-p[2], p[3]));
            q.setYRot(giro);
            q.setYHeadRot(giro);
            q.setYBodyRot(giro);
            Populacao.tripular(n, q, r, null);
        }
    }

    // ---------------------------------------------------------------- portões

    private static String chave(Reino r, int i) {
        return "r:" + r.id + ":p" + i;
    }

    private static boolean cercado(Mundo m, Reino r) {
        for (Campanha c : m.campanhas.values()) if (c.defensor.equals(r.id) && (c.armado() || c.emCampo)) return true;
        return false;
    }

    private static AABB vao(Reino r, int[] p) {
        return new AABB(p[0], r.y + 1, p[1], p[0] + 1, r.y + 6, p[1] + 1).inflate(Math.abs(p[3]) * 4.5 + 0.2, 0, Math.abs(p[2]) * 4.5 + 0.2);
    }

    private static boolean fechado(ServerLevel n, Reino r, int[] p) {
        return n.getBlockState(new BlockPos(p[0], r.y + 1, p[1])).is(Blocos.PORTAO.get());
    }

    private static void portao(ServerLevel n, Mundo m, Reino r, Ilha.Sitio s, int[] p, int i) {
        if (!n.isLoaded(new BlockPos(p[0] - 5, r.y, p[1] - 5)) || !n.isLoaded(new BlockPos(p[0] + 5, r.y, p[1] + 5))) return;
        String k = chave(r, i);
        long agora = n.getGameTime();
        boolean guerra = alarmado(n, r) || cercado(m, r), quer = guerra || noite(n);
        if (m.vagas.getOrDefault(k, 0L) > agora || ABERTOS.getOrDefault(k, 0L) > agora || m.destrancado(r.id) && noite(n)) quer = false;
        if (quer) for (ServerPlayer j : n.players()) {
            if (j.isSpectator() || Math.hypot(j.getX() - p[0], j.getZ() - p[1]) > 9) continue;
            String id = j.getStringUUID();
            // Gente da casa entra a qualquer hora. Visita de mãos limpas não entra de noite, mas pode sair.
            if (m.daCasa(id, r.id) || !m.hostil(r.id, id) && Reinos.alemDoMuro(s, j.getX(), j.getZ()) < -0.5) quer = false;
        }
        boolean esta = fechado(n, r, p);
        if (esta && quer && guerra) ariete(n, m, r, p, i);
        if (esta == quer) return;
        if (quer) {
            List<LivingEntity> nele = n.getEntitiesOfClass(LivingEntity.class, vao(r, p));
            // O portão não esmaga ninguém: quem é da casa e está no vão entra logo.
            for (LivingEntity e : nele) if (e instanceof Sobrevivente q && q.reino.equals(r.id) && !q.isPassenger()) q.getNavigation().moveTo(p[0] - p[2] * 7 + 0.5, r.y + 1, p[1] - p[3] * 7 + 0.5, 1.1);
            if (!nele.isEmpty()) return;
        }
        mover(n, r, p, quer);
        LATARIA.remove(k);
        n.playSound(null, new BlockPos(p[0], r.y + 2, p[1]), quer ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2.5F, 0.5F);
    }

    private static void mover(ServerLevel n, Reino r, int[] p, boolean fecha) {
        BlockState b = Blocos.PORTAO.get().defaultBlockState().setValue(PortaoBlock.FEITIO, Math.min(2, r.muralhaPronta));
        for (int k = -4; k <= 4; k++) for (int y = r.y + 1; y <= r.y + 7; y++) {
            BlockPos q = new BlockPos(p[0] + Math.abs(p[3]) * k, y, p[1] + Math.abs(p[2]) * k);
            BlockState em = n.getBlockState(q);
            if (fecha) {
                if (!em.canBeReplaced()) break;
                n.setBlock(q, b, 2);
            } else if (em.is(Blocos.PORTAO.get())) n.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    /** Tropa parada diante do portão fechado o derruba a machadada. */
    private static void ariete(ServerLevel n, Mundo m, Reino r, int[] p, int i) {
        int q = n.getEntitiesOfClass(Sobrevivente.class, vao(r, p).inflate(5), x -> x.tropa && !x.reino.equals(r.id) && m.relacao(x.reino, r.id) == -1).size();
        if (q > 0) ferir(n, m, r, p, i, q * 0.12F);
    }

    private static void ferir(ServerLevel n, Mundo m, Reino r, int[] p, int i, float dano) {
        String k = chave(r, i);
        float cheio = 10 << Math.min(2, r.muralhaPronta), resta = LATARIA.getOrDefault(k, cheio) - dano;
        BlockPos b = new BlockPos(p[0], r.y + 2, p[1]);
        n.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, n.getBlockState(b.below())), b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, 20, 1.6, 1.2, 1.6, 0.1);
        n.playSound(null, b, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.BLOCKS, 1.2F, 0.6F);
        boolean caiu = resta <= 0;
        if (caiu) {
            mover(n, r, p, false);
            LATARIA.remove(k);
            m.vagas.put(k, n.getGameTime() + DIA);
            n.playSound(null, b, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.BLOCKS, 4, 0.5F);
        } else LATARIA.put(k, resta);
        for (ServerPlayer j : n.players()) if (j.distanceToSqr(b.getX(), b.getY(), b.getZ()) < 80 * 80) avisar(j, caiu ? "O portão de " + r.nome + " caiu!" : "Portão de " + r.nome + ": " + Math.max(1, (int) (resta * 100 / cheio)) + "%", ChatFormatting.GOLD);
    }

    /** Uma explosão perto de um portão fechado. Devolve true quando foi ele que levou o golpe. */
    public static boolean ferirPortao(ServerLevel n, Mundo m, Reino r, Ilha.Sitio s, Vec3 onde, int dano) {
        List<int[]> l = Reinos.entradas(s);
        for (int i = 0; i < l.size(); i++) if (fechado(n, r, l.get(i)) && vao(r, l.get(i)).inflate(3.5).contains(onde)) {
            ferir(n, m, r, l.get(i), i, dano);
            return true;
        }
        return false;
    }

    private static int qual(ServerLevel n, Reino r, BlockPos b) {
        List<int[]> l = Reinos.entradas(Reinos.sitio(r.x, r.z));
        for (int i = 0; i < l.size(); i++) if (vao(r, l.get(i)).inflate(0.5, 3, 0.5).contains(Vec3.atCenterOf(b))) return i;
        return -1;
    }

    private static Reino doPortao(ServerPlayer j, BlockPos b) {
        Reino r = Estado.de(j.server).em(b.getX(), b.getZ());
        return r == null || r.novo() || Reinos.sitio(r.x, r.z) == null ? null : r;
    }

    private static void abrir(ServerLevel n, Reino r, int i, int tempo) {
        ABERTOS.put(chave(r, i), n.getGameTime() + tempo);
        mover(n, r, Reinos.entradas(Reinos.sitio(r.x, r.z)).get(i), false);
        n.playSound(null, new BlockPos(r.x, r.y, r.z), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1, 0.5F);
    }

    /** Alguém bateu no portão. */
    public static void bateu(ServerPlayer j, BlockPos b) {
        Reino r = doPortao(j, b);
        int i = r == null ? -1 : qual(j.serverLevel(), r, b);
        if (i < 0) {
            // Pedaço perdido no meio do nada.
            j.serverLevel().removeBlock(b, false);
            return;
        }
        Mundo m = Estado.de(j.server);
        if (m.daCasa(j.getStringUUID(), r.id)) abrir(j.serverLevel(), r, i, 300);
        else avisar(j, m.hostil(r.id, j.getStringUUID()) ? "Os guardas não vão abrir para você" : alarmado(j.serverLevel(), r) ? "O alarme está tocando. Ninguém entra" : "De noite só entra quem é da casa. Volte de manhã", ChatFormatting.RED);
    }

    /** Alguém forçou a tranca em silêncio. */
    public static boolean arrombar(ServerPlayer j, BlockPos b) {
        Reino r = doPortao(j, b);
        int i = r == null ? -1 : qual(j.serverLevel(), r, b);
        if (i < 0) return false;
        abrir(j.serverLevel(), r, i, 2400);
        avisar(j, "A tranca cedeu. O portão fica aberto por 2 minutos", ChatFormatting.GREEN);
        return true;
    }

    // ---------------------------------------------------------------- quem entra armado

    public static boolean arma(ItemStack s) {
        return s.getItem() instanceof Arma || s.getItem() instanceof Bomba || s.getItem() instanceof SwordItem || s.is(Armas.MACHADO.get());
    }

    /** O que está na barra ou na outra mão está à vista. Na mochila, está guardado. */
    public static boolean armado(Player j) {
        if (j.getVehicle() instanceof Carro || arma(j.getOffhandItem())) return true;
        for (int i = 0; i < 9; i++) if (arma(j.getInventory().getItem(i))) return true;
        return false;
    }

    /** Uma vez por segundo, para cada jogador. */
    static void entrada(ServerPlayer j, Mundo m) {
        String id = j.getStringUUID();
        Reino dentro = m.reinos.get(m.intrusos.getOrDefault(id, ""));
        if (m.intrusos.containsKey(id) && (dentro == null || !j.isAlive() || Math.hypot(j.getX() - dentro.x, j.getZ() - dentro.z) > dentro.raio + 90)) m.intrusos.remove(id);
        if (!armado(j)) m.desarmados.add(id);
        else m.desarmados.remove(id);
        Reino r = null;
        for (Reino o : m.visiveis()) if (!o.novo() && Math.hypot(j.getX() - o.x, j.getZ() - o.z) < o.raio + 34) r = o;
        Ilha.Sitio s = r == null ? null : Reinos.sitio(r.x, r.z);
        if (s == null || j.isCreative() || j.isSpectator() || !j.isAlive() || m.daCasa(id, r.id) || m.hostil(r.id, id)) {
            AVISOS.remove(j.getUUID());
            return;
        }
        double t = Reinos.alemDoMuro(s, j.getX(), j.getZ());
        if (m.desarmados.contains(id)) {
            if (AVISOS.remove(j.getUUID()) != null) avisar(j, "Assim está melhor. Pode andar por " + r.nome, ChatFormatting.GREEN);
            return;
        }
        if (t > 0) {
            if (t < 26) avisar(j, r.nome + ": guarde as armas na mochila para entrar em paz", ChatFormatting.YELLOW);
            return;
        }
        // Sem ninguém olhando, o tempo não corre.
        if (!visto(j, r)) return;
        int q = AVISOS.merge(j.getUUID(), 1, Integer::sum);
        if (q == 1) j.sendSystemMessage(Component.literal("Um guarda de " + r.nome + " apontou para você: \"Aqui dentro só anda armado quem é da casa. Guarde isso na mochila ou é guerra.\"").withStyle(ChatFormatting.RED));
        avisar(j, "Guarde as armas na mochila: " + Math.max(0, PRAZO - q) + " s", ChatFormatting.RED);
        if (q < PRAZO) return;
        AVISOS.remove(j.getUUID());
        m.intrusos.put(id, r.id);
        m.mudarRespeito(id, r.id, -5);
        alarme(j.serverLevel(), m, r, j);
    }

    // ---------------------------------------------------------------- ver e ser visto

    public static void barulho(LivingEntity quem) {
        if (quem instanceof ServerPlayer j) BARULHO.put(j.getUUID(), j.level().getGameTime() + 100);
    }

    /** Atirou ou fez estrondo nos últimos segundos? */
    static boolean fezBarulho(ServerPlayer j) {
        return BARULHO.getOrDefault(j.getUUID(), 0L) > j.level().getGameTime();
    }

    /** De longe que alguém é notado, de 0 (invisível) a 1,3. Escuro, agachado e pelas costas contam a favor. */
    public static double visao(ServerPlayer j, Entity quem) {
        ServerLevel n = j.serverLevel();
        if (BARULHO.getOrDefault(j.getUUID(), 0L) > n.getGameTime()) return 1.3;
        double v = j.isSprinting() ? 1.15 : 1;
        if (j.isShiftKeyDown()) v *= 0.55;
        BlockPos p = j.blockPosition();
        if (noite(n) && n.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, p) < 7) v *= 0.5;
        if (quem instanceof LivingEntity e && !(quem instanceof Maquina)) {
            Vec3 olha = Vec3.directionFromRotation(0, e.getYHeadRot()), ate = j.position().subtract(e.position()).multiply(1, 0, 1).normalize();
            if (olha.dot(ate) < -0.1) v *= j.isShiftKeyDown() ? 0.15 : 0.5;
        }
        return v;
    }

    @SubscribeEvent
    public static void visibilidade(LivingEvent.LivingVisibilityEvent e) {
        if (e.getEntity() instanceof ServerPlayer j && e.getLookingEntity() instanceof Sobrevivente s && s.papel.deReino()) e.modifyVisibility(visao(j, s));
    }

    /** Algum guarda deste reino está vendo o jogador agora? */
    static boolean visto(ServerPlayer j, Reino r) {
        return !j.serverLevel().getEntitiesOfClass(Sobrevivente.class, j.getBoundingBox().inflate(40), s -> s.reino.equals(r.id) && s.podeLutar() && !s.dormindo() && s.distanceTo(j) < 34 * visao(j, s) && s.hasLineOfSight(j)).isEmpty();
    }

    // ---------------------------------------------------------------- alarme

    public static boolean alarmado(ServerLevel n, Reino r) {
        return ALARMES.getOrDefault(r.id, 0L) > n.getGameTime();
    }

    /** Viram alguém que não devia estar ali. Portões fechados, todos acordados, e uma vez por dia sai reforço do quartel. */
    public static void alarme(ServerLevel n, Mundo m, Reino r, ServerPlayer j) {
        if (r.novo() || Math.hypot(j.getX() - r.x, j.getZ() - r.z) > r.raio + 60) return;
        boolean novo = !alarmado(n, r);
        ALARMES.put(r.id, n.getGameTime() + ALARME);
        String id = j.getStringUUID();
        if (!m.hostil(r.id, id)) m.intrusos.put(id, r.id);
        if (!novo) return;
        BlockPos b = new BlockPos(r.x, r.y + 6, r.z);
        n.playSound(null, b, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 12, 0.7F);
        n.playSound(null, b, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 30, 1.2F);
        for (ServerPlayer p : n.players()) if (Math.hypot(p.getX() - r.x, p.getZ() - r.z) < r.raio + 70 || r.dono.equals(p.getStringUUID()))
            p.sendSystemMessage(Component.literal(p == j ? "Viram você! O alarme de " + r.nome + " tocou e os portões se fecharam." : "O alarme de " + r.nome + " está tocando!").withStyle(ChatFormatting.RED));
        // Movimento de inimigo deixa todo mundo desconfiado de quem chegou há pouco.
        for (Infiltrado i : m.infiltrados.values()) if (i.alvo.equals(r.id)) i.suspeita = Math.min(100, i.suspeita + 8);
        String k = "r:" + r.id + ":alarme";
        if (m.vagas.getOrDefault(k, 0L) <= n.getGameTime()) {
            m.vagas.put(k, n.getGameTime() + DIA);
            for (int i = 0; i < Math.min(2 + r.nivel, r.forca - 4); i++) {
                BlockPos onde = Populacao.achar(n, r.x + i * 2 - r.nivel, r.y + 1, r.z + 3);
                int q = i;
                if (onde != null) Populacao.criarEm(n, onde, Papel.SOLDADO, r.id, s -> {
                    s.tropa = true;
                    s.treino = r.treino(r.nivel * 2 - 2);
                }).equipar(q < r.armaduras, q < r.armas);
            }
        }
        for (Sobrevivente s : n.getEntitiesOfClass(Sobrevivente.class, new AABB(r.x, r.y, r.z, r.x, r.y, r.z).inflate(r.raio + 30, 40, r.raio + 30), s -> s.reino.equals(r.id) && s.getTarget() == null && s.distanceToSqr(j) < 60 * 60)) s.setTarget(j);
    }

    /** O infiltrado cuidou de um canhão: ele some na hora se alguém estiver olhando. */
    static void tirarCanhao(ServerLevel n, String vaga) {
        for (Entity e : n.getAllEntities()) if (vaga.equals(Populacao.vaga(e))) {
            e.discard();
            return;
        }
    }
}
