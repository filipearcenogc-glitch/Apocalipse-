package br.aquiaindacresce.cliente;

import br.aquiaindacresce.gente.Gigante;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** O Colosso em movimento: anda curvado, arrasta o braço maior e usa o corpo todo em cada golpe. */
final class ColossoModel extends HierarchicalModel<Gigante> {
    private final ModelPart raiz, bacia, tronco, cabeca, queixo, bracoD, maoD, bracoE, maoE, pernaD, peD, pernaE, peE;

    ColossoModel(ModelPart r) {
        raiz = r;
        bacia = r.getChild("bacia");
        tronco = bacia.getChild("tronco");
        cabeca = tronco.getChild("cabeca");
        queixo = cabeca.getChild("queixo");
        bracoD = tronco.getChild("braco_d");
        maoD = bracoD.getChild("mao_d");
        bracoE = tronco.getChild("braco_e");
        maoE = bracoE.getChild("mao_e");
        pernaD = r.getChild("perna_d");
        peD = pernaD.getChild("pe_d");
        pernaE = r.getChild("perna_e");
        peE = pernaE.getChild("pe_e");
    }

    @Override
    public ModelPart root() {
        return raiz;
    }

    /** Sobe até 1 entre a e b, fica, e volta a 0 entre c e d. */
    private static float arco(float t, float a, float b, float c, float d) {
        float s = t < a || t > d ? 0 : t < b ? (t - a) / (b - a) : t <= c ? 1 : 1 - (t - c) / (d - c);
        return s * s * (3 - 2 * s);
    }

    @Override
    public void setupAnim(Gigante g, float passo, float forca, float idade, float giro, float inclina) {
        raiz.getAllParts().forEach(ModelPart::resetPose);
        float f = passo * Gigante.ritmo(), v = Math.min(1, forca * 3.5F), s = Mth.sin(f) * v, sopro = Mth.sin(idade * 0.06F);
        pernaD.xRot += s * 0.5F;
        pernaE.xRot -= s * 0.5F;
        peD.xRot += Math.max(0, Mth.cos(f)) * 0.7F * v;
        peE.xRot += Math.max(0, -Mth.cos(f)) * 0.7F * v;
        bacia.y += Math.abs(s) * 1.6F;
        bacia.zRot += Mth.cos(f) * 0.05F * v;
        tronco.yRot += s * 0.16F;
        tronco.xRot += sopro * 0.02F;
        cabeca.xRot -= 0.1F + sopro * 0.04F;
        cabeca.zRot += Mth.sin(idade * 0.023F) * 0.08F;
        queixo.xRot += 0.15F + sopro * 0.08F;
        bracoD.xRot -= 0.12F + s * 0.32F;
        maoD.xRot -= 0.15F;
        bracoE.xRot += s * 0.5F;
        maoE.xRot -= 0.35F;
        float t = idade - g.comecou;
        switch (g.acao()) {
            case Gigante.PISAO -> {
                // Ergue os dois braços e desaba com eles.
                float sobe = arco(t, 0, 13, 14, 18), desce = arco(t, 14, 18, 22, 34);
                bracoD.xRot += -2.6F * sobe - 0.5F * desce;
                bracoE.xRot += -2.4F * sobe - 0.6F * desce;
                tronco.xRot += -0.35F * sobe + 0.7F * desce;
                cabeca.xRot += 0.2F * sobe - 0.5F * desce;
                queixo.xRot += 0.5F * sobe;
                bacia.y += 4 * desce;
            }
            case Gigante.ENTULHO -> {
                // Abaixa, arranca um pedaço do chão e joga por cima do ombro.
                float pega = arco(t, 0, 9, 11, 18), joga = arco(t, 12, 21, 23, 27), solta = arco(t, 23, 27, 31, 44);
                tronco.xRot += 0.8F * pega - 0.4F * joga + 0.45F * solta;
                bracoD.xRot += -0.5F * pega - 2.9F * joga - 1.0F * solta;
                tronco.yRot += 0.4F * joga - 0.35F * solta;
                cabeca.xRot -= 0.5F * pega;
                bacia.y += 5 * pega;
            }
            case Gigante.URRO -> {
                float abre = arco(t, 4, 18, 46, 60);
                tronco.xRot -= 0.45F * abre;
                cabeca.xRot -= 0.35F * abre;
                cabeca.yRot += Mth.sin(t * 1.1F) * 0.07F * abre;
                queixo.xRot += 0.75F * abre;
                bracoD.zRot += 0.75F * abre;
                bracoE.zRot -= 0.85F * abre;
                bracoD.xRot -= 0.3F * abre;
                bracoE.xRot -= 0.3F * abre;
            }
            case Gigante.PRESO -> {
                // De joelho, apoiado na mão grande.
                float cai = arco(t, 0, 10, 100000, 100001);
                raiz.y += 9 * cai;
                pernaD.xRot -= 1.3F * cai;
                peD.xRot += 1.35F * cai;
                pernaE.xRot += 0.35F * cai;
                peE.xRot += 1.15F * cai;
                tronco.xRot += 0.35F * cai;
                bracoD.xRot -= 0.55F * cai;
                cabeca.xRot -= 0.3F * cai;
                cabeca.yRot += Mth.sin(t * 0.25F) * 0.35F * cai;
                queixo.xRot += 0.35F * cai;
            }
            case Gigante.SOCO -> {
                float puxa = arco(t, 0, 13, 15, 20), bate = arco(t, 15, 20, 23, 36);
                tronco.yRot += 0.7F * puxa - 0.6F * bate;
                bracoD.xRot += 0.5F * puxa - 1.5F * bate;
                maoD.xRot += -0.7F * puxa;
                tronco.xRot += 0.25F * bate;
            }
            default -> { }
        }
        if (g.queda > 0) {
            float cai = Mth.clamp((g.queda - 1 + Mth.frac(idade)) / 42, 0, 1);
            pernaD.xRot = -0.9F * cai * (1 - cai) * 4;
            bracoD.zRot = 0.6F * cai;
            bracoE.zRot = -0.7F * cai;
            bracoD.xRot = bracoE.xRot = -0.6F * cai;
            cabeca.xRot = -0.3F * cai;
            tronco.xRot = 0.22F * (1 - cai);
            queixo.xRot = 0.5F;
        }
    }
}
