package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.gente.MenuDeBotoes.Botao;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Quem vem em nome de um rei com medo. Espera de pé, desarmado, diante do trono do jogador. */
final class Enviado {
    private Enviado() {}

    /** {reino de onde veio, reino onde espera}, ou nulo para quem não é enviado. */
    static String[] de(Entity e) {
        String v = Populacao.vaga(e);
        return v.startsWith("e:") ? v.substring(2).split(":") : null;
    }

    static void segundo(ServerLevel n, Mundo m, Map<String, Entity> vivos) {
        for (Entity e : List.copyOf(vivos.values())) {
            String[] q = de(e);
            if (q == null || m.enviadoEm(q[1]) == m.reinos.get(q[0]) && m.reinos.containsKey(q[0])) continue;
            // Recado dado, ele some na poeira.
            n.sendParticles(ParticleTypes.POOF, e.getX(), e.getY() + 1, e.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
            vivos.remove(Populacao.vaga(e));
            e.discard();
        }
        for (Reino r : m.reinos.values()) {
            Reino o = r.deJogador() ? m.enviadoEm(r.id) : null;
            if (o == null) continue;
            Populacao.ocupar(n, m, "e:" + o.id + ":" + r.id, r.x + (r.novo() ? 2 : 0), r.y + (r.novo() ? 0 : 1), r.z + (r.novo() ? 2 : -3), 3, 0, Gentes.SOBREVIVENTE.get(), s -> {
                s.preparar(Papel.ANDARILHO, "");
                s.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                // A farda diz de onde ele vem.
                for (var p : Corte.farda(o.id).pecas()) {
                    ItemStack i = new ItemStack(p.get());
                    EquipmentSlot onde = s.getEquipmentSlotForItem(i);
                    if (onde == EquipmentSlot.HEAD) continue;
                    s.setItemSlot(onde, i);
                    s.setDropChance(onde, 0);
                }
                s.setCustomName(Component.literal("Enviado de " + o.nome));
            });
        }
    }

    static void avisar(MinecraftServer sv, Mundo m, Reino r) {
        ServerPlayer j = r.deJogador() ? Suditos.online(sv, r.dono) : null;
        if (j == null) return;
        Reino o = m.enviadoEm(r.id);
        if (o == null) return;
        j.sendSystemMessage(Component.literal("Alguém de " + o.nome + " espera de pé diante do seu trono, sem arma na mão.").withStyle(ChatFormatting.GOLD));
        j.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1, 0.6F);
    }

    /** Uma linha para o menu do trono. */
    static String medo(Mundo m, Reino r) {
        String falta = m.faltaMedo(r);
        if (falta != null) return falta;
        long q = m.reinos.values().stream().filter(o -> m.teme(o, r)).count();
        return q == 0 ? "Os outros reis ainda acham que aguentam você" : q == 1 ? "Um rei já perde o sono por sua causa" : q + " reis já perdem o sono por sua causa";
    }

    static void abrir(ServerPlayer j, Sobrevivente s) {
        Mundo m = s.mundo();
        String[] q = de(s);
        Reino o = m.reinos.get(q[0]), r = m.reinos.get(q[1]);
        if (o == null || r == null || m.enviadoEm(r.id) != o) return;
        if (!r.dono.equals(j.getStringUUID())) {
            MenuDeBotoes.abrir(j, s, s.nomeCurto(), "Meu recado é só para " + r.rei + ".", List.of(botao("Seguir caminho", MenuDeBotoes::fechar)));
            return;
        }
        receber(j, s, o, r);
    }

    static void receber(ServerPlayer j, Sobrevivente s, Reino o, Reino r) {
        Mundo m = br.aquiaindacresce.poder.Estado.de(j.server);
        List<Reino> junto = m.vassalosDe(o.id);
        int[] p = m.presente(o);
        List<Botao> b = new ArrayList<>();
        List<String> l = new ArrayList<>(List.of("Rei: " + o.rei, "Nível " + o.nivel + ": " + o.nomeDoNivel(), o.nomeDaEra()));
        for (Reino v : junto) l.add("Traz junto: " + v.nome);
        b.add(botao(o.nome, null, l.toArray(new String[0])));
        b.add(botao("Aceitar os joelhos deles", x -> fechar(x, s, o, r, false), "Agora: " + p[0] + " fichas e " + p[1] + " de sucata. Depois, tributo todo dia"));
        b.add(botao("Exigir o dobro", x -> {
            if (m.aceitaDobro(o, r)) fechar(x, s, o, r, true);
            else if (vale(x, m, o, r)) {
                m.dispensarEnviado(o, r, 6);
                fim(x, s, "Meu rei tem medo. Não tem tanto assim.");
            }
        }, "Só aceita quem está apavorado: fama " + Mundo.FAMA_DO_PAVOR + " ou o dobro da força. Senão, vai embora"));
        b.add(botao("Mandar embora", x -> {
            if (!vale(x, m, o, r)) return;
            m.dispensarEnviado(o, r, 6);
            fim(x, s, "Ele não vai gostar de ouvir isso.");
        }, "Continuam em guerra com você"));
        b.add(botao("Deixar esperando", MenuDeBotoes::fechar));
        String fala = m.fama(r.dono).crueldade >= 60 ? "Por favor... ouvimos o que você faz com quem resiste. " + o.rei + " se ajoelha." : junto.isEmpty() ? o.rei + " ouviu falar de você. Prefere se ajoelhar a esperar a sua tropa." : o.rei + " fala por todos que servem a ele. Nenhum quer ver a sua bandeira no portão.";
        MenuDeBotoes.abrir(j, s, "Enviado de " + o.nome, fala, b);
    }

    private static boolean vale(ServerPlayer j, Mundo m, Reino o, Reino r) {
        if (m.enviadoEm(r.id) == o) return true;
        MenuDeBotoes.fechar(j);
        return false;
    }

    private static void fechar(ServerPlayer j, Sobrevivente s, Reino o, Reino r, boolean dobro) {
        Mundo m = br.aquiaindacresce.poder.Estado.de(j.server);
        if (!vale(j, m, o, r)) return;
        List<Reino> junto = m.vassalosDe(o.id);
        if (!m.aceitarEnviado(o, r, dobro)) return;
        StringBuilder t = new StringBuilder(o.nome);
        for (int i = 0; i < junto.size(); i++) t.append(i == junto.size() - 1 ? " e " : ", ").append(junto.get(i).nome);
        Poder.anunciar(j.server, t + (junto.isEmpty() ? " se ajoelhou" : " se ajoelharam") + " diante de " + r.nome + ", por medo de " + r.rei);
        j.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 0.7F);
        fim(j, s, dobro ? "O dobro. Está bem. Só não mande ninguém lá." : "Ele vai respirar melhor hoje. Obrigado.");
    }

    private static void fim(ServerPlayer j, Sobrevivente s, String fala) {
        if (s != null && s.isAlive()) Dialogos.falar(j, s, fala);
        else {
            MenuDeBotoes.fechar(j);
            j.sendSystemMessage(Component.literal("Enviado: " + fala).withStyle(ChatFormatting.GRAY));
        }
    }

    static void morreu(Sobrevivente s, ServerPlayer culpado, Mundo m) {
        String[] q = de(s);
        Reino o = m.reinos.get(q[0]), r = m.reinos.get(q[1]);
        // Só o dono do trono responde por isto; bicho ou bandido não acaba com a oferta.
        if (o == null || r == null || culpado == null || !r.dono.equals(culpado.getStringUUID()) || m.enviadoEm(r.id) != o) return;
        for (Mundo.Noticia x : m.enviadoMorto(o, r)) Poder.anunciar(culpado.server, x.texto());
    }
}
