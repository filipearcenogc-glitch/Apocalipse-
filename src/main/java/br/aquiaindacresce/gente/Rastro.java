package br.aquiaindacresce.gente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.mundo.Reinos;
import br.aquiaindacresce.guerra.Brechas;
import br.aquiaindacresce.guerra.Guerra;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.poder.Colosso;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import br.aquiaindacresce.rede.EstadoDoMapa;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Leva o Colosso pela ilha: longe de todos ele anda na conta; com alguém por perto, tem corpo. */
public final class Rastro {
    private Rastro() {}

    private static final int PERTO = 120, LONGE = 175, OUVE = 480, CERCO = 130, SOCOS = 3;

    private static Gigante corpo;
    private static int cerco, socos;
    private static BlockPos muro;
    /** Do lado de fora do buraco que ele abriu: é por ali que ele vai embora. */
    private static Vec3 saida;
    private static String avisado = "";

    public static void zerar() {
        if (corpo != null) corpo.barra.removeAllPlayers();
        corpo = null;
        cerco = socos = 0;
        muro = null;
        saida = null;
        avisado = "";
        MUROS.clear();
    }

    /** O corpo dele, se estiver à vista de alguém. */
    public static Gigante corpo() {
        return corpo;
    }

    static void segundo(ServerLevel n, Mundo m) {
        Colosso c = m.colosso;
        if (c == null) {
            if (corpo != null && corpo.isAlive()) corpo.discard();
            if (corpo != null) zerar();
            return;
        }
        ouvir(n, c);
        avisar(n, m, c);
        if (corpo != null && corpo.isRemoved()) corpo = null;
        if (corpo == null) {
            if (perto(n, c.x, c.z, PERTO) && surgir(n, m, c)) return;
            m.andarColosso(new Random(n.getRandom().nextLong())).forEach(x -> Poder.anunciar(n.getServer(), x.texto()));
            return;
        }
        if (!corpo.isAlive()) return;
        c.x = corpo.getX();
        c.z = corpo.getZ();
        c.vida = corpo.getHealth();
        if (!perto(n, c.x, c.z, LONGE) || !n.isPositionEntityTicking(corpo.blockPosition())) {
            // Saiu da estrada atrás de alguém: refaz o caminho dali. No meio de um cerco, termina na conta.
            if (cerco == 0) c.rumar(c.alvo, c.x, c.z);
            corpo.discard();
            corpo.barra.removeAllPlayers();
            corpo = null;
            cerco = socos = 0;
            muro = null;
            saida = null;
            return;
        }
        guiar(n, m, c);
    }

    /** Quanto falta até a muralha: positivo do lado de fora, negativo dentro. Sem muralha, longe de tudo. */
    private static double doMuro(ServerLevel n, Reino r, double x, double z) {
        double dx = Math.abs(x - r.x), dz = Math.abs(z - r.z);
        if (Math.max(dx, dz) > 150) return 1000;
        if (!r.novo()) {
            Ilha.Sitio s = Reinos.sitio(r.x, r.z);
            return s == null ? 1000 : Reinos.alemDoMuro(s, x, z);
        }
        if (n.getGameTime() - medido > 400) {
            MUROS.clear();
            medido = n.getGameTime();
        }
        int t = MUROS.computeIfAbsent(r.id, k -> Brechas.tamanho(n, r));
        return t == 0 ? 1000 : Math.max(dx, dz) - t;
    }

    private static final Map<String, Integer> MUROS = new java.util.HashMap<>();
    private static long medido;

    private static boolean perto(ServerLevel n, double x, double z, double d) {
        for (ServerPlayer j : n.players()) if (!j.isSpectator() && Math.hypot(j.getX() - x, j.getZ() - z) < d) return true;
        return false;
    }

    private static boolean surgir(ServerLevel n, Mundo m, Colosso c) {
        int x = Mth.floor(c.x), z = Mth.floor(c.z);
        if (!n.hasChunk(x >> 4, z >> 4) || !n.isPositionEntityTicking(new BlockPos(x, 64, z))) return false;
        Gigante g = Gentes.GIGANTE.get().create(n);
        if (g == null) return false;
        g.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(c.cheio);
        g.setHealth(Math.max(1, c.vida));
        int y = Ilha.naPonte(x, z) ? n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : Ilha.altura(x, z) + 1;
        g.moveTo(c.x, y, c.z, 0, 0);
        if (!n.addFreshEntity(g)) return false;
        corpo = g;
        cerco = socos = 0;
        muro = null;
        saida = null;
        // Atrás de alguém, não passa por muralha de pé, nem por dentro nem por fora.
        g.barrado = p -> {
            for (Reino r : m.reinos.values()) {
                boolean aberto = cerco > 0 && r.id.equals(c.alvo) && (muro == null || socos >= SOCOS);
                double de = doMuro(n, r, g.getX(), g.getZ()), para = doMuro(n, r, p[0], p[1]);
                if (aberto ? para > -5 && para > de : para < 5 && para < de) return true;
            }
            return false;
        };
        return true;
    }

    /** Passo de bicho grande se ouve muito antes de se ver. */
    private static void ouvir(ServerLevel n, Colosso c) {
        if (c.descanso > 0 || n.getServer().getTickCount() % 40 != 0) return;
        for (ServerPlayer j : n.players()) {
            double d = Math.hypot(j.getX() - c.x, j.getZ() - c.z);
            if (corpo != null && d < 110 || d > OUVE) continue;
            float v = (float) (0.9 * (1 - d / OUVE));
            j.playNotifySound(SoundEvents.WARDEN_STEP, SoundSource.HOSTILE, v, 0.4F);
            j.playNotifySound(SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, v * 0.35F, 0.35F);
        }
    }

    private static void avisar(ServerLevel n, Mundo m, Colosso c) {
        Reino r = m.reinos.get(c.alvo);
        String k = c.alvo + c.cercos;
        if (r == null || avisado.equals(k) || c.descanso > 0 || c.falta(m) > 700) return;
        avisado = k;
        Poder.anunciar(n.getServer(), "O Colosso está chegando em " + r.nome + ". Faltam " + (int) c.falta(m) + " blocos");
        for (ServerPlayer j : n.players()) if (Math.hypot(j.getX() - r.x, j.getZ() - r.z) < r.raio + 120) {
            j.playNotifySound(Guerra.SIRENE.get(), SoundSource.HOSTILE, 1, 0.9F);
            if (r.dono.equals(j.getStringUUID())) j.sendSystemMessage(Component.literal("Ele vem para cá. Armadilha de vergalhão na estrada prende o pé dele; explosivo fura a carne. As costas são o ponto fraco.").withStyle(ChatFormatting.RED));
        }
    }

    private static void guiar(ServerLevel n, Mundo m, Colosso c) {
        Gigante g = corpo;
        if (saida != null) {
            g.teimoso = true;
            g.rumo = saida;
            if (Math.hypot(saida.x - g.getX(), saida.z - g.getZ()) > 4) return;
            saida = null;
            c.rumar(c.alvo, g.getX(), g.getZ());
        }
        g.teimoso = cerco > 0 && muro != null && socos < SOCOS || cerco == 0 && !c.alvo.isEmpty() && c.rota(m) != null && c.falta(m) < 50;
        if (c.descanso > 0) {
            c.descanso--;
            g.rumo = null;
            return;
        }
        if (!c.alvo.isEmpty() && !m.reinos.containsKey(c.alvo)) c.rumar("", c.x, c.z);
        if (c.rota(m) == null) c.rumar("", Ilha.CRATERA_X, Ilha.CRATERA_Z);
        if (cerco > 0) {
            cercar(n, m, c);
            return;
        }
        double[] p = c.rota(m).em(c.feito);
        double longe = Math.hypot(p[0] - g.getX(), p[1] - g.getZ());
        // O ponto da estrada anda na frente dele, e espera quando ele para para brigar.
        if (longe < 9) c.feito += 3;
        else if (longe > 60) c.rumar(c.alvo, g.getX(), g.getZ());
        g.rumo = new Vec3(p[0], 0, p[1]);
        if (c.falta(m) > 0 || longe > 9) return;
        if (c.alvo.isEmpty()) {
            m.andarColosso(new Random()).forEach(x -> Poder.anunciar(n.getServer(), x.texto()));
            return;
        }
        Reino r = m.reinos.get(c.alvo);
        cerco = 1;
        socos = 0;
        muro = Brechas.ponto(n, r, Math.atan2(g.getZ() - r.z, g.getX() - r.x));
        Poder.anunciar(n.getServer(), "O Colosso chegou em " + r.nome + "!");
        g.agir(Gigante.URRO);
        for (ServerPlayer j : n.players()) if (Math.hypot(j.getX() - r.x, j.getZ() - r.z) < r.raio + 120) j.playNotifySound(Guerra.SIRENE.get(), SoundSource.HOSTILE, 1, 0.8F);
    }

    /** Derruba um pedaço da muralha com três socos, entra por ele e pisa no que achar. */
    private static void cercar(ServerLevel n, Mundo m, Colosso c) {
        Gigante g = corpo;
        Reino r = m.reinos.get(c.alvo);
        cerco++;
        double dx = r.x - g.getX(), dz = r.z - g.getZ(), d = Math.max(1, Math.hypot(dx, dz));
        if (muro != null && socos < SOCOS) {
            double mx = muro.getX() - r.x, mz = muro.getZ() - r.z, md = Math.max(1, Math.hypot(mx, mz)), fora = md + 5;
            g.rumo = new Vec3(r.x + mx / md * fora, 0, r.z + mz / md * fora);
            boolean nele = Math.hypot(g.rumo.x - g.getX(), g.rumo.z - g.getZ()) < 3.5;
            if (nele && !g.ocupado()) {
                g.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.FEET, Vec3.atCenterOf(muro).with(net.minecraft.core.Direction.Axis.Y, g.getY()));
                BlockPos onde = muro;
                g.aoSocar = () -> {
                    socos++;
                    n.playSound(null, onde, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE, 6, 0.4F);
                    n.playSound(null, onde, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4, 0.5F);
                    if (socos < SOCOS) return;
                    Brechas.estourar(n, m, r, onde, true);
                    // Ele tem nove blocos: o buraco vai até em cima.
                    Brechas.estourar(n, m, r, onde.above(5), false);
                    Poder.anunciar(n.getServer(), "A muralha de " + r.nome + " caiu. O Colosso está entrando");
                };
                g.agir(Gigante.SOCO);
            }
        } else {
            // Até o meio do caminho do trono: o trono, ninguém pisa.
            double dentro = Math.max(12, r.raio * 0.45);
            g.rumo = d > dentro ? new Vec3(r.x - dx / d * dentro, 0, r.z - dz / d * dentro) : null;
        }
        if (cerco < CERCO) return;
        cerco = 0;
        if (muro != null) {
            double mx = muro.getX() - r.x, mz = muro.getZ() - r.z, md = Math.max(1, Math.hypot(mx, mz));
            saida = new Vec3(r.x + mx / md * (md + 9), 0, r.z + mz / md * (md + 9));
        }
        r.comida -= r.comida / 5;
        r.sucata -= r.sucata / 6;
        r.tensao = Math.min(100, r.tensao + 10);
        Poder.anunciar(n.getServer(), m.seguirAdiante(new Random(n.getRandom().nextLong())).texto());
    }

    // ---------------------------------------------------------------- queda

    static void morreu(Gigante g) {
        ServerLevel n = (ServerLevel) g.level();
        Mundo m = Estado.de(n.getServer());
        Reino salvo = m.colosso == null ? null : m.reinos.get(m.colosso.alvo);
        if (g == corpo) m.colossoMorreu();
        float total = Math.max(1, g.danos.values().stream().reduce(0F, Float::sum));
        ServerPlayer maior = null;
        float mais = 0;
        StringBuilder nomes = new StringBuilder();
        for (Map.Entry<UUID, Float> e : g.danos.entrySet()) {
            ServerPlayer j = n.getServer().getPlayerList().getPlayer(e.getKey());
            if (j == null || e.getValue() < g.getMaxHealth() * 0.05F) continue;
            if (e.getValue() > mais) {
                mais = e.getValue();
                maior = j;
            }
            nomes.append(nomes.isEmpty() ? "" : ", ").append(j.getGameProfile().getName());
            String id = j.getStringUUID();
            m.fama(id).mudar(10 + Math.round(15 * e.getValue() / total), 0);
            // A ilha inteira deve esta.
            for (Reino r : m.visiveis()) if (!r.dono.equals(id)) m.mudarRespeito(id, r.id, r == salvo ? 25 : 10);
            if (m.servindo(id) != null) m.merecer(id, 20);
            Bolso.dar(j, Armas.FICHA.get(), 25 + Math.round(50 * e.getValue() / total));
            j.sendSystemMessage(Component.literal("Você ajudou a derrubar o Colosso. Não há quem não saiba o seu nome agora.").withStyle(ChatFormatting.GOLD));
        }
        if (maior != null) {
            Bolso.dar(maior, Armas.CORACAO.get(), 1);
            maior.sendSystemMessage(Component.literal("Você arrancou o coração dele. Ainda bate. Com uma marreta e metal dá para fazer o Punho do Colosso; no trono, o seu povo vai querer ver.").withStyle(ChatFormatting.LIGHT_PURPLE));
        } else g.spawnAtLocation(new ItemStack(Armas.CORACAO.get()));
        for (Object[] o : new Object[][] {{AquiAindaCresce.RETALHO.get(), 40}, {Items.IRON_INGOT, 18}, {Armas.PECA.get(), 6}, {Items.GOLD_INGOT, 3}}) g.spawnAtLocation(new ItemStack((net.minecraft.world.item.Item) o[0], (int) o[1]));
        Poder.anunciar(n.getServer(), "O COLOSSO CAIU" + (nomes.isEmpty() ? "" : " pelas mãos de " + nomes) + (salvo == null ? "" : ". " + salvo.nome + " respira"));
        for (ServerPlayer j : n.players()) j.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 1, 0.7F);
    }

    public static void pontos(Mundo m, List<EstadoDoMapa.Ponto> l) {
        Colosso c = m.colosso;
        if (c == null) return;
        Reino r = m.reinos.get(c.alvo);
        int x = (int) Math.round(c.x / 12) * 12, z = (int) Math.round(c.z / 12) * 12;
        l.add(new EstadoDoMapa.Ponto(5, "O Colosso" + (r == null ? ", voltando para a cratera" : ", indo para " + r.nome) + " (" + Math.round(c.vida * 20 / c.cheio) * 5 + "% de pé)", x, Ilha.altura(x, z), z));
    }
}
