package br.aquiaindacresce.armas;

import br.aquiaindacresce.gente.Gentes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** Explode ou incendeia onde cai. Fere gente e bicho, mas não abre buraco nem queima a casa dos outros. */
public final class Arremesso extends ThrowableItemProjectile {
    public Arremesso(EntityType<? extends Arremesso> t, Level n) {
        super(t, n);
    }

    Arremesso(Level n, LivingEntity quem, ItemStack item) {
        super(Gentes.ARREMESSO.get(), quem, n);
        setItem(item.copyWithCount(1));
    }

    @Override
    protected Item getDefaultItem() {
        return Armas.GRANADA.get();
    }

    @Override
    protected void onHit(HitResult onde) {
        super.onHit(onde);
        if (!(level() instanceof ServerLevel n)) return;
        discard();
        if (!(getItem().getItem() instanceof Bomba b) || !b.fogo) {
            n.explode(this, getX(), getY() + 0.3, getZ(), 3.2F, Level.ExplosionInteraction.NONE);
            return;
        }
        n.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1, 0.8F);
        n.playSound(null, blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1, 0.6F);
        n.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.3, getZ(), 160, 1.6, 0.3, 1.6, 0.03);
        n.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.3, getZ(), 14, 1.2, 0.2, 1.2, 0);
        for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.4, 2, 3.4))) {
            e.hurt(damageSources().thrown(this, getOwner()), 5);
            e.igniteForSeconds(9);
        }
    }
}
