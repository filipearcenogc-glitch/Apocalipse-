package br.aquiaindacresce.gente;

import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.obras.Crescimento;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import br.aquiaindacresce.poder.Rival;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;

/** A última guerra: três levas dos que não se ajoelharam. Quem segurar o trono é coroado Senhor da Ilha. */
public final class Coroa {
    private Coroa() {}

    private static final int PAUSA = 25, FESTA = 45;

    private static int onda, espera = PAUSA, festa;
    private static BlockPos palco;
    private static final List<Sobrevivente> AJUDA = new ArrayList<>();
    private static Sobrevivente rival;

    public static void zerar() {
        onda = festa = 0;
        espera = PAUSA;
        palco = null;
        rival = null;
        AJUDA.clear();
    }

    /** Levas já vencidas. */
    public static int onda() {
        return onda;
    }

    static void segundo(ServerLevel n, Mundo m) {
        if (festa > 0) festejar(n);
        if (m.coalizao.isEmpty() || m.diasDaCoalizao > 0) return;
        Reino r = m.reinos.get(m.coalizao);
        if (r == null || !r.deJogador()) {
            Poder.anunciar(n.getServer(), "O rei caiu na última guerra. Os livres voltaram para casa cantando");
            m.fimDaCoalizao(10);
            dispensar();
            return;
        }
        ServerPlayer j = n.getServer().getPlayerList().getPlayer(UUID.fromString(r.dono));
        // Eles querem o rei, não o trono vazio: esperam por ele do lado de fora.
        if (j == null || !j.isAlive() || j.level() != n || Math.hypot(j.getX() - r.x, j.getZ() - r.z) > r.raio + 30) {
            if (!Defesa.sobAtaque(r) && onda > 0) dispensar();
            return;
        }
        if (Defesa.sobAtaque(r) || --espera > 0) {
            if (!Defesa.sobAtaque(r) && espera % 5 == 0) j.displayClientMessage(Component.literal((onda + 1) + "ª leva em " + espera + " s").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (onda == 0) ajuda(n, m, r, j);
        if (Defesa.comecar(n, m.livres(), r, j) == 0) {
            espera = 5;
            return;
        }
        j.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(onda == Mundo.ONDAS_FINAIS - 1 ? "A última" : "Segure o trono").withStyle(ChatFormatting.GRAY)));
        j.connection.send(new ClientboundSetTitleTextPacket(Component.literal((onda + 1) + "ª leva").withStyle(ChatFormatting.DARK_RED)));
        // Na última, quem o persegue não ia ficar de fora.
        Rival v = m.rivais.get(r.dono);
        if (onda == Mundo.ONDAS_FINAIS - 1 && v != null && Rivalidade.emCampo(j) == null) for (int t = 0; t < 20 && rival == null; t++) {
            double a = n.getRandom().nextDouble() * Math.PI * 2, d = r.raio + 16;
            rival = Rivalidade.nascer(n, j, v, (int) (r.x + Math.cos(a) * d), (int) (r.z + Math.sin(a) * d));
            if (rival != null) Poder.anunciar(n.getServer(), v.apelido() + " veio com eles");
        }
    }

    /** Quem serve a este rei manda gente para a última guerra. */
    private static void ajuda(ServerLevel n, Mundo m, Reino r, ServerPlayer j) {
        List<String> nomes = new ArrayList<>();
        for (Reino v : m.vassalosDe(r.id)) {
            if (v.deJogador() || v.forca < 4) continue;
            int q = 0;
            for (int i = 0; i < 2; i++) {
                BlockPos b = Populacao.achar(n, r.x + n.getRandom().nextInt(17) - 8, r.y, r.z + n.getRandom().nextInt(17) - 8);
                Sobrevivente s = b == null ? null : Populacao.criarEm(n, b, Papel.SOLDADO, v.id);
                if (s == null) continue;
                s.tropa = true;
                s.equipar(true, true);
                s.restrictTo(b, 14);
                AJUDA.add(s);
                q++;
            }
            if (q > 0) nomes.add(v.nome);
        }
        if (!nomes.isEmpty()) j.sendSystemMessage(Component.literal("Vieram lutar por você: " + String.join(", ", nomes) + ".").withStyle(ChatFormatting.GREEN));
    }

    private static void dispensar() {
        for (Sobrevivente s : AJUDA) if (s.isAlive() && !s.isRemoved()) s.discard();
        AJUDA.clear();
        if (rival != null && rival.isAlive() && !rival.isRemoved()) rival.discard();
        rival = null;
        onda = 0;
        espera = PAUSA;
    }

    /** Uma leva caiu ou desistiu. */
    static void ondaVencida(ServerLevel n, Mundo m, Reino r, ServerPlayer j) {
        onda++;
        espera = PAUSA;
        if (onda < Mundo.ONDAS_FINAIS) {
            Poder.anunciar(n.getServer(), r.nome + " segurou a " + onda + "ª leva dos Últimos Livres. Vem mais");
            return;
        }
        dispensar();
        coroar(n, m, r, j);
    }

    static void perdeu(ServerLevel n, Mundo m, Reino r, ServerPlayer j) {
        dispensar();
        Poder.anunciar(n.getServer(), "Os Últimos Livres tomaram a praça de " + r.nome + ". A ilha continua sem dono");
        for (Mundo.Noticia x : m.perdeuACoroa(r)) Poder.anunciar(n.getServer(), x.texto());
        j.sendSystemMessage(Component.literal("Você perdeu a coroa, não o reino. Junte os grandes de novo e eles voltarão.").withStyle(ChatFormatting.RED));
    }

    public static void coroar(ServerLevel n, Mundo m, Reino r, ServerPlayer j) {
        m.coroar(r.dono);
        String nome = j.getGameProfile().getName();
        Poder.anunciar(n.getServer(), "Acabou. " + nome + " é Senhor da Ilha");
        for (ServerPlayer p : n.getServer().getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Senhor da Ilha").withStyle(ChatFormatting.YELLOW)));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(nome).withStyle(ChatFormatting.GOLD)));
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 1, 0.8F);
        }
        Bolso.dar(j, Itens.COROA.get(), 1);
        j.sendSystemMessage(Component.literal("A ilha é sua. Todo dia os reinos mandam tributo. Agora é manter.").withStyle(ChatFormatting.GOLD));
        palco = new BlockPos(r.x, r.y + 1, r.z);
        festa = FESTA;
        Crescimento.dourar(n, m, r);
    }

    private static void festejar(ServerLevel n) {
        festa--;
        if (palco == null || !n.isPositionEntityTicking(palco)) return;
        var a = n.getRandom();
        ItemStack f = new ItemStack(Items.FIREWORK_ROCKET);
        int[] cores = {0xFFC83C, 0xD8402A, 0xF2F2F2};
        f.set(DataComponents.FIREWORKS, new Fireworks(1 + a.nextInt(2), List.of(new FireworkExplosion(FireworkExplosion.Shape.values()[a.nextInt(3)],
                it.unimi.dsi.fastutil.ints.IntList.of(cores[a.nextInt(3)], cores[a.nextInt(3)]), it.unimi.dsi.fastutil.ints.IntList.of(0xFF8A1E), true, a.nextBoolean()))));
        double x = palco.getX() + a.nextInt(25) - 12, z = palco.getZ() + a.nextInt(25) - 12;
        n.addFreshEntity(new FireworkRocketEntity(n, x, n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) x, (int) z) + 1, z, f));
    }
}
