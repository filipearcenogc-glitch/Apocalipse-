package br.aquiaindacresce.armas;

import br.aquiaindacresce.gente.Gentes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import br.aquiaindacresce.guerra.Maquina;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Explode ou incendeia onde cai. Fere gente e bicho, mas não abre buraco nem queima a casa dos outros. */
public final class Arremesso extends ThrowableItemProjectile {
    public Arremesso(EntityType<? extends Arremesso> t, Level n) {
        super(t, n);
    }

    Arremesso(Level n, LivingEntity quem, ItemStack item) {
        super(Gentes.ARREMESSO.get(), quem, n);
        setItem(item.copyWithCount(1));
    }

    /** Voa reto, e só explode em inimigo ou parede. */
    public static void foguete(ServerLevel n, LivingEntity quem, Vec3 de, Vec3 dir, float forca, int dura) {
        Arremesso a = new Arremesso(n, quem, new ItemStack(Armas.FOGUETE.get()));
        a.forca = forca;
        a.dura = dura;
        a.setNoGravity(true);
        a.setPos(de);
        a.shoot(dir.x, dir.y, dir.z, 2.2F, 0);
        n.addFreshEntity(a);
    }

    /** Pedaço de prédio jogado de longe: sobe e cai em cima do ponto marcado. */
    public static void entulho(ServerLevel n, LivingEntity quem, Vec3 de, Vec3 para, float forca) {
        Arremesso a = new Arremesso(Gentes.ENTULHO.get(), n);
        a.setOwner(quem);
        a.setItem(new ItemStack(br.aquiaindacresce.AquiAindaCresce.CONCRETO.get()));
        a.forca = forca;
        a.dura = 160;
        a.setPos(de);
        double longe = Math.hypot(para.x - de.x, para.z - de.z), t = Math.max(14, longe / 1.05);
        a.setDeltaMovement((para.x - de.x) / t * 1.1, (para.y - de.y) / t + 0.5 * 0.03 * t * 1.1, (para.z - de.z) / t * 1.1);
        n.addFreshEntity(a);
    }

    /** Estouro que não abre buraco nem fere quem está do mesmo lado de quem o causou. */
    public static void estourar(ServerLevel n, Entity bomba, LivingEntity quem, Vec3 onde, float forca) {
        n.explode(bomba, n.damageSources().explosion(bomba, quem), new ExplosionDamageCalculator() {
            @Override
            public boolean shouldDamageEntity(Explosion x, Entity e) {
                return quem == null || e == quem || !Maquina.mesmoLado(quem, e);
            }
        }, onde.x, onde.y, onde.z, forca, false, Level.ExplosionInteraction.NONE);
    }

    private float forca;
    private int dura;

    @Override
    public void tick() {
        super.tick();
        if (forca <= 0 || !(level() instanceof ServerLevel n)) return;
        n.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY(), getZ(), 1, 0, 0, 0, 0.005);
        if (getType() != Gentes.ENTULHO.get()) n.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 2, 0.05, 0.05, 0.05, 0.01);
        if (tickCount > dura) onHit(net.minecraft.world.phys.BlockHitResult.miss(position(), net.minecraft.core.Direction.UP, blockPosition()));
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && (forca <= 0 || getOwner() == null || e != getOwner().getVehicle() && e.getVehicle() != getOwner() && !Maquina.mesmoLado(getOwner(), e));
    }

    @Override
    protected Item getDefaultItem() {
        return Armas.GRANADA.get();
    }

    @Override
    protected void onHit(HitResult onde) {
        super.onHit(onde);
        if (!(level() instanceof ServerLevel n)) return;
        if (isRemoved()) return;
        discard();
        LivingEntity quem = getOwner() instanceof LivingEntity l ? l : null;
        if (forca > 0) {
            estourar(n, this, quem, onde.getLocation(), forca);
            br.aquiaindacresce.guerra.Brechas.estouro(n, quem, onde.getLocation(), forca >= 2.6F ? 5 : 3, -1);
            return;
        }
        if (!(getItem().getItem() instanceof Bomba b) || !b.fogo) {
            estourar(n, this, quem, position().add(0, 0.3, 0), getItem().getItem() instanceof Bomba k ? k.forca : 3.2F);
            int rompe = getItem().getItem() instanceof Bomba k ? k.rompe : -1;
            br.aquiaindacresce.guerra.Brechas.estouro(n, quem, position(), rompe < 0 ? 2 : 10 << rompe, rompe);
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
