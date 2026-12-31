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

    public Bomba(Properties p, boolean fogo, float forca) {
        super(p);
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
}
