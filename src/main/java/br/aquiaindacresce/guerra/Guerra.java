package br.aquiaindacresce.guerra;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.gente.Gentes;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro das máquinas de guerra e do que se carrega para montá-las. */
@EventBusSubscriber(modid = AquiAindaCresce.ID)
public final class Guerra {
    private Guerra() {}

    public static final DeferredRegister<SoundEvent> SONS = DeferredRegister.create(Registries.SOUND_EVENT, AquiAindaCresce.ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> SIRENE = SONS.register("sirene", () -> SoundEvent.createVariableRangeEvent(AquiAindaCresce.id("sirene")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MOTOR = SONS.register("motor", () -> SoundEvent.createVariableRangeEvent(AquiAindaCresce.id("motor")));

    public static final DeferredHolder<EntityType<?>, EntityType<Canhao>> CANHAO = Gentes.TIPOS.register("canhao_de_defesa",
            () -> EntityType.Builder.<Canhao>of(Canhao::new, MobCategory.MISC).sized(1.5F, 1.9F).eyeHeight(1.65F).fireImmune().clientTrackingRange(10).build("canhao_de_defesa"));
    public static final DeferredHolder<EntityType<?>, EntityType<Carro>> CARRO = Gentes.TIPOS.register("carro_de_guerra",
            () -> EntityType.Builder.<Carro>of(Carro::new, MobCategory.MISC).sized(2.1F, 1.5F).eyeHeight(1.4F).fireImmune().clientTrackingRange(10).updateInterval(2).build("carro_de_guerra"));
    public static final DeferredHolder<EntityType<?>, EntityType<Carro>> BLINDADO = Gentes.TIPOS.register("blindado",
            () -> EntityType.Builder.<Carro>of(Carro::new, MobCategory.MISC).sized(2.7F, 2.3F).eyeHeight(2F).fireImmune().clientTrackingRange(10).updateInterval(2).build("blindado"));

    public static final DeferredItem<Item> ITEM_CARRO = montagem("carro_de_guerra", CARRO, "Rápido, três lugares e metralhadora. Bebe gasolina"),
            ITEM_BLINDADO = montagem("blindado", BLINDADO, "Lento e grosso. O canhão derruba qualquer defesa"),
            ITEM_CANHAO = montagem("canhao_de_defesa", CANHAO, "Atira sozinho em quem é seu inimigo. Conta como defesa do seu reino");

    public static void carregar() {
        Projeto.carregar();
    }

    public static void atributos(EntityAttributeCreationEvent e) {
        e.put(CANHAO.get(), Canhao.atributos().build());
        e.put(CARRO.get(), Carro.atributos(false).build());
        e.put(BLINDADO.get(), Carro.atributos(true).build());
    }

    private static DeferredItem<Item> montagem(String nome, Supplier<? extends EntityType<? extends Maquina>> tipo, String texto) {
        return AquiAindaCresce.ITENS.register(nome, () -> new Montagem(new Item.Properties().stacksTo(1), tipo, texto));
    }

    /** Quem vai dentro de um blindado não leva tiro; no carro aberto, leva metade. A lataria paga a conta. */
    @SubscribeEvent
    public static void protegido(LivingIncomingDamageEvent e) {
        LivingEntity v = e.getEntity();
        if (!(v.getVehicle() instanceof Carro c) || v.level().isClientSide || e.getSource().getEntity() == null || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !c.isAlive()) return;
        if (c.blindado()) {
            c.hurt(e.getSource(), e.getAmount());
            e.setCanceled(true);
        } else e.setAmount(e.getAmount() * 0.5F);
    }

    private static final class Montagem extends Item {
        private final Supplier<? extends EntityType<? extends Maquina>> tipo;
        private final String texto;

        Montagem(Properties p, Supplier<? extends EntityType<? extends Maquina>> tipo, String texto) {
            super(p);
            this.tipo = tipo;
            this.texto = texto;
        }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel n) || c.getPlayer() == null) return InteractionResult.SUCCESS;
            Player j = c.getPlayer();
            BlockPos p = c.getClickedPos().relative(c.getClickedFace());
            Maquina q = tipo.get().create(n);
            if (q == null) return InteractionResult.FAIL;
            q.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, j.getYRot(), 0);
            q.yBodyRot = q.yHeadRot = j.getYRot();
            String erro = n.noCollision(q) ? null : "Não cabe aqui";
            Mundo m = Estado.de(n.getServer());
            if (erro == null && q instanceof Canhao k) {
                Reino r = m.reinoDe(j.getStringUUID());
                if (r != null && r.contem(p.getX(), p.getZ())) {
                    if (r.defesas >= r.tetoDeDefesas()) erro = r.nomeDoNivel() + " só comporta " + r.tetoDeDefesas() + (r.tetoDeDefesas() == 1 ? " canhão" : " canhões") + ". Suba o reino de nível";
                    else {
                        r.defesas++;
                        k.defende = r.id;
                    }
                }
            }
            if (erro != null) {
                j.displayClientMessage(Component.literal(erro).withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            q.senhor = j.getUUID();
            q.setPersistenceRequired();
            if (q instanceof Carro k) k.abastecer(Carro.GALAO / 2);
            n.addFreshEntity(q);
            n.playSound(null, p, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.7F, 0.7F);
            c.getItemInHand().consume(1, j);
            return InteractionResult.CONSUME;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
            l.add(Component.literal(texto).withStyle(ChatFormatting.GRAY));
            l.add(Component.literal("Dono agachado e de mão vazia: desmonta").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
