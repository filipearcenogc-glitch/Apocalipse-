package br.aquiaindacresce.armas;

import br.aquiaindacresce.guerra.Maquina;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Feito do que sobrou de um Colosso. Batido no chão, derruba todo mundo em volta. */
public final class Punho extends SwordItem {
    private static final int ESPERA = 140;
    private static final double ALCANCE = 6;

    Punho(Tier t, Properties p) {
        super(t, p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level nivel, Player j, InteractionHand mao) {
        ItemStack s = j.getItemInHand(mao);
        if (mao != InteractionHand.MAIN_HAND || !j.onGround()) return InteractionResultHolder.pass(s);
        j.getCooldowns().addCooldown(this, ESPERA);
        if (!(nivel instanceof ServerLevel n)) return InteractionResultHolder.success(s);
        Vec3 c = j.position().add(Vec3.directionFromRotation(0, j.getYRot()).scale(1.5));
        n.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, n.getBlockState(BlockPos.containing(c.x, j.getY() - 0.5, c.z))), c.x, j.getY() + 0.2, c.z, 140, 2.6, 0.2, 2.6, 0.3);
        n.sendParticles(ParticleTypes.EXPLOSION, c.x, j.getY() + 0.5, c.z, 5, 1.6, 0.1, 1.6, 0);
        n.playSound(null, j.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5F, 0.6F);
        for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, j.getBoundingBox().inflate(ALCANCE, 3, ALCANCE))) {
            double d = e.distanceTo(j);
            if (e == j || d > ALCANCE || Maquina.mesmoLado(j, e) || e instanceof net.minecraft.world.entity.animal.Animal) continue;
            e.hurt(n.damageSources().playerAttack(j), (float) (18 * (1 - d / 12)));
            e.push((e.getX() - j.getX()) * 0.14, 0.5, (e.getZ() - j.getZ()) * 0.14);
            e.hurtMarked = true;
        }
        s.hurtAndBreak(4, j, EquipmentSlot.MAINHAND);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
        l.add(Component.literal("Botão direito: bate no chão e joga longe quem estiver em volta").withStyle(ChatFormatting.GRAY));
    }
}
