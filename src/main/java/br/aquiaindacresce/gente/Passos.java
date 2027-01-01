package br.aquiaindacresce.gente;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** O chão para quem é grande demais para o caminho comum do jogo. */
final class Passos {
    private Passos() {}

    /** Altura do chão firme ali, procurando de um pouco acima até bem abaixo de onde já se está. */
    static double chao(Level n, double x, double y, double z, int sobe, int desce) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int k = (int) Math.floor(y) + sobe; k >= Math.floor(y) - desce; k--) {
            BlockState b = n.getBlockState(p.set(x, k, z));
            if (b.is(BlockTags.LEAVES) || b.is(BlockTags.LOGS)) continue;
            var f = b.getCollisionShape(n, p);
            if (!f.isEmpty()) return k + Math.min(1, f.max(net.minecraft.core.Direction.Axis.Y));
            if (!b.getFluidState().isEmpty()) return k + 0.4;
        }
        return y;
    }
}
