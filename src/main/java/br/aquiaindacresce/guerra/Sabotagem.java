package br.aquiaindacresce.guerra;

import br.aquiaindacresce.gente.Vigilancia;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Alicate, lima e fio: em silêncio, estraga um canhão de defesa ou abre um portão fechado. */
public final class Sabotagem extends Item {
    private static final int DEMORA = 70;

    public Sabotagem(Properties p) {
        super(p);
    }

    /** O canhão ou o portão que está ao alcance da mão. */
    private static Object alvo(LivingEntity j) {
        Vec3 a = j.getEyePosition(), b = a.add(j.getLookAngle().scale(4));
        EntityHitResult e = ProjectileUtil.getEntityHitResult(j.level(), j, a, b, j.getBoundingBox().inflate(4.5), x -> x instanceof Canhao, 0.3F);
        if (e != null) return e.getEntity();
        HitResult h = j.pick(4, 1, false);
        return h instanceof BlockHitResult k && h.getType() == HitResult.Type.BLOCK && Brechas.portao(j.level().getBlockState(k.getBlockPos())) ? k.getBlockPos() : null;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level n, Player j, InteractionHand mao) {
        ItemStack s = j.getItemInHand(mao);
        if (alvo(j) == null) {
            if (!n.isClientSide) j.displayClientMessage(Component.literal("Encoste num canhão de defesa ou num portão fechado").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(s);
        }
        j.startUsingItem(mao);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public int getUseDuration(ItemStack s, LivingEntity quem) {
        return DEMORA;
    }

    @Override
    public void onUseTick(Level n, LivingEntity quem, ItemStack s, int resta) {
        if (!(quem instanceof ServerPlayer j)) return;
        if (alvo(j) == null) {
            j.stopUsingItem();
            return;
        }
        if (resta % 10 == 0) n.playSound(null, j.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.3F, 1.4F);
        j.displayClientMessage(Component.literal("Sabotando: " + (DEMORA - resta) * 100 / DEMORA + "%").withStyle(ChatFormatting.YELLOW), true);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level n, LivingEntity quem) {
        if (!(quem instanceof ServerPlayer j)) return s;
        boolean ok = alvo(j) instanceof Canhao c ? c.sabotar(j) : alvo(j) instanceof BlockPos p && Vigilancia.arrombar(j, p);
        if (ok) s.hurtAndBreak(1, j, LivingEntity.getSlotForHand(j.getUsedItemHand()));
        return s;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
        l.add(Component.literal("Segure o botão direito num canhão ou portão inimigo").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Não faz barulho. Se virem você, faz").withStyle(ChatFormatting.DARK_GRAY));
    }
}
