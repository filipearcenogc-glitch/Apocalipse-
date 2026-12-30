package br.aquiaindacresce.corpo;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** O livro com todas as receitas da ilha. */
public final class Manual extends Item {
    /** Preenchido pelo cliente, para este arquivo não conhecer telas. */
    public static Runnable abrir = () -> {};

    Manual(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level n, Player j, InteractionHand mao) {
        if (n.isClientSide) abrir.run();
        return InteractionResultHolder.sidedSuccess(j.getItemInHand(mao), n.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag t) {
        l.add(Component.literal("Mostra como fazer tudo. Botão direito para ler").withStyle(ChatFormatting.GRAY));
    }
}
