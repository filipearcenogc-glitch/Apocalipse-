package br.aquiaindacresce.gente;

import br.aquiaindacresce.jogo.Fogueiras;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Rádio que cabe no bolso. Chia sozinho quando alguém pede ajuda. */
public final class RadioDeMao extends Item {
    public RadioDeMao(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level n, Player j, InteractionHand mao) {
        if (j instanceof ServerPlayer s && Fogueiras.naIlha(n)) {
            Socorro.chiar(s, 1);
            Socorro.abrir(s);
        }
        return InteractionResultHolder.sidedSuccess(j.getItemInHand(mao), n.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag t) {
        l.add(Component.literal("Ouve pedidos de ajuda por perto.").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Nem todos são verdade.").withStyle(ChatFormatting.DARK_RED));
    }
}
