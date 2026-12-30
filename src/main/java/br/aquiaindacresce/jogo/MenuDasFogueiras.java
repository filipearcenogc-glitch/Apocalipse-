package br.aquiaindacresce.jogo;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.mundo.Ilha;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/** Uma linha de baú em que cada item é uma fogueira. Nada pode ser retirado dela. */
public final class MenuDasFogueiras extends ChestMenu {
    private final Ilha.Fogueira aqui;
    private final BlockPos pos;

    private MenuDasFogueiras(int id, Inventory inv, SimpleContainer itens, Ilha.Fogueira aqui, BlockPos pos) {
        super(MenuType.GENERIC_9x1, id, inv, itens, 1);
        this.aqui = aqui;
        this.pos = pos;
    }

    public static void abrir(ServerPlayer j, Ilha.Fogueira aqui, BlockPos pos) {
        SimpleContainer itens = new SimpleContainer(9);
        for (int i = 0; i < Ilha.FOGUEIRAS.size(); i++) itens.setItem(i, icone(j, Ilha.FOGUEIRAS.get(i), aqui));
        j.openMenu(new SimpleMenuProvider((id, inv, p) -> new MenuDasFogueiras(id, inv, itens, aqui, pos),
                Component.translatable("fogueira.aqui_ainda_cresce.titulo")));
    }

    private static ItemStack icone(ServerPlayer j, Ilha.Fogueira f, Ilha.Fogueira aqui) {
        boolean conhece = Fogueiras.conhece(j, f), atual = f == aqui;
        ItemStack i = new ItemStack(!conhece ? Items.GRAY_DYE : atual ? Items.CAMPFIRE : AquiAindaCresce.FOGUEIRA.get().asItem());
        Component nome = conhece ? Component.literal(f.nome()) : Component.translatable("fogueira.aqui_ainda_cresce.desconhecida");
        i.set(DataComponents.CUSTOM_NAME, nome.copy().withStyle(e -> e.withItalic(false).withColor(conhece ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY)));
        Component linha = !conhece ? Component.translatable("fogueira.aqui_ainda_cresce.procure")
                : atual ? Component.translatable("fogueira.aqui_ainda_cresce.voce_esta_aqui") : Component.literal(f.zona().nome);
        i.set(DataComponents.LORE, new ItemLore(List.of(linha.copy().withStyle(e -> e.withItalic(false).withColor(ChatFormatting.GRAY)))));
        return i;
    }

    @Override
    public void clicked(int espaco, int botao, ClickType tipo, Player jogador) {
        if (espaco < 0 || espaco >= Ilha.FOGUEIRAS.size() || tipo != ClickType.PICKUP || !(jogador instanceof ServerPlayer sp)) {
            sendAllDataToRemote();
            return;
        }
        Ilha.Fogueira destino = Ilha.FOGUEIRAS.get(espaco);
        if (destino == aqui || !Fogueiras.conhece(sp, destino)) {
            sendAllDataToRemote();
            return;
        }
        sp.closeContainer();
        Fogueiras.viajar(sp, destino);
    }

    @Override
    public ItemStack quickMoveStack(Player jogador, int espaco) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player jogador) {
        return jogador.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 64;
    }
}
