package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.gente.MenuDeBotoes.Botao;
import br.aquiaindacresce.mundo.Lugares;
import br.aquiaindacresce.poder.Acesso;
import br.aquiaindacresce.poder.Cargo;
import br.aquiaindacresce.poder.Carreira;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Permissao;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** O rei jogador cuidando de quem serve a ele: missões, confiança, cargo, soldados e o que cada um pode mexer. */
public final class Suditos {
    private Suditos() {}

    /** Missões que o rei mandou e ainda não foram respondidas. */
    private static final Map<UUID, Missoes.Missao> ENVIADAS = new HashMap<>();
    private static final int[] SOLDADOS = {0, 2, 4, 6, 8, Acesso.MAXIMO_DE_SOLDADOS}, PAGAS = {0, 10, 20, 40, 80};

    private record Material(Item item, int quantos) {}

    private static List<Material> materiais() {
        return List.of(new Material(AquiAindaCresce.RETALHO.get(), 16), new Material(Items.IRON_INGOT, 8), new Material(Items.OAK_LOG, 16), new Material(Itens.RACAO.get(), 6), new Material(Itens.AGUA_LIMPA.get(), 6));
    }

    static ServerPlayer online(MinecraftServer s, String uuid) {
        return uuid.isEmpty() ? null : s.getPlayerList().getPlayer(UUID.fromString(uuid));
    }

    static void avisar(ServerPlayer j, String t, ChatFormatting c) {
        if (j != null) j.sendSystemMessage(Component.literal(t).withStyle(c));
    }

    private static String nome(Mundo m, String uuid) {
        return m.fama(uuid).nome;
    }

    static List<String> gente(Mundo m, Reino r) {
        return m.servos.entrySet().stream().filter(e -> e.getValue().equals(r.id)).map(Map.Entry::getKey).toList();
    }

    /** Quantas pessoas esperam uma resposta do rei. */
    static int esperando(Mundo m, Reino r) {
        return (int) gente(m, r).stream().filter(u -> !espera(m, r, u).isEmpty()).count();
    }

    private static String espera(Mundo m, Reino r, String u) {
        Acesso a = m.acesso(u, r.id);
        List<String> l = new ArrayList<>();
        if (a.provas > 0) l.add("cumpriu missão, falta o seu julgamento");
        if (a.querMissao) l.add("pede uma missão");
        if (a.querCargo) l.add("pede promoção");
        return String.join(", ", l);
    }

    static void abrir(ServerPlayer j, Reino r, Consumer<ServerPlayer> voltar) {
        Mundo m = Estado.de(j.server);
        List<Botao> b = new ArrayList<>();
        List<String> todos = gente(m, r);
        b.add(botao("Gente de " + r.nome, null, todos.isEmpty() ? "Ninguém serve você ainda" : todos.size() + (todos.size() == 1 ? " pessoa serve você" : " pessoas servem você"), "Esperando resposta: " + esperando(m, r)));
        for (String u : todos) {
            Carreira c = m.carreira(u);
            String e = espera(m, r, u);
            b.add(botao(nome(m, u) + ", " + c.cargo.nome, p -> pessoa(p, r, u, x -> abrir(x, r, voltar)), e.isEmpty() ? "Confiança: " + m.respeito(u, r.id) + ". Mérito: " + c.merito : e.substring(0, 1).toUpperCase() + e.substring(1)));
        }
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, "Meu pessoal", todos.isEmpty() ? "Outro jogador precisa clicar em você e escolher Jurar servir. Aí você aceita." : "Quem merece mais do que tem hoje?", b);
    }

    private static boolean manda(ServerPlayer j, Reino r, String u) {
        return r.dono.equals(j.getStringUUID()) && Estado.de(j.server).servindo(u) == r;
    }

    static void pessoa(ServerPlayer j, Reino r, String u, Consumer<ServerPlayer> voltar) {
        Mundo m = Estado.de(j.server);
        if (!manda(j, r, u)) {
            voltar.accept(j);
            return;
        }
        Carreira c = m.carreira(u);
        Acesso a = m.acesso(u, r.id);
        String n = nome(m, u);
        ServerPlayer o = online(j.server, u);
        Consumer<ServerPlayer> aqui = p -> pessoa(p, r, u, voltar);
        List<Botao> b = new ArrayList<>();
        Missoes.Missao fazendo = o == null ? null : Missoes.atual(o);
        b.add(botao(n, null, "Cargo: " + c.cargo.nome, "Mérito: " + c.merito, "Confiança: " + m.respeito(u, r.id), o == null ? "Fora da ilha agora" : "Está na ilha",
                fazendo != null && fazendo.rei().equals(r.id) ? "Missão: " + Missoes.resumo(m, fazendo) : ENVIADAS.containsKey(UUID.fromString(u)) ? "Ainda não respondeu à sua missão" : "Sem missão"));
        if (a.provas > 0) b.add(botao("Julgar o serviço", p -> {
            if (!manda(p, r, u)) return;
            MenuDeBotoes.abrir(p, "O que você achou?", n + " cumpriu a missão. Ele está preparado para ter mais da sua confiança?", List.of(
                    botao("Está preparado", x -> julgar(x, r, u, true, aqui), "A confiança dele sobe"),
                    botao("Ainda não", x -> julgar(x, r, u, false, aqui), "Ele fica com o mérito e o pagamento, mas a confiança não muda"),
                    botao("Decido depois", aqui::accept)));
        }, a.provas == 1 ? "1 missão cumprida espera a sua palavra" : a.provas + " missões cumpridas esperam a sua palavra"));
        b.add(botao(a.querMissao ? "Dar a missão que ele pediu" : "Dar uma missão", p -> missao(p, r, u, aqui), "Você escolhe o trabalho e o pagamento"));
        Cargo sobe = c.cargo.proximo();
        if (sobe != null) {
            String falta = m.faltaParaCargo(u);
            b.add(botao("Promover a " + sobe.nome, p -> {
                if (!manda(p, r, u)) return;
                Cargo novo = m.promover(u);
                if (novo == null) MenuDeBotoes.respondeu(p, "Ainda falta a ele: " + m.faltaParaCargo(u) + ".");
                else {
                    ServerPlayer x = online(p.server, u);
                    if (x != null) Corte.premiar(x, r, novo);
                    else Poder.anunciar(p.server, n + " agora é " + novo.nome + " de " + r.nome);
                }
                pessoa(p, r, u, voltar);
            }, falta.isEmpty() ? "Ele já fez por merecer. A decisão é sua" : "Falta " + falta));
        }
        b.add(botao("Soldados: " + a.soldados, p -> soldados(p, r, u, aqui), "Quantos homens ele pode chamar para andar com ele"));
        for (Permissao q : Permissao.values()) {
            boolean tem = a.pode.contains(q);
            b.add(botao(q.nome + ": " + (tem ? "liberado" : "negado"), p -> {
                if (!manda(p, r, u)) return;
                if (tem) a.pode.remove(q);
                else a.pode.add(q);
                avisar(online(p.server, u), r.rei + (tem ? " tirou de você: " : " liberou para você: ") + q.nome.toLowerCase() + ".", tem ? ChatFormatting.RED : ChatFormatting.GREEN);
                pessoa(p, r, u, voltar);
            }, q.descricao, tem ? "Clique para negar" : "Clique para liberar"));
        }
        if (c.cargo != Cargo.SERVO) b.add(botao("Rebaixar", p -> {
            if (!manda(p, r, u)) return;
            c.cargo = Cargo.values()[c.cargo.ordinal() - 1];
            c.merito = Math.min(c.merito, c.cargo.merito);
            Poder.anunciar(p.server, n + " foi rebaixado a " + c.cargo.nome + " em " + r.nome);
            pessoa(p, r, u, voltar);
        }, "Perde um cargo e o mérito"));
        b.add(botao("Expulsar do reino", p -> MenuDeBotoes.abrir(p, n, "Tirar " + n + " do reino? Ele perde cargo, mérito e permissões.", List.of(
                botao("Expulsar", x -> {
                    if (!manda(x, r, u)) return;
                    ServerPlayer e = online(x.server, u);
                    if (e != null) {
                        Exercito.recuar(e, m, "Você perdeu o comando.");
                        Exercito.dispensar(e);
                    }
                    m.deixar(u);
                    ENVIADAS.remove(UUID.fromString(u));
                    Poder.anunciar(x.server, n + " foi expulso de " + r.nome);
                    voltar.accept(x);
                }),
                botao("Pensei melhor", aqui::accept))), "Não vira inimigo, mas perde tudo"));
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, n, espera(m, r, u).isEmpty() ? "O que ele pode, quem decide é você." : n + " espera uma resposta sua.", b);
    }

    private static void julgar(ServerPlayer j, Reino r, String u, boolean confia, Consumer<ServerPlayer> voltar) {
        Mundo m = Estado.de(j.server);
        if (manda(j, r, u) && m.julgar(u, r, confia))
            avisar(online(j.server, u), confia ? r.rei + " confia mais em você. Confiança: " + m.respeito(u, r.id) + "." : r.rei + " acha que você ainda não está preparado.", confia ? ChatFormatting.GREEN : ChatFormatting.YELLOW);
        voltar.accept(j);
    }

    private static void soldados(ServerPlayer j, Reino r, String u, Consumer<ServerPlayer> voltar) {
        Mundo m = Estado.de(j.server);
        List<Botao> b = new ArrayList<>();
        for (int q : SOLDADOS) b.add(botao(q == 0 ? "Nenhum" : q + " soldados", p -> {
            if (manda(p, r, u)) {
                m.acesso(u, r.id).soldados = q;
                ServerPlayer o = online(p.server, u);
                avisar(o, q == 0 ? r.rei + " tirou os seus soldados." : r.rei + " deu a você " + q + " soldados. Chame a escolta pelo trono.", ChatFormatting.YELLOW);
                if (o != null && Exercito.escolta(o).size() > q) Exercito.dispensar(o);
            }
            voltar.accept(p);
        }, q == m.acesso(u, r.id).soldados ? "É o que ele tem hoje" : ""));
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, "Soldados para " + nome(m, u), r.novo() ? "São os seus aliados, emprestados. Os que estão construindo ficam." : "Saem da guarda do reino enquanto andam com ele.", b);
    }

    // ---------------------------------------------------------------- missões

    private static void missao(ServerPlayer j, Reino r, String u, Consumer<ServerPlayer> voltar) {
        Mundo m = Estado.de(j.server);
        String nao = recusa(j, m, u);
        if (nao != null) {
            avisar(j, nao, ChatFormatting.YELLOW);
            MenuDeBotoes.respondeu(j, nao);
            voltar.accept(j);
            return;
        }
        Consumer<ServerPlayer> aqui = p -> missao(p, r, u, voltar);
        MenuDeBotoes.abrir(j, "Missão para " + nome(m, u), "Que trabalho ele vai fazer?", List.of(
                botao("Entregar material", p -> {
                    List<Botao> b = new ArrayList<>();
                    for (Material x : materiais()) for (int k = 1; k <= 2; k++) {
                        int q = x.quantos * k;
                        b.add(MenuDeBotoes.produto(x.item, q, q + " x " + new ItemStack(x.item).getHoverName().getString(), y -> pagamento(y, r, u, new Missoes.Missao(Missoes.Tipo.ENTREGAR, 0, 0, BuiltInRegistries.ITEM.getKey(x.item).toString(), q, 0, false, false, r.id), aqui), "Vai para o depósito do reino"));
                    }
                    b.add(botao("Voltar", aqui::accept));
                    MenuDeBotoes.abrir(p, "Entregar material", "Do que o reino precisa?", b);
                }, "8 de mérito para ele. O material fica com o reino"),
                botao("Limpar um covil", p -> alvos(p, r, u, Missoes.Tipo.LIMPAR, aqui), "16 de mérito. Derrubar o chefe de um bando"),
                botao("Buscar uma encomenda", p -> alvos(p, r, u, Missoes.Tipo.BUSCAR, aqui), "12 de mérito. Achar um pacote numa ruína"),
                botao("Voltar", voltar::accept)));
    }

    private static String recusa(ServerPlayer j, Mundo m, String u) {
        ServerPlayer o = online(j.server, u);
        if (o == null) return nome(m, u) + " não está na ilha agora.";
        if (Missoes.atual(o) != null && !Missoes.atual(o).rei().isEmpty()) return nome(m, u) + " ainda não terminou a última missão.";
        if (m.missoesHoje(u) <= 0) return nome(m, u) + " já trabalhou o bastante hoje. Amanhã tem mais.";
        return null;
    }

    private static void alvos(ServerPlayer j, Reino r, String u, Missoes.Tipo t, Consumer<ServerPlayer> voltar) {
        List<Botao> b = new ArrayList<>();
        for (Lugares.Lugar l : Missoes.alvos(j.serverLevel(), r, t)) b.add(botao(l.nome(), p -> pagamento(p, r, u, new Missoes.Missao(t, 0, l.id(), t == Missoes.Tipo.BUSCAR ? BuiltInRegistries.ITEM.getKey(Itens.ENCOMENDA.get()).toString() : "", t == Missoes.Tipo.BUSCAR ? 1 : 0, 0, false, false, r.id), voltar),
                l.tipo().nome, (int) Math.hypot(l.x() - r.x, l.z() - r.z) + " blocos do trono"));
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, t == Missoes.Tipo.LIMPAR ? "Limpar um covil" : "Buscar uma encomenda", b.size() == 1 ? "Não sobrou nenhum lugar assim por perto." : "Onde?", b);
    }

    private static void pagamento(ServerPlayer j, Reino r, String u, Missoes.Missao q, Consumer<ServerPlayer> voltar) {
        List<Botao> b = new ArrayList<>();
        for (int v : PAGAS) if (v <= r.fichas) b.add(botao(v == 0 ? "Sem pagamento" : v + " fichas", p -> enviar(p, r, u, q.pagando(v)), v == 0 ? "Só o mérito" : "Sai do cofre quando ele terminar"));
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, "Quanto vale?", "O cofre tem " + r.fichas + " fichas. " + Missoes.pedido(q), b);
    }

    private static void enviar(ServerPlayer j, Reino r, String u, Missoes.Missao q) {
        Mundo m = Estado.de(j.server);
        String nao = !manda(j, r, u) ? "Ele não serve mais você." : recusa(j, m, u);
        if (nao == null) {
            ServerPlayer o = online(j.server, u);
            ENVIADAS.put(UUID.fromString(u), q);
            m.acesso(u, r.id).querMissao = false;
            avisar(o, r.rei + " tem uma missão para você. Clique nele com a mão vazia, ou no trono, para responder.", ChatFormatting.GOLD);
            if (o.level() == j.level() && o.distanceToSqr(j) < 24 * 24) oferta(o, r, x -> MenuDeBotoes.fechar(x));
        }
        avisar(j, nao != null ? nao : "Missão enviada a " + nome(m, u) + ".", nao != null ? ChatFormatting.RED : ChatFormatting.GREEN);
        MenuDeBotoes.fechar(j);
    }

    static Missoes.Missao enviada(ServerPlayer j, Reino r) {
        Missoes.Missao q = ENVIADAS.get(j.getUUID());
        return q != null && q.rei().equals(r.id) ? q : null;
    }

    /** O servo vê a missão que o rei escolheu e responde. */
    static void oferta(ServerPlayer j, Reino r, Consumer<ServerPlayer> voltar) {
        Missoes.Missao q = enviada(j, r);
        if (q == null) {
            voltar.accept(j);
            return;
        }
        Mundo m = Estado.de(j.server);
        MenuDeBotoes.abrir(j, "Missão de " + r.rei, Missoes.pedido(q), List.of(
                botao("Considere feito", p -> {
                    if (enviada(p, r) != q || m.servindo(p.getStringUUID()) != r) return;
                    ENVIADAS.remove(p.getUUID());
                    m.pegouMissao(p.getStringUUID());
                    Missoes.aceitar(p, q);
                    avisar(online(p.server, r.dono), p.getGameProfile().getName() + " aceitou a missão.", ChatFormatting.GREEN);
                    voltar.accept(p);
                }, "+" + q.merito() + " de mérito e " + q.premio() + " fichas. Depois " + r.rei + " decide se confia mais em você"),
                botao("Agora não", p -> {
                    ENVIADAS.remove(p.getUUID());
                    avisar(online(p.server, r.dono), p.getGameProfile().getName() + " recusou a missão.", ChatFormatting.YELLOW);
                    voltar.accept(p);
                })));
    }

    /** O servo bate à porta do rei. */
    static String pedir(ServerPlayer j, Reino r, boolean cargo) {
        Mundo m = Estado.de(j.server);
        String id = j.getStringUUID();
        Acesso a = m.acesso(id, r.id);
        if (cargo) {
            String falta = m.faltaParaCargo(id);
            if (falta == null || !falta.isEmpty()) return "Ainda não. Falta " + falta + ".";
            a.querCargo = true;
        } else {
            if (m.missoesHoje(id) <= 0) return "Por hoje chega de trabalho. Volte amanhã.";
            a.querMissao = true;
        }
        ServerPlayer rei = online(j.server, r.dono);
        avisar(rei, j.getGameProfile().getName() + (cargo ? " pede para subir de cargo." : " pede uma missão.") + " Clique nele com a mão vazia, ou use o trono: Meu pessoal.", ChatFormatting.GOLD);
        return rei == null ? r.rei + " está fora. Quando voltar, o seu pedido vai estar no trono." : "O pedido chegou a " + r.rei + ".";
    }
}
