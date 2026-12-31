package br.aquiaindacresce.guerra;

import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.gente.Poder;
import br.aquiaindacresce.gente.Populacao;
import br.aquiaindacresce.gente.Sobrevivente;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Canhão de defesa: cano duplo sobre pés de concreto. Enquanto um estiver de pé, o rei da ilha não sai do abrigo. */
public final class Canhao extends Maquina {
    private static final double ALCANCE = 36;
    /** Reino fundado que conta este canhão nas defesas dele. */
    public String defende = "";
    private LivingEntity alvo;

    public Canhao(EntityType<? extends Canhao> t, Level n) {
        super(t, n);
    }

    public static AttributeSupplier.Builder atributos() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 160).add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, ALCANCE);
    }

    /** Reino maior funde canhão mais grosso. */
    public void preparar(Reino r) {
        reino = r.id;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(100 + r.nivel * 25 + (r.ramo == br.aquiaindacresce.poder.Ramo.ARTILHARIA ? r.era * 30 : r.era * 10));
        setHealth(getMaxHealth());
    }

    @Override
    protected Vec3 cano() {
        return position().add(0, 1.65, 0);
    }

    @Override
    protected float bala(Entity quem) {
        return quem instanceof Sobrevivente ? 0.3F : 0.15F;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 10 == 0) alvo = procurar(ALCANCE);
        if (alvo == null || !alvo.isAlive()) {
            if (tickCount % 100 == 0) heal(1);
            return;
        }
        getLookControl().setLookAt(alvo, 20, 30);
        if (tickCount % 12 != 0 || !enxerga(alvo) || Math.abs(net.minecraft.util.Mth.degreesDifference(yHeadRot, (float) Math.toDegrees(Math.atan2(-(alvo.getX() - getX()), alvo.getZ() - getZ())))) > 25) return;
        ServerLevel n = (ServerLevel) level();
        Vec3 dir = rumo(alvo, 0.03);
        Arma.tiro(n, this, cano(), dir, ALCANCE + 8, 6);
        Vec3 b = cano().add(dir.scale(1.6));
        n.sendParticles(ParticleTypes.FLAME, b.x, b.y, b.z, 5, 0.08, 0.08, 0.08, 0.03);
        n.playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.HOSTILE, 2.4F, 0.7F);
    }

    @Override
    public void die(DamageSource d) {
        boolean antes = dead;
        super.die(d);
        if (antes || level().isClientSide) return;
        baixa();
        Poder.canhaoCaiu(this, d.getEntity());
    }

    /** Fio cortado, culatra travada: sai de combate em silêncio. */
    boolean sabotar(net.minecraft.server.level.ServerPlayer j) {
        if (companheiro(j) || !reino.isEmpty() && mundo().daCasa(j.getStringUUID(), reino)) {
            avisar(j, "Este canhão é do seu lado", ChatFormatting.RED);
            return false;
        }
        String v = Populacao.vaga(this);
        if (!v.isEmpty()) mundo().vagas.put(v, level().getGameTime() + 36000);
        baixa();
        ((ServerLevel) level()).sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.4, getZ(), 12, 0.3, 0.2, 0.3, 0.01);
        discard();
        Poder.canhaoCaiu(this, j);
        return true;
    }

    private void baixa() {
        Mundo m = mundo();
        Reino r = defende.isEmpty() ? null : m.reinos.get(defende);
        if (r != null) r.defesas = Math.max(0, r.defesas - 1);
        defende = "";
    }

    @Override
    protected void desmontada() {
        baixa();
    }

    @Override
    protected Item item() {
        return Guerra.ITEM_CANHAO.get();
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand mao) {
        if (mao != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(p instanceof ServerPlayer j)) return InteractionResult.SUCCESS;
        InteractionResult r = cuidar(j, mao);
        if (r != null) return r;
        avisar(j, "Canhão: " + (int) getHealth() + " de " + (int) getMaxHealth() + (j.getUUID().equals(senhor) ? " | Agachado e de mão vazia: desmontar" : ""), ChatFormatting.WHITE);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {}

    @Override
    public void move(MoverType t, Vec3 v) {
        super.move(t, new Vec3(0, Math.min(0, v.y), 0));
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return tropa && Populacao.vaga(this).isEmpty();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putString("Defende", defende);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        defende = t.getString("Defende");
    }
}
