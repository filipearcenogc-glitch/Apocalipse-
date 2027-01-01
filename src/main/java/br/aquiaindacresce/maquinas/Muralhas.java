package br.aquiaindacresce.maquinas;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.poder.Reino;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Quando um reino enriquece, a muralha é refeita diante dos olhos de quem estiver perto, um pedaço por segundo. */
public final class Muralhas {
    private Muralhas() {}

    private static final int COLUNAS = 60;
    private static final Map<String, Integer> OBRA = new HashMap<>();

    public static void avancar(ServerLevel n, Reino r) {
        if (r.novo() || r.muralhaPronta >= r.muralha) return;
        int lado = 2 * r.raio + 7, i = OBRA.getOrDefault(r.id, 0), feitas = 0;
        for (; i < lado * lado && feitas < COLUNAS; i++) {
            int dx = i % lado - r.raio - 3, dz = i / lado - r.raio - 3;
            // As muralhas são redondas ou tortas: só o anel de fora entra na obra.
            double longe = Math.hypot(dx, dz);
            if (longe < r.raio * 0.7 || longe > r.raio * 1.2 + 3) continue;
            int x = r.x + dx, z = r.z + dz;
            // Prédio de produção tem os materiais dele.
            if (r.predios.entrySet().stream().anyMatch(e -> br.aquiaindacresce.obras.Industria.contem(e.getKey(), e.getValue(), x, z, 0))) continue;
            if (!n.hasChunk(x >> 4, z >> 4)) break;
            feitas++;
            for (int y = r.y - 2; y <= r.y + 22; y++) {
                BlockPos p = new BlockPos(x, y, z);
                BlockState b = n.getBlockState(p);
                boolean velho = b.is(Blocks.SPRUCE_LOG) || r.muralha == 2 && b.is(AquiAindaCresce.SUCATA.get());
                if (velho) n.setBlock(p, novo(r, x, y, z).defaultBlockState(), 2);
            }
        }
        if (i >= lado * lado) {
            OBRA.remove(r.id);
            r.muralhaPronta = r.muralha;
        } else OBRA.put(r.id, i);
    }

    private static Block novo(Reino r, int x, int y, int z) {
        if (r.muralha == 1) return Math.floorMod(x * 7 + y * 13 + z * 5, 5) < 3 ? AquiAindaCresce.SUCATA.get() : AquiAindaCresce.CHAPA.get();
        return Math.floorMod(x + z, 9) == 0 ? Blocks.IRON_BLOCK : AquiAindaCresce.CHAPA.get();
    }
}
