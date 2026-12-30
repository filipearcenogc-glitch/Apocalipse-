package br.aquiaindacresce.gente;

import br.aquiaindacresce.corpo.Corpo;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Animal radioativo: o cão caça em matilha; o javali é lento e pesado. */
public final class Bicho extends Monster {
    public Bicho(EntityType<? extends Bicho> t, Level n) {
        super(t, n);
    }

    public static AttributeSupplier.Builder cao() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 30);
    }

    public static AttributeSupplier.Builder javali() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 48).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.ATTACK_KNOCKBACK, 1.6).add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.FOLLOW_RANGE, 22);
    }

    public boolean ehJavali() {
        return getType() == Gentes.JAVALI.get();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.4F));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.05, true));
        goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(this, 0.9));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Sobrevivente.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity e) {
        boolean ok = super.doHurtTarget(e);
        if (ok && e instanceof ServerPlayer j) Corpo.de(j).irradiar(3);
        return ok;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return Populacao.vaga(this).isEmpty();
    }

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && Populacao.vaga(this).isEmpty();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ehJavali() ? SoundEvents.HOGLIN_AMBIENT : SoundEvents.WOLF_GROWL;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return ehJavali() ? SoundEvents.HOGLIN_HURT : SoundEvents.WOLF_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ehJavali() ? SoundEvents.HOGLIN_DEATH : SoundEvents.WOLF_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.7F;
    }
}
