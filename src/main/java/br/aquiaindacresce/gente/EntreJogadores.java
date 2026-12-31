package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.gente.MenuDeBotoes.Botao;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Fama;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Jogador com jogador: ninguém é igual. Clique em alguém com a mão vazia para tratar, ou com a algema para prender. */
@EventBusSubscriber(modid = AquiAindaCresce.ID)
public final class EntreJogadores {
    private EntreJogadores() {}

    /** Cativo não fica preso para sempre: some o carcereiro ou passam 10 minutos, ele escapa. */
    private record Cativeiro(UUID carcereiro, long ate) {}

    private static final int DURACAO = 20 * 60 * 10, CORDA = 9;
    private static final Map<UUID, Cativeiro> CATIVOS = new HashMap<>();
    /** Quem propôs aliança → para quem. */
    private static final Map<UUID, UUID> PROPOSTAS = new HashMap<>();
    /** Quem cobra → de quem. */
    private static final Map<UUID, UUID> COBRANCAS = new HashMap<>();

    private static void dizer(ServerPlayer j, String t, ChatFormatting c) {
        j.sendSystemMessage(Component.literal(t).withStyle(c));
    }

    private static String nome(ServerPlayer j) {
        return j.getGameProfile().getName();
    }

    @SubscribeEvent
    public static void clicou(PlayerInteractEvent.EntityInteract e) {
        if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer j) || !(e.getTarget() instanceof ServerPlayer o) || !Fogueiras.naIlha(j.level())) return;
        ItemStack mao = j.getMainHandItem();
        if (mao.is(Diversos.ALGEMA.get())) prender(j, o, mao);
        else if (mao.isEmpty()) menu(j, o);
        else return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.CONSUME);
    }

    private static void menu(ServerPlayer j, ServerPlayer o) {
        Mundo m = Estado.de(j.server);
        String eu = Mundo.chave(j.getStringUUID()), ele = Mundo.chave(o.getStringUUID());
        int rel = m.relacao(eu, ele);
        Reino dele = m.reinoDe(o.getStringUUID());
        Fama f = m.fama(o.getStringUUID());
        Cativeiro c = CATIVOS.get(o.getUUID());
        List<Botao> b = new ArrayList<>();
        b.add(botao(nome(o), null, f.titulo(), dele == null ? "Sem reino" : "Manda em " + dele.nome, rel == 1 ? "Aliado" : rel == -1 ? "Em guerra" : "Nem aliado nem inimigo"));
        if (c != null && c.carcereiro.equals(j.getUUID())) {
            b.add(botao("Exigir 20 fichas de resgate", p -> {
                COBRANCAS.put(p.getUUID(), o.getUUID());
                dizer(o, nome(p) + " quer 20 fichas pela sua liberdade. Clique nele para pagar.", ChatFormatting.YELLOW);
            }));
            b.add(botao("Soltar", p -> soltar(o, nome(p) + " soltou você")));
        }
        if (j.getUUID().equals(COBRANCAS.get(o.getUUID()))) b.add(botao("Pagar 20 fichas", p -> {
            if (!Bolso.tirar(p, Armas.FICHA.get(), 20)) {
                dizer(p, "Você não tem 20 fichas", ChatFormatting.RED);
                return;
            }
            Bolso.dar(o, Armas.FICHA.get(), 20);
            COBRANCAS.remove(o.getUUID());
            dizer(o, nome(p) + " pagou", ChatFormatting.GREEN);
            Cativeiro meu = CATIVOS.get(p.getUUID());
            if (meu != null && meu.carcereiro.equals(o.getUUID())) soltar(p, "Você comprou sua liberdade");
        }));
        else if (c == null) b.add(botao("Exigir tributo", p -> {
            COBRANCAS.put(p.getUUID(), o.getUUID());
            dizer(o, nome(p) + " exige 20 fichas. Clique nele para pagar, ou aguente.", ChatFormatting.YELLOW);
        }, "Ele decide se paga ou se briga"));
        if (rel != 1) b.add(botao(j.getUUID().equals(PROPOSTAS.get(o.getUUID())) ? "Aceitar aliança" : "Propor aliança", p -> aliar(p, o, m, eu, ele),
                m.seTrairam(eu, ele) ? "Vocês já se traíram. Não tem volta" : "Os soldados de vocês param de se atacar"));
        Reino casa = m.reinoDe(j.getStringUUID()), senhor = m.servindo(j.getStringUUID());
        if (dele != null && senhor == dele) b.add(botao("Falar com o meu rei", p -> Corte.abrir(p, null, dele), Suditos.enviada(j, dele) != null ? "Ele tem uma missão para você" : "Missões, promoção, soldados e o que você pode fazer"));
        // Dois reis não podem servir um ao outro.
        if (dele != null && senhor != dele && (casa == null || m.servindo(o.getStringUUID()) != casa)) b.add(botao("Jurar servir", p -> {
            if (m.relacao(eu, ele) != 1) {
                dizer(p, "Primeiro vocês precisam ser aliados. Proponha uma aliança.", ChatFormatting.YELLOW);
                return;
            }
            if (m.seTrairam(dele.id, eu)) {
                dizer(p, "Traidor não serve ninguém", ChatFormatting.RED);
                return;
            }
            m.jurar(p.getStringUUID(), dele.id);
            Poder.anunciar(p.server, nome(p) + " agora serve " + dele.nome);
            dizer(o, "Clique em " + nome(p) + " com a mão vazia, ou use o trono: Meu pessoal. Você decide as missões, a confiança e o que ele pode mexer.", ChatFormatting.GOLD);
        }, rel == 1 ? "Você cumpre missões dele e ganha a confiança dele" : "Só para aliados"));
        if (casa != null && casa == m.servindo(o.getStringUUID())) b.add(botao("Cuidar deste servo", p -> Suditos.pessoa(p, casa, o.getStringUUID(), MenuDeBotoes::fechar), "Missões, confiança, cargo, soldados e permissões"));
        if (rel != -1) b.add(botao(rel == 1 ? "Trair" : "Declarar guerra", p -> {
            boolean traiu = m.guerrear(eu, ele);
            Reino meu = m.reinoDe(p.getStringUUID());
            if (meu != null && dele != null) m.guerrear(meu.id, dele.id);
            if (dele != null) {
                m.guerrear(dele.id, eu);
                if (m.servindo(p.getStringUUID()) == dele) m.deixar(p.getStringUUID());
            }
            if (meu != null) m.guerrear(meu.id, ele);
            m.fama(p.getStringUUID()).mudar(3, traiu ? 10 : 0);
            Poder.anunciar(p.server, nome(p) + (traiu ? " traiu " : " declarou guerra a ") + nome(o));
        }, rel == 1 ? "Nunca mais haverá aliança" : "Aliados e soldados vão atirar"));
        MenuDeBotoes.abrir(j, o, nome(o), rel == 1 ? "Vocês estão do mesmo lado. Por enquanto." : rel == -1 ? "Vocês estão em guerra." : "Um sobrevivente como você. Confiar ou não é problema seu.", b);
    }

    private static void aliar(ServerPlayer j, ServerPlayer o, Mundo m, String eu, String ele) {
        if (m.seTrairam(eu, ele)) dizer(j, "Vocês já se traíram. Aqui não existe segunda chance.", ChatFormatting.RED);
        else if (!j.getUUID().equals(PROPOSTAS.get(o.getUUID()))) {
            PROPOSTAS.put(j.getUUID(), o.getUUID());
            dizer(j, "Proposta feita", ChatFormatting.YELLOW);
            dizer(o, nome(j) + " propõe aliança. Clique nele com a mão vazia para aceitar.", ChatFormatting.YELLOW);
        } else {
            PROPOSTAS.remove(o.getUUID());
            m.aliar(eu, ele);
            Reino a = m.reinoDe(j.getStringUUID()), b = m.reinoDe(o.getStringUUID());
            if (a != null) m.aliar(a.id, ele);
            if (b != null) m.aliar(b.id, eu);
            if (a != null && b != null) m.aliar(a.id, b.id);
            Poder.anunciar(j.server, nome(j) + " e " + nome(o) + " firmaram aliança");
        }
    }

    // ---------------------------------------------------------------- cativeiro

    private static void prender(ServerPlayer j, ServerPlayer o, ItemStack algema) {
        if (o.isCreative() || CATIVOS.containsKey(o.getUUID())) return;
        if (o.getHealth() > o.getMaxHealth() * 0.35F) {
            j.displayClientMessage(Component.literal("Ele ainda tem força para resistir").withStyle(ChatFormatting.RED), true);
            return;
        }
        algema.shrink(1);
        CATIVOS.put(o.getUUID(), new Cativeiro(j.getUUID(), o.serverLevel().getGameTime() + DURACAO));
        o.setHealth(Math.max(o.getHealth(), 6));
        Mundo m = Estado.de(j.server);
        m.fama(j.getStringUUID()).mudar(6, 4);
        m.fama(o.getStringUUID()).mudar(-6, 0);
        dizer(o, nome(j) + " prendeu você. Pague o resgate, espere 10 minutos ou torça para ele cair.", ChatFormatting.RED);
        Poder.anunciar(j.server, nome(j) + " fez " + nome(o) + " prisioneiro");
    }

    private static void soltar(ServerPlayer o, String motivo) {
        CATIVOS.remove(o.getUUID());
        COBRANCAS.values().remove(o.getUUID());
        dizer(o, motivo, ChatFormatting.GREEN);
    }

    public static boolean cativo(ServerPlayer j) {
        return CATIVOS.containsKey(j.getUUID());
    }

    @SubscribeEvent
    public static void tique(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer o) || o.tickCount % 10 != 0) return;
        Cativeiro c = CATIVOS.get(o.getUUID());
        if (c == null) return;
        ServerPlayer j = o.server.getPlayerList().getPlayer(c.carcereiro);
        if (j == null || !j.isAlive() || j.level() != o.level() || o.serverLevel().getGameTime() > c.ate) {
            soltar(o, "Você conseguiu se soltar!");
            return;
        }
        o.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 3, true, false));
        o.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 30, 3, true, false));
        o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, true, false));
        if (o.distanceToSqr(j) > CORDA * CORDA) {
            if (o.isPassenger()) o.stopRiding();
            o.teleportTo(j.getX(), j.getY(), j.getZ());
        }
    }

    @SubscribeEvent
    public static void morreu(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer j) CATIVOS.remove(j.getUUID());
    }

    @SubscribeEvent
    public static void saiu(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID u = e.getEntity().getUUID();
        PROPOSTAS.remove(u);
        COBRANCAS.remove(u);
    }
}
