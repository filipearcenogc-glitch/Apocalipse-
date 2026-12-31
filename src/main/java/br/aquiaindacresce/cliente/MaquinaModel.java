package br.aquiaindacresce.cliente;

import br.aquiaindacresce.guerra.Carro;
import br.aquiaindacresce.guerra.Maquina;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Corpo parado, torre que gira, cano que sobe e desce, rodas que rodam com o chão. */
final class MaquinaModel<T extends Maquina> extends HierarchicalModel<T> {
    private final ModelPart raiz, torre, cano;
    private final List<ModelPart> rodas;

    MaquinaModel(ModelPart raiz) {
        this.raiz = raiz;
        torre = raiz.getChild("torre");
        cano = torre.getChild("cano");
        rodas = Stream.of("roda_fe", "roda_fd", "roda_me", "roda_md", "roda_te", "roda_td").filter(raiz::hasChild).map(raiz::getChild).toList();
    }

    @Override
    public ModelPart root() {
        return raiz;
    }

    @Override
    public void prepareMobModel(T m, float passo, float forca, float parcial) {
        if (m instanceof Carro c) for (ModelPart r : rodas) r.xRot = Mth.lerp(parcial, c.rodaAntes, c.roda);
    }

    @Override
    public void setupAnim(T m, float passo, float forca, float idade, float giro, float inclina) {
        torre.yRot = giro * Mth.DEG_TO_RAD;
        cano.xRot = inclina * Mth.DEG_TO_RAD;
    }
}
