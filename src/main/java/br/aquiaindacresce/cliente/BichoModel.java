package br.aquiaindacresce.cliente;

import br.aquiaindacresce.gente.Bicho;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Quadrúpede magro para o cão; o javali usa o mesmo corpo com medidas largas. */
public final class BichoModel extends HierarchicalModel<Bicho> {
    private final ModelPart raiz, cabeca, fe, fd, te, td, rabo;

    public BichoModel(ModelPart raiz) {
        this.raiz = raiz;
        cabeca = raiz.getChild("cabeca");
        fe = raiz.getChild("frente_e");
        fd = raiz.getChild("frente_d");
        te = raiz.getChild("tras_e");
        td = raiz.getChild("tras_d");
        rabo = raiz.getChild("rabo");
    }

    public static LayerDefinition cao() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition r = m.getRoot();
        r.addOrReplaceChild("corpo", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -3, -7, 6, 6, 14).texOffs(40, 0).addBox(-3.5F, -4, -7, 7, 7, 5), PartPose.offset(0, 14, 0));
        r.addOrReplaceChild("cabeca", CubeListBuilder.create().texOffs(0, 20).addBox(-3, -3, -5, 6, 6, 5).texOffs(22, 20).addBox(-1.5F, 0, -9, 3, 3, 4)
                .texOffs(36, 20).addBox(-3, -5, -2, 2, 2, 1).texOffs(36, 23).addBox(1, -5, -2, 2, 2, 1), PartPose.offset(0, 12, -7));
        pernas(r, 2, 8, 1.8F, 16, 5.5F);
        r.addOrReplaceChild("rabo", CubeListBuilder.create().texOffs(8, 32).addBox(-1, 0, -1, 2, 8, 2), PartPose.offsetAndRotation(0, 12, 7, 0.7F, 0, 0));
        return LayerDefinition.create(m, 64, 64);
    }

    public static LayerDefinition javali() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition r = m.getRoot();
        r.addOrReplaceChild("corpo", CubeListBuilder.create().texOffs(0, 0).addBox(-6, -6, -9, 12, 12, 18).texOffs(0, 30).addBox(-1, -9, -9, 2, 3, 15), PartPose.offset(0, 11, 0));
        r.addOrReplaceChild("cabeca", CubeListBuilder.create().texOffs(0, 48).addBox(-4, -4, -7, 8, 8, 7).texOffs(30, 48).addBox(-2.5F, 0, -11, 5, 4, 4)
                .texOffs(48, 48).addBox(-4, 0, -11, 1, 4, 1).texOffs(52, 48).addBox(3, 0, -11, 1, 4, 1), PartPose.offset(0, 10, -9));
        pernas(r, 4, 7, 4, 17, 6.5F);
        r.addOrReplaceChild("rabo", CubeListBuilder.create().texOffs(56, 48).addBox(-0.5F, 0, 0, 1, 5, 1), PartPose.offsetAndRotation(0, 8, 9, 0.5F, 0, 0));
        return LayerDefinition.create(m, 64, 64);
    }

    private static void pernas(PartDefinition r, int l, int alt, float x, float y, float z) {
        int u = l == 4 ? 42 : 0, v = 32;
        CubeListBuilder c = CubeListBuilder.create().texOffs(u, v).addBox(-l / 2F, 0, -l / 2F, l, alt, l);
        r.addOrReplaceChild("frente_e", c, PartPose.offset(x, y, -z));
        r.addOrReplaceChild("frente_d", c, PartPose.offset(-x, y, -z));
        r.addOrReplaceChild("tras_e", c, PartPose.offset(x, y, z));
        r.addOrReplaceChild("tras_d", c, PartPose.offset(-x, y, z));
    }

    @Override
    public ModelPart root() {
        return raiz;
    }

    @Override
    public void setupAnim(Bicho b, float passo, float forca, float idade, float giro, float inclina) {
        cabeca.yRot = giro * Mth.DEG_TO_RAD;
        cabeca.xRot = inclina * Mth.DEG_TO_RAD;
        float p = Mth.cos(passo * 0.6662F) * 1.3F * forca;
        fe.xRot = td.xRot = p;
        fd.xRot = te.xRot = -p;
        rabo.zRot = Mth.sin(idade * 0.15F) * 0.2F;
    }
}
