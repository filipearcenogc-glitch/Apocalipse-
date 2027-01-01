package br.aquiaindacresce.gente;

import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.armas.Arremesso;
import br.aquiaindacresce.guerra.Maquina;
import br.aquiaindacresce.maquinas.ArmadilhaBlock;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O corpo do Colosso. Nove blocos de carne e concreto: passa por cima do que houver e não cabe no caminho de ninguém. */
public final class Gigante extends Monster {
    public static final int NADA = 0, PISAO = 1, ENTULHO = 2, URRO = 3, PRESO = 4, SOCO = 5;
    private static final int[] DURA = {0, 34, 44, 60, 0, 36}, BATE = {0, 18, 26, 20, 0, 20};
    private static final double ANDA = 0.085, CORRE = 0.17;
    private static final int PRENDE = 240;

    private static final EntityDataAccessor<Integer> ACAO = SynchedEntityData.defineId(Gigante.class, EntityDataSerializers.INT);

    final ServerBossEvent barra = new ServerBossEvent(Component.literal("O Colosso"), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);
    /** Para onde vai quando não há em quem bater. Nulo: fica onde está. */
    Vec3 rumo;
    /** Tem serviço a fazer: pisa em quem estiver no caminho, mas não sai atrás de ninguém. */
    boolean teimoso;
    /** Lugar onde ele não entra atrás de alguém: muralha de pé. Recebe {x, z}. */
    java.util.function.Predicate<double[]> barrado = p -> false;
    /** Quanto cada um já arrancou dele. */
    final Map<UUID, Float> danos = new HashMap<>();
    /** O que fazer quando o soco no muro acertar. */
    Runnable aoSocar;
    private LivingEntity presa;
    private int agindo, qual, preso, folego = 60, proximoUrro = 200, desvia;
    /** Cliente: quando a ação de agora começou, e o último passo que já tremeu. */
    public int comecou;
    private int passada;
    /** Há quanto tempo está caindo. Não usa o contador do jogo, que pintaria o corpo de vermelho. */
    public int queda;

    public Gigante(EntityType<? extends Gigante> t, Level n) {
        super(t, n);
        noPhysics = true;
        setNoGravity(true);
        xpReward = 300;
    }

    public static AttributeSupplier.Builder atributos() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 650).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ATTACK_DAMAGE, 16).add(Attributes.FOLLOW_RANGE, 48);
    }

    public int acao() {
        return entityData.get(ACAO);
    }

    public boolean preso() {
        return acao() == PRESO;
    }

    /** Ainda está no meio de um golpe? */
    boolean ocupado() {
        return agindo > 0 || preso > 0;
    }

    // ---------------------------------------------------------------- cada instante

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel n) {
            if (isAlive()) viver(n);
            return;
        }
        calculateEntityAnimation(false);
        // Cada pé que desce treme a tela de quem está perto.
        int p = Mth.floor(walkAnimation.position() * ritmo() / Mth.PI);
        if (p != passada && walkAnimation.speed() > 0.05F) {
            passada = p;
            level().playLocalSound(getX(), getY(), getZ(), SoundEvents.WARDEN_STEP, SoundSource.HOSTILE, 7, 0.45F, false);
            level().playLocalSound(getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.5F, 0.42F, false);
            tremer = 9;
            deOnde = position();
        }
    }

    /** Cliente: força e lugar do último abalo. */
    public static float tremer;
    public static Vec3 deOnde = Vec3.ZERO;

    public static float ritmo() {
        return 0.2F;
    }

    private void viver(ServerLevel n) {
        barra.setProgress(getHealth() / getMaxHealth());
        if (preso > 0) {
            if (preso % 20 == 0) n.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1, getZ(), 20, 1.5, 0.4, 1.5, 0.2);
            if (--preso == 0) {
                entityData.set(ACAO, NADA);
                folego = 10;
                // Solta-se de raiva.
                agir(URRO);
            }
            return;
        }
        if (tickCount % 4 == 0 && pisouEmArmadilha(n)) return;
        if (agindo > 0) {
            agindo--;
            if (qual != SOCO && presa != null && presa.isAlive() && agindo > DURA[qual] - BATE[qual]) virar(presa.position(), 5);
            if (agindo == DURA[qual] - BATE[qual]) golpear(n);
            if (agindo == 0) entityData.set(ACAO, NADA);
            return;
        }
        if (folego > 0) folego--;
        if (tickCount % 10 == 0) presa = procurar(n);
        setTarget(presa);
        if (presa != null && presa.isAlive()) {
            double d = Math.hypot(presa.getX() - getX(), presa.getZ() - getZ());
            // Com a muralha no meio, bate de onde está e segue o caminho dele.
            // Lembra disso por uns passos, ou ficaria no vaivém entre o alvo e o caminho.
            if (desvia > 0) desvia--;
            else if (barrado.test(new double[] {presa.getX(), presa.getZ()}) || barrado.test(new double[] {getX() + (presa.getX() - getX()) / Math.max(d, 1) * 2, getZ() + (presa.getZ() - getZ()) / Math.max(d, 1) * 2})) desvia = 100;
            boolean segue = teimoso || desvia > 0;
            if (!segue) virar(presa.position(), 3);
            if (--proximoUrro <= 0 && d < 30) {
                proximoUrro = 900;
                agir(URRO);
            } else if (d < 6.5 && folego == 0) agir(PISAO);
            else if (d > 12 && d < 44 && folego == 0 && n.getRandom().nextInt(30) == 0) agir(ENTULHO);
            else if (segue) seguir(n);
            else if (d > 4.5) andar(n, presa.position(), d > 14 ? CORRE : ANDA);
            else assentar(n);
        } else seguir(n);
    }

    private void seguir(ServerLevel n) {
        if (rumo != null && Math.hypot(rumo.x - getX(), rumo.z - getZ()) > 1) {
            virar(rumo, 3);
            andar(n, rumo, ANDA);
        } else assentar(n);
    }

    private LivingEntity procurar(ServerLevel n) {
        return n.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(34, 14, 34), this::come).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(getX(), getY(), getZ()) * (e instanceof ServerPlayer ? 0.6 : e == getLastHurtByMob() ? 0.5 : 1))).orElse(null);
    }

    private boolean come(LivingEntity e) {
        if (!e.isAlive() || e == this || Math.abs(e.getY() - getY()) > 16) return false;
        if (e instanceof Player p) return !p.isCreative() && !p.isSpectator();
        return e instanceof Sobrevivente || e instanceof Maquina q && !q.deNinguem() || e instanceof Carroca;
    }

    private void virar(Vec3 p, float passo) {
        setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(p.z - getZ(), p.x - getX()) * Mth.RAD_TO_DEG) - 90, passo));
        yBodyRot = yHeadRot = getYRot();
    }

    private void andar(ServerLevel n, Vec3 p, double v) {
        double dx = p.x - getX(), dz = p.z - getZ(), d = Math.hypot(dx, dz);
        if (d < 0.1) return;
        v = Math.min(v, d);
        setPos(getX() + dx / d * v, getY(), getZ() + dz / d * v);
        assentar(n);
        if (tickCount % 24 == 0) {
            n.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, n.getBlockState(BlockPos.containing(getX(), getY() - 0.5, getZ()))), getX(), getY() + 0.2, getZ(), 50, 1.6, 0.2, 1.6, 0.2);
            for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(2, 2, 2), this::come)) e.hurt(damageSources().mobAttack(this), 7);
        }
    }

    /** O peso o põe no chão, sem subir em telhado nem em muro. */
    private void assentar(ServerLevel n) {
        double y = getY(), menor = Double.MAX_VALUE;
        for (int[] k : new int[][] {{0, 0}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}}) menor = Math.min(menor, Passos.chao(n, getX() + k[0], y, getZ() + k[1], 2, 14));
        // Enterrado por morro: procura por cima.
        if (!n.getBlockState(BlockPos.containing(getX(), y + 2.5, getZ())).isAir() && menor <= y) menor = Math.max(menor, Math.min(y + 3, br.aquiaindacresce.mundo.Ilha.altura(getBlockX(), getBlockZ()) + 1));
        setPos(getX(), y + Mth.clamp(menor - y, -0.5, 0.3), getZ());
    }

    private boolean pisouEmArmadilha(ServerLevel n) {
        BlockPos c = blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-2, -2, -2), c.offset(2, 2, 2))) if (n.getBlockState(p).getBlock() instanceof ArmadilhaBlock) {
            n.destroyBlock(p, false);
            prender(n);
            return true;
        }
        return false;
    }

    /** O vergalhão entra no pé: cai de joelhos, e tudo dói o dobro. */
    void prender(ServerLevel n) {
        preso = PRENDE;
        agindo = 0;
        entityData.set(ACAO, PRESO);
        n.playSound(null, blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.HOSTILE, 4, 0.5F);
        n.playSound(null, blockPosition(), SoundEvents.RAVAGER_HURT, SoundSource.HOSTILE, 8, 0.35F);
        super.hurt(damageSources().cactus(), 35);
        for (ServerPlayer j : n.players()) if (j.distanceToSqr(getX(), getY(), getZ()) < 80 * 80) j.displayClientMessage(Component.literal("O Colosso está preso! Tudo dói o dobro agora").withStyle(net.minecraft.ChatFormatting.GOLD), true);
    }

    // ---------------------------------------------------------------- golpes

    void agir(int q) {
        qual = q;
        agindo = DURA[q];
        entityData.set(ACAO, q);
        if (q == URRO) playSound(SoundEvents.WARDEN_ROAR, 12, 0.5F);
        else playSound(SoundEvents.RAVAGER_AMBIENT, 5, 0.4F);
    }

    private void golpear(ServerLevel n) {
        folego = qual == PISAO ? 30 : 50;
        Vec3 f = Vec3.directionFromRotation(0, getYRot());
        switch (qual) {
            case PISAO -> {
                Vec3 c = position().add(f.scale(3.2));
                n.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, n.getBlockState(BlockPos.containing(c.x, getY() - 0.5, c.z))), c.x, getY() + 0.3, c.z, 180, 3, 0.3, 3, 0.4);
                n.sendParticles(ParticleTypes.EXPLOSION, c.x, getY() + 0.6, c.z, 8, 2.4, 0.2, 2.4, 0);
                n.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 5, 0.5F);
                for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(6, 4, 6), this::come)) {
                    double d = Math.hypot(e.getX() - c.x, e.getZ() - c.z);
                    if (d > 6) continue;
                    e.hurt(damageSources().mobAttack(this), (float) ((e instanceof Maquina ? 90 : 20) * (1 - d / 9)));
                    e.push((e.getX() - getX()) * 0.09, 0.55, (e.getZ() - getZ()) * 0.09);
                    e.hurtMarked = true;
                }
            }
            case ENTULHO -> {
                if (presa == null || !presa.isAlive()) return;
                Vec3 de = position().add(f.scale(3)).add(0, 7.5, 0), para = presa.position().add(presa.getDeltaMovement().multiply(12, 0, 12));
                Arremesso.entulho(n, this, de, para, 2.5F);
                n.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 4, 0.4F);
            }
            case URRO -> {
                n.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 8, 0.5F);
                n.sendParticles(ParticleTypes.SONIC_BOOM, getX() + f.x * 3, getY() + 7.5, getZ() + f.z * 3, 1, 0, 0, 0, 0);
                for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(20, 8, 20), this::come)) {
                    if (e instanceof Maquina || e instanceof Carroca) continue;
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                    if (e instanceof ServerPlayer) e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 90, 0));
                }
                // O grito acorda os menores.
                int vem = n.getEntitiesOfClass(Infectado.class, getBoundingBox().inflate(40, 12, 40)).size() > 8 ? 0 : 4;
                for (int i = 0; i < vem; i++) {
                    double a = n.getRandom().nextDouble() * 6.283;
                    int x = Mth.floor(getX() + Math.cos(a) * 9), z = Mth.floor(getZ() + Math.sin(a) * 9);
                    BlockPos b = Populacao.achar(n, x, getBlockY(), z);
                    Infectado q = b == null ? null : Gentes.INFECTADO.get().create(n);
                    if (q == null) continue;
                    q.daHorda = true;
                    q.moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 0, 0);
                    q.preparar(i == 0 ? 1 : n.getRandom().nextInt(4) == 0 ? 2 : 0);
                    n.addFreshEntity(q);
                    if (presa != null) q.setTarget(presa);
                }
            }
            case SOCO -> {
                if (aoSocar != null) aoSocar.run();
            }
            default -> { }
        }
    }

    // ---------------------------------------------------------------- dano

    /** Os tumores acesos ficam nas costas. */
    private boolean pelasCostas(Entity e) {
        return e != null && Vec3.directionFromRotation(0, getYRot()).dot(new Vec3(e.getX() - getX(), 0, e.getZ() - getZ()).normalize()) < -0.25;
    }

    @Override
    public boolean hurt(DamageSource d, float v) {
        if (d.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(d, v);
        if (d.getEntity() instanceof Monster && !(d.getEntity() instanceof Gigante) || d.getEntity() == this) return false;
        boolean costas = pelasCostas(d.getEntity());
        if (d.is(DamageTypeTags.IS_EXPLOSION)) v *= 1.15F;
        else if (d.is(Arma.BALA)) v *= (d.getEntity() instanceof Maquina || d.getEntity() != null && d.getEntity().getVehicle() instanceof Maquina ? 0.5F : v >= 12 ? 0.3F : 0.15F) * (costas ? 2.5F : 1);
        else if (d.is(DamageTypeTags.IS_FIRE)) v *= 0.35F;
        else v *= 0.25F * (costas ? 2 : 1);
        if (preso()) v *= 2;
        ServerPlayer j = Sobrevivente.culpado(d);
        if (j == null && d.getEntity() instanceof Sobrevivente s) j = s.chefe();
        if (j == null && d.getEntity() instanceof Maquina q) j = q.chefe();
        // A guarnição de um reino o machuca, mas não o derruba sozinha: falta quem comande a caçada.
        if (j == null) v = Math.min(v * 0.08F, Math.max(0, getHealth() - getMaxHealth() * 0.12F));
        invulnerableTime = 0;
        // Anotado antes: se este for o golpe final, a partilha acontece dentro do próprio golpe.
        if (j != null && isAlive()) danos.merge(j.getUUID(), Math.min(v, getHealth()), Float::sum);
        if (!super.hurt(d, v)) return false;
        if (costas && level() instanceof ServerLevel n && d.is(Arma.BALA)) n.sendParticles(ParticleTypes.SNEEZE, getX(), getY() + 6, getZ(), 6, 0.8, 0.8, 0.8, 0.05);
        return true;
    }

    /** A explosão mede a distância até o corpo, e não até a sola do pé. */
    @Override
    public double distanceToSqr(Vec3 p) {
        AABB b = getBoundingBox();
        double x = Mth.clamp(p.x, b.minX, b.maxX) - p.x, y = Mth.clamp(p.y, b.minY, b.maxY) - p.y, z = Mth.clamp(p.z, b.minZ, b.maxZ) - p.z;
        return x * x + y * y + z * z;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource d) {
        return super.isInvulnerableTo(d) || d.is(DamageTypes.IN_WALL) || d.is(DamageTypes.DROWN) || d.is(DamageTypeTags.IS_FALL);
    }

    @Override
    public void die(DamageSource d) {
        if (dead || level().isClientSide) {
            super.die(d);
            return;
        }
        super.die(d);
        entityData.set(ACAO, NADA);
        barra.removeAllPlayers();
        playSound(SoundEvents.WARDEN_DEATH, 12, 0.4F);
        Rastro.morreu(this);
    }

    /** Cai devagar, como prédio. */
    @Override
    protected void tickDeath() {
        queda++;
        if (!(level() instanceof ServerLevel n)) {
            if (queda == 42) {
                tremer = 22;
                deOnde = position();
            }
            return;
        }
        if (queda == 42) {
            n.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 8, 0.35F);
            n.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 1, getZ(), 120, 4, 0.5, 4, 0.04);
        }
        if (queda >= 120) {
            n.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 160, 3.5, 1, 3.5, 0.03);
            remove(RemovalReason.KILLED);
        }
    }

    // ---------------------------------------------------------------- existir

    @Override
    protected void registerGoals() {}

    @Override
    public void travel(Vec3 v) {}

    @Override
    public void knockback(double a, double b, double c) {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public boolean canBeAffected(MobEffectInstance e) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    /** Onde ele está e quanto lhe resta fica gravado no mundo, e não no pedaço de terra. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    /** Não some na pausa do modo pacífico: {@link Rastro} decide quando ele existe. */
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer j) {
        super.startSeenByPlayer(j);
        if (isAlive()) barra.addPlayer(j);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer j) {
        super.stopSeenByPlayer(j);
        barra.removePlayer(j);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 260 * 260;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ACAO, NADA);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> d) {
        super.onSyncedDataUpdated(d);
        if (ACAO.equals(d)) {
            comecou = tickCount;
            if (level() != null && level().isClientSide && acao() == PISAO) {
                tremer = 12;
                deOnde = position();
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return SoundEvents.WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 5;
    }

    @Override
    public float getVoicePitch() {
        return 0.45F;
    }
}
