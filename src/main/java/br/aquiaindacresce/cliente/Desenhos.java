package br.aquiaindacresce.cliente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.gente.Bicho;
import br.aquiaindacresce.gente.Gentes;
import br.aquiaindacresce.gente.Infectado;
import br.aquiaindacresce.gente.Sobrevivente;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Aparência de tudo que anda na ilha. */
@Mod(value = AquiAindaCresce.ID, dist = Dist.CLIENT)
public final class Desenhos {
    public Desenhos(IEventBus bus) {
        bus.addListener(Desenhos::modelos);
        bus.addListener(Desenhos::desenhistas);
        bus.addListener(Desenhos::maos);
    }

    /** O jogador aponta a arma de fogo para onde olha; correndo, ele a leva abaixada. */
    private static void maos(RegisterClientExtensionsEvent e) {
        Item[] armas = AquiAindaCresce.ITENS.getEntries().stream().map(i -> (Item) i.get()).filter(i -> i instanceof Arma).toArray(Item[]::new);
        e.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity quem, InteractionHand mao, ItemStack arma) {
                return mao == InteractionHand.MAIN_HAND && !quem.isSprinting() && !quem.isSwimming() ? HumanoidModel.ArmPose.BOW_AND_ARROW : null;
            }
        }, armas);
    }

    private static final ModelLayerLocation CAO = new ModelLayerLocation(AquiAindaCresce.id("cao_radioativo"), "main");
    private static final ModelLayerLocation JAVALI = new ModelLayerLocation(AquiAindaCresce.id("javali_mutante"), "main");

    private static void modelos(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(CAO, BichoModel::cao);
        e.registerLayerDefinition(JAVALI, BichoModel::javali);
    }

    private static void desenhistas(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Gentes.SOBREVIVENTE.get(), Gente::new);
        e.registerEntityRenderer(Gentes.INFECTADO.get(), Doente::new);
        e.registerEntityRenderer(Gentes.CAO.get(), c -> new Animal(c, CAO, "cao_radioativo", 0.4F));
        e.registerEntityRenderer(Gentes.JAVALI.get(), c -> new Animal(c, JAVALI, "javali_mutante", 0.8F));
    }

    private static ResourceLocation[] peles(String nome, int n) {
        ResourceLocation[] r = new ResourceLocation[n];
        for (int i = 0; i < n; i++) r[i] = AquiAindaCresce.id("textures/entity/" + nome + "_" + i + ".png");
        return r;
    }

    private static final class Gente extends HumanoidMobRenderer<Sobrevivente, PlayerModel<Sobrevivente>> {
        private static final ResourceLocation[] PELES = peles("sobrevivente", Sobrevivente.PELES);

        Gente(EntityRendererProvider.Context c) {
            super(c, new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
            addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(c.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidArmorModel<>(c.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), c.getModelManager()));
        }

        @Override
        public void render(Sobrevivente s, float giro, float parcial, PoseStack pilha, MultiBufferSource luzes, int luz) {
            boolean arma = s.getMainHandItem().getItem() instanceof Arma;
            model.rightArmPose = arma ? s.isAggressive() ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.ITEM
                    : s.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
            super.render(s, giro, parcial, pilha, luzes, luz);
        }

        @Override
        public ResourceLocation getTextureLocation(Sobrevivente s) {
            return PELES[Math.floorMod(s.pele(), PELES.length)];
        }
    }

    private static final class Doente extends HumanoidMobRenderer<Infectado, PlayerModel<Infectado>> {
        private static final ResourceLocation[] PELES = peles("infectado", 3);

        Doente(EntityRendererProvider.Context c) {
            super(c, new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        }

        @Override
        protected void scale(Infectado i, PoseStack p, float parcial) {
            if (i.tipo() == 2) p.scale(1.35F, 1.05F, 1.35F);
            if (i.tipo() == 1) p.scale(0.88F, 0.95F, 0.88F);
        }

        @Override
        public ResourceLocation getTextureLocation(Infectado i) {
            return PELES[Math.floorMod(i.tipo(), 3)];
        }
    }

    private static final class Animal extends MobRenderer<Bicho, BichoModel> {
        private final ResourceLocation pele;

        Animal(EntityRendererProvider.Context c, ModelLayerLocation camada, String nome, float sombra) {
            super(c, new BichoModel(c.bakeLayer(camada)), sombra);
            pele = AquiAindaCresce.id("textures/entity/" + nome + ".png");
        }

        @Override
        public ResourceLocation getTextureLocation(Bicho b) {
            return pele;
        }
    }
}
