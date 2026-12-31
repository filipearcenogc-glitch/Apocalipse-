package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.gente.MenuDeBotoes.Botao;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Ramo;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** A mesa de desenhos do trono: escolher o caminho, pagar a oficina e ver em que pé estão os outros. */
final class Pesquisa {
    private Pesquisa() {}

    static void abrir(ServerPlayer j, Reino r, Consumer<ServerPlayer> voltar) {
        Mundo m = Estado.de(j.server);
        List<Botao> b = new ArrayList<>();
        b.add(botao(r.nome, null, r.situacaoDaPesquisa() + ".", "Sucata: " + r.sucata + ", fichas: " + r.fichas));
        if (r.ramo == null) for (Ramo q : Ramo.values()) b.add(botao(q.nome, p -> {
            if (r.ramo == null) {
                r.ramo = q;
                MenuDeBotoes.respondeu(p, "Está decidido: " + q.nome.toLowerCase() + ".");
            }
            abrir(p, r, voltar);
        }, q.efeito));
        else {
            String nao = r.recusaPesquisa(m.ultimoDia);
            b.add(botao("Pagar a oficina", p -> {
                String agora = r.recusaPesquisa(m.ultimoDia);
                if (agora == null) {
                    r.investir(m.ultimoDia);
                    p.playNotifySound(SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5F, 1.1F);
                    if (r.avancar()) anunciar(p.server, r);
                }
                MenuDeBotoes.respondeu(p, agora != null ? agora + "." : "A oficina vira a noite trabalhando.");
                abrir(p, r, voltar);
            }, nao != null ? nao : Reino.CUSTO_SUCATA + " de sucata e " + Reino.CUSTO_FICHAS + " fichas. Até " + Reino.PAGOS_POR_DIA + " vezes por dia"));
            b.add(botao(r.ramo.nome, null, r.ramo.efeito));
        }
        // Rádio e boato: a era dos outros todo mundo sabe.
        List<String> l = new ArrayList<>();
        for (Reino o : m.reinos.values()) if (o != r) l.add(o.nome + ": " + o.nomeDaEra().substring(o.nomeDaEra().lastIndexOf(' ') + 1));
        b.add(botao("Era dos outros", null, l.toArray(new String[0])));
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, "Pesquisa", r.ramo == null ? "Em que o seu reino vai ser bom? Só dá para escolher uma vez." : "Quem para de descobrir morre com a arma do ano passado.", b);
    }

    static void anunciar(MinecraftServer s, Reino r) {
        Poder.anunciar(s, r.nome + " entrou na " + r.nomeDaEra() + ": " + r.ramo.descoberta(r.era));
        chegou(s, r);
    }

    /** Conta aos donos e aos servos o que mudou. */
    static void chegou(MinecraftServer s, Reino r) {
        Mundo m = Estado.de(s);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (r.dono.equals(p.getStringUUID()) || m.servindo(p.getStringUUID()) == r) {
            p.sendSystemMessage(Component.literal("Seu reino está na " + r.nomeDaEra() + ". " + r.ramo.efeito + ".").withStyle(ChatFormatting.GREEN));
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 0.9F);
        }
    }
}
