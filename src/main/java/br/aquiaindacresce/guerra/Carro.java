package br.aquiaindacresce.guerra;

import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Arremesso;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.gente.Papel;
import br.aquiaindacresce.gente.Sobrevivente;
import br.aquiaindacresce.poder.Reino;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Carro de guerra, rápido e com metralhadora, ou blindado, lento e com canhão. Um jogador dirige; sem jogador, dirige o soldado que estiver ao volante. */
public final class Carro extends Maquina {
    private static final EntityDataAccessor<Integer> TANQUE = SynchedEntityData.defineId(Carro.class, EntityDataSerializers.INT);
    /** Um galão anda dois minutos. */
    public static final int GALAO = 2400, CHEIO = 4 * GALAO;

    /** Anda atrás de quem comanda. */
    public boolean seguindo;
    private int espera, relogio;
    private LivingEntity alvo;
    private Vec3 antes = Vec3.ZERO;
    /** Só no cliente: quanto as rodas já giraram. */
    public float roda, rodaAntes;

    public Carro(EntityType<? extends Carro> t, Level n) {
        super(t, n);
    }

    public static AttributeSupplier.Builder atributos(boolean blindado) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, blindado ? 260 : 130).add(Attributes.MOVEMENT_SPEED, blindado ? 0.2 : 0.38).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 1.25).add(Attributes.FOLLOW_RANGE, 48);
    }

    public boolean blindado() {
        return getType() == Guerra.BLINDADO.get();
    }

    public int tanque() {
        return entityData.get(TANQUE);
    }

    public void abastecer(int q) {
        entityData.set(TANQUE, Mth.clamp(tanque() + q, 0, CHEIO));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(TANQUE, 0);
    }

    // ---------------------------------------------------------------- quem vai dentro

    public Entity motorista() {
        return getFirstPassenger();
    }

    /** Só jogador controla de verdade: o soldado ao volante apenas liga a cabeça da máquina. */
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return getPassengers().size() < (blindado() ? 2 : 3);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float escala) {
        int i = Math.max(0, getPassengers().indexOf(e));
        Vec3 v = blindado() ? i == 0 ? new Vec3(0, 1.45, -0.1) : new Vec3(0.6, 1.55, -1.0) : i == 0 ? new Vec3(0.38, 0.75, 0.1) : i == 1 ? new Vec3(-0.38, 0.75, 0.1) : new Vec3(0, 0.95, -1.1);
        return v.yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity e) {
        for (double[] k : new double[][] {{1.9, 0}, {-1.9, 0}, {0, -2.6}, {0, 2.6}}) {
            Vec3 v = position().add(new Vec3(k[0], 0, k[1]).yRot(-getYRot() * Mth.DEG_TO_RAD));
            for (double y : new double[] {0, 1, -1}) if (level().noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(v.x, v.y + y, v.z))) return v.add(0, y, 0);
        }
        return super.getDismountLocationForPassenger(e);
    }

    // ---------------------------------------------------------------- dirigir

    @Override
    protected Vec3 getRiddenInput(Player j, Vec3 v) {
        return tanque() <= 0 ? Vec3.ZERO : new Vec3(0, 0, j.zza < 0 ? j.zza * 0.45 : j.zza);
    }

    @Override
    protected float getRiddenSpeed(Player j) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (isInWater() ? 0.3F : 1);
    }

    @Override
    protected void tickRidden(Player j, Vec3 v) {
        super.tickRidden(j, v);
        if (tanque() > 0 && Math.abs(j.zza) > 0.01F) setYRot(getYRot() - j.xxa * (blindado() ? 2.6F : 4.2F) * Math.signum(j.zza));
        yRotO = getYRot();
        yBodyRot = getYRot();
        yHeadRot = j.getYRot();
        setXRot(Mth.clamp(j.getXRot(), -40, 25));
        if (!level().isClientSide && Math.abs(j.zza) > 0.01F) {
            if (tanque() == 1) avisar(j, "O tanque secou. Ponha gasolina", ChatFormatting.RED);
            abastecer(-1);
        }
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 anda = position().subtract(antes);
        antes = position();
        double v = anda.horizontalDistance();
        if (v > 3) return;
        if (level().isClientSide) {
            rodaAntes = roda;
            Vec3 frente = Vec3.directionFromRotation(0, getYRot());
            roda += (float) (v * Math.signum(anda.dot(frente)) * (blindado() ? 1.8 : 2.2));
            if (getHealth() < getMaxHealth() * 0.4F && tickCount % 4 == 0) level().addParticle(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.4, getZ(), 0, 0.06, 0);
            return;
        }
        if (v > 0.05 && tickCount % 16 == 0) level().playSound(null, blockPosition(), Guerra.MOTOR.get(), SoundSource.NEUTRAL, blindado() ? 1 : 0.7F, (blindado() ? 0.6F : 0.85F) + (float) Math.min(0.5, v));
        if (v > 0.12 && isAlive()) atropelar(anda, v);
    }

    private void atropelar(Vec3 anda, double v) {
        Entity m = motorista();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.35, 0, 0.35), x -> x.isAlive() && !(x instanceof Maquina) && !companheiro(x) && x.getVehicle() == null)) {
            // Gente que não é inimiga leva só um empurrão.
            boolean quer = inimigo(e) || m instanceof Player && e == ((Player) m).getLastHurtMob();
            if (quer) e.hurt(m instanceof Player p ? damageSources().playerAttack(p) : damageSources().mobAttack(this), (float) Math.min(16, 5 + v * (blindado() ? 40 : 22)));
            e.push(anda.x * 1.6, 0.25, anda.z * 1.6);
        }
    }

    // ---------------------------------------------------------------- atirar

    @Override
    protected Vec3 cano() {
        return blindado() ? position().add(0, 2.15, 0) : position().add(new Vec3(0, 1.87, -0.7).yRot(-getYRot() * Mth.DEG_TO_RAD));
    }

    private void fogo(LivingEntity quem, Vec3 dir) {
        ServerLevel n = (ServerLevel) level();
        Vec3 b = cano().add(dir.scale(blindado() ? 2.2 : 1.2));
        if (blindado()) {
            Arremesso.foguete(n, quem, b, dir, 2.6F, 48);
            n.sendParticles(ParticleTypes.LARGE_SMOKE, b.x, b.y, b.z, 10, 0.2, 0.2, 0.2, 0.03);
            n.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 3, 1.4F);
        } else {
            Arma.tiro(n, quem, cano(), dir, 60, 6);
            n.sendParticles(ParticleTypes.FLAME, b.x, b.y, b.z, 3, 0.05, 0.05, 0.05, 0.02);
            n.playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.NEUTRAL, 2, 1.1F);
        }
    }

    /** O jogador ao volante apertou o gatilho. */
    public void gatilho(ServerPlayer j) {
        if (motorista() != j || espera > 0 || !isAlive()) return;
        Item bala = blindado() ? Armas.FOGUETE.get() : Armas.PESADA.get();
        espera = blindado() ? 45 : 3;
        if (!j.hasInfiniteMaterials() && !Bolso.tirar(j, bala, 1)) {
            espera = 15;
            avisar(j, "Sem munição. Usa " + new ItemStack(bala).getHoverName().getString(), ChatFormatting.RED);
            level().playSound(null, blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 0.6F, 1.8F);
            return;
        }
        // O tiro sai do cano, mas vai para onde o motorista está olhando.
        Vec3 mira = j.pick(70, 1, false).getLocation();
        fogo(j, mira.subtract(cano()).normalize());
        painel(j);
    }

    private void painel(ServerPlayer j) {
        Item bala = blindado() ? Armas.FOGUETE.get() : Armas.PESADA.get();
        avisar(j, "Lataria " + (int) (getHealth() * 100 / getMaxHealth()) + "% | Gasolina " + tanque() * 100 / CHEIO + "% | " + new ItemStack(bala).getHoverName().getString() + " " + Bolso.contar(j, bala), ChatFormatting.WHITE);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (espera > 0) espera--;
        if (motorista() instanceof ServerPlayer j) {
            if (tickCount % 20 == 0) painel(j);
            return;
        }
        if (!(motorista() instanceof Sobrevivente)) {
            getNavigation().stop();
            return;
        }
        if (tickCount % 10 == 0) alvo = procurar(40);
        if (alvo != null && alvo.isAlive()) {
            getLookControl().setLookAt(alvo, 20, 30);
            double d = distanceTo(alvo);
            // Para a uma distância de tiro, em vez de entrar no meio deles.
            if (d < (blindado() ? 26 : 18)) getNavigation().stop();
            else if (tickCount % 10 == 0) getNavigation().moveTo(alvo, 1);
            if (espera <= 0 && enxerga(alvo) && (!blindado() || d > 6)) {
                fogo(this, rumo(alvo, blindado() ? 0.012 : 0.03));
                espera = blindado() ? 70 : 7;
            }
            return;
        }
        // Carro de guarda volta para o lugar dele quando a briga acaba.
        if (!seguindo && hasRestriction() && relogio-- <= 0) {
            relogio = 40;
            net.minecraft.core.BlockPos b = getRestrictCenter();
            if (b.distSqr(blockPosition()) > 36) getNavigation().moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 0.7);
            return;
        }
        ServerPlayer j = chefe();
        if (!seguindo || j == null || j.level() != level() || relogio-- > 0) return;
        relogio = 10;
        double d = distanceTo(j);
        if (d > 48 && j.onGround()) teleportTo(j.getX() + 3, j.getY(), j.getZ() + 3);
        else if (d > 9) getNavigation().moveTo(j, 1);
        else getNavigation().stop();
    }

    // ---------------------------------------------------------------- dano

    @Override
    protected float bala(Entity quem) {
        return blindado() ? 0.1F : 0.2F;
    }

    @Override
    public void die(DamageSource d) {
        boolean ja = dead;
        List<Entity> dentro = List.copyOf(getPassengers());
        super.die(d);
        if (ja || level().isClientSide) return;
        for (Entity e : dentro) e.hurt(damageSources().explosion(this, d.getEntity()), 8);
        Reino r = tropa ? mundo().reinos.get(reino) : null;
        if (r != null) r.carros = Math.max(0, r.carros - (blindado() ? 2 : 1));
    }

    // ---------------------------------------------------------------- mãos

    @Override
    protected Item item() {
        return blindado() ? Guerra.ITEM_BLINDADO.get() : Guerra.ITEM_CARRO.get();
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand mao) {
        if (mao != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(p instanceof ServerPlayer j)) return InteractionResult.SUCCESS;
        ItemStack s = j.getItemInHand(mao);
        if (s.is(Armas.GASOLINA.get()) && tanque() <= CHEIO - GALAO) {
            s.consume(1, j);
            abastecer(GALAO);
            avisar(j, "Gasolina: " + tanque() * 100 / CHEIO + "%", ChatFormatting.GREEN);
            level().playSound(null, blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1, 0.8F);
            return InteractionResult.CONSUME;
        }
        InteractionResult r = cuidar(j, mao);
        if (r != null) return r;
        Entity dirige = motorista();
        boolean amigo = companheiro(j) || !reino.isEmpty() && mundo().servindo(j.getStringUUID()) == mundo().reinos.get(reino);
        if (!amigo && dirige != null) {
            avisar(j, "Já tem dono ao volante", ChatFormatting.RED);
            return InteractionResult.CONSUME;
        }
        // Carro sem ninguém dentro é de quem pegar.
        if (!amigo) {
            senhor = j.getUUID();
            reino = "";
            tropa = seguindo = false;
            setPersistenceRequired();
        }
        // O soldado passa para o banco do lado.
        if (dirige instanceof Sobrevivente q && q.papel == Papel.SOLDADO) {
            ejectPassengers();
            j.startRiding(this);
            q.startRiding(this, true);
        } else j.startRiding(this);
        if (motorista() == j) j.sendSystemMessage(net.minecraft.network.chat.Component.literal("W e S: andar. A e D: virar. Botão esquerdo: atirar. Agachar: descer.").withStyle(ChatFormatting.YELLOW));
        return InteractionResult.CONSUME;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("Tanque", tanque());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        entityData.set(TANQUE, t.getInt("Tanque"));
    }
}
