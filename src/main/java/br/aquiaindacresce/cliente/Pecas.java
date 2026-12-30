package br.aquiaindacresce.cliente;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Gerado por ferramentas/gente.py: mude lá, não aqui. */
final class Pecas {
    private Pecas() {}

    static void montar(PartDefinition raiz) {
        raiz.getChild("head").addOrReplaceChild("moicano", CubeListBuilder.create()
                .texOffs(64, 35).addBox(-0.5F, -11.5F, -4.5F, 1.0F, 4.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(20, 110).addBox(-0.5F, -13.0F, -3.5F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 111).addBox(-0.5F, -13.5F, -0.5F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(113, 114).addBox(-0.5F, -12.8F, 2.5F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(118, 0).addBox(-0.5F, -9.5F, 4.2F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("head").addOrReplaceChild("oculos", CubeListBuilder.create()
                .texOffs(0, 64).addBox(-4.0F, -5.6F, -4.0F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.3F))
                .texOffs(20, 115).addBox(-3.6F, -6.0F, -5.3F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(59, 115).addBox(0.6F, -6.0F, -5.3F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("head").addOrReplaceChild("oculos_testa", CubeListBuilder.create()
                .texOffs(33, 72).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.35F))
                .texOffs(68, 115).addBox(-3.6F, -8.6F, -5.4F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(77, 115).addBox(0.6F, -8.6F, -5.4F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("head").addOrReplaceChild("mascara", CubeListBuilder.create()
                .texOffs(63, 109).addBox(-2.5F, -3.4F, -6.0F, 5.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 105).addBox(-4.8F, -3.0F, -5.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(114, 108).addBox(2.8F, -3.0F, -5.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(23, 83).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 1.0F, 8.0F, new CubeDeformation(0.3F))
                .texOffs(29, 121).addBox(-1.0F, -0.8F, -5.4F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("head").addOrReplaceChild("mandibula", CubeListBuilder.create()
                .texOffs(86, 115).addBox(-3.0F, -2.8F, -5.0F, 6.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(116, 83).addBox(-4.5F, -4.0F, -4.6F, 1.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(116, 92).addBox(3.5F, -4.0F, -4.6F, 1.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("head").addOrReplaceChild("chifres", CubeListBuilder.create()
                .texOffs(101, 115).addBox(-6.0F, -8.4F, -1.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(118, 61).addBox(-7.0F, -11.4F, -1.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F))
                .texOffs(120, 114).addBox(-6.4F, -13.6F, -1.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 116).addBox(4.0F, -8.4F, -1.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(23, 75).addBox(5.0F, -11.4F, -1.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F))
                .texOffs(9, 116).addBox(5.4F, -13.6F, -1.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("head").addOrReplaceChild("galhada", CubeListBuilder.create()
                .texOffs(123, 0).addBox(-2.6F, -13.0F, -1.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(108, 45).addBox(-5.5F, -12.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(11, 96).addBox(-5.5F, -16.0F, -1.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(14, 116).addBox(-3.6F, -15.5F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(121, 18).addBox(1.6F, -13.0F, -1.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(44, 125).addBox(2.5F, -12.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 103).addBox(4.5F, -16.0F, -1.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(29, 116).addBox(2.6F, -15.5F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(56, 83).addBox(-3.5F, -9.6F, -6.5F, 7.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("head").addOrReplaceChild("capacete", CubeListBuilder.create()
                .texOffs(85, 48).addBox(-4.0F, -8.2F, -4.0F, 8.0F, 3.0F, 8.0F, new CubeDeformation(0.6F))
                .texOffs(85, 35).addBox(-0.5F, -10.0F, -4.8F, 1.0F, 2.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(34, 116).addBox(-5.6F, -7.6F, -1.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(41, 116).addBox(4.6F, -7.6F, -1.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(48, 116).addBox(-0.5F, -5.4F, -5.2F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("head").addOrReplaceChild("capuz", CubeListBuilder.create()
                .texOffs(85, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.7F))
                .texOffs(33, 64).addBox(-1.5F, -8.6F, 3.6F, 3.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("head").addOrReplaceChild("chapeu", CubeListBuilder.create()
                .texOffs(64, 19).addBox(-7.0F, -6.9F, -7.0F, 14.0F, 1.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(64, 60).addBox(-4.0F, -10.0F, -4.0F, 8.0F, 3.0F, 8.0F, new CubeDeformation(0.35F)), PartPose.ZERO);
        raiz.getChild("head").addOrReplaceChild("coroa", CubeListBuilder.create()
                .texOffs(66, 72).addBox(-4.0F, -8.4F, -4.0F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.65F))
                .texOffs(28, 109).addBox(-3.8F, -12.0F, -4.9F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.12F))
                .texOffs(123, 45).addBox(-1.7F, -13.0F, -5.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.12F))
                .texOffs(122, 68).addBox(0.7F, -13.0F, -5.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.12F))
                .texOffs(78, 109).addBox(2.8F, -12.0F, -4.9F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.12F))
                .texOffs(83, 109).addBox(-5.0F, -12.0F, -2.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.12F))
                .texOffs(88, 109).addBox(-5.0F, -12.0F, 1.4F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.12F))
                .texOffs(93, 109).addBox(4.0F, -12.0F, -2.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.12F))
                .texOffs(98, 109).addBox(4.0F, -12.0F, 1.4F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.12F))
                .texOffs(103, 109).addBox(-2.4F, -12.0F, 4.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.12F))
                .texOffs(108, 109).addBox(1.4F, -12.0F, 4.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.12F)), PartPose.ZERO);
        raiz.getChild("body").addOrReplaceChild("cachecol", CubeListBuilder.create()
                .texOffs(34, 102).addBox(-4.5F, -0.9F, -2.5F, 9.0F, 2.0F, 5.0F, new CubeDeformation(0.25F))
                .texOffs(121, 26).addBox(1.2F, 1.0F, -3.3F, 2.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("body").addOrReplaceChild("mochila", CubeListBuilder.create()
                .texOffs(97, 60).addBox(-3.5F, 1.0F, 2.3F, 7.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(53, 120).addBox(-4.5F, -1.0F, 2.5F, 9.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(11, 110).addBox(3.5F, 5.0F, 2.7F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(110, 119).addBox(-2.5F, 5.0F, 5.2F, 5.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(118, 45).addBox(-5.0F, 2.0F, 3.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("body").addOrReplaceChild("placa", CubeListBuilder.create()
                .texOffs(63, 102).addBox(-3.5F, 1.2F, -3.2F, 7.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 121).addBox(-3.0F, 6.4F, -3.0F, 6.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("body").addOrReplaceChild("colar", CubeListBuilder.create()
                .texOffs(104, 124).addBox(-3.4F, 1.8F, -3.3F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(111, 124).addBox(-1.0F, 2.8F, -3.4F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(118, 124).addBox(1.4F, 1.8F, -3.3F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("body").addOrReplaceChild("barriga", CubeListBuilder.create()
                .texOffs(34, 93).addBox(-3.5F, 5.0F, -4.0F, 7.0F, 6.0F, 2.0F, new CubeDeformation(0.2F))
                .texOffs(18, 125).addBox(-4.0F, 10.0F, -4.0F, 8.0F, 1.0F, 2.0F, new CubeDeformation(0.3F)), PartPose.ZERO);
        raiz.getChild("body").addOrReplaceChild("capa", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-4.5F, 0.0F, 2.3F, 9.0F, 17.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("body").addOrReplaceChild("pelego", CubeListBuilder.create()
                .texOffs(83, 83).addBox(-5.0F, -1.2F, -3.0F, 10.0F, 3.0F, 6.0F, new CubeDeformation(0.3F))
                .texOffs(44, 64).addBox(-2.0F, -2.6F, 1.6F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("right_arm").addOrReplaceChild("pneu_d", CubeListBuilder.create()
                .texOffs(99, 72).addBox(-4.2F, -3.2F, -3.0F, 5.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(53, 116).addBox(-3.4F, -5.2F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(123, 119).addBox(-3.4F, -5.6F, 0.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(53, 125).addBox(-5.4F, -2.0F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("left_arm").addOrReplaceChild("pneu_e", CubeListBuilder.create()
                .texOffs(0, 75).addBox(-0.8F, -3.2F, -3.0F, 5.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(104, 120).addBox(2.4F, -5.2F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(19, 120).addBox(2.4F, -5.6F, 0.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 125).addBox(3.4F, -2.0F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("right_arm").addOrReplaceChild("ombreira_d", CubeListBuilder.create()
                .texOffs(108, 35).addBox(-4.0F, -3.0F, -2.5F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(115, 101).addBox(-4.4F, 1.0F, -2.2F, 1.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("left_arm").addOrReplaceChild("ombreira_e", CubeListBuilder.create()
                .texOffs(64, 49).addBox(0.0F, -3.0F, -2.5F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(80, 102).addBox(3.4F, 1.0F, -2.2F, 1.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("right_arm").addOrReplaceChild("manopla_d", CubeListBuilder.create()
                .texOffs(53, 93).addBox(-3.0F, 4.5F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.35F))
                .texOffs(67, 125).addBox(-4.4F, 5.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(72, 125).addBox(-4.4F, 7.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("left_arm").addOrReplaceChild("manopla_e", CubeListBuilder.create()
                .texOffs(70, 93).addBox(-1.0F, 4.5F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.35F))
                .texOffs(77, 125).addBox(3.4F, 5.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(82, 125).addBox(3.4F, 7.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("left_arm").addOrReplaceChild("coto", CubeListBuilder.create()
                .texOffs(0, 86).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.12F))
                .texOffs(24, 120).addBox(2.8F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("left_arm").addOrReplaceChild("braco_de_metal", CubeListBuilder.create()
                .texOffs(87, 93).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.15F))
                .texOffs(91, 102).addBox(0.0F, 2.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(33, 110).addBox(-0.5F, 5.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(100, 102).addBox(-0.5F, 7.0F, -1.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(107, 102).addBox(1.5F, 7.0F, -1.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(122, 75).addBox(2.2F, 1.0F, 1.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(76, 120).addBox(-0.5F, 10.4F, -1.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(89, 120).addBox(-0.6F, 11.0F, -2.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(94, 120).addBox(1.6F, 11.0F, -2.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(99, 120).addBox(0.5F, 11.0F, 1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("left_leg").addOrReplaceChild("perna_de_metal", CubeListBuilder.create()
                .texOffs(17, 93).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.12F))
                .texOffs(46, 110).addBox(-1.5F, 4.6F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(118, 53).addBox(-1.0F, 6.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(17, 86).addBox(0.9F, 5.0F, 0.8F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(11, 103).addBox(-1.5F, 11.0F, -3.0F, 3.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("right_leg").addOrReplaceChild("joelheira_d", CubeListBuilder.create()
                .texOffs(0, 121).addBox(-1.5F, 4.0F, -3.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("left_leg").addOrReplaceChild("joelheira_e", CubeListBuilder.create()
                .texOffs(9, 121).addBox(-1.5F, 4.0F, -3.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("right_leg").addOrReplaceChild("saiote_d", CubeListBuilder.create()
                .texOffs(104, 93).addBox(-2.0F, -0.6F, -2.9F, 4.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("left_leg").addOrReplaceChild("saiote_e", CubeListBuilder.create()
                .texOffs(0, 96).addBox(-2.0F, -0.6F, -2.9F, 4.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        raiz.getChild("right_leg").addOrReplaceChild("coldre", CubeListBuilder.create()
                .texOffs(118, 9).addBox(-3.3F, 0.6F, -1.5F, 1.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(39, 125).addBox(-3.4F, -0.8F, -0.6F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
    }
}
