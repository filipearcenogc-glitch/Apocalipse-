package br.aquiaindacresce.guerra;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.gente.Papel;
import br.aquiaindacresce.gente.Populacao;
import br.aquiaindacresce.gente.Sobrevivente;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Ferro que luta por alguém: canhão de defesa ou carro. Bala quase não faz nada; explosão e canhão, sim. */
public abstract class Maquina extends PathfinderMob {
    /** De que reino é. Vazio quando é de um jogador. */
    public String reino = "";
    /** Jogador dono, ou comandante da tropa a que pertence. */
    public UUID senhor;
    /** Veio com um exército e some com ele. */
    public boolean tropa;
    private boolean furou;

    protected Maquina(EntityType<? extends Maquina> t, Level n) {
        super(t, n);
        xpReward = 0;
    }

    // ---------------------------------------------------------------- de que lado está

    public Mundo mundo() {
        return Estado.de(getServer());
    }

    public ServerPlayer chefe() {
        return senhor == null || getServer() == null ? null : getServer().getPlayerList().getPlayer(senhor);
    }

    /** Há guerra entre estes dois lados? Cada lado é um reino ou, sem reino, um jogador. */
    public static boolean guerra(Mundo m, String ra, UUID sa, String rb, UUID sb) {
        boolean a = !ra.isEmpty(), b = !rb.isEmpty();
        if (a && b) return m.relacao(ra, rb) == -1;
        if (a) return sb != null && m.hostil(ra, sb.toString());
        if (b) return sa != null && m.hostil(rb, sa.toString());
        return sa != null && sb != null && !sa.equals(sb) && m.relacao(Mundo.chave(sa.toString()), Mundo.chave(sb.toString())) == -1;
    }

    /** Ferro largado, sem dono nem reino, não briga com ninguém. */
    public boolean deNinguem() {
        return reino.isEmpty() && senhor == null;
    }

    public boolean inimigo(LivingEntity e) {
        if (e == this || !e.isAlive() || deNinguem()) return false;
        if (e instanceof Monster) return true;
        Mundo m = mundo();
        if (e instanceof Player p) return !p.isCreative() && !p.isSpectator() && !p.getUUID().equals(senhor) && guerra(m, reino, senhor, "", p.getUUID());
        if (e instanceof Maquina q) return guerra(m, reino, senhor, q.reino, q.senhor);
        if (!(e instanceof Sobrevivente s) || s.rendido || s.papel == Papel.PRISIONEIRO || s.papel == Papel.REFEM || s.papel == Papel.PERDIDO) return false;
        if (s.traidor || s.papel.bandido()) return true;
        if (s.papel == Papel.REI && s.abrigado()) return false;
        return s.papel == Papel.ALIADO ? guerra(m, reino, senhor, "", s.senhor) : s.papel.deReino() && !s.papel.pacato() && guerra(m, reino, senhor, s.reino, null);
    }

    /** Do mesmo lado: o tiro passa e a explosão não fere. */
    public boolean companheiro(Entity e) {
        if (e == this || e.getVehicle() == this || senhor != null && senhor.equals(e.getUUID())) return true;
        if (e instanceof Maquina q) return !reino.isEmpty() && reino.equals(q.reino) || senhor != null && senhor.equals(q.senhor);
        return e instanceof Sobrevivente s && !s.traidor && (!reino.isEmpty() && s.papel.deReino() && reino.equals(s.reino) || senhor != null && senhor.equals(s.senhor));
    }

    /** Vale para qualquer um que atire: gente, máquina ou jogador. */
    public static boolean mesmoLado(Entity quem, Entity alvo) {
        if (quem instanceof Maquina q) return q.companheiro(alvo);
        if (quem instanceof Sobrevivente s && alvo instanceof LivingEntity l) return s.companheiro(l);
        return quem instanceof Player && (alvo instanceof Maquina m && m.companheiro(quem) || alvo instanceof Sobrevivente s && !s.traidor && s.papel != Papel.PRISIONEIRO && quem.getUUID().equals(s.senhor));
    }

    // ---------------------------------------------------------------- pontaria

    protected abstract Vec3 cano();

    protected LivingEntity procurar(double alcance) {
        Vec3 c = cano();
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(alcance, 14, alcance), e -> inimigo(e) && e.distanceToSqr(c) < alcance * alcance * nitidez(e)).stream()
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(c))).limit(8).filter(this::enxerga).findFirst().orElse(null);
    }

    /** Quem se esconde de gente também se esconde de quem está atrás da mira. */
    private double nitidez(LivingEntity e) {
        double v = e instanceof ServerPlayer j && !reino.isEmpty() ? Math.min(1, br.aquiaindacresce.gente.Vigilancia.visao(j, this)) : 1;
        return v * v;
    }

    protected boolean enxerga(LivingEntity e) {
        return level().clip(new ClipContext(cano(), e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    protected Vec3 rumo(LivingEntity e, double erro) {
        var a = getRandom();
        return e.getBoundingBox().getCenter().subtract(cano()).normalize().add(a.nextGaussian() * erro, a.nextGaussian() * erro, a.nextGaussian() * erro).normalize();
    }

    /** Só gira a torre; o corpo fica como está. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = getYRot();
            }
        };
    }

    @Override
    public int getMaxHeadYRot() {
        return 360;
    }

    @Override
    public int getMaxHeadXRot() {
        return 60;
    }

    // ---------------------------------------------------------------- dano

    /** Tiro feito para furar blindagem. */
    public void perfurar(DamageSource d, float v) {
        furou = true;
        hurt(d, v);
        furou = false;
    }

    /** Quanto uma bala de gente comum ainda arranha. */
    protected abstract float bala(Entity quem);

    @Override
    public boolean hurt(DamageSource d, float v) {
        if (d.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(d, v);
        Entity quem = d.getEntity();
        boolean estouro = d.is(DamageTypeTags.IS_EXPLOSION);
        if (!level().isClientSide && quem != null && quem != this && mesmoLado(quem, this)) return false;
        if (!estouro && quem == null) return false;
        if (!estouro && !furou) v *= !d.is(Arma.BALA) ? 0.2F : quem instanceof Maquina || quem.getVehicle() instanceof Maquina ? 0.5F : bala(quem);
        invulnerableTime = 0;
        boolean ok = super.hurt(d, v);
        if (ok && level() instanceof ServerLevel n) n.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() * 0.6, getZ(), 4, getBbWidth() * 0.3, 0.3, getBbWidth() * 0.3, 0.1);
        return ok;
    }

    @Override
    public void die(DamageSource d) {
        super.die(d);
        if (!(level() instanceof ServerLevel n)) return;
        n.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 0.8, getZ(), 1, 0, 0, 0, 0);
        n.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 40, 0.8, 0.8, 0.8, 0.05);
        n.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4, 0.7F);
        spawnAtLocation(new ItemStack(AquiAindaCresce.RETALHO.get(), 6 + getRandom().nextInt(8)));
        spawnAtLocation(new ItemStack(br.aquiaindacresce.armas.Armas.PECA.get(), 1 + getRandom().nextInt(2)));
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
    public boolean causeFallDamage(float a, float b, DamageSource d) {
        return false;
    }

    @Override
    public void knockback(double a, double b, double c) {}

    @Override
    public boolean fireImmune() {
        return true;
    }

    // ---------------------------------------------------------------- mãos

    protected static void avisar(Player j, String t, ChatFormatting c) {
        j.displayClientMessage(Component.literal(t).withStyle(c), true);
    }

    /** O que volta para o bolso quando o dono desmonta. */
    protected abstract Item item();

    protected void desmontada() {}

    /** Conserto e desmonte, iguais para todas. Nulo quando não era nada disso. */
    protected InteractionResult cuidar(ServerPlayer j, InteractionHand mao) {
        ItemStack s = j.getItemInHand(mao);
        boolean meu = j.getUUID().equals(senhor);
        if (s.is(AquiAindaCresce.CHAPA.get().asItem()) && getHealth() < getMaxHealth() && (meu || companheiro(j))) {
            s.consume(1, j);
            heal(30);
            level().playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.BLOCKS, 1, 1);
            avisar(j, "Lataria: " + (int) getHealth() + " de " + (int) getMaxHealth(), ChatFormatting.GREEN);
            return InteractionResult.CONSUME;
        }
        if (!meu || tropa || !j.isShiftKeyDown() || !s.isEmpty()) return null;
        if (getHealth() < getMaxHealth()) avisar(j, "Conserte com chapa enferrujada antes de desmontar", ChatFormatting.YELLOW);
        else {
            desmontada();
            ejectPassengers();
            if (!j.getInventory().add(new ItemStack(item()))) j.drop(new ItemStack(item()), false);
            discard();
        }
        return InteractionResult.CONSUME;
    }

    // ---------------------------------------------------------------- existir

    @Override
    public boolean removeWhenFarAway(double d) {
        return tropa;
    }

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && !tropa && Populacao.vaga(this).isEmpty();
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return SoundEvents.ANVIL_LAND;
    }

    @Override
    protected float getSoundVolume() {
        return 0.25F;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putString("Reino", reino);
        if (senhor != null) t.putUUID("Senhor", senhor);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        reino = t.getString("Reino");
        senhor = t.hasUUID("Senhor") ? t.getUUID("Senhor") : null;
    }
}
