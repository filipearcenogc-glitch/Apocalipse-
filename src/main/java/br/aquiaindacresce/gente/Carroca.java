package br.aquiaindacresce.gente;

import br.aquiaindacresce.poder.Caravana;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A carroça de uma caravana, com o boi na frente. Segue a estrada sozinha; quem manda parar é {@link Caravanas}. */
public final class Carroca extends PathfinderMob {
    Caravana viagem;
    boolean anda;
    /** Quanto a roda já girou, para o desenho. */
    public float roda, rodaAntes;

    public Carroca(EntityType<? extends Carroca> t, Level n) {
        super(t, n);
        noPhysics = true;
        setNoGravity(true);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder atributos() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 90).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            rodaAntes = roda;
            Vec3 f = Vec3.directionFromRotation(0, getYRot());
            roda += (float) ((getX() - xo) * f.x + (getZ() - zo) * f.z) / 0.55F;
            return;
        }
        if (viagem == null) {
            discard();
            return;
        }
        if (!isAlive()) return;
        Mundo m = Estado.de(getServer());
        if (viagem.rota(m) == null) return;
        if (anda) viagem.feito += Caravana.PASSO / 20;
        double[] p = viagem.onde(m), q = viagem.em(m, viagem.feito + 2.5), t = viagem.em(m, Math.max(0, viagem.feito - 1.5));
        // Na feira e no fim da estrada não há para onde olhar adiante: fica como está.
        if (Math.hypot(q[0] - p[0], q[1] - p[1]) > 1) {
            float quer = (float) (Mth.atan2(q[1] - t[1], q[0] - t[0]) * Mth.RAD_TO_DEG) - 90;
            if (Math.hypot(q[0] - t[0], q[1] - t[1]) > 1) setYRot(Mth.approachDegrees(getYRot(), quer, 3));
        }
        yBodyRot = yHeadRot = getYRot();
        Vec3 f = Vec3.directionFromRotation(0, getYRot());
        double y = Passos.chao(level(), p[0], getY(), p[1], 2, 8);
        double frente = Passos.chao(level(), p[0] + f.x * 2, y, p[1] + f.z * 2, 2, 3), tras = Passos.chao(level(), p[0] - f.x * 1.6, y, p[1] - f.z * 1.6, 2, 3);
        setXRot(Mth.approachDegrees(getXRot(), (float) Mth.clamp(-Mth.atan2(frente - tras, 3.6) * Mth.RAD_TO_DEG, -25, 25), 2));
        y = (y + frente + tras) / 3;
        setPos(p[0], getY() + Mth.clamp(y - getY(), -0.25, 0.2), p[1]);
        if (Math.abs(y - getY()) > 6) setPos(p[0], y, p[1]);
        if (anda && tickCount % 26 == 0) playSound(SoundEvents.WOOD_STEP, 0.7F, 0.6F);
        if (anda && tickCount % 190 == 0) playSound(SoundEvents.COW_AMBIENT, 0.9F, 0.7F);
    }

    @Override
    public void travel(Vec3 v) {}

    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return getPassengers().isEmpty() && e instanceof Sobrevivente;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float escala) {
        return new Vec3(0, 1.3, 0.45).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand mao) {
        if (p instanceof ServerPlayer j && mao == InteractionHand.MAIN_HAND) Caravanas.mexer(j, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource d, float v) {
        if (d.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(d, v);
        if (d.getEntity() == null || isInvulnerableTo(d)) return false;
        if (Sobrevivente.culpado(d) instanceof ServerPlayer j && !Caravanas.podeBater(j, this)) return false;
        // Os guardas dela não a acertam sem querer.
        if (d.getEntity() instanceof Sobrevivente s && viagem != null && s.reino.equals(viagem.de)) return false;
        return super.hurt(d, v);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource d) {
        return super.isInvulnerableTo(d) || d.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || d.is(net.minecraft.world.damagesource.DamageTypes.DROWN);
    }

    @Override
    public void die(DamageSource d) {
        super.die(d);
        if (!(level() instanceof ServerLevel n)) return;
        n.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 40, 1, 0.8, 1, 0.03);
        n.playSound(null, blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.NEUTRAL, 2, 0.6F);
        Caravanas.quebrou(this, Sobrevivente.culpado(d), d.getEntity() instanceof Gigante || d.getEntity() instanceof net.minecraft.world.entity.projectile.Projectile p && p.getOwner() instanceof Gigante);
    }

    @Override
    protected void tickDeath() {
        ejectPassengers();
        if (!level().isClientSide) remove(RemovalReason.KILLED);
    }

    @Override
    public boolean addEffect(MobEffectInstance e, Entity quem) {
        return false;
    }

    @Override
    public void knockback(double a, double b, double c) {}

    /** O boi e a varanda passam da caixa de colisão. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    /** A viagem fica gravada no mundo; a carroça é refeita quando alguém chega perto. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COW_DEATH;
    }
}
