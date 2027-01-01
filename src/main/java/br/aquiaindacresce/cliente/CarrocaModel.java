package br.aquiaindacresce.cliente;

import br.aquiaindacresce.gente.Carroca;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class CarrocaModel extends HierarchicalModel<Carroca> {
    private final ModelPart raiz;

    CarrocaModel(ModelPart r) {
        raiz = r;
    }

    @Override
    public ModelPart root() {
        return raiz;
    }

    @Override
    public void setupAnim(Carroca c, float passo, float forca, float idade, float giro, float inclina) {
        raiz.getAllParts().forEach(ModelPart::resetPose);
        float roda = Mth.lerp(Mth.frac(idade), c.rodaAntes, c.roda), s = Mth.sin(roda * 1.5F) * Math.min(1, Math.abs(c.roda - c.rodaAntes) * 8) * 0.45F;
        for (String n : new String[] {"roda_fe", "roda_fd", "roda_te", "roda_td"}) raiz.getChild(n).xRot += roda * (n.startsWith("roda_t") ? 0.8F : 1);
        raiz.getChild("pata_fe").xRot = raiz.getChild("pata_td").xRot = s;
        raiz.getChild("pata_fd").xRot = raiz.getChild("pata_te").xRot = -s;
        raiz.getChild("cabeca").xRot += Mth.sin(idade * 0.05F) * 0.06F + s * 0.15F;
        raiz.getChild("cabeca").yRot += Mth.sin(idade * 0.021F) * 0.12F;
    }
}
