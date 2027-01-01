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
        if (!(e.getEntity() instanceof ServerPlayer j) || !Fogueiras.naIlha(j.level())) return;
        Mundo m = Estado.de(j.server);
        String id = j.getStringUUID();
        boolean novato = !m.famas.containsKey(id);
        m.fama(id).nome = j.getGameProfile().getName();
        if (m.temBerco(id)) return;
        if (!novato) m.bercoAntigo(id);
        else {
            acordar(j, m);
            j.sendSystemMessage(Component.literal("Você acordou sozinho. Aqui ninguém é aliado de ninguém: ou você serve a um rei, ou está em guerra com todos. Vire servo, vire rei, ou erga o seu próprio reino.").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Leva o jogador ao lugar onde ele acordou na ilha. */
    private static void acordar(ServerPlayer j, Mundo m) {
        int[] b = m.berco(j.getStringUUID());
        ServerLevel n = j.server.overworld();
        n.getChunk(b[0] >> 4, b[1] >> 4);
        j.teleportTo(n, b[0] + 0.5, n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b[0], b[1]), b[1] + 0.5, 180, 0);
    }

    /** Sem cama, cada um volta ao próprio começo, e não ao dos outros. */
    @SubscribeEvent
    public static void renasceu(PlayerEvent.PlayerRespawnEvent e) {
        if (e.isEndConquered() || !(e.getEntity() instanceof ServerPlayer j) || j.getRespawnPosition() != null || !Fogueiras.naIlha(j.level())) return;
        Mundo m = Estado.de(j.server);
        if (m.temBerco(j.getStringUUID())) acordar(j, m);
    }

    @SubscribeEvent
    public static void tique(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        if (!Fogueiras.naIlha(s.overworld())) return;
        br.aquiaindacresce.obras.Terraplanagem.tique(s.overworld(), Estado.de(s));
        if (s.getTickCount() % 20 != 0) return;
        ServerLevel n = s.overworld();
        long dia = n.getDayTime() / 24000L;
        Mundo m = Estado.de(s);
        if (m.ultimoDia < 0) m.ultimoDia = dia;
        if (dia > m.ultimoDia) {
            m.ultimoDia = dia;
            passarDia(s, m);
        }
        Populacao.segundo(n, m);
        Defesa.segundo(n, m);
        Rivalidade.segundo(n, m);
        Frente.segundo(n, m);
        Terror.segundo(n, m);
        Coroa.segundo(n, m);
        Caravanas.segundo(n, m);
        Rastro.segundo(n, m);
        br.aquiaindacresce.obras.Crescimento.segundo(n, m);
    }

    public static void passarDia(MinecraftServer s, Mundo m) {
        ServerLevel n = s.overworld();
        Set<String> protegidos = new HashSet<>();
        for (Reino r : m.reinos.values()) if (dono(s, r) != null) protegidos.add(r.id);
        m.ausentes.clear();
        for (Reino r : m.reinos.values()) if (r.deJogador() && s.getPlayerList().getPlayer(java.util.UUID.fromString(r.dono)) == null) m.ausentes.add(r.dono);
        m.cercar();
        Exercito.dia(s, m);
        m.voltaDosEspioes(new Random(n.getRandom().nextLong())).forEach((id, t) -> {
            ServerPlayer j = s.getPlayerList().getPlayer(java.util.UUID.fromString(id));
            if (j != null) j.sendSystemMessage(Component.literal(t).withStyle(ChatFormatting.AQUA));
        });
        m.diaDosInfiltrados(new Random(n.getRandom().nextLong())).forEach((id, t) -> {
            ServerPlayer j = s.getPlayerList().getPlayer(java.util.UUID.fromString(id));
            if (j != null) j.sendSystemMessage(Component.literal(t).withStyle(ChatFormatting.AQUA));
        });
        for (Mundo.Noticia x : m.dia(new Random(n.getRandom().nextLong()), protegidos)) {
            if (x.tipo() != Mundo.Tipo.RECRUTA) anunciar(s, x.texto());
            Reino alvo = m.reinos.get(x.outro());
            if (x.tipo() == Mundo.Tipo.ENVIADO && alvo != null) Enviado.avisar(s, m, alvo);
            if (x.tipo() == Mundo.Tipo.RECRUTA) alistar(n, m, m.reinos.get(x.reino()));
            if (x.tipo() == Mundo.Tipo.ERA) Pesquisa.chegou(s, m.reinos.get(x.reino()));
            if (x.tipo() == Mundo.Tipo.ATAQUE && alvo != null) cerco(n, m.reinos.get(x.reino()), alvo);
            if (x.tipo() == Mundo.Tipo.GOLPE && x.outro().equals("@")) golpe(n, m.reinos.get(x.reino()));
        }
        Terror.dia(s, m);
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
            Rivalidade.dia(j, m);
        }
    }

    /** Sai do quartel um aliado já treinado. Só quando o dono está em casa para receber. */
    private static void alistar(ServerLevel n, Mundo m, Reino r) {
        ServerPlayer j = r == null ? null : dono(n.getServer(), r);
        int[] v = r == null ? null : r.predios.get(br.aquiaindacresce.poder.Predio.QUARTEL);
        if (j == null || v == null) return;
        Sobrevivente s = Populacao.criar(n, v[1], v[3] + 6, Papel.ANDARILHO, "");
        if (s == null) return;
        s.virarAliado(j);
        s.seguindo = false;
        s.treino = 2 * v[0];
        s.restrictTo(s.blockPosition(), 12);
        j.sendSystemMessage(Component.literal(s.nomeCurto() + " se alistou no quartel e está às suas ordens").withStyle(ChatFormatting.GREEN));
    }

    /** O rei jogador, se estiver vivo e dentro ou perto do próprio reino. */
    private static ServerPlayer dono(MinecraftServer s, Reino r) {
        if (!r.deJogador()) return null;
        ServerPlayer j = s.getPlayerList().getPlayer(java.util.UUID.fromString(r.dono));
        return j != null && j.isAlive() && j.level() == s.overworld() && Math.hypot(j.getX() - r.x, j.getZ() - r.z) < r.raio + 60 ? j : null;
    }

    /** Quantos soldados um reino manda para atacar outro. */
    static int leva(Reino de) {
        return Math.min(14, 4 + de.forca / 4);
    }

    private static void cerco(ServerLevel n, Reino de, Reino alvo) {
        ServerPlayer j = dono(n.getServer(), alvo);
        if (j == null || de == null) return;
        Defesa.comecar(n, de, alvo, j);
    }

    private static void golpe(ServerLevel n, Reino r) {
        ServerPlayer j = dono(n.getServer(), r);
        if (j == null) return;
        String id = j.getStringUUID();
        n.getEntitiesOfClass(Sobrevivente.class, new AABB(j.blockPosition()).inflate(70), s -> !s.traidor && (s.papel == Papel.ALIADO && s.senhor != null && s.senhor.toString().equals(id) || s.papel == Papel.SOLDADO && s.reino.equals(r.id)))
                .stream().max(Comparator.comparingInt(s -> s.lealdade.risco(r.ideologia))).ifPresent(s -> s.trairAgora(j));
    }

    /** Um canhão de defesa veio abaixo. */
    public static void canhaoCaiu(br.aquiaindacresce.guerra.Canhao c, Entity quem) {
        Mundo m = Estado.de(c.getServer());
        Reino r = m.reinos.get(c.reino);
        if (r == null) return;
        int restam = m.canhoes(r, c.level().getGameTime());
        String t = restam == 0 ? "Nenhum canhão de pé. " + r.rei + " está exposto!" : "Um canhão caiu. " + (restam == 1 ? "Falta 1" : "Faltam " + restam);
        for (ServerPlayer j : ((ServerLevel) c.level()).players()) if (j.distanceToSqr(c) < 160 * 160 && !r.dono.equals(j.getStringUUID())) j.displayClientMessage(Component.literal(t).withStyle(ChatFormatting.GOLD), false);
        ServerPlayer j = quem instanceof ServerPlayer x ? x : quem instanceof Sobrevivente s ? s.chefe() : soldado(quem) instanceof Sobrevivente s ? s.chefe() : null;
        if (j != null) {
            m.fama(j.getStringUUID()).mudar(2, 0);
            if (m.servindo(j.getStringUUID()) != null && m.relacao(r.id, m.servindo(j.getStringUUID()).id) == -1) m.merecer(j.getStringUUID(), 6);
        }
    }

    /** O rei caiu, mas quem o matou não tem como segurar o trono: outro assume na mesma noite. */
    private static void sucessor(MinecraftServer sv, Mundo m, Reino r, ServerPlayer j, String motivo) {
        String antigo = r.rei;
        r.rei = Mundo.nomeNovo(new Random());
        r.forca = r.forca * 3 / 4;
        r.ultimoAtaque = m.ultimoDia;
        m.vagas.put("r:" + r.id + ":rei", sv.overworld().getGameTime() + 6000);
        anunciar(sv, j.getGameProfile().getName() + " matou " + antigo + ", mas " + r.rei + " já se sentou no trono de " + r.nome);
        j.sendSystemMessage(Component.literal(motivo + ".").withStyle(ChatFormatting.RED));
    }

    /** O soldado de uma tropa comandada por jogador que deu este tiro, a pé ou de dentro de um carro. */
    private static Sobrevivente soldado(Entity e) {
        if (e instanceof Sobrevivente t) return t.tropa && t.chefe() != null ? t : null;
        if (!(e instanceof br.aquiaindacresce.guerra.Maquina q)) return null;
        for (Entity p : q.getPassengers()) if (soldado(p) instanceof Sobrevivente t) return t;
        // O motorista morreu com o foguete no ar: vale quem marcha ao lado.
        return q.reino.isEmpty() ? null : q.level().getEntitiesOfClass(Sobrevivente.class, q.getBoundingBox().inflate(80), t -> t.reino.equals(q.reino) && soldado(t) != null).stream().findFirst().orElse(null);
    }

    /** Alguém da ilha morreu. */
    static void morreu(Sobrevivente s, ServerPlayer culpado, Entity direto) {
        MinecraftServer sv = s.getServer();
        Mundo m = Estado.de(sv);
        Reino r = m.reinos.get(s.reino);
        // O golpe final da tropa conta como ordem de quem a comanda.
        if (culpado == null && s.papel == Papel.REI && r != null && !r.deJogador() && soldado(direto) instanceof Sobrevivente t) {
            ServerPlayer j = t.chefe();
            if (r.id.equals(m.campanhas.containsKey(j.getStringUUID()) ? m.campanhas.get(j.getStringUUID()).defensor : "")) {
                if (!m.reinos.get(t.reino).dono.equals(j.getStringUUID())) {
                    Exercito.reiCaiu(j, m, r);
                    return;
                }
                culpado = j;
            }
        }
        if (s.equipado && r != null) r.perderEquipamento();
        // Numa batalha, metade dos que caem é carregada para casa e volta a lutar.
        if (s.emBatalha && culpado == null && (s.getId() & 1) == 0) return;
        // Milícia de reino fundado não sai da conta dos aliados.
        if (s.tropa && r != null && r.novo() && r.deJogador()) return;
        if (s.papel == Papel.ALIADO && s.senhor != null) {
            Reino dele = m.reinoDe(s.senhor.toString());
            if (dele != null) dele.forca = Math.max(0, dele.forca - 1);
        } else if (r != null && (s.papel == Papel.SOLDADO || s.papel == Papel.COBRADOR)) r.forca = Math.max(r.deJogador() ? 0 : 2, r.forca - 1);
        if (Enviado.de(s) != null) Enviado.morreu(s, culpado, m);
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
        String naoSegura = s.papel == Papel.REI && r != null && !r.deJogador() ? m.naoSegura(id, r) : null;
        if (naoSegura != null) {
            m.fama(id).mudar(6, 2);
            sucessor(sv, m, r, culpado, naoSegura);
        } else if (s.papel == Papel.REI && r != null && !r.deJogador()) {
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
        Rivalidade.presaMorreu(j, m);
        Terror.caiu(j);
        for (Mundo.Noticia x : m.reiJogadorMorreu(id, mao == null || mao == j ? null : mao.getStringUUID(), novoRei, new Random())) anunciar(j.server, x.texto());
        if (mao != null && mao != j && !eraRei) m.fama(mao.getStringUUID()).mudar(6, 2);
        Exercito.recuar(j, m, "O comandante caiu. A tropa recuou.");
        Exercito.dispensar(j);
        // Aliados não esperam chefe morto.
        List<Sobrevivente> orfaos = j.serverLevel().getEntitiesOfClass(Sobrevivente.class, j.getBoundingBox().inflate(120), s -> s.papel != Papel.SOLDADO && j.getUUID().equals(s.senhor));
        for (Sobrevivente s : orfaos) s.soltar(s.getRandom().nextBoolean() ? Papel.ANDARILHO : Papel.SAQUEADOR);
    }
}
