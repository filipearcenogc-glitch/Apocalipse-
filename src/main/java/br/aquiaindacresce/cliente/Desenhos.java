package br.aquiaindacresce.cliente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.gente.Bicho;
import br.aquiaindacresce.gente.Fisico;
import br.aquiaindacresce.gente.Gentes;
import br.aquiaindacresce.gente.Infectado;
import br.aquiaindacresce.gente.Sobrevivente;
import br.aquiaindacresce.guerra.Guerra;
import br.aquiaindacresce.guerra.Maquina;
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
import net.minecraft.world.entity.EquipmentSlot;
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
        Teclas.ligar(bus);
    }

    /** O jogador aponta a arma de fogo para onde olha; correndo, ele a leva abaixada. */
    private static void maos(RegisterClientExtensionsEvent e) {
        Item[] armas = AquiAindaCresce.ITENS.getEntries().stream().map(i -> (Item) i.get()).filter(i -> i instanceof Arma).toArray(Item[]::new);
        e.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity quem, InteractionHand mao, ItemStack arma) {
                return mao == InteractionHand.MAIN_HAND && !quem.isSprinting() && !quem.isSwimming() ? HumanoidModel.ArmPose.BOW_AND_ARROW : null;
            }

            @Override
            public boolean applyForgeHandTransform(PoseStack p, net.minecraft.client.player.LocalPlayer j, net.minecraft.world.entity.HumanoidArm braco, ItemStack s, float parcial, float troca, float balanco) {
                Mira.erguer(p, j, braco, s, parcial);
                return false;
            }
        }, armas);
    }

    private static final ModelLayerLocation GENTE = new ModelLayerLocation(AquiAindaCresce.id("sobrevivente"), "main");
    private static final ModelLayerLocation CAO = new ModelLayerLocation(AquiAindaCresce.id("cao_radioativo"), "main");
    private static final ModelLayerLocation JAVALI = new ModelLayerLocation(AquiAindaCresce.id("javali_mutante"), "main");

    private static final ModelLayerLocation CARRO = new ModelLayerLocation(AquiAindaCresce.id("carro_de_guerra"), "main");
    private static final ModelLayerLocation BLINDADO = new ModelLayerLocation(AquiAindaCresce.id("blindado"), "main");
    private static final ModelLayerLocation CANHAO = new ModelLayerLocation(AquiAindaCresce.id("canhao_de_defesa"), "main");

    private static final ModelLayerLocation CARROCA = new ModelLayerLocation(AquiAindaCresce.id("carroca"), "main");
    private static final ModelLayerLocation COLOSSO = new ModelLayerLocation(AquiAindaCresce.id("colosso"), "main");

    private static void modelos(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(GENTE, ModeloDeGente::criar);
        e.registerLayerDefinition(CAO, BichoModel::cao);
        e.registerLayerDefinition(JAVALI, BichoModel::javali);
        e.registerLayerDefinition(CARRO, Formas::carro_de_guerra);
        e.registerLayerDefinition(BLINDADO, Formas::blindado);
        e.registerLayerDefinition(CANHAO, Formas::canhao_de_defesa);
        e.registerLayerDefinition(CARROCA, Formas::carroca);
        e.registerLayerDefinition(COLOSSO, Formas::colosso);
    }

    private static void desenhistas(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Gentes.SOBREVIVENTE.get(), Gente::new);
        e.registerEntityRenderer(Gentes.INFECTADO.get(), Doente::new);
        e.registerEntityRenderer(Gentes.ARREMESSO.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        e.registerEntityRenderer(Gentes.ENTULHO.get(), c -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(c, 5, false));
        e.registerEntityRenderer(Gentes.CARROCA.get(), Carro::new);
        e.registerEntityRenderer(Gentes.GIGANTE.get(), Monstro::new);
        e.registerEntityRenderer(Gentes.CAO.get(), c -> new Animal(c, CAO, "cao_radioativo", 0.4F));
        e.registerEntityRenderer(Gentes.JAVALI.get(), c -> new Animal(c, JAVALI, "javali_mutante", 0.8F));
        e.registerEntityRenderer(Guerra.CARRO.get(), c -> new Ferro<>(c, CARRO, "carro_de_guerra", 1.4F));
        e.registerEntityRenderer(Guerra.BLINDADO.get(), c -> new Ferro<>(c, BLINDADO, "blindado", 1.9F));
        e.registerEntityRenderer(Guerra.CANHAO.get(), c -> new Ferro<>(c, CANHAO, "canhao_de_defesa", 0.9F));
    }

    private static ResourceLocation[] peles(String nome, int n) {
        ResourceLocation[] r = new ResourceLocation[n];
        for (int i = 0; i < n; i++) r[i] = AquiAindaCresce.id("textures/entity/" + nome + "_" + i + ".png");
        return r;
    }

    private static final class Gente extends HumanoidMobRenderer<Sobrevivente, ModeloDeGente> {
        private static final ResourceLocation[][] PELES = new ResourceLocation[Sobrevivente.PELES][];

        static {
            for (int i = 0; i < PELES.length; i++) PELES[i] = peles("sobrevivente_" + i, i < Sobrevivente.PELE_DE_REI ? 4 : 1);
        }

        Gente(EntityRendererProvider.Context c) {
            super(c, new ModeloDeGente(c.bakeLayer(GENTE)), 0.5F);
            addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<Sobrevivente>(c.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidArmorModel<Sobrevivente>(c.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), c.getModelManager()) {
                @Override
                protected void setPartVisibility(HumanoidArmorModel<Sobrevivente> m, EquipmentSlot onde) {
                    super.setPartVisibility(m, onde);
                    // Manga e calça não aparecem no membro que falta.
                    m.leftArm.visible &= !model.leftArm.skipDraw;
                    m.leftLeg.visible &= !model.leftLeg.skipDraw;
                }
            });
        }

        @Override
        public void render(Sobrevivente s, float giro, float parcial, PoseStack pilha, MultiBufferSource luzes, int luz) {
            boolean arma = s.getMainHandItem().getItem() instanceof Arma;
            model.rightArmPose = arma ? s.isAggressive() ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.ITEM
                    : s.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
            model.vestir(s);
            super.render(s, giro, parcial, pilha, luzes, luz);
        }

        @Override
        protected void scale(Sobrevivente s, PoseStack p, float parcial) {
            if (s.fisico() == Fisico.BRUTAMONTES) p.scale(1.16F, 1, 1.16F);
            if (s.fisico() == Fisico.MAGRELO) p.scale(0.84F, 1, 0.84F);
        }

        @Override
        public ResourceLocation getTextureLocation(Sobrevivente s) {
            ResourceLocation[] p = PELES[Math.floorMod(s.pele(), PELES.length)];
            return p[Math.floorMod(s.jeito(), p.length)];
        }
    }

    private static final class Doente extends HumanoidMobRenderer<Infectado, PlayerModel<Infectado>> {
        private static final ResourceLocation[] PELES = peles("infectado", 3);

        Doente(EntityRendererProvider.Context c) {
            super(c, new Torto(c.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        }

        /** O rastejador anda de bruços, puxando o corpo. */
        @Override
        protected void setupRotations(Infectado i, PoseStack p, float idade, float giro, float parcial, float escala) {
            super.setupRotations(i, p, idade, giro, parcial, escala);
            if (i.tipo() != 3 || i.deathTime > 0) return;
            p.translate(0, 0.16F, 0.75F);
            p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
        }

        @Override
        protected void scale(Infectado i, PoseStack p, float parcial) {
            if (i.tipo() == 2) p.scale(1.35F, 1.05F, 1.35F);
            if (i.tipo() == 1) p.scale(0.88F, 0.95F, 0.88F);
        }

        @Override
        public ResourceLocation getTextureLocation(Infectado i) {
            return PELES[i.tipo() < 3 ? i.tipo() : i.tipo() == 5 ? 2 : Math.floorMod(i.getUUID().hashCode(), 2)];
        }
    }

    /** Corpo a que falta pedaço, conforme o tipo. */
    private static final class Torto extends PlayerModel<Infectado> {
        Torto(net.minecraft.client.model.geom.ModelPart raiz) {
            super(raiz, false);
        }

        @Override
        public void setupAnim(Infectado i, float passo, float forca, float idade, float cabeca, float inclina) {
            super.setupAnim(i, passo, forca, idade, cabeca, inclina);
            int sorte = Math.floorMod(i.getUUID().hashCode() >> 3, 4);
            boolean rasteja = i.tipo() == 3, semEsquerdo = i.tipo() == 4 && sorte != 3, semDireito = i.tipo() == 4 && sorte == 3;
            // Alguns tortos de nascença: cabeça tombada para um lado.
            head.zRot = i.tipo() == 5 ? 0 : (sorte - 1.5F) * 0.14F;
            leftArm.visible = leftSleeve.visible = !semEsquerdo;
            rightArm.visible = rightSleeve.visible = !semDireito;
            leftLeg.visible = leftPants.visible = !rasteja;
            rightLeg.visible = rightPants.visible = !rasteja || sorte > 1;
            float grosso = i.tipo() == 5 ? 1.5F : 1;
            for (var p : java.util.List.of(rightArm, leftArm, rightSleeve, leftSleeve)) p.xScale = p.zScale = grosso;
            for (var p : java.util.List.of(body, jacket)) {
                p.xScale = i.tipo() == 5 ? 1.18F : 1;
                p.zScale = i.tipo() == 5 ? 1.45F : 1;
            }
            for (var p : java.util.List.of(head, hat)) p.xScale = p.yScale = p.zScale = i.tipo() == 5 ? 0.82F : 1;
            if (rasteja) {
                // Um braço de cada vez, à frente da cabeça, que olha para onde vai.
                float r = (float) Math.sin(passo * 1.4F) * Math.min(1, forca * 2.5F) * 0.6F;
                rightArm.xRot = -2.7F + r;
                leftArm.xRot = -2.7F - r;
                rightArm.zRot = 0.2F;
                leftArm.zRot = -0.2F;
                head.xRot = -1.1F + inclina * 0.017F;
                head.yRot = 0;
                rightLeg.xRot = 0.08F;
            } else if (i.isAggressive() || i.tipo() == 5) {
                rightArm.xRot = -1.35F + (float) Math.sin(idade * 0.09F) * 0.08F;
                leftArm.xRot = i.tipo() == 5 ? rightArm.xRot * 0.5F : -1.2F;
            }
            hat.copyFrom(head);
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            rightPants.copyFrom(rightLeg);
            leftPants.copyFrom(leftLeg);
        }
    }

    private static final class Ferro<T extends Maquina> extends MobRenderer<T, MaquinaModel<T>> {
        private final ResourceLocation pele;

        Ferro(EntityRendererProvider.Context c, ModelLayerLocation camada, String nome, float sombra) {
            super(c, new MaquinaModel<>(c.bakeLayer(camada)), sombra);
            pele = AquiAindaCresce.id("textures/entity/" + nome + ".png");
        }

        /** Carro não tomba de lado quando acaba: some na explosão. */
        @Override
        protected float getFlipDegrees(T m) {
            return 0;
        }

        @Override
        public ResourceLocation getTextureLocation(T m) {
            return pele;
        }
    }

    private static final class Carro extends MobRenderer<br.aquiaindacresce.gente.Carroca, CarrocaModel> {
        private static final ResourceLocation PELE = AquiAindaCresce.id("textures/entity/carroca.png");

        Carro(EntityRendererProvider.Context c) {
            super(c, new CarrocaModel(c.bakeLayer(CARROCA)), 1.3F);
        }

        /** Acompanha a ladeira. */
        @Override
        protected void setupRotations(br.aquiaindacresce.gente.Carroca k, PoseStack p, float idade, float giro, float parcial, float escala) {
            super.setupRotations(k, p, idade, giro, parcial, escala);
            p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-k.getViewXRot(parcial)));
        }

        @Override
        public ResourceLocation getTextureLocation(br.aquiaindacresce.gente.Carroca k) {
            return PELE;
        }
    }

    private static final class Monstro extends MobRenderer<br.aquiaindacresce.gente.Gigante, ColossoModel> {
        private static final ResourceLocation PELE = AquiAindaCresce.id("textures/entity/colosso.png");
        private static final net.minecraft.client.renderer.RenderType BRILHO = net.minecraft.client.renderer.RenderType.eyes(AquiAindaCresce.id("textures/entity/colosso_brilho.png"));

        Monstro(EntityRendererProvider.Context c) {
            super(c, new ColossoModel(c.bakeLayer(COLOSSO)), 3);
            addLayer(new net.minecraft.client.renderer.entity.layers.EyesLayer<>(this) {
                @Override
                public net.minecraft.client.renderer.RenderType renderType() {
                    return BRILHO;
                }
            });
        }

        @Override
        protected void scale(br.aquiaindacresce.gente.Gigante g, PoseStack p, float parcial) {
            p.scale(2, 2, 2);
        }

        /** Cai de cara, com o peso todo. */
        @Override
        protected void setupRotations(br.aquiaindacresce.gente.Gigante g, PoseStack p, float idade, float giro, float parcial, float escala) {
            super.setupRotations(g, p, idade, giro, parcial, escala);
            if (g.queda == 0) return;
            float t = Math.min(1, (g.queda - 1 + parcial) / 42);
            p.translate(0, 1.3F * t * t, 0);
            p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-88 * t * t * t));
        }

        @Override
        public ResourceLocation getTextureLocation(br.aquiaindacresce.gente.Gigante g) {
            return PELE;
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
