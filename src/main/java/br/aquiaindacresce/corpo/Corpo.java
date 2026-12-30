package br.aquiaindacresce.corpo;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.gente.Jardim;
import br.aquiaindacresce.jogo.FogueiraMundialBlock;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Zona;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Aplica os {@link Medidores} ao jogador. */
@EventBusSubscriber(modid = AquiAindaCresce.ID)
public final class Corpo {
    private Corpo() {}

    public static final DeferredRegister<AttachmentType<?>> DADOS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, AquiAindaCresce.ID);

    private static final Codec<Medidores> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("sede").forGetter(m -> m.sede),
            Codec.FLOAT.fieldOf("calor").forGetter(m -> m.calor),
            Codec.FLOAT.fieldOf("radiacao").forGetter(m -> m.radiacao)).apply(i, Medidores::new));

    /** Não é copiado na morte: quem renasce recomeça com o corpo inteiro. */
    public static final Supplier<AttachmentType<Medidores>> MEDIDORES = DADOS.register("medidores",
            () -> AttachmentType.builder(() -> Medidores.novo()).serialize(CODEC).build());

    public static final ResourceKey<DamageType> SEDE = dano("sede"), FRIO = dano("frio"), RADIACAO = dano("radiacao");
    private static final ResourceLocation VIDA_PERDIDA = AquiAindaCresce.id("vida_perdida_por_radiacao");
    private static final String KIT = "AquiAindaCresceKit";

    private static ResourceKey<DamageType> dano(String nome) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, AquiAindaCresce.id(nome));
    }

    public static Medidores de(ServerPlayer j) {
        return j.getData(MEDIDORES);
    }

    public static void enviar(ServerPlayer j) {
        Medidores m = de(j);
        PacketDistributor.sendToPlayer(j, new EstadoDoCorpo(m.sede, m.calor, m.radiacao));
    }

    @SubscribeEvent
    public static void entrou(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || !Fogueiras.naIlha(j.level())) return;
        if (Fogueiras.marcarUmaVez(j, KIT)) {
            j.getInventory().add(new ItemStack(Itens.AGUA_LIMPA.get(), 2));
            j.getInventory().add(new ItemStack(Itens.RACAO.get(), 3));
            j.getInventory().add(new ItemStack(Itens.BANDAGEM.get(), 1));
            j.getInventory().add(new ItemStack(br.aquiaindacresce.armas.Armas.FACA.get()));
            j.getInventory().add(new ItemStack(Itens.MANUAL.get()));
        }
        enviar(j);
    }

    @SubscribeEvent
    public static void segundo(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.tickCount % 20 != 0 || !j.isAlive() || !Fogueiras.naIlha(j.level())) return;
        Medidores m = de(j);
        if (!j.isCreative() && !j.isSpectator()) {
            Medidores.Ambiente a = ambiente(j);
            Medidores.Efeito f = m.segundo(a, j.getFoodData().getFoodLevel(), Fogueiras.emCombate(j));
            j.causeFoodExhaustion(m.calor < 40 ? 0.045F : 0.02F);
            if (f.cura() > 0 && j.getHealth() < j.getMaxHealth()) {
                j.heal(f.cura());
                j.causeFoodExhaustion(0.8F);
            }
            if (f.danoSede() > 0) j.hurt(j.damageSources().source(SEDE), f.danoSede());
            if (f.danoFrio() > 0) j.hurt(j.damageSources().source(FRIO), f.danoFrio());
            if (f.danoRadiacao() > 0) j.hurt(j.damageSources().source(RADIACAO), f.danoRadiacao());
            sintomas(j, m);
            contadorGeiger(j, m, a);
        }
        vidaMaxima(j, m);
        enviar(j);
    }

    private static Medidores.Ambiente ambiente(ServerPlayer j) {
        ServerLevel n = j.serverLevel();
        BlockPos p = j.blockPosition();
        boolean fogo = false;
        double residuo = 0;
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-5, -2, -5), p.offset(5, 3, 5))) {
            BlockState b = n.getBlockState(q);
            if (b.isAir()) continue;
            if (!fogo) fogo = aquece(b);
            if (b.is(AquiAindaCresce.RESIDUO.get())) residuo = 1.5;
        }
        double d = Math.hypot(j.getX() - Ilha.CRATERA_X, j.getZ() - Ilha.CRATERA_Z);
        double cratera = d < Ilha.CRATERA_RAIO + 60 ? 0.9 * (1 - d / (Ilha.CRATERA_RAIO + 60)) : 0;
        boolean ceu = n.canSeeSky(p.above());
        Zona zona = Ilha.zona(j.getX(), j.getZ());
        boolean chove = n.isRaining() && ceu;
        // Chuva tóxica: neve não conta, e telhado resolve.
        double mar = zona == Zona.MAR ? 3 : chove && zona != Zona.C && zona != Zona.D && zona != Zona.NUCLEO ? 0.08 : 0;
        if (Jardim.dentro(j.getX(), j.getZ())) return new Medidores.Ambiente(Zona.A, false, false, false, false, true, j.isSprinting(), 9, 1, 0);
        return new Medidores.Ambiente(zona, !n.isDay(), j.isInWater(), n.isRaining() && ceu, !ceu, fogo, j.isSprinting(),
                agasalho(j), filtro(j), Math.max(mar, Math.max(residuo, cratera)));
    }

    private static boolean aquece(BlockState b) {
        if (b.getBlock() instanceof FogueiraMundialBlock || b.is(Blocks.FIRE) || b.is(Blocks.SOUL_FIRE) || b.is(Blocks.LAVA) || b.is(Blocks.MAGMA_BLOCK)) return true;
        boolean queima = b.is(Blocks.CAMPFIRE) || b.is(Blocks.SOUL_CAMPFIRE) || b.is(Blocks.FURNACE) || b.is(Blocks.SMOKER) || b.is(Blocks.BLAST_FURNACE);
        return queima && b.getValue(BlockStateProperties.LIT);
    }

    /** Graus de frio que a roupa segura. O casaco sozinho resolve as noites de A e B; a neve pede o conjunto. */
    private static int agasalho(ServerPlayer j) {
        int g = 0;
        ItemStack peito = j.getItemBySlot(EquipmentSlot.CHEST);
        if (peito.is(Itens.CASACO.get())) g += 3;
        else if (peito.is(Items.LEATHER_CHESTPLATE)) g += 1;
        if (j.getItemBySlot(EquipmentSlot.HEAD).is(Itens.GORRO.get())) g += 1;
        if (j.getItemBySlot(EquipmentSlot.LEGS).is(Itens.CALCA.get())) g += 1;
        if (j.getItemBySlot(EquipmentSlot.FEET).is(Itens.BOTAS.get())) g += 1;
        for (Itens.Conjunto c : Itens.CONJUNTOS) if (c.calor() > 0) g += (int) Math.round(Itens.vestidas(j, c) * 1.25 * c.calor());
        return g;
    }

    private static double filtro(ServerPlayer j) {
        return j.getItemBySlot(EquipmentSlot.HEAD).is(Itens.MASCARA.get()) ? 0.8 : Itens.vestidas(j, Itens.OSSOS) * 0.1;
    }

    private static void sintomas(ServerPlayer j, Medidores m) {
        if (m.calor < 30) efeito(j, MobEffects.MOVEMENT_SLOWDOWN, m.calor < 10 ? 1 : 0);
        if (m.sede < 5) efeito(j, MobEffects.WEAKNESS, 0);
        if (m.sede <= 0) efeito(j, MobEffects.MOVEMENT_SLOWDOWN, 0);
        if (m.radiacao >= 50) efeito(j, MobEffects.WEAKNESS, 0);
        if (m.radiacao >= 80) efeito(j, MobEffects.HUNGER, 0);
        String aviso = m.calor < 15 ? "congelando" : m.sede < 3 ? "sede" : m.radiacao > 85 ? "radiacao" : null;
        if (aviso != null && j.tickCount % 100 == 0)
            j.displayClientMessage(Component.translatable("aviso.aqui_ainda_cresce." + aviso).withStyle(ChatFormatting.RED), true);
    }

    private static void efeito(ServerPlayer j, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> e, int nivel) {
        j.addEffect(new MobEffectInstance(e, 45, nivel, true, false));
    }

    private static void vidaMaxima(ServerPlayer j, Medidores m) {
        AttributeInstance vida = j.getAttribute(Attributes.MAX_HEALTH);
        if (vida == null) return;
        AttributeModifier antes = vida.getModifier(VIDA_PERDIDA);
        int perde = m.vidaPerdida();
        if (antes == null ? perde == 0 : antes.amount() == -perde) return;
        vida.removeModifier(VIDA_PERDIDA);
        if (perde > 0) vida.addTransientModifier(new AttributeModifier(VIDA_PERDIDA, -perde, AttributeModifier.Operation.ADD_VALUE));
        if (j.getHealth() > j.getMaxHealth()) j.setHealth(j.getMaxHealth());
    }

    /** O contador precisa estar na mão. Estala mais rápido quanto pior o lugar. */
    private static void contadorGeiger(ServerPlayer j, Medidores m, Medidores.Ambiente a) {
        if (!j.getMainHandItem().is(Itens.GEIGER.get()) && !j.getOffhandItem().is(Itens.GEIGER.get())) return;
        double r = (a.zona() == Zona.NUCLEO ? 0.15 : 0) + a.fonte();
        if (r > 0) j.serverLevel().playSound(null, j.blockPosition(), SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.PLAYERS, 0.5F, (float) Math.min(2, 1.2 + r));
        j.displayClientMessage(Component.translatable("aviso.aqui_ainda_cresce.geiger", String.format("%.2f", r), (int) m.radiacao)
                .withStyle(r > 0.8 ? ChatFormatting.RED : r > 0 ? ChatFormatting.YELLOW : ChatFormatting.GREEN), true);
    }

    /** Garrafa enchida no rio mata a sede, mas carrega sujeira e radiação. Fervida ela é segura. */
    @SubscribeEvent
    public static void bebeu(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || !Fogueiras.naIlha(j.level()) || !e.getItem().is(Items.POTION)) return;
        Medidores m = de(j);
        m.beber(5);
        if (e.getItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER)) {
            m.irradiar(5);
            if (j.getRandom().nextFloat() < 0.5F) {
                j.addEffect(new MobEffectInstance(MobEffects.HUNGER, 400, 1));
                j.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
                j.displayClientMessage(Component.translatable("aviso.aqui_ainda_cresce.agua_suja").withStyle(ChatFormatting.YELLOW), true);
            }
        }
        enviar(j);
    }
}
