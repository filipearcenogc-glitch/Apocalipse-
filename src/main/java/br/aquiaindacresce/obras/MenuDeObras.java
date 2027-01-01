package br.aquiaindacresce.obras;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.gente.MenuDeBotoes;
import br.aquiaindacresce.gente.MenuDeBotoes.Botao;
import br.aquiaindacresce.gente.Papel;
import br.aquiaindacresce.gente.Sobrevivente;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Predio;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Encomendar, acompanhar e abastecer obras. Abre pela conversa com um aliado ou pelo trono. */
public final class MenuDeObras {
    private MenuDeObras() {}

    private static final int[] TAMANHOS = {16, 26, 38};
    private static final String[] NOMES = {"pequena", "média", "grande"};

    public static void abrir(ServerPlayer j, Reino r) {
        Mundo m = Estado.de(j.server);
        List<Botao> b = new ArrayList<>();
        int gente = construtores(j).size();
        Obra atual = m.obraDe(r.id);
        b.add(botao("Canteiro de " + r.nome, null, "Construtores aqui: " + gente, "Madeira: " + r.madeira, "Sucata: " + r.sucata, "Metal: " + r.metal,
                atual == null ? "Nenhuma obra em andamento" : "Fazendo: " + atual.nome() + ", " + 100L * atual.feito / Math.max(1, Canteiro.planta(atual).size()) + "%",
                "Na fila: " + m.obras.stream().filter(o -> o.reino.equals(r.id)).count() + " de " + Canteiro.FILA));
        b.add(botao("Entregar material", p -> {
            entregar(p, r);
            abrir(p, r);
        }, "Leva do seu bolso: troncos, tábuas, retalhos,", "blocos de sucata, chapas e ferro", "Tronco e barra de ferro valem 4"));
        b.add(botao("Pôr todos para trabalhar", p -> {
            int n = 0;
            for (Sobrevivente s : aliados(p)) {
                s.construtor = true;
                s.seguindo = false;
                s.clearRestriction();
                n++;
            }
            p.sendSystemMessage(Component.literal(n == 0 ? "Você não tem aliados por perto. Recrute andarilhos." : n + " aliados foram para a obra").withStyle(ChatFormatting.YELLOW));
        }, "Mais gente, obra mais rápida"));
        if (m.brechas.containsKey(r.id)) {
            boolean vai = br.aquiaindacresce.guerra.Brechas.emConserto(j.serverLevel(), m, r);
            b.add(botao(vai ? "Consertando a muralha" : "Consertar a muralha", p -> {
                String nao = br.aquiaindacresce.guerra.Brechas.mandarConsertar(p.serverLevel(), m, r);
                p.sendSystemMessage(Component.literal(nao == null ? "Mãos à obra: o buraco está sendo fechado." : nao).withStyle(nao == null ? ChatFormatting.GREEN : ChatFormatting.RED));
                abrir(p, r);
            }, "Faltam " + m.brechas.get(r.id).size() + " blocos. Custa " + br.aquiaindacresce.guerra.Brechas.custo(m, r) + " de " + Material.values()[Math.max(0, Math.min(2, r.grau()))].nome,
                    "Ou feche você mesmo: material na mão e botão direito na beira do buraco"));
        }
        b.add(botao("Produção", p -> producao(p, r), "Fábrica, fazenda, mina, oficina e quartel", "O que faz o reino ficar forte sozinho"));
        for (Projeto t : Projeto.values()) {
            if (t.predio != null) continue;
            if (t == Projeto.MURALHA) {
                if (r.novo()) b.add(botao("Muralha", p -> tamanhoDaMuralha(p, r), t.descricao));
            } else b.add(botao(t.nome, p -> nivel(p, r, t, 0), t.descricao, "Fica onde você está de pé"));
        }
        if (r.novo() && r.plano == 0) b.add(botao("Aplainar o terreno", p -> {
            String t = Terraplanagem.marcar(r);
            p.sendSystemMessage(Component.literal(t).withStyle(ChatFormatting.YELLOW));
            if (r.plano > 0) MenuDeBotoes.fechar(p);
            else abrir(p, r);
        }, "Limpa e nivela a área em volta do trono", "O que você construiu não é tocado"));
        if (atual != null) b.add(botao("Cancelar obra atual", p -> {
            m.obras.remove(atual);
            abrir(p, r);
        }, "O que já foi feito fica de pé"));
        MenuDeBotoes.abrir(j, "Obras", "O que vamos levantar?", b);
    }

    /** Cada prédio, o que rende e o que falta para crescer. */
    private static void producao(ServerPlayer j, Reino r) {
        List<Botao> b = new ArrayList<>();
        for (Predio t : Predio.values()) {
            int tem = r.tamanho(t);
            b.add(botao(tem == 0 ? t.nome : t.nome + " " + tem, p -> predio(p, r, t), t.descricao, tem == 0 ? "Ainda não existe aqui" : t.rende(tem),
                    tem == Predio.MAXIMO ? "No maior tamanho" : "Próximo: " + t.rende(tem + 1)));
        }
        b.add(botao("Voltar", p -> abrir(p, r)));
        MenuDeBotoes.abrir(j, "Produção", "Quem trabalha no reino?", b);
    }

    private static void predio(ServerPlayer j, Reino r, Predio t) {
        List<Botao> b = new ArrayList<>();
        int[] v = r.predios.get(t);
        int tem = v == null ? 0 : v[0], pede = Predio.pede(tem + 1);
        if (v != null) b.add(botao(tem < Predio.MAXIMO ? "Aumentar para " + (tem + 1) : "Refazer o que quebrou", p -> {
            int quer = Math.min(Predio.MAXIMO, tem + 1);
            if (quer > tem && r.nivel < pede) MenuDeBotoes.respondeu(p, "O reino precisa ser " + Reino.nomeDoNivel(pede) + ".");
            else encomendar(p, r, emPe(r, t, quer - 1, v[1], v[2], v[3]));
        }, tem < Predio.MAXIMO ? r.nivel < pede ? "Precisa ser " + Reino.nomeDoNivel(pede) : t.rende(tem + 1) : t.rende(tem), "Fica no mesmo lugar e só gasta o que falta"));
        int novo = Math.max(1, tem);
        b.add(botao(v == null ? "Construir aqui" : "Mudar para cá", p -> {
            if (r.nivel < Predio.pede(novo)) MenuDeBotoes.respondeu(p, "O reino precisa ser " + Reino.nomeDoNivel(Predio.pede(novo)) + ".");
            else encomendar(p, r, emPe(r, t, novo - 1, p.getBlockX(), p.getBlockY() - 1, p.getBlockZ()));
        }, "Você fica no meio do lote. Ocupa " + (2 * Industria.lx(t) + 1) + " x " + (2 * Industria.lz(t) + 1), r.nivel < Predio.pede(novo) ? "Precisa ser " + Reino.nomeDoNivel(Predio.pede(novo)) : t.rende(novo),
                "Até " + Planta.custo(emPe(r, t, novo - 1, j.getBlockX(), j.getBlockY() - 1, j.getBlockZ())) + " de " + Material.values()[novo - 1].nome));
        b.add(botao("Escolham o lugar por mim", p -> {
            if (r.nivel < Predio.pede(novo)) {
                MenuDeBotoes.respondeu(p, "O reino precisa ser " + Reino.nomeDoNivel(Predio.pede(novo)) + ".");
                return;
            }
            Obra o = Crescimento.lote(p.serverLevel(), Estado.de(p.server), r, t, novo - 1);
            if (o == null) MenuDeBotoes.respondeu(p, "Não achamos espaço livre. Abra lugar, ou escolha você onde vai ficar.");
            else encomendar(p, r, o);
        }, "O povo acha um espaço vazio perto do trono", "O contorno brilha no chão"));
        b.add(botao("Ver o tamanho no chão", p -> {
            Crescimento.mostrar(p.serverLevel(), emPe(r, t, novo - 1, p.getBlockX(), p.getBlockY() - 1, p.getBlockZ()));
            MenuDeBotoes.fechar(p);
        }, "Marca por 20 segundos o lote em volta de você", "A entrada fica para o sul"));
        b.add(botao("Voltar", p -> producao(p, r)));
        MenuDeBotoes.abrir(j, t.nome, t.descricao, b);
    }

    private static Obra emPe(Reino r, Predio t, int nivel, int x, int y, int z) {
        Obra o = new Obra(r.id, Projeto.de(t), nivel, 0, x, y, z);
        o.plano = r.plano > 0 && Math.max(Math.abs(x - r.x) + o.lx(), Math.abs(z - r.z) + o.lz()) <= r.plano;
        return o;
    }

    private static void tamanhoDaMuralha(ServerPlayer j, Reino r) {
        List<Botao> b = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            // Muro em cima da rampa ficaria torto: ele acompanha a área plana.
            int t = r.plano > 0 ? Math.max(10, Math.min(TAMANHOS[i], r.plano - 2)) : TAMANHOS[i];
            if (i > 0 && r.plano > 0 && r.plano - 2 <= TAMANHOS[i - 1]) break;
            b.add(botao("Muralha " + NOMES[i], p -> nivel(p, r, Projeto.MURALHA, t), (2 * t + 1) + " x " + (2 * t + 1) + " blocos em volta do trono"));
        }
        MenuDeBotoes.abrir(j, "Muralha", "De que tamanho?", b);
    }

    private static void nivel(ServerPlayer j, Reino r, Projeto t, int tamanho) {
        List<Botao> b = new ArrayList<>();
        int gente = Math.max(1, construtores(j).size());
        for (int i = 0; i < (t == Projeto.HORTA || t == Projeto.PRISAO ? 1 : 3); i++) {
            Obra o = t == Projeto.MURALHA ? new Obra(r.id, t, i, tamanho, r.x, r.y, r.z)
                    : new Obra(r.id, t, i, 0, j.getBlockX(), j.getBlockY() - 1, j.getBlockZ());
            o.plano = r.plano > 0 && (t == Projeto.MURALHA || Math.max(Math.abs(o.x - r.x), Math.abs(o.z - r.z)) + 6 <= r.plano);
            int blocos = (int) Planta.desenhar(o).stream().filter(q -> !q.abrir()).count();
            b.add(botao(o.nome(),
                    p -> encomendar(p, r, o), "Até " + (blocos + 3) / 4 + " de " + o.material().nome, "Cerca de " + Math.max(1, blocos * 24 / 20 / 60 / gente) + " min com " + gente + " trabalhando"));
        }
        MenuDeBotoes.abrir(j, t.nome, "Com que material?", b);
    }

    private static void encomendar(ServerPlayer j, Reino r, Obra o) {
        Mundo m = Estado.de(j.server);
        String erro = null;
        if (!r.dono.equals(j.getStringUUID())) erro = "Este reino não é mais seu";
        else if (m.obras.stream().filter(x -> x.reino.equals(r.id)).count() >= Canteiro.FILA) erro = "A fila está cheia";
        else if (o.projeto != Projeto.MURALHA && !r.contem(o.x, o.z) && (o.projeto.predio == null || Math.max(Math.abs(o.x - r.x), Math.abs(o.z - r.z)) > r.raio + Industria.ALEM)) erro = "Fora do seu reino";
        else if (o.projeto != Projeto.MURALHA && (o.projeto.predio == null ? Math.max(Math.abs(o.x - r.x), Math.abs(o.z - r.z)) < 8 : o.encosta(r.x, r.z, 2, 2))) erro = "Perto demais do trono";
        else if (Terreno.pendente(r)) erro = "Espere o terreno ficar pronto";
        else if (o.projeto != Projeto.MURALHA && Terreno.recusa(r, o.x, o.z, o.y, o.lx(), o.lz()) != null) erro = Terreno.recusa(r, o.x, o.z, o.y, o.lx(), o.lz());
        else for (Obra x : m.obras) if (x.reino.equals(r.id) && x.projeto != Projeto.MURALHA && o.projeto != Projeto.MURALHA && o.encosta(x.x, x.z, x.lx(), x.lz())) erro = "Já tem obra marcada aqui";
        if (erro == null && o.projeto != Projeto.MURALHA) for (var e : r.predios.entrySet())
            if (e.getKey() != o.projeto.predio && o.encosta(e.getValue()[1], e.getValue()[3], Industria.lx(e.getKey()), Industria.lz(e.getKey()))) erro = "Perto demais de: " + e.getKey().nome;
        if (erro != null) {
            j.displayClientMessage(Component.literal(erro).withStyle(ChatFormatting.RED), true);
            return;
        }
        m.obras.add(o);
        j.sendSystemMessage(Component.literal(o.nome() + " na fila. " + (construtores(j).isEmpty() ? "Falta gente: fale com um aliado e mande construir." : "Mantenha o canteiro abastecido.")).withStyle(ChatFormatting.GREEN));
    }

    private static List<Sobrevivente> aliados(ServerPlayer j) {
        return j.serverLevel().getEntitiesOfClass(Sobrevivente.class, j.getBoundingBox().inflate(70), s -> s.papel == Papel.ALIADO && !s.traidor && j.getUUID().equals(s.senhor));
    }

    private static List<Sobrevivente> construtores(ServerPlayer j) {
        return aliados(j).stream().filter(s -> s.construtor).toList();
    }

    private static void entregar(ServerPlayer j, Reino r) {
        int mad = 0, suc = 0, met = 0;
        for (int i = 0; i < j.getInventory().getContainerSize(); i++) {
            ItemStack s = j.getInventory().getItem(i);
            int q = s.getCount();
            if (s.isEmpty()) continue;
            if (s.is(ItemTags.LOGS)) mad += q * 4;
            else if (s.is(ItemTags.PLANKS)) mad += q;
            else if (s.is(AquiAindaCresce.RETALHO.get())) suc += q;
            else if (s.is(AquiAindaCresce.SUCATA.get().asItem())) suc += q * 4;
            else if (s.is(Items.IRON_INGOT)) met += q * 4;
            else if (s.is(AquiAindaCresce.CHAPA.get().asItem())) met += q * 2;
            else continue;
            s.shrink(q);
        }
        r.madeira += mad;
        r.sucata += suc;
        r.metal += met;
        j.sendSystemMessage(Component.literal(mad + suc + met == 0 ? "Você não tem material" : "Entregue: " + mad + " de madeira, " + suc + " de sucata, " + met + " de metal").withStyle(ChatFormatting.YELLOW));
    }
}
