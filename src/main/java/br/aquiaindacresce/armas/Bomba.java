package br.aquiaindacresce.armas;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Granada ou coquetel molotov: arremessa e sai de perto. */
public final class Bomba extends Item {
    public final boolean fogo;
    /** Tamanho da explosão. */
    public final float forca;
    /** Muralha que esta carga abre: 0 madeira, 1 sucata, 2 metal. -1 não abre nenhuma. */
    public final int rompe;

    public Bomba(Properties p, boolean fogo, float forca) {
        this(p, fogo, forca, -1);
    }

    public Bomba(Properties p, boolean fogo, float forca, int rompe) {
        super(p);
        this.rompe = rompe;
        this.fogo = fogo;
        this.forca = forca;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level n, Player j, InteractionHand mao) {
        ItemStack s = j.getItemInHand(mao);
        n.playSound(null, j.blockPosition(), SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS, 0.7F, 0.6F);
        j.getCooldowns().addCooldown(this, 25);
        if (!n.isClientSide) {
            Arremesso a = new Arremesso(n, j, s);
            a.shootFromRotation(j, j.getXRot(), j.getYRot(), -8, forca > 4 ? 0.7F : 1.05F, 0.6F);
            n.addFreshEntity(a);
        }
        s.consume(1, j);
        return InteractionResultHolder.sidedSuccess(s, n.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, java.util.List<net.minecraft.network.chat.Component> l, net.minecraft.world.item.TooltipFlag f) {
        if (rompe >= 0) l.add(net.minecraft.network.chat.Component.literal("Abre brecha em muralha de " + (rompe == 0 ? "madeira" : rompe == 1 ? "sucata ou madeira" : "metal, sucata ou madeira")).withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
