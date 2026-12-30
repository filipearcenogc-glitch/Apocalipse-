package br.aquiaindacresce.gente;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ItemLike;

/** Tela de baú em que cada item é um botão. Serve para conversa, loja e trono. */
public final class MenuDeBotoes extends ChestMenu {
    /** Ação nula é só informação. */
    public record Botao(ItemStack icone, Consumer<ServerPlayer> acao) {}

    private final List<Botao> botoes;

    private MenuDeBotoes(int id, Inventory inv, SimpleContainer c, int linhas, List<Botao> b) {
        super(linhas == 1 ? MenuType.GENERIC_9x1 : linhas == 2 ? MenuType.GENERIC_9x2 : MenuType.GENERIC_9x3, id, inv, c, linhas);
        botoes = b;
    }

    public static Botao botao(ItemLike icone, int quantos, String nome, Consumer<ServerPlayer> acao, String... linhas) {
        ItemStack i = new ItemStack(icone, quantos);
        i.set(DataComponents.CUSTOM_NAME, Component.literal(nome).withStyle(e -> e.withItalic(false).withColor(acao == null ? ChatFormatting.GRAY : ChatFormatting.GOLD)));
        List<Component> l = new ArrayList<>();
        for (String s : linhas) l.add(Component.literal(s).withStyle(e -> e.withItalic(false).withColor(ChatFormatting.GRAY)));
        i.set(DataComponents.LORE, new ItemLore(l));
        return new Botao(i, acao);
    }

    public static void abrir(ServerPlayer j, String titulo, List<Botao> b) {
        int linhas = Math.min(3, Math.max(1, (b.size() + 8) / 9));
        SimpleContainer c = new SimpleContainer(linhas * 9);
        for (int i = 0; i < b.size() && i < linhas * 9; i++) c.setItem(i, b.get(i).icone.copy());
        j.openMenu(new SimpleMenuProvider((id, inv, p) -> new MenuDeBotoes(id, inv, c, linhas, b), Component.literal(titulo)));
    }

    @Override
    public void clicked(int espaco, int botao, ClickType tipo, Player p) {
        if (tipo == ClickType.PICKUP && espaco >= 0 && espaco < botoes.size() && botoes.get(espaco).acao != null && p instanceof ServerPlayer j) {
            j.closeContainer();
            botoes.get(espaco).acao.accept(j);
        } else sendAllDataToRemote();
    }

    @Override
    public ItemStack quickMoveStack(Player p, int i) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player p) {
        return p.isAlive();
    }
}
