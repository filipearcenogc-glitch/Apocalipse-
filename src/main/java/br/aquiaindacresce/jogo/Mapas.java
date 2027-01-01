package br.aquiaindacresce.jogo;

import br.aquiaindacresce.gente.Missoes;
import br.aquiaindacresce.gente.Populacao;
import br.aquiaindacresce.gente.Socorro;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Lugares;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import br.aquiaindacresce.rede.EstadoDoMapa;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

/** O que cada jogador já descobriu, e o envio disso para o mapa dele. */
public final class Mapas {
    private Mapas() {}

    private static final String LUGARES = "Lugares";
    private static final Map<UUID, EstadoDoMapa> ENVIADO = new HashMap<>();

    public static boolean conhece(ServerPlayer j, Lugares.Lugar l) {
        return Arrays.stream(Fogueiras.dados(j).getIntArray(LUGARES)).anyMatch(i -> i == l.id());
    }

    /** Devolve true se era novidade. */
    public static boolean conhecer(ServerPlayer j, Lugares.Lugar l) {
        if (conhece(j, l)) return false;
        int[] v = Fogueiras.dados(j).getIntArray(LUGARES), w = Arrays.copyOf(v, v.length + 1);
        w[v.length] = l.id();
        Fogueiras.dados(j).putIntArray(LUGARES, w);
        return true;
    }

    /** Marca no mapa os desconhecidos mais próximos. Devolve os nomes. */
    public static List<Lugares.Lugar> revelar(ServerPlayer j, double alcance, int quantos) {
        List<Lugares.Lugar> l = new ArrayList<>(Lugares.aoRedor(j.getX(), j.getZ(), alcance));
        l.removeIf(x -> conhece(j, x));
        l.sort(Comparator.comparingDouble(x -> Math.hypot(x.x() - j.getX(), x.z() - j.getZ())));
        l = l.subList(0, Math.min(quantos, l.size()));
        l.forEach(x -> conhecer(j, x));
        return l;
    }

    public static void segundo(ServerPlayer j, Mundo m) {
        Lugares.Lugar l = Lugares.em(j.getX(), j.getZ());
        if (l != null && !j.isSpectator() && conhecer(j, l)) {
            j.displayClientMessage(Component.literal(l.nome()).withStyle(ChatFormatting.GOLD).append(Component.literal("  marcado no mapa (M)").withStyle(ChatFormatting.GRAY)), true);
            j.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 0.9F);
        }
        // Explorar é entrar, não passar ao largo.
        if (l != null && l.tipo().ruina() && !j.isSpectator() && Math.hypot(j.getX() - l.x(), j.getZ() - l.z()) < l.tipo().raio * 0.6 && m.feitos(j.getStringUUID()).ruinas.add(l.id())) {
            int n = m.feitos(j.getStringUUID()).ruinas.size();
            if (n <= 20) j.sendSystemMessage(Component.literal("Ruína explorada: " + l.nome() + " (" + n + ")").withStyle(ChatFormatting.DARK_GREEN));
        }
        EstadoDoMapa e = montar(j, m);
        if (!e.equals(ENVIADO.put(j.getUUID(), e))) PacketDistributor.sendToPlayer(j, e);
    }

    private static EstadoDoMapa montar(ServerPlayer j, Mundo m) {
        String id = j.getStringUUID();
        List<EstadoDoMapa.Reino> reinos = new ArrayList<>();
        for (Reino r : m.visiveis())
            reinos.add(new EstadoDoMapa.Reino(r.nome, r.rei, r.x, r.z, r.dono.equals(id) ? 2 : m.daCasa(id, r.id) ? 1 : m.hostil(r.id, id) ? -1 : 0));
        List<Integer> apagados = new ArrayList<>();
        m.vagas.forEach((k, v) -> {
            if (!k.startsWith("l:") || !k.endsWith(":0")) return;
            Lugares.Lugar l = Lugares.TODOS.get(Integer.parseInt(k.split(":")[1]));
            if (l.tipo().bandido() && Populacao.limpo(j.serverLevel(), m, l)) apagados.add(l.id());
        });
        List<EstadoDoMapa.Ponto> pontos = new ArrayList<>();
        Missoes.pontos(j, pontos);
        Socorro.pontos(j, pontos);
        br.aquiaindacresce.gente.Exercito.pontos(j, m, pontos);
        br.aquiaindacresce.gente.Frente.pontos(j, m, pontos);
        br.aquiaindacresce.gente.ServoLeal.pontos(j, m, pontos);
        br.aquiaindacresce.gente.Caravanas.pontos(j, m, pontos);
        br.aquiaindacresce.gente.Rastro.pontos(m, pontos);
        return new EstadoDoMapa(Arrays.stream(Fogueiras.dados(j).getIntArray(LUGARES)).boxed().toList(), Ilha.FOGUEIRAS.stream().filter(f -> Fogueiras.conhece(j, f)).map(Ilha.Fogueira::id).toList(),
                apagados, reinos, pontos);
    }

    public static void esquecer(ServerPlayer j) {
        ENVIADO.remove(j.getUUID());
    }
}
