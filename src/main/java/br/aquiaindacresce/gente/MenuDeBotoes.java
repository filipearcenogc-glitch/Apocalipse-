package br.aquiaindacresce.gente;

import br.aquiaindacresce.rede.AbrirConversa;
import br.aquiaindacresce.rede.Escolha;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Conversa com frase e botões. A tela só mostra; quem decide o que cada botão faz é o servidor. */
public final class MenuDeBotoes {
    private MenuDeBotoes() {}

    /** Ação nula é só informação. */
    public record Botao(String nome, String detalhe, Consumer<ServerPlayer> acao, ItemStack icone) {}

    private record Sessao(int id, Entity quem, Vec3 onde, List<Botao> botoes, List<String> dados) {}

    private static final Map<UUID, Sessao> SESSOES = new HashMap<>();
    /** O que foi dito durante a ação de um botão. */
    private static final Map<UUID, String> RESPOSTAS = new HashMap<>();
    private static UUID agindo;
    private static boolean reabriu;
    private static int contador;

    public static Botao botao(String nome, Consumer<ServerPlayer> acao, String... linhas) {
        return new Botao(nome, String.join(acao == null ? "\n" : ". ", linhas), acao, ItemStack.EMPTY);
    }

    /** Botão de loja: mostra o que está à venda. */
    public static Botao produto(ItemLike item, int quantos, String nome, Consumer<ServerPlayer> acao, String detalhe) {
        return new Botao(nome, detalhe, acao, new ItemStack(item, quantos));
    }

    public static void abrir(ServerPlayer j, String titulo, String frase, List<Botao> b) {
        abrir(j, null, titulo, frase, b);
    }

    public static void abrir(ServerPlayer j, Entity quem, String titulo, String frase, List<Botao> todos) {
        List<Botao> b = new ArrayList<>();
        List<String> dados = new ArrayList<>();
        for (Botao x : todos) {
            if (x.acao != null) b.add(x);
            else {
                dados.add("#" + x.nome);
                if (!x.detalhe.isEmpty()) dados.addAll(List.of(x.detalhe.split("\n")));
            }
        }
        if (j.getUUID().equals(agindo)) {
            reabriu = true;
            frase = RESPOSTAS.getOrDefault(j.getUUID(), frase);
        }
        Sessao s = new Sessao(++contador, quem, quem == null ? j.position() : quem.position(), b, dados);
        SESSOES.put(j.getUUID(), s);
        PacketDistributor.sendToPlayer(j, new AbrirConversa(s.id, quem == null ? -1 : quem.getId(), titulo, frase, dados,
                b.stream().map(x -> new AbrirConversa.Opcao(x.nome, x.detalhe, x.icone)).toList()));
    }

    /** Guarda a fala para aparecer na própria conversa. */
    public static void respondeu(ServerPlayer j, String texto) {
        if (j.getUUID().equals(agindo)) RESPOSTAS.put(j.getUUID(), texto);
    }

    public static void escolheu(ServerPlayer j, Escolha e) {
        Sessao s = SESSOES.get(j.getUUID());
        if (s == null || s.id != e.conversa()) return;
        SESSOES.remove(j.getUUID());
        if (e.opcao() < 0 || e.opcao() >= s.botoes.size() || !j.isAlive()) return;
        boolean longe = s.quem != null ? s.quem.isRemoved() || !s.quem.isAlive() || s.quem.distanceToSqr(j) > 100 : j.position().distanceToSqr(s.onde) > 144;
        if (longe) {
            fechar(j);
            return;
        }
        agindo = j.getUUID();
        reabriu = false;
        try {
            s.botoes.get(e.opcao()).acao.accept(j);
            String dito = RESPOSTAS.get(j.getUUID());
            if (reabriu) return;
            agindo = null;
            if (dito != null && s.quem instanceof Sobrevivente p && p.isAlive() && !p.isRemoved()) {
                List<Botao> b = new ArrayList<>();
                if (!p.inimigo(j) && !p.traidor) b.add(botao("Continuar a conversa", x -> Dialogos.abrir(x, p)));
                b.add(botao("Ir embora", MenuDeBotoes::fechar));
                abrir(j, p, p.nomeCurto(), dito, b);
            } else fechar(j);
        } finally {
            agindo = null;
            RESPOSTAS.remove(j.getUUID());
        }
    }

    public static void fechar(ServerPlayer j) {
        SESSOES.remove(j.getUUID());
        PacketDistributor.sendToPlayer(j, new AbrirConversa(0, -1, "", "", List.of(), List.of()));
    }

    public static void esquecer(ServerPlayer j) {
        SESSOES.remove(j.getUUID());
    }

    // Usado pelos testes para clicar como o cliente clicaria.

    public static List<String> opcoes(ServerPlayer j) {
        Sessao s = SESSOES.get(j.getUUID());
        return s == null ? List.of() : s.botoes.stream().map(Botao::nome).toList();
    }

    public static void clicar(ServerPlayer j, int i) {
        escolheu(j, new Escolha(SESSOES.get(j.getUUID()).id, i));
    }
}
