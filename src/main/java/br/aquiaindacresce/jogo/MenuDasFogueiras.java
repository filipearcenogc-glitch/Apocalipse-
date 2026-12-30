package br.aquiaindacresce.jogo;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.gente.MenuDeBotoes;
import br.aquiaindacresce.gente.MenuDeBotoes.Botao;
import br.aquiaindacresce.mundo.Ilha;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Para onde o fogo pode levar. Só aparece o nome das fogueiras já encontradas. */
public final class MenuDasFogueiras {
    private MenuDasFogueiras() {}

    public static void abrir(ServerPlayer j, Ilha.Fogueira aqui, BlockPos pos) {
        List<Botao> b = new ArrayList<>();
        int faltam = 0;
        for (Ilha.Fogueira f : Ilha.FOGUEIRAS) {
            if (!Fogueiras.conhece(j, f)) faltam++;
            else if (f != aqui) b.add(botao("Viajar para " + f.nome(), p -> Fogueiras.viajar(p, f), f.zona().nome + ", a " + (int) Math.hypot(f.x() - aqui.x(), f.z() - aqui.z()) + " blocos"));
        }
        b.add(0, botao(aqui.nome(), null, "Você está aqui", "Encontradas: " + (Ilha.FOGUEIRAS.size() - faltam) + " de " + Ilha.FOGUEIRAS.size(), faltam == 0 ? "Você conhece todas" : "Procure as outras pela ilha"));
        b.add(botao("Ficar aqui", MenuDeBotoes::fechar));
        MenuDeBotoes.abrir(j, "Fogueira Mundial", b.size() == 2 ? "Este fogo nunca apaga. Encontre outros iguais e você poderá viajar entre eles." : "Olhe para a chama e pense no lugar. Para onde?", b);
    }
}
