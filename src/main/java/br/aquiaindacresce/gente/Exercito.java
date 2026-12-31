package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.poder.Campanha;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import br.aquiaindacresce.rede.EstadoDoMapa;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/** Soldados sob o comando de um jogador: a escolta de quem serve e a tropa de um ataque. */
public final class Exercito {
    private Exercito() {}

    private static void avisar(ServerPlayer j, String t, ChatFormatting cor) {
        j.sendSystemMessage(Component.literal(t).withStyle(cor));
    }

    // ---------------------------------------------------------------- escolta

    public static List<Sobrevivente> escolta(ServerPlayer j) {
        return meus(j, false);
    }

    public static List<Sobrevivente> tropa(ServerPlayer j) {
        return meus(j, true);
    }

    private static List<Sobrevivente> meus(ServerPlayer j, boolean tropa) {
        List<Sobrevivente> l = new ArrayList<>();
        for (Entity e : j.serverLevel().getAllEntities())
            if (e instanceof Sobrevivente s && s.isAlive() && s.papel == Papel.SOLDADO && s.tropa == tropa && j.getUUID().equals(s.senhor)) l.add(s);
        return l;
    }

    /** Chama os guardas mais próximos até completar o limite. Devolve quantos vieram. */
    static int chamar(ServerPlayer j, Reino r, int limite) {
        int falta = limite - escolta(j).size();
        if (falta <= 0) return 0;
        List<Sobrevivente> l = j.serverLevel().getEntitiesOfClass(Sobrevivente.class, j.getBoundingBox().inflate(r.raio + 20),
                s -> s.papel == Papel.SOLDADO && s.reino.equals(r.id) && s.senhor == null && !s.rendido && !s.tropa).stream()
                .sorted(Comparator.comparingDouble(s -> s.distanceToSqr(j))).limit(falta).toList();
        for (Sobrevivente s : l) s.escoltar(j);
        return l.size();
    }

    static void dispensar(ServerPlayer j) {
        for (Sobrevivente s : escolta(j)) s.voltarAoPosto();
    }

    // ---------------------------------------------------------------- campanha

    /** Os inimigos que este reino pode atacar hoje, em botões. */
    static void escolherAlvo(ServerPlayer j, Sobrevivente rei, Reino de, Mundo m, java.util.function.BiFunction<ServerPlayer, Reino, String> recusa, java.util.function.Consumer<ServerPlayer> voltar) {
        List<MenuDeBotoes.Botao> b = new ArrayList<>();
        b.add(botao(de.nome, null, "Soldados: " + de.forca + " de " + de.teto(), "Nível " + de.nivel + ": " + de.nomeDoNivel()));
        for (Reino o : m.reinos.values()) if (o != de && m.relacao(de.id, o.id) == -1) {
            String nao = recusa.apply(j, o);
            b.add(botao("Atacar " + o.nome, p -> {
                String agora = recusa.apply(p, o);
                if (agora != null) {
                    dizer(p, rei, agora);
                    voltar.accept(p);
                } else jeito(p, rei, de, o, m, voltar);
            }, nao != null ? nao : o.forca + " soldados, muralha de " + (o.muralha == 0 ? "madeira" : o.muralha == 1 ? "sucata" : "metal")));
        }
        boolean paz = b.size() == 1;
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, rei, "Sala de guerra", paz ? "Não estamos em guerra com ninguém. Por enquanto." : "Quem a gente enterra primeiro?", b);
    }

    private static void jeito(ServerPlayer j, Sobrevivente rei, Reino de, Reino alvo, Mundo m, java.util.function.Consumer<ServerPlayer> voltar) {
        String id = j.getStringUUID();
        List<MenuDeBotoes.Botao> b = new ArrayList<>();
        b.add(botao(alvo.nome, null, "Rei: " + alvo.rei, "Soldados: " + alvo.forca, "Onde: " + alvo.x + ", " + alvo.z));
        b.add(botao("Eu vou na frente", p -> {
            m.marchar(id, de, alvo);
            Poder.anunciar(p.server, de.nome + " marcha contra " + alvo.nome + ". " + p.getGameProfile().getName() + " vai na frente");
            avisar(p, "Vá até " + alvo.nome + " (" + alvo.x + ", " + alvo.z + "). A tropa se junta a você quando chegar perto. Você tem " + Campanha.PRAZO + " dias.", ChatFormatting.GOLD);
            MenuDeBotoes.fechar(p);
        }, tamanho(de) + " soldados lutam ao seu lado. Derrube o rei e o reino cai"));
        // Reino fundado por jogador não tem exército sem ele: os aliados andam com quem os recrutou.
        if (!(de.novo() && de.deJogador())) b.add(botao("Mandar o exército sem mim", p -> {
            List<Mundo.Noticia> n = new ArrayList<>();
            String era = alvo.nome;
            Mundo.Combate c = m.mandar(id, de, alvo, new Random(p.getRandom().nextLong()), n);
            for (Mundo.Noticia x : n) Poder.anunciar(p.server, x.texto());
            avisar(p, resultado(c, era), c.venceu() ? ChatFormatting.GREEN : ChatFormatting.RED);
            voltar.accept(p);
        }, "Resolve na hora. Enfraquece o inimigo e saqueia o cofre"));
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, rei, "Ataque", "Nós temos " + de.forca + ", eles têm " + alvo.forca + ". Como vai ser?", b);
    }

    static String resultado(Mundo.Combate c, String alvo) {
        return (c.tomou() ? "O trono de " + alvo + " caiu." : c.venceu() ? "Vitória contra " + alvo + "." : "Derrota diante de " + alvo + ".") + " Perdemos " + c.perdas() + " soldados, eles perderam " + c.baixas() + ".";
    }

    private static void dizer(ServerPlayer j, Sobrevivente rei, String t) {
        if (rei != null) Dialogos.falar(j, rei, t);
        else {
            avisar(j, t, ChatFormatting.YELLOW);
            MenuDeBotoes.respondeu(j, t);
        }
    }

    /** Reino fundado manda milícia conforme o nível; os outros, um terço do exército. */
    static int tamanho(Reino de) {
        return de.novo() && de.deJogador() ? (de.nivel - 1) * 2 : Math.min(12, 2 + de.forca / 3);
    }

    static void segundo(ServerLevel n, Mundo m) {
        for (Map.Entry<String, Campanha> e : new ArrayList<>(m.campanhas.entrySet())) {
            Campanha c = e.getValue();
            Reino de = m.reinos.get(c.atacante), alvo = m.reinos.get(c.defensor);
            ServerPlayer j = n.getServer().getPlayerList().getPlayer(UUID.fromString(e.getKey()));
            if (de == null || alvo == null || m.relacao(de.id, alvo.id) != -1 || alvo.deJogador()) {
                m.campanhas.remove(e.getKey());
                if (j != null) avisar(j, "O ataque foi cancelado. A guerra acabou.", ChatFormatting.YELLOW);
                continue;
            }
            if (j == null) {
                if (c.emCampo) {
                    m.campanhas.remove(e.getKey());
                    for (Entity x : n.getAllEntities()) if (x instanceof Sobrevivente s && s.tropa && e.getKey().equals(String.valueOf(s.senhor))) s.discard();
                }
                continue;
            }
            if (j.level() != n || !j.isAlive()) continue;
            double d = Math.hypot(j.getX() - alvo.x, j.getZ() - alvo.z);
            if (!c.emCampo) {
                if (d < alvo.raio + 60 && j.onGround() && !j.isSpectator()) reunir(n, m, j, c, de, alvo);
            } else if (d > alvo.raio + 190) recuar(j, m, "Você deixou o campo de batalha. A tropa voltou para casa.");
            else if (tamanho(de) > 0 && tropa(j).isEmpty()) recuar(j, m, "A tropa inteira caiu. O ataque fracassou.");
        }
    }

    private static void reunir(ServerLevel n, Mundo m, ServerPlayer j, Campanha c, Reino de, Reino alvo) {
        int quer = tamanho(de), vieram = 0;
        for (int i = 0; i < quer * 3 && vieram < quer; i++) {
            double a = i * 2.39996, r = 3 + i * 0.5;
            BlockPos b = Populacao.achar(n, j.getBlockX() + (int) Math.round(Math.cos(a) * r), j.getBlockY(), j.getBlockZ() + (int) Math.round(Math.sin(a) * r));
            if (b == null || Populacao.criarEm(n, b, Papel.SOLDADO, de.id, s -> {
                s.treino = Math.min(10, 2 + (de.nivel - 1) * 2);
                s.tropa = true;
                s.senhor = j.getUUID();
                s.seguindo = true;
            }) == null) continue;
            vieram++;
        }
        if (vieram == 0 && quer > 0) return;
        c.emCampo = true;
        n.playSound(null, j.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 40, 1.1F);
        avisar(j, (vieram == 0 ? "Você e os seus contra " + alvo.nome + "." : vieram + " soldados de " + de.nome + " chegaram. Eles seguem você.") + " Derrube " + alvo.rei + ".", ChatFormatting.GOLD);
    }

    static void recuar(ServerPlayer j, Mundo m, String motivo) {
        Campanha c = m.campanhas.get(j.getStringUUID());
        if (c == null) return;
        m.campanhas.remove(j.getStringUUID());
        if (!c.emCampo) return;
        for (Sobrevivente s : tropa(j)) s.discard();
        avisar(j, motivo, ChatFormatting.RED);
        if (c.atacante.equals(m.servos.get(j.getStringUUID()))) {
            m.merecer(j.getStringUUID(), -6);
            m.mudarRespeito(j.getStringUUID(), c.atacante, -8);
        }
    }

    /** Alguém da tropa derrubou o rei inimigo. O trono vai para o rei a quem a tropa obedece. */
    static void reiCaiu(ServerPlayer j, Mundo m, Reino caido) {
        Campanha c = m.campanhas.get(j.getStringUUID());
        Reino de = c == null ? null : m.reinos.get(c.atacante);
        if (de == null || !c.defensor.equals(caido.id)) return;
        List<Sobrevivente> t = tropa(j);
        Poder.anunciar(j.server, m.tomarPor(de, caido, new Random(j.getRandom().nextLong())).texto());
        m.campanhas.remove(j.getStringUUID());
        m.merecer(j.getStringUUID(), 45);
        m.mudarRespeito(j.getStringUUID(), de.id, 15);
        m.fama(j.getStringUUID()).mudar(8, 0);
        avisar(j, "Vitória. " + de.rei + " vai saber quem comandou isto.", ChatFormatting.GOLD);
        acalmar(j, caido, t);
    }

    /** A guerra ali acabou: ninguém mais tem por que atirar. */
    static void acalmar(ServerPlayer j, Reino r, List<Sobrevivente> tropa) {
        for (Sobrevivente s : tropa) s.seguindo = false;
        for (Sobrevivente s : j.serverLevel().getEntitiesOfClass(Sobrevivente.class, new AABB(r.x, r.y, r.z, r.x, r.y, r.z).inflate(r.raio + 80), x -> x.getTarget() != null)) {
            s.setLastHurtByMob(null);
            if (!s.inimigo(s.getTarget())) s.setTarget(null);
        }
    }

    /** Quem serve e derrubou um rei com as próprias mãos escolhe o que fazer com o trono. */
    static void escolherTrono(ServerPlayer j, Mundo m, Reino tomado) {
        Reino senhor = m.servindo(j.getStringUUID());
        if (senhor == null || senhor == tomado) return;
        MenuDeBotoes.abrir(j, "O trono está vazio", "O rei caiu pelas suas mãos. " + senhor.rei + " espera que " + tomado.nome + " seja dele.", List.of(
                botao("Entregar a " + senhor.rei, p -> entregar(p, m, tomado), "Muito mérito e respeito"),
                botao("Ficar com o trono", MenuDeBotoes::fechar, "Você reina aqui e continua servindo a " + senhor.nome)));
    }

    static void entregar(ServerPlayer p, Mundo m, Reino tomado) {
        if (m.servindo(p.getStringUUID()) == null || !tomado.dono.equals(p.getStringUUID())) return;
        Poder.anunciar(p.server, m.entregar(p.getStringUUID(), tomado, new Random(p.getRandom().nextLong())).texto());
        MenuDeBotoes.fechar(p);
    }

    /** Vira o dia: ataque sem comandante sai sem ele. */
    static void dia(MinecraftServer sv, Mundo m) {
        for (Map.Entry<String, Campanha> e : new ArrayList<>(m.campanhas.entrySet())) {
            Campanha c = e.getValue();
            Reino de = m.reinos.get(c.atacante), alvo = m.reinos.get(c.defensor);
            if (c.emCampo || c.prazo > m.ultimoDia || de == null || alvo == null) continue;
            m.campanhas.remove(e.getKey());
            if (m.relacao(de.id, alvo.id) != -1 || alvo.deJogador()) continue;
            ServerPlayer j = sv.getPlayerList().getPlayer(UUID.fromString(e.getKey()));
            if (de.novo() && de.deJogador()) {
                if (j != null) avisar(j, "O prazo do ataque a " + alvo.nome + " passou.", ChatFormatting.YELLOW);
                continue;
            }
            List<Mundo.Noticia> n = new ArrayList<>();
            String era = alvo.nome;
            Mundo.Combate k = m.atacar(e.getKey(), de, alvo, new Random(sv.overworld().getRandom().nextLong()), n);
            for (Mundo.Noticia x : n) Poder.anunciar(sv, x.texto());
            if (j != null) avisar(j, "O exército cansou de esperar e atacou sem você. " + resultado(k, era), k.venceu() ? ChatFormatting.GREEN : ChatFormatting.RED);
        }
    }

    public static void pontos(ServerPlayer j, Mundo m, List<EstadoDoMapa.Ponto> l) {
        Campanha c = m.campanhas.get(j.getStringUUID());
        Reino alvo = c == null ? null : m.reinos.get(c.defensor);
        if (alvo != null) l.add(new EstadoDoMapa.Ponto(0, "Atacar " + alvo.nome, alvo.x, alvo.y, alvo.z));
    }
}
