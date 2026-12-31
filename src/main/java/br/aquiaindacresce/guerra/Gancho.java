package br.aquiaindacresce.guerra;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Corda com gancho: olhando para um muro, segurar o botão direito sobe por ele até o topo. */
public final class Gancho extends Item {
    private static final double ALCANCE = 5;
    private static final int ALTURA = 24;

    public Gancho(Properties p) {
        super(p);
    }

    /** A parede à frente, ou nulo. */
    private static BlockHitResult parede(Level n, LivingEntity j) {
        Vec3 olho = j.getEyePosition(), reto = Vec3.directionFromRotation(0, j.getYRot());
        BlockHitResult h = n.clip(new ClipContext(olho, olho.add(reto.scale(ALCANCE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, j));
        return h.getType() == HitResult.Type.BLOCK && h.getDirection().getAxis() != Direction.Axis.Y ? h : null;
    }

    /** Há uma beirada livre em cima desta parede? */
    private static boolean temBeirada(Level n, BlockPos p) {
        for (int i = 1; i <= ALTURA; i++) if (n.getBlockState(p.above(i)).getCollisionShape(n, p.above(i)).isEmpty() && n.getBlockState(p.above(i + 1)).getCollisionShape(n, p.above(i + 1)).isEmpty()) return true;
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level n, Player j, InteractionHand mao) {
        ItemStack s = j.getItemInHand(mao);
        BlockHitResult h = parede(n, j);
        if (h == null || !temBeirada(n, h.getBlockPos())) {
            if (!n.isClientSide) j.displayClientMessage(Component.literal(h == null ? "Chegue perto de um muro e olhe para ele" : "O gancho não alcança o topo").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(s);
        }
        n.playSound(null, j.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.5F, 0.8F);
        j.startUsingItem(mao);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public int getUseDuration(ItemStack s, LivingEntity quem) {
        return 72000;
    }

    /** Sobe colado no muro; quando a cabeça passa da beirada, puxa para cima dela. Roda dos dois lados para não dar tranco. */
    @Override
    public void onUseTick(Level n, LivingEntity j, ItemStack s, int resta) {
        Vec3 reto = Vec3.directionFromRotation(0, j.getYRot());
        BlockHitResult h = parede(n, j);
        Vec3 pe = j.position().add(0, -0.15, 0);
        boolean noPe = n.clip(new ClipContext(pe, pe.add(reto.scale(ALCANCE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, j)).getType() == HitResult.Type.BLOCK;
        j.fallDistance = 0;
        if (h == null && !noPe) {
            // Já está de pé lá em cima.
            j.setDeltaMovement(reto.scale(0.35).add(0, 0.12, 0));
            chegou(n, j, s);
            return;
        }
        double perto = h == null ? 0.18 : h.getLocation().distanceTo(j.getEyePosition()) > 0.7 ? 0.25 : 0;
        j.setDeltaMovement(reto.x * perto, 0.24, reto.z * perto);
        if (!n.isClientSide && resta % 8 == 0) n.playSound(null, j.blockPosition(), SoundEvents.LADDER_STEP, SoundSource.PLAYERS, 0.35F, 0.8F);
    }

    private void chegou(Level n, LivingEntity j, ItemStack s) {
        if (!n.isClientSide) s.hurtAndBreak(1, j, LivingEntity.getSlotForHand(j.getUsedItemHand()));
        j.stopUsingItem();
        if (j instanceof Player p) p.getCooldowns().addCooldown(this, 15);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
        l.add(Component.literal("De frente para um muro, segure o botão direito para subir").withStyle(ChatFormatting.GRAY));
    }
}
