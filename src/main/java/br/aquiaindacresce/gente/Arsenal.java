package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.gente.MenuDeBotoes.Botao;
import br.aquiaindacresce.guerra.Guerra;
import br.aquiaindacresce.guerra.Projeto;
import br.aquiaindacresce.poder.Encomenda;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Ordem;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** O depósito de guerra de um reino: guardar o que se achou, mandar fazer o que falta e tirar os carros da garagem. */
public final class Arsenal {
    private Arsenal() {}

    /** @param rei nulo quando a conversa é pelo trono. */
    static void abrir(ServerPlayer j, Sobrevivente rei, Reino r, Consumer<ServerPlayer> voltar) {
        Mundo m = Estado.de(j.server);
        boolean dono = r.dono.equals(j.getStringUUID());
        int t = r.tropa();
        List<Botao> b = new ArrayList<>();
        b.add(botao("Arsenal de " + r.nome, null, "Armaduras: " + r.armaduras + " de " + r.teto() + (r.pecas > 0 ? " e " + r.pecas + (r.pecas == 1 ? " peça" : " peças") : ""), "Armas pesadas: " + r.armas + " de " + r.teto(),
                "Carros: " + r.carros + " de " + r.tetoDeCarros(), "Canhões: " + r.defesas + " de " + r.tetoDeDefesas(), "Sucata: " + r.sucata + ", fichas: " + r.fichas,
                t == 0 ? "Este reino ainda não tem tropa" : "Para marchar: " + t + " armaduras, " + t + " armas e " + r.comidaDaMarcha() + " de comida"));
        int pecas = pecas(j), armas = armas(j);
        b.add(botao("Guardar armaduras", p -> {
            int q = r.guardarPecas(pecas(p));
            tirarPecas(p, q);
            respondeu(p, rei, q == 0 ? "Você não trouxe nenhuma armadura que caiba aqui." : q + (q == 1 ? " peça guardada." : " peças guardadas.") + " Temos " + r.armaduras + " conjuntos." + merito(p, m, r, q / 2));
            abrir(p, rei, r, voltar);
        }, "Você tem " + pecas + (pecas == 1 ? " peça" : " peças") + " na mochila. O que está vestido fica", "4 peças vestem um soldado"));
        b.add(botao("Guardar armas pesadas", p -> {
            int q = 0;
            for (int i = 9; i < 36 && r.armas < r.teto(); i++) if (Armas.forte(p.getInventory().getItem(i))) {
                p.getInventory().setItem(i, ItemStack.EMPTY);
                r.armas++;
                q++;
            }
            respondeu(p, rei, q == 0 ? "Nenhuma arma pesada na mochila." : q + (q == 1 ? " arma guardada." : " armas guardadas.") + merito(p, m, r, q * 2));
            abrir(p, rei, r, voltar);
        }, "Você tem " + armas + " na mochila. A barra de baixo não conta", "Fuzil, carabina, rifle, metralhadora pesada, lança-foguetes"));
        for (Encomenda e : Encomenda.values()) {
            String nao = recusa(j, m, r, e, dono);
            b.add(botao(e.nome, p -> {
                String agora = recusa(p, m, r, e, dono);
                if (agora == null) {
                    r.encomendar(e);
                    if (!dono) m.merecer(p.getStringUUID(), 4);
                    // No reino fundado o dono escolhe onde o canhão fica.
                    if (e == Encomenda.DEFESA && r.novo() && r.deJogador()) {
                        r.defesas--;
                        dar(p, Guerra.ITEM_CANHAO.get());
                    }
                    p.playNotifySound(SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6F, 0.8F);
                }
                respondeu(p, rei, agora != null ? agora + "." : e == Encomenda.DEFESA && r.novo() && r.deJogador() ? "Pronto. Escolha onde ele vai ficar, dentro do reino." : "A oficina já está trabalhando nisso.");
                abrir(p, rei, r, voltar);
            }, nao != null ? nao : "Custa " + e.sucata + " de sucata" + (e.fichas > 0 ? " e " + e.fichas + " fichas" : "")));
        }
        if (dono) garagem(j, r, voltar, b);
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, rei, "Arsenal", "Guerra se ganha antes de começar. O que falta para vestir os homens?", b);
    }

    private static String recusa(ServerPlayer j, Mundo m, Reino r, Encomenda e, boolean dono) {
        if (dono) {
            if (!m.feitos(j.getStringUUID()).projetos.contains(e)) return "Ninguém sabe fazer. Ache e estude: " + new ItemStack(Projeto.de(e)).getHoverName().getString().toLowerCase();
        } else {
            String nao = m.recusaOrdem(Ordem.ARMAR, j.getStringUUID(), null);
            if (nao != null) return nao.endsWith(".") ? nao.substring(0, nao.length() - 1) : nao;
        }
        return r.recusaEncomenda(e);
    }

    private static void garagem(ServerPlayer j, Reino r, Consumer<ServerPlayer> voltar, List<Botao> b) {
        for (int k = 1; k <= 2; k++) {
            int vale = k;
            Item i = k == 1 ? Guerra.ITEM_CARRO.get() : Guerra.ITEM_BLINDADO.get();
            String nome = k == 1 ? "carro de guerra" : "blindado";
            if (r.carros >= vale) b.add(botao("Tirar um " + nome, p -> {
                if (r.carros >= vale) {
                    r.carros -= vale;
                    dar(p, i);
                }
                abrir(p, null, r, voltar);
            }, k == 1 ? "Sai da conta do arsenal e vai para a sua mão" : "Conta como 2 carros"));
            if (Bolso.contar(j, i) > 0) b.add(botao("Guardar um " + nome, p -> {
                if (r.carros + vale > r.tetoDeCarros()) respondeu(p, null, "A garagem de um reino assim só comporta " + r.tetoDeCarros() + ".");
                else if (Bolso.tirar(p, i, 1)) r.carros += vale;
                abrir(p, null, r, voltar);
            }, k == 1 ? "Volta para o arsenal" : "Conta como 2 carros"));
        }
    }

    private static String merito(ServerPlayer j, Mundo m, Reino r, int v) {
        if (v <= 0 || m.servindo(j.getStringUUID()) != r) return "";
        int g = m.contribuir(j.getStringUUID(), v);
        return g > 0 ? " Mais " + g + " de mérito." : "";
    }

    private static int pecas(ServerPlayer j) {
        int n = 0;
        for (int i = 0; i < 36; i++) if (j.getInventory().getItem(i).getItem() instanceof ArmorItem) n++;
        return n;
    }

    private static int armas(ServerPlayer j) {
        int n = 0;
        for (int i = 9; i < 36; i++) if (Armas.forte(j.getInventory().getItem(i))) n++;
        return n;
    }

    private static void tirarPecas(ServerPlayer j, int q) {
        for (int i = 35; i >= 0 && q > 0; i--) if (j.getInventory().getItem(i).getItem() instanceof ArmorItem) {
            j.getInventory().setItem(i, ItemStack.EMPTY);
            q--;
        }
    }

    static void dar(ServerPlayer j, Item i) {
        ItemStack s = new ItemStack(i);
        if (!j.getInventory().add(s)) j.drop(s, false);
    }

    private static void respondeu(ServerPlayer j, Sobrevivente rei, String t) {
        if (rei != null) Dialogos.falar(j, rei, t);
        else {
            j.sendSystemMessage(net.minecraft.network.chat.Component.literal(t).withStyle(net.minecraft.ChatFormatting.YELLOW));
            MenuDeBotoes.respondeu(j, t);
        }
    }
}
