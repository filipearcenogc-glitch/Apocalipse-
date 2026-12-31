package br.aquiaindacresce.gente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Liga as contas do {@link Mundo} ao que acontece no jogo: dias, notícias, mortes, golpes e cercos. */
@EventBusSubscriber(modid = AquiAindaCresce.ID)
public final class Poder {
    private Poder() {}

    public static void anunciar(MinecraftServer s, String texto) {
        s.getPlayerList().broadcastSystemMessage(Component.literal("[Rádio] ").withStyle(ChatFormatting.DARK_RED).append(Component.literal(texto).withStyle(ChatFormatting.GRAY)), false);
    }

    @SubscribeEvent
    public static void entrou(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer j && Fogueiras.naIlha(j.level())) Estado.de(j.server).fama(j.getStringUUID()).nome = j.getGameProfile().getName();
    }

    @SubscribeEvent
    public static void tique(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        if (s.getTickCount() % 20 != 0 || !Fogueiras.naIlha(s.overworld())) return;
        ServerLevel n = s.overworld();
        long dia = n.getDayTime() / 24000L;
        Mundo m = Estado.de(s);
        if (m.ultimoDia < 0) m.ultimoDia = dia;
        if (dia > m.ultimoDia) {
            m.ultimoDia = dia;
            passarDia(s, m);
        }
        Populacao.segundo(n, m);
    }

    public static void passarDia(MinecraftServer s, Mundo m) {
        ServerLevel n = s.overworld();
        Set<String> protegidos = new HashSet<>();
        for (Reino r : m.reinos.values()) if (dono(s, r) != null) protegidos.add(r.id);
        Exercito.dia(s, m);
        for (Mundo.Noticia x : m.dia(new Random(n.getRandom().nextLong()), protegidos)) {
            anunciar(s, x.texto());
            Reino alvo = m.reinos.get(x.outro());
            if (x.tipo() == Mundo.Tipo.ATAQUE && alvo != null) cerco(n, m.reinos.get(x.reino()), alvo);
            if (x.tipo() == Mundo.Tipo.GOLPE && x.outro().equals("@")) golpe(n, m.reinos.get(x.reino()));
        }
        // Casa vazia chama gente: às vezes alguém aparece no portão pedindo lugar.
        for (Reino r : m.reinos.values()) {
            ServerPlayer j = dono(s, r);
            if (j == null || r.casas == 0 || n.getRandom().nextInt(100) >= Math.min(85, r.casas * 18 + r.nivel * 5)) continue;
            if (Populacao.criar(n, r.x + n.getRandom().nextInt(9) - 4, r.z + 9 + n.getRandom().nextInt(4), Papel.ANDARILHO, "") != null)
                j.sendSystemMessage(Component.literal("Um andarilho chegou a " + r.nome + " procurando abrigo").withStyle(ChatFormatting.YELLOW));
        }
        for (ServerPlayer j : s.getPlayerList().getPlayers()) {
            m.fama(j.getStringUUID()).mudar(-1, -1);
            Corte.pagar(j, m);
        }
    }

    /** O rei jogador, se estiver vivo e dentro ou perto do próprio reino. */
    private static ServerPlayer dono(MinecraftServer s, Reino r) {
        if (!r.deJogador()) return null;
        ServerPlayer j = s.getPlayerList().getPlayer(java.util.UUID.fromString(r.dono));
        return j != null && j.isAlive() && j.level() == s.overworld() && Math.hypot(j.getX() - r.x, j.getZ() - r.z) < r.raio + 60 ? j : null;
    }

    private static void cerco(ServerLevel n, Reino de, Reino alvo) {
        ServerPlayer j = dono(n.getServer(), alvo);
        if (j == null || de == null) return;
        double ang = n.getRandom().nextDouble() * Math.PI * 2;
        int total = Math.min(12, 4 + de.forca / 4), vieram = 0;
        for (int i = 0; i < total; i++) {
            double d = alvo.raio + 22 + n.getRandom().nextInt(8), a = ang + (n.getRandom().nextDouble() - 0.5) * 0.5;
            Sobrevivente s = Populacao.criar(n, (int) (alvo.x + Math.cos(a) * d), (int) (alvo.z + Math.sin(a) * d), Papel.SOLDADO, de.id);
            if (s == null) continue;
            s.restrictTo(new net.minecraft.core.BlockPos(alvo.x, alvo.y + 1, alvo.z), 10);
            s.setTarget(j);
            vieram++;
        }
        if (vieram > 0) n.playSound(null, j.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 40, 0.8F);
    }

    private static void golpe(ServerLevel n, Reino r) {
        ServerPlayer j = dono(n.getServer(), r);
        if (j == null) return;
        String id = j.getStringUUID();
        n.getEntitiesOfClass(Sobrevivente.class, new AABB(j.blockPosition()).inflate(70), s -> !s.traidor && (s.papel == Papel.ALIADO && s.senhor != null && s.senhor.toString().equals(id) || s.papel == Papel.SOLDADO && s.reino.equals(r.id)))
                .stream().max(Comparator.comparingInt(s -> s.lealdade.risco(r.ideologia))).ifPresent(s -> s.trairAgora(j));
    }

    /** Alguém da ilha morreu. */
    static void morreu(Sobrevivente s, ServerPlayer culpado, Entity direto) {
        MinecraftServer sv = s.getServer();
        Mundo m = Estado.de(sv);
        Reino r = m.reinos.get(s.reino);
        // O golpe final da tropa conta como ordem de quem a comanda.
        if (culpado == null && s.papel == Papel.REI && r != null && !r.deJogador() && direto instanceof Sobrevivente t && t.tropa && t.chefe() != null) {
            ServerPlayer j = t.chefe();
            if (r.id.equals(m.campanhas.containsKey(j.getStringUUID()) ? m.campanhas.get(j.getStringUUID()).defensor : "")) {
                if (!m.reinos.get(t.reino).dono.equals(j.getStringUUID())) {
                    Exercito.reiCaiu(j, m, r);
                    return;
                }
                culpado = j;
            }
        }
        // Milícia de reino fundado não sai da conta dos aliados.
        if (s.tropa && r != null && r.novo() && r.deJogador()) return;
        if (s.papel == Papel.ALIADO && s.senhor != null) {
            Reino dele = m.reinoDe(s.senhor.toString());
            if (dele != null) dele.forca = Math.max(0, dele.forca - 1);
        } else if (r != null && (s.papel == Papel.SOLDADO || s.papel == Papel.COBRADOR)) r.forca = Math.max(r.deJogador() ? 0 : 2, r.forca - 1);
        if (culpado == null) {
            String herdeiro = s.papel == Papel.REI && r != null && !r.deJogador() ? m.herdeiro(r.id) : null;
            if (herdeiro != null) anunciar(sv, m.herdar(r, herdeiro).texto());
            else if (s.papel == Papel.REI && r != null && !r.deJogador()) {
                String antigo = r.rei;
                r.rei = Mundo.nomeNovo(new Random());
                anunciar(sv, antigo + " morreu. " + r.rei + " assume " + r.nome);
            }
            return;
        }
        String id = culpado.getStringUUID();
        if (s.papel == Papel.REI && r != null && !r.deJogador()) {
            List<Sobrevivente> tropa = Exercito.tropa(culpado);
            anunciar(sv, m.conquistar(r.id, id).texto());
            Exercito.acalmar(culpado, r, tropa);
            // Quem já mirava no novo rei baixa a arma.
            for (Sobrevivente g : culpado.serverLevel().getEntitiesOfClass(Sobrevivente.class, s.getBoundingBox().inflate(r.raio + 40), g -> g.reino.equals(r.id) && g.getTarget() != null)) {
                g.setLastHurtByMob(null);
                if (!g.inimigo(g.getTarget())) g.setTarget(null);
            }
            culpado.sendSystemMessage(Component.literal("O trono é seu. Clique nele para governar. Os que ficaram obedecem, por enquanto.").withStyle(ChatFormatting.GOLD));
            Exercito.escolherTrono(culpado, m, r);
        } else if (s.papel == Papel.ANDARILHO || s.papel == Papel.COMERCIANTE || s.papel == Papel.PRISIONEIRO || s.rendido) m.fama(id).mudar(1, 5);
        else m.fama(id).mudar(1, 0);
        Reino farda = m.servindo(id);
        if (r != null && farda != null && s.papel == Papel.SOLDADO && m.relacao(r.id, farda.id) == -1) m.merecer(id, 2);
        if (r != null && s.papel == Papel.SOLDADO && !r.dono.equals(id)) m.mudarRespeito(id, r.id, -8);
    }

    @SubscribeEvent
    public static void jogadorMorreu(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || !Fogueiras.naIlha(j.level())) return;
        Mundo m = Estado.de(j.server);
        String id = j.getStringUUID();
        ServerPlayer mao = Sobrevivente.culpado(e.getSource());
        String novoRei = e.getSource().getEntity() instanceof Sobrevivente s ? s.nomeCurto() : null;
        boolean eraRei = m.reinoDe(id) != null;
        for (Mundo.Noticia x : m.reiJogadorMorreu(id, mao == null || mao == j ? null : mao.getStringUUID(), novoRei, new Random())) anunciar(j.server, x.texto());
        if (mao != null && mao != j && !eraRei) m.fama(mao.getStringUUID()).mudar(6, 2);
        Exercito.recuar(j, m, "O comandante caiu. A tropa recuou.");
        Exercito.dispensar(j);
        // Aliados não esperam chefe morto.
        List<Sobrevivente> orfaos = j.serverLevel().getEntitiesOfClass(Sobrevivente.class, j.getBoundingBox().inflate(120), s -> s.papel != Papel.SOLDADO && j.getUUID().equals(s.senhor));
        for (Sobrevivente s : orfaos) s.soltar(s.getRandom().nextBoolean() ? Papel.ANDARILHO : Papel.SAQUEADOR);
    }
}
