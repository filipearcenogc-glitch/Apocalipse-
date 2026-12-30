package br.aquiaindacresce.maquinas;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Percorre cabos e máquinas encostadas. A rede só funciona se as fontes derem conta de tudo que está ligado nela. */
public final class Energia {
    private Energia() {}

    private static final int LIMITE = 600;

    public record Rede(int fornece, int gasta) {
        public boolean basta() {
            return fornece > 0 && fornece >= gasta;
        }
    }

    public static Rede medir(ServerLevel n, BlockPos inicio) {
        int fornece = 0, gasta = 0;
        ArrayDeque<BlockPos> fila = new ArrayDeque<>();
        Set<BlockPos> visto = new HashSet<>();
        fila.add(inicio);
        visto.add(inicio);
        while (!fila.isEmpty() && visto.size() < LIMITE) {
            BlockPos p = fila.poll();
            BlockState s = n.getBlockState(p);
            if (s.getBlock() instanceof MaquinaBlock m) {
                gasta += m.tipo.gasto;
                if (m.tipo.fonte() && s.getValue(BlockStateProperties.LIT)) fornece += m.tipo == Tipo.GERADOR ? 8 : 2;
            } else if (!s.is(Blocos.CABO.get())) continue;
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (n.isLoaded(q) && visto.add(q)) fila.add(q);
            }
        }
        return new Rede(fornece, gasta);
    }
}
