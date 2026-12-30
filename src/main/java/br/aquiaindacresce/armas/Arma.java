package br.aquiaindacresce.armas;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.gente.Infectado;
import br.aquiaindacresce.gente.Sobrevivente;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Arma de fogo. Botão direito atira; agachado, ou com o pente vazio, recarrega. O tiro acerta na hora. */
public final class Arma extends Item {
    public static final ResourceKey<DamageType> BALA = ResourceKey.create(Registries.DAMAGE_TYPE, AquiAindaCresce.id("bala"));

    public record Ficha(float dano, int alcance, int intervalo, int pente, int recarga, int projeteis, double espalha, float coice, float tom) {}

    public final Ficha f;
    public final Supplier<Item> municao;

    public Arma(Properties p, Ficha f, Supplier<Item> municao) {
        super(p);
        this.f = f;
        this.municao = municao;
    }

    public static int balas(ItemStack a) {
        return a.getOrDefault(Armas.BALAS.get(), 0);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level nivel, Player j, InteractionHand mao) {
        ItemStack a = j.getItemInHand(mao);
        if (balas(a) <= 0 || j.isShiftKeyDown() && balas(a) < f.pente) {
            if (!nivel.isClientSide) recarregar((ServerPlayer) j, a);
            return InteractionResultHolder.consume(a);
        }
        j.getCooldowns().addCooldown(this, f.intervalo);
        if (nivel.isClientSide) j.setXRot(Math.max(-90, j.getXRot() - f.coice));
        else {
            if (!j.hasInfiniteMaterials()) a.set(Armas.BALAS.get(), balas(a) - 1);
            disparar((ServerLevel) nivel, j, f, 1, j.isSprinting() ? 2.5 : 1);
            mostrar((ServerPlayer) j, a);
        }
        return InteractionResultHolder.consume(a);
    }

    private void mostrar(ServerPlayer j, ItemStack a) {
        j.displayClientMessage(Component.literal(balas(a) + " / " + Bolso.contar(j, municao.get())).withStyle(balas(a) == 0 ? ChatFormatting.RED : ChatFormatting.WHITE), true);
    }

    private void recarregar(ServerPlayer j, ItemStack a) {
        int falta = f.pente - balas(a), tem = j.hasInfiniteMaterials() ? falta : Math.min(falta, Bolso.contar(j, municao.get()));
        if (tem <= 0) {
            j.displayClientMessage(Component.literal("Sem munição").withStyle(ChatFormatting.RED), true);
            j.level().playSound(null, j.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.6F, 1.8F);
            j.getCooldowns().addCooldown(this, 10);
            return;
        }
        if (!j.hasInfiniteMaterials()) Bolso.tirar(j, municao.get(), tem);
        a.set(Armas.BALAS.get(), balas(a) + tem);
        j.getCooldowns().addCooldown(this, f.recarga);
        j.level().playSound(null, j.blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.7F, 1.5F);
        mostrar(j, a);
    }

    /** Serve para jogador e para gente da ilha. */
    public static void disparar(ServerLevel nivel, LivingEntity quem, Ficha f, float multiplicador, double imprecisao) {
        Vec3 olho = quem.getEyePosition();
        for (int i = 0; i < f.projeteis; i++) {
            double e = f.espalha * imprecisao;
            Vec3 dir = quem.getLookAngle().add(quem.getRandom().nextGaussian() * e, quem.getRandom().nextGaussian() * e, quem.getRandom().nextGaussian() * e).normalize();
            tiro(nivel, quem, olho, dir, f.alcance, f.dano * multiplicador);
        }
        nivel.playSound(null, quem.getX(), quem.getY(), quem.getZ(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 2.2F, f.tom);
        // Barulho chama quem não devia.
        for (Infectado z : nivel.getEntitiesOfClass(Infectado.class, quem.getBoundingBox().inflate(38, 16, 38))) if (z.getTarget() == null) z.setTarget(quem);
    }

    /** Traça o tiro até o primeiro corpo ou parede. */
    public static void tiro(ServerLevel nivel, Entity quem, Vec3 de, Vec3 dir, double alcance, float dano) {
        Vec3 ate = de.add(dir.scale(alcance));
        HitResult parede = nivel.clip(new ClipContext(de, ate, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, quem));
        if (parede.getType() != HitResult.Type.MISS) ate = parede.getLocation();
        LivingEntity alvo = null;
        double perto = de.distanceToSqr(ate);
        for (LivingEntity e : nivel.getEntitiesOfClass(LivingEntity.class, new AABB(de, ate).inflate(1), x -> x != quem && x.isAlive() && !x.isSpectator() && x != quem.getVehicle()
                && !(quem instanceof Sobrevivente s && s.companheiro(x)))) {
            var toque = e.getBoundingBox().inflate(0.15).clip(de, ate);
            if (toque.isEmpty()) continue;
            double d = de.distanceToSqr(toque.get());
            if (d < perto) {
                perto = d;
                alvo = e;
                ate = toque.get();
            }
        }
        if (alvo != null) {
            boolean cabeca = ate.y > alvo.getY() + alvo.getBbHeight() * 0.8;
            alvo.invulnerableTime = 0;
            alvo.hurt(nivel.damageSources().source(BALA, quem), cabeca ? dano * 1.6F : dano);
            nivel.sendParticles(ParticleTypes.DAMAGE_INDICATOR, ate.x, ate.y, ate.z, 2, 0.1, 0.1, 0.1, 0.1);
        } else nivel.sendParticles(ParticleTypes.SMOKE, ate.x, ate.y, ate.z, 3, 0.05, 0.05, 0.05, 0.01);
        Vec3 boca = de.add(dir.scale(1.1));
        nivel.sendParticles(ParticleTypes.SMALL_FLAME, boca.x, boca.y - 0.15, boca.z, 2, 0.02, 0.02, 0.02, 0.01);
    }

    @Override
    public boolean isBarVisible(ItemStack a) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack a) {
        return Math.round(13F * balas(a) / f.pente);
    }

    @Override
    public int getBarColor(ItemStack a) {
        return 0xE0B040;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack antes, ItemStack depois, boolean trocou) {
        return trocou || antes.getItem() != depois.getItem();
    }

    @Override
    public void appendHoverText(ItemStack a, TooltipContext c, List<Component> l, TooltipFlag t) {
        l.add(Component.literal("Dano " + (f.projeteis > 1 ? f.projeteis + " x " : "") + f.dano + " | Alcance " + f.alcance).withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Pente " + balas(a) + "/" + f.pente + " | Usa ").append(municao.get().getDescription()).withStyle(ChatFormatting.GRAY));
    }
}
