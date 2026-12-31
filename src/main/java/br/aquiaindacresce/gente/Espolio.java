package br.aquiaindacresce.gente;

import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.guerra.Projeto;
import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.poder.Cargo;
import br.aquiaindacresce.poder.Carreira;
import br.aquiaindacresce.poder.Encomenda;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Oficina;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** O que um trabalho perigoso rende além das fichas. Fora da oficina do reino, é daqui que sai material de guerra. */
final class Espolio {
    private Espolio() {}

    /** Entrega e devolve o que a pessoa diz. Vazio quando o trabalho não dá direito a nada. */
    static String entregar(ServerPlayer j, Missoes.Missao q) {
        if (q.tipo() == Missoes.Tipo.ENTREGAR) return "";
        Mundo m = Estado.de(j.server);
        Carreira c = q.rei().isEmpty() ? null : m.carreira(j.getStringUUID());
        Cargo cargo = c == null ? null : c.cargo;
        int nivel = Oficina.espolio(cargo);
        boolean covil = q.tipo() == Missoes.Tipo.LIMPAR;
        var a = j.getRandom();
        List<ItemStack> l = new ArrayList<>();
        // Munição, sempre. Derrubar um covil rende o dobro de buscar uma encomenda.
        int k = a.nextInt(Math.min(3, nivel)), vezes = covil ? 2 : 1;
        l.add(new ItemStack(switch (k) { case 0 -> Armas.LEVE.get(); case 1 -> Armas.CARTUCHO.get(); default -> Armas.PESADA.get(); }, (k == 0 ? 8 + a.nextInt(5) : 5 + a.nextInt(3)) * vezes));
        if (covil) {
            Encomenda e = a.nextInt(2) == 0 ? falta(m, j) : null;
            l.add(e != null ? new ItemStack(Projeto.de(e)) : peca(a.nextInt(nivel) + 1, a));
        }
        StringBuilder s = new StringBuilder();
        for (ItemStack i : l) {
            s.append(s.isEmpty() ? " Leva isto: " : " e ").append(i.getCount() > 1 ? i.getCount() + " x " : "").append(i.getHoverName().getString().toLowerCase());
            Bolso.dar(j, i.getItem(), i.getCount());
        }
        return s.append(".").toString();
    }

    /** Um projeto que ele ainda não estudou, ou nulo. */
    private static Encomenda falta(Mundo m, ServerPlayer j) {
        List<Encomenda> v = new ArrayList<>(List.of(Encomenda.values()));
        v.removeAll(m.feitos(j.getStringUUID()).projetos);
        return v.isEmpty() ? null : v.get(j.getRandom().nextInt(v.size()));
    }

    private static ItemStack peca(int nivel, net.minecraft.util.RandomSource a) {
        return switch (nivel) {
            case 1 -> um(a, new ItemStack(Armas.GRANADA.get(), 2), new ItemStack(Armas.GANCHO.get()), new ItemStack(Armas.SABOTAGEM.get()), new ItemStack(Armas.METRALHADORA.get()));
            case 2 -> um(a, new ItemStack(Armas.CARGA.get()), new ItemStack(Armas.ESPINGARDA.get()), new ItemStack(Itens.CONJUNTOS.stream().filter(x -> x.id().equals("cacador")).findFirst().orElseThrow().pecas().get(a.nextInt(4)).get()));
            case 3 -> um(a, new ItemStack(Armas.CARABINA.get()), new ItemStack(Armas.FUZIL.get()), new ItemStack(Armas.PERFURANTE.get()));
            default -> um(a, new ItemStack(Armas.PRECISAO.get()), new ItemStack(Armas.FOGUETE.get(), 3), new ItemStack(Armas.TERMICA.get()));
        };
    }

    private static ItemStack um(net.minecraft.util.RandomSource a, ItemStack... l) {
        return l[a.nextInt(l.length)];
    }
}
