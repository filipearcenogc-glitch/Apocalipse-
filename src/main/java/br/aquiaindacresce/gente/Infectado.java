package br.aquiaindacresce.gente;

import br.aquiaindacresce.corpo.Corpo;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Gente que a radiação mudou. Anda de dia também. Tipos: 0 comum, 1 corredor, 2 inchado (solta uma nuvem ao morrer), 3 rastejador, 4 sem um braço, 5 brutamontes. */
public final class Infectado extends Monster {
    private static final EntityDataAccessor<Integer> TIPO = SynchedEntityData.defineId(Infectado.class, EntityDataSerializers.INT);

    /** Veio com a neblina e vai embora com ela. */
    public boolean daHorda;

    public Infectado(EntityType<? extends Infectado> t, Level n) {
        super(t, n);
    }

    public static AttributeSupplier.Builder atributos() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 28);
    }

    public int tipo() {
        return entityData.get(TIPO);
    }

    /** Terra pior, bicho pior: brutamontes só longe da praia. */
    static int sortear(int a, br.aquiaindacresce.mundo.Zona z) {
        boolean nucleo = z == br.aquiaindacresce.mundo.Zona.NUCLEO, praia = z == br.aquiaindacresce.mundo.Zona.A;
        int[] peso = nucleo ? new int[] {22, 14, 15, 11, 10} : praia ? new int[] {10, 4, 10, 20, 0} : new int[] {12, 8, 12, 17, 6};
        int[] tipo = {1, 2, 3, 4, 5};
        for (int i = 0; i < 5; i++) if ((a -= peso[i]) < 0) return tipo[i];
        return 0;
    }

    public void preparar(int tipo) {
        entityData.set(TIPO, tipo);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(new double[] {0.22, 0.35, 0.18, 0.17, 0.25, 0.2}[tipo]);
        double vida = new double[] {22, 14, 40, 12, 18, 75}[tipo];
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(vida);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(new double[] {4, 3, 6, 5, 3, 9}[tipo]);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(tipo == 5 ? 0.8 : 0);
        getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(tipo == 5 ? 1.4 : 0);
        getAttribute(Attributes.SCALE).setBaseValue(tipo == 5 ? 1.28 : 1);
        refreshDimensions();
        setHealth((float) vida);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, false));
        goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(this, 0.9));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Sobrevivente.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity e) {
        boolean ok = super.doHurtTarget(e);
        if (ok && e instanceof ServerPlayer j) Corpo.de(j).irradiar(tipo() == 2 ? 6 : 2.5F);
        return ok;
    }

    @Override
    public void die(DamageSource d) {
        super.die(d);
        if (tipo() != 2 || !(level() instanceof ServerLevel n)) return;
        n.sendParticles(ParticleTypes.SNEEZE, getX(), getY() + 1, getZ(), 90, 1.8, 1, 1.8, 0.05);
        n.playSound(null, blockPosition(), SoundEvents.SLIME_SQUISH, getSoundSource(), 1.4F, 0.5F);
        for (ServerPlayer j : n.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(4))) if (!j.isCreative()) Corpo.de(j).irradiar(12);
    }

    /** O rastejador some no mato e passa por buraco baixo. */
    @Override
    protected net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose p) {
        return tipo() == 3 ? net.minecraft.world.entity.EntityDimensions.scalable(0.8F, 0.55F).withEyeHeight(0.4F) : super.getDefaultDimensions(p);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> d) {
        super.onSyncedDataUpdated(d);
        if (TIPO.equals(d)) refreshDimensions();
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return Populacao.vaga(this).isEmpty();
    }

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && !daHorda && Populacao.vaga(this).isEmpty();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ZOMBIE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return SoundEvents.ZOMBIE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ZOMBIE_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return new float[] {0.75F, 1.4F, 0.5F, 1.1F, 0.8F, 0.35F}[tipo()];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(TIPO, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("Tipo", tipo());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        entityData.set(TIPO, Math.max(0, Math.min(5, t.getInt("Tipo"))));
    }
}
