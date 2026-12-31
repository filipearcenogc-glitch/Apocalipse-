package br.aquiaindacresce.armas;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.gente.Infectado;
import br.aquiaindacresce.gente.Sobrevivente;
import br.aquiaindacresce.guerra.Maquina;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

    /** O que o tiro faz além de ferir. OURO, FOGO, IMA, TOXICO e CACA são as marcas dos cinco reis. */
    public enum Efeito {
        BALA(""), PREGO("Barulho baixo"), FLECHA("Silenciosa: não chama ninguém"), OURO("Quem morre por ela paga em fichas"), CACA("Silenciosa. Prende a presa no lugar"),
        FOGO("Jato de fogo em todos à frente"), IMA("Atravessa corpos e derruba"), TOXICO("Envenena e irradia"), FOGUETE("Explode. Derruba canhão e carro");

        final String texto;

        Efeito(String texto) {
            this.texto = texto;
        }

        boolean silencioso() {
            return this == FLECHA || this == CACA;
        }
    }

    public record Ficha(float dano, int alcance, int intervalo, int pente, int recarga, int projeteis, double espalha, float coice, float tom, Efeito efeito) {
        public Ficha(float dano, int alcance, int intervalo, int pente, int recarga, int projeteis, double espalha, float coice, float tom) {
            this(dano, alcance, intervalo, pente, recarga, projeteis, espalha, coice, tom, Efeito.BALA);
        }
    }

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
        if (f.efeito == Efeito.FOGUETE) {
            // O dano que muda é o tamanho do estouro: na mão de gente da ilha ele é menor.
            double e = f.espalha * imprecisao;
            Vec3 dir = quem.getLookAngle().add(quem.getRandom().nextGaussian() * e, quem.getRandom().nextGaussian() * e, quem.getRandom().nextGaussian() * e).normalize();
            Arremesso.foguete(nivel, quem, olho.add(dir.scale(0.6)).add(0, -0.1, 0), dir, Math.min(3, 1.2F + 1.4F * multiplicador), f.alcance / 2);
        } else for (int i = 0; i < f.projeteis; i++) {
            double e = f.espalha * imprecisao;
            Vec3 dir = quem.getLookAngle().add(quem.getRandom().nextGaussian() * e, quem.getRandom().nextGaussian() * e, quem.getRandom().nextGaussian() * e).normalize();
            tiro(nivel, quem, olho, dir, f.alcance, f.dano * multiplicador, f.efeito);
        }
        SoundEvent som = switch (f.efeito) {
            case FLECHA, CACA -> SoundEvents.CROSSBOW_SHOOT;
            case PREGO -> SoundEvents.PISTON_EXTEND;
            case FOGO -> SoundEvents.FIRECHARGE_USE;
            case IMA -> SoundEvents.WARDEN_SONIC_BOOM;
            case TOXICO -> SoundEvents.LLAMA_SPIT;
            case FOGUETE -> SoundEvents.FIREWORK_ROCKET_LAUNCH;
            default -> SoundEvents.FIREWORK_ROCKET_LARGE_BLAST;
        };
        nivel.playSound(null, quem.getX(), quem.getY(), quem.getZ(), som, SoundSource.PLAYERS, f.efeito == Efeito.BALA || f.efeito == Efeito.OURO ? 2.2F : 0.9F, f.tom);
        if (f.efeito.silencioso()) return;
        // Barulho chama quem não devia.
        int longe = f.efeito == Efeito.PREGO || f.efeito == Efeito.TOXICO || f.efeito == Efeito.FOGO ? 14 : 38;
        for (Infectado z : nivel.getEntitiesOfClass(Infectado.class, quem.getBoundingBox().inflate(longe, 16, longe))) if (z.getTarget() == null) z.setTarget(quem);
    }

    public static void tiro(ServerLevel nivel, Entity quem, Vec3 de, Vec3 dir, double alcance, float dano) {
        tiro(nivel, quem, de, dir, alcance, dano, Efeito.BALA);
    }

    /** Traça o tiro até o primeiro corpo ou parede. O do ímã passa pelos corpos. */
    public static void tiro(ServerLevel nivel, Entity quem, Vec3 de, Vec3 dir, double alcance, float dano, Efeito efeito) {
        Vec3 fim = de.add(dir.scale(alcance));
        HitResult parede = nivel.clip(new ClipContext(de, fim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, quem));
        if (parede.getType() != HitResult.Type.MISS) fim = parede.getLocation();
        Vec3 ate = fim;
        List<LivingEntity> alvos = nivel.getEntitiesOfClass(LivingEntity.class, new AABB(de, fim).inflate(1), x -> x != quem && x.isAlive() && !x.isSpectator() && x != quem.getVehicle()
                && !(quem instanceof Sobrevivente s && s.companheiro(x)) && !(quem instanceof Maquina q && q.companheiro(x)) && (quem.getVehicle() == null || x.getVehicle() != quem.getVehicle())
                && x.getBoundingBox().inflate(0.15).clip(de, ate).isPresent());
        alvos.sort(java.util.Comparator.comparingDouble(x -> x.getBoundingBox().inflate(0.15).clip(de, ate).get().distanceToSqr(de)));
        int quantos = efeito == Efeito.IMA ? 5 : efeito == Efeito.FOGO ? 3 : 1;
        for (LivingEntity alvo : alvos.subList(0, Math.min(quantos, alvos.size()))) {
            Vec3 toque = alvo.getBoundingBox().inflate(0.15).clip(de, ate).get();
            if (quantos == 1) fim = toque;
            boolean cabeca = efeito != Efeito.FOGO && toque.y > alvo.getY() + alvo.getBbHeight() * 0.8;
            alvo.invulnerableTime = 0;
            // O rifle do Lobo fura até blindagem.
            if (efeito == Efeito.IMA && alvo instanceof Maquina q) q.perfurar(nivel.damageSources().source(BALA, quem), dano);
            else alvo.hurt(nivel.damageSources().source(BALA, quem), cabeca && !(alvo instanceof Maquina) ? dano * 1.6F : dano);
            nivel.sendParticles(ParticleTypes.DAMAGE_INDICATOR, toque.x, toque.y, toque.z, 2, 0.1, 0.1, 0.1, 0.1);
            acertou(nivel, quem, alvo, dir, efeito);
        }
        if (alvos.isEmpty()) nivel.sendParticles(ParticleTypes.SMOKE, fim.x, fim.y, fim.z, 3, 0.05, 0.05, 0.05, 0.01);
        Vec3 boca = de.add(dir.scale(1.1));
        switch (efeito) {
            case FLECHA, CACA, PREGO -> rastro(nivel, ParticleTypes.CRIT, boca, dir, Math.min(12, fim.distanceTo(de)), 1.5, 0);
            case FOGO -> rastro(nivel, ParticleTypes.FLAME, boca, dir, fim.distanceTo(de), 0.6, 0.12);
            case IMA -> rastro(nivel, ParticleTypes.ELECTRIC_SPARK, boca, dir, fim.distanceTo(de), 0.8, 0.02);
            case TOXICO -> rastro(nivel, ParticleTypes.SNEEZE, boca, dir, fim.distanceTo(de), 1.2, 0.05);
            default -> nivel.sendParticles(ParticleTypes.SMALL_FLAME, boca.x, boca.y - 0.15, boca.z, 2, 0.02, 0.02, 0.02, 0.01);
        }
    }

    private static void rastro(ServerLevel n, net.minecraft.core.particles.ParticleOptions p, Vec3 de, Vec3 dir, double ate, double passo, double espalha) {
        for (double d = 0; d < ate; d += passo) n.sendParticles(p, de.x + dir.x * d, de.y - 0.15 + dir.y * d, de.z + dir.z * d, 1, espalha * d * 0.3, espalha * d * 0.3, espalha * d * 0.3, 0);
    }

    private static void acertou(ServerLevel n, Entity quem, LivingEntity alvo, Vec3 dir, Efeito efeito) {
        switch (efeito) {
            case OURO -> {
                if (!alvo.isAlive()) alvo.spawnAtLocation(new ItemStack(Armas.FICHA.get(), 1 + n.getRandom().nextInt(4)));
            }
            case CACA -> alvo.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 5));
            case FOGO -> alvo.igniteForSeconds(5);
            case IMA -> alvo.push(dir.x * 1.1, 0.35, dir.z * 1.1);
            case TOXICO -> {
                alvo.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 1));
                alvo.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 0));
                if (alvo instanceof ServerPlayer j && !j.isCreative()) br.aquiaindacresce.corpo.Corpo.de(j).irradiar(5);
            }
            default -> { }
        }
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
        if (!f.efeito.texto.isEmpty()) l.add(Component.literal(f.efeito.texto).withStyle(ChatFormatting.GOLD));
        l.add(Component.literal("Pente " + balas(a) + "/" + f.pente + " | Usa ").append(municao.get().getDescription()).withStyle(ChatFormatting.GRAY));
    }
}
