package br.aquiaindacresce.cliente;

import br.aquiaindacresce.gente.Fisico;
import br.aquiaindacresce.gente.Sobrevivente;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.world.entity.EquipmentSlot;

/** Corpo humano com peças de sucata que ligam e desligam: cada pessoa da ilha é montada a partir do próprio sorteio. */
final class ModeloDeGente extends PlayerModel<Sobrevivente> {
    private final Map<String, ModelPart> pecas = new HashMap<>();

    ModeloDeGente(ModelPart raiz) {
        super(raiz, false);
        for (ModelPart membro : List.of(head, body, rightArm, leftArm, rightLeg, leftLeg))
            for (String n : NOMES) if (membro.hasChild(n)) pecas.put(n, membro.getChild(n));
    }

    static LayerDefinition criar() {
        MeshDefinition m = PlayerModel.createMesh(CubeDeformation.NONE, false);
        Pecas.montar(m.getRoot());
        return LayerDefinition.create(m, 128, 192);
    }

    private void por(String... nomes) {
        for (String n : nomes) pecas.get(n).visible = true;
    }

    /** Um de vários, conforme o sorteio. Texto vazio é nada. */
    private void um(int sorte, String... opcoes) {
        String o = opcoes[Math.floorMod(sorte, opcoes.length)];
        if (!o.isEmpty()) por(o.split(" "));
    }

    void vestir(Sobrevivente s) {
        pecas.values().forEach(p -> p.visible = false);
        Fisico f = s.fisico();
        int pele = Math.floorMod(s.pele(), Sobrevivente.PELES), j = s.jeito();
        // Os dois primeiros bits escolhem o rosto; cada faixa seguinte escolhe uma parte da roupa.
        int cabeca = j >> 2 & 15, rosto = j >> 6 & 7, tronco = j >> 9 & 7, ombro = j >> 12 & 7, perna = j >> 15 & 3, resto = j >> 17 & 7;
        boolean careca = (j & 3) == 1;
        switch (pele) {
            case 0 -> { // Cobradores: donos da estrada, de chapéu e casaco
                um(cabeca, "chapeu", "chapeu", "capuz", "oculos_testa", "chapeu oculos");
                um(rosto, "", "", "mascara", "");
                um(tronco, "cachecol placa", "capa cachecol", "placa", "capa");
                um(ombro, "ombreira_d", "", "pneu_d", "ombreira_d ombreira_e");
                por("coldre");
            }
            case 1 -> { // Caçadores: capuz, osso e pele
                um(cabeca, "capuz", "capuz mandibula", "galhada", "capuz oculos", "oculos_testa");
                um(tronco, "pelego", "mochila cachecol", "pelego capa", "colar cachecol");
                um(ombro, "", "manopla_e", "ombreira_d");
            }
            case 2 -> { // Fornalhas: solda, fumaça e ferro
                um(cabeca, "oculos", "moicano oculos", "capacete", "oculos_testa", "capacete mascara");
                um(rosto, "mascara", "", "mascara");
                um(tronco, "placa", "placa cachecol", "mochila", "");
                um(ombro, "pneu_d", "ombreira_d ombreira_e", "pneu_d pneu_e", "ombreira_e");
                por("manopla_d");
            }
            case 3 -> { // Lobos: pelo, aço e disciplina
                um(cabeca, "capacete", "capacete oculos", "moicano", "capuz", "oculos_testa");
                um(rosto, "", "mandibula", "");
                um(tronco, "pelego", "pelego placa", "placa capa", "pelego");
                um(ombro, "", "ombreira_d", "manopla_d");
            }
            case 4 -> { // Carniceiros: caveira, chifre e espinho
                um(cabeca, "moicano", "chifres", "mandibula", "", "chifres mandibula", "oculos");
                um(tronco, "colar", "placa colar", "colar capa", "");
                um(ombro, "pneu_d", "pneu_d pneu_e", "ombreira_d", "pneu_e");
                um(resto, "manopla_d", "manopla_e", "");
            }
            case 5 -> { // Andarilhos: o que deu para juntar
                um(cabeca, "capuz", "", "oculos_testa", "chapeu", "capuz oculos", "");
                um(rosto, "", "", "mascara", "");
                um(tronco, "mochila cachecol", "mochila", "cachecol", "cachecol capa");
                um(ombro, "", "", "ombreira_e");
            }
            case 6 -> { // Bandidos: barulho e couro
                um(cabeca, "moicano", "moicano oculos", "mascara", "capacete", "chifres", "moicano mascara");
                um(tronco, "", "placa", "colar", "cachecol");
                um(ombro, "pneu_d", "pneu_e", "pneu_d pneu_e", "ombreira_d");
                um(resto, "manopla_d", "", "manopla_e");
            }
            case 7 -> { // Aliados
                um(cabeca, "oculos_testa", "", "capuz", "chapeu", "oculos_testa", "moicano");
                um(tronco, "mochila cachecol", "placa", "mochila", "cachecol");
                um(ombro, "ombreira_d", "", "ombreira_e", "pneu_d");
            }
            default -> { // Reis
                por("coroa", "capa", "placa", "saiote_d", "saiote_e", "joelheira_d", "joelheira_e");
                switch (pele - Sobrevivente.PELE_DE_REI) {
                    case 0 -> por("ombreira_d", "ombreira_e", "cachecol", "coldre");
                    case 1 -> por("pelego", "colar", "manopla_d", "manopla_e");
                    case 2 -> por("pneu_d", "pneu_e", "oculos", "manopla_d");
                    case 3 -> por("pelego", "ombreira_d");
                    default -> por("chifres", "mandibula", "pneu_d", "pneu_e", "colar", "manopla_d");
                }
            }
        }
        if (pele < Sobrevivente.PELE_DE_REI) {
            um(perna, "joelheira_d", "joelheira_d joelheira_e", "saiote_d saiote_e", "");
            if (f == Fisico.BRUTAMONTES) por("pneu_d", "manopla_d");
        }
        // O rival anda sempre com a mesma cara, mais o que você fez nela.
        int q = s.marcas();
        if (q >= 0) {
            for (String n : NA_CABECA) pecas.get(n).visible = false;
            por("capa", "ombreira_d");
            if ((q & 1) != 0) por("capuz");
            if ((q & 4) != 0) por("oculos");
            if ((q & 8) != 0) por("mandibula");
            if ((q & 32) != 0) por("colar");
            if (q == 0 || q == 2) por("moicano");
        }
        // Crista só nasce em cabeça livre.
        if (careca && pele != 4 && pele != 6) pecas.get("moicano").visible = false;
        boolean semBraco = f == Fisico.SEM_BRACO, bracoDeMetal = f == Fisico.BRACO_DE_METAL, pernaDeMetal = f == Fisico.PERNA_DE_METAL;
        if (f == Fisico.BRUTAMONTES) por("barriga");
        if (semBraco || bracoDeMetal) for (String n : new String[] {"pneu_e", "ombreira_e", "manopla_e"}) pecas.get(n).visible = false;
        if (semBraco) por("coto");
        if (bracoDeMetal) por("braco_de_metal");
        if (pernaDeMetal) {
            por("perna_de_metal");
            pecas.get("joelheira_e").visible = false;
        }
        leftArm.skipDraw = semBraco || bracoDeMetal;
        leftLeg.skipDraw = pernaDeMetal;
        leftSleeve.visible = !leftArm.skipDraw;
        leftPants.visible = !pernaDeMetal;
        // Roupa de verdade cobre as peças do mesmo lugar.
        boolean gorro = !s.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), casaco = !s.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
        if (gorro) for (String n : NA_CABECA) pecas.get(n).visible = false;
        if (casaco) for (String n : NO_TRONCO) pecas.get(n).visible = false;
        hat.visible = !gorro && !ligada("capuz") && !ligada("capacete") && !ligada("chapeu");
        jacket.visible = rightSleeve.visible = !casaco;
        leftSleeve.visible &= !casaco;
        // Membros grossos do brutamontes.
        float grosso = f == Fisico.BRUTAMONTES ? 1.22F : 1;
        for (ModelPart p : List.of(rightArm, leftArm, rightSleeve, leftSleeve)) p.xScale = p.zScale = grosso;
        float cabecaMenor = f == Fisico.BRUTAMONTES ? 0.86F : 1;
        for (ModelPart p : List.of(head, hat)) p.xScale = p.yScale = p.zScale = cabecaMenor;
    }

    private boolean ligada(String n) {
        return pecas.get(n).visible;
    }

    private static final String[] NA_CABECA = {"moicano", "oculos", "oculos_testa", "mascara", "mandibula", "chifres", "galhada", "capacete", "capuz", "chapeu", "coroa"};
    private static final String[] NO_TRONCO = {"cachecol", "placa", "colar", "barriga", "pelego", "pneu_d", "pneu_e", "ombreira_d", "ombreira_e", "manopla_d", "manopla_e"};
    private static final String[] NOMES = {"moicano", "oculos", "oculos_testa", "mascara", "mandibula", "chifres", "galhada", "capacete", "capuz", "chapeu", "coroa",
        "cachecol", "mochila", "placa", "colar", "barriga", "capa", "pelego", "pneu_d", "pneu_e", "ombreira_d", "ombreira_e", "manopla_d", "manopla_e",
        "coto", "braco_de_metal", "perna_de_metal", "joelheira_d", "joelheira_e", "saiote_d", "saiote_e", "coldre"};
}
