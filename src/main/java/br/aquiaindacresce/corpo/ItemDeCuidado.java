package br.aquiaindacresce.corpo;

import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

/** Item que se segura para usar: água, bandagem, iodo. */
public final class ItemDeCuidado extends Item {
    private final int duracao;
    private final UseAnim gesto;
    private final ItemLike sobra;
    private final BiConsumer<ServerPlayer, Medidores> acao;

    public ItemDeCuidado(Properties p, int duracao, UseAnim gesto, ItemLike sobra, BiConsumer<ServerPlayer, Medidores> acao) {
        super(p);
        this.duracao = duracao;
        this.gesto = gesto;
        this.sobra = sobra;
        this.acao = acao;
    }

    @Override
    public int getUseDuration(ItemStack pilha, LivingEntity quem) {
        return duracao;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack pilha) {
        return gesto;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level nivel, Player jogador, InteractionHand mao) {
        return ItemUtils.startUsingInstantly(nivel, jogador, mao);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack pilha, Level nivel, LivingEntity quem) {
        if (quem instanceof ServerPlayer j) {
            acao.accept(j, Corpo.de(j));
            Corpo.enviar(j);
        }
        if (quem instanceof Player p && !p.hasInfiniteMaterials()) {
            pilha.shrink(1);
            if (sobra != null) {
                ItemStack resto = new ItemStack(sobra);
                if (pilha.isEmpty()) return resto;
                if (!nivel.isClientSide && !p.getInventory().add(resto)) p.drop(resto, false);
            }
        }
        return pilha;
    }

    @Override
    public void appendHoverText(ItemStack pilha, TooltipContext contexto, List<Component> linhas, TooltipFlag tipo) {
        linhas.add(Component.translatable(getDescriptionId() + ".dica").withStyle(ChatFormatting.GRAY));
    }
}
