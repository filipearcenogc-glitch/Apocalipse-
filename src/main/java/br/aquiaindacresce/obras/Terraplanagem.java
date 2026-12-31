package br.aquiaindacresce.obras;

import br.aquiaindacresce.geracao.GeradorDaIlha;
import br.aquiaindacresce.mundo.Bloco;
import br.aquiaindacresce.mundo.Gerador;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Pedaco;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** Limpa e aplaina, aos poucos e do trono para fora, a área que o {@link Terreno} permitiu. */
public final class Terraplanagem {
    private Terraplanagem() {}

    /** Colunas por tique: a área inteira leva uns doze segundos. */
    private static final int RITMO = 40, FOLGA = 2, SOBRA = 4;
    /** Avisar vizinho faria água correr e areia cair no meio do serviço. */
    private static final int QUIETO = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static final class Servico {
        final Map<Long, Pedaco> gerados = new HashMap<>();
        /** Coluna em que alguém construiu. */
        final Map<Long, Boolean> tocadas = new HashMap<>();
    }

    private static final Map<Reino, Servico> SERVICOS = new WeakHashMap<>();

    /** Mede a área e começa. Devolve o que dizer ao fundador. */
    public static String marcar(Reino r) {
        int chao = r.y - 1, natural = Ilha.altura(r.x, r.z);
        if (Math.abs(chao - natural) > 12 || chao <= Ilha.NIVEL_MAR) return "O trono está longe do chão, então o terreno ficou como estava.";
        Terreno.Limite l = Terreno.limite(r.x, r.z);
        if (l.raio() < 12) return "O terreno ficou como estava: perto demais de " + l.motivo() + ". Para ter uma área plana, funde mais longe.";
        r.plano = l.raio();
        r.limpos = 0;
        SERVICOS.remove(r);
        int lado = 2 * r.plano + 1;
        return "Uma área de " + lado + " x " + lado + " blocos em volta do trono está sendo limpa e aplainada."
                + (l.motivo().isEmpty() ? "" : " Não dá para ir além por causa de: " + l.motivo() + ".") + " O que você já construiu não é tocado.";
    }

    public static void tique(ServerLevel n, Mundo m) {
        for (Reino r : m.reinos.values()) if (Terreno.pendente(r)) avancar(n, r, RITMO);
    }

    /** Para quando chega numa parte do mundo que não está carregada, e continua daí quando alguém voltar. */
    static void avancar(ServerLevel n, Reino r, int quantas) {
        Servico s = SERVICOS.computeIfAbsent(r, k -> new Servico());
        int total = Terreno.colunas(r), feitas = 0;
        while (feitas < quantas && r.limpos < total) {
            int[] c = Terreno.coluna(r, r.limpos);
            if (!carregado(n, c[0], c[1])) break;
            coluna(n, r, s, c[0], c[1]);
            r.limpos++;
            feitas++;
        }
        if (feitas == 0) return;
        ServerPlayer j = r.dono.isEmpty() ? null : n.getServer().getPlayerList().getPlayer(UUID.fromString(r.dono));
        if (r.limpos >= total) {
            sobras(n, r, s);
            SERVICOS.remove(r);
            if (j != null) j.sendSystemMessage(Component.literal("Terreno pronto. Pode construir.").withStyle(ChatFormatting.GREEN));
        } else if (n.getGameTime() % 10 == 0) {
            if (j != null) j.displayClientMessage(Component.literal("Aplainando o terreno: " + 100 * r.limpos / total + "%").withStyle(ChatFormatting.YELLOW), true);
            // Quem estava num morro desce sem se machucar.
            int d = r.plano + Terreno.BORDA;
            for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, new AABB(r.x - d, r.y - 20, r.z - d, r.x + d + 1, r.y + 60, r.z + d + 1)))
                e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
        }
    }

    private static boolean carregado(ServerLevel n, int x, int z) {
        return n.hasChunk(x - SOBRA >> 4, z - SOBRA >> 4) && n.hasChunk(x + SOBRA >> 4, z - SOBRA >> 4) && n.hasChunk(x - SOBRA >> 4, z + SOBRA >> 4) && n.hasChunk(x + SOBRA >> 4, z + SOBRA >> 4);
    }

    private static long chave(int x, int z) {
        return (long) x << 32 ^ z & 0xFFFFFFFFL;
    }

    private static Bloco gerado(Servico s, int x, int y, int z) {
        return s.gerados.computeIfAbsent(chave(x >> 4, z >> 4), k -> Gerador.gerar(x >> 4, z >> 4)).ler(x, y, z);
    }

    private static int anel(Reino r, int x, int z) {
        return Math.max(Math.abs(x - r.x), Math.abs(z - r.z));
    }

    private static int topo(ServerLevel n, int x, int z) {
        return n.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
    }

    // ---------------------------------------------------------------- o que é de alguém

    /** Alguém construiu aqui ou bem ao lado: o chão em volta de uma casa também fica como estava. */
    private static boolean protegida(ServerLevel n, Reino r, Servico s, int x, int z) {
        int d = anel(r, x, z);
        for (int dx = -FOLGA; dx <= FOLGA; dx++) for (int dz = -FOLGA; dz <= FOLGA; dz++) {
            // Coluna que já passou tem blocos novos nossos: vale o que se viu nela antes.
            if (anel(r, x + dx, z + dz) < d ? s.tocadas.getOrDefault(chave(x + dx, z + dz), false) : tocada(n, r, s, x + dx, z + dz)) return true;
        }
        return false;
    }

    private static boolean tocada(ServerLevel n, Reino r, Servico s, int x, int z) {
        return s.tocadas.computeIfAbsent(chave(x, z), k -> {
            BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
            for (int y = topo(n, x, z), fim = Math.min(r.y - 1, Ilha.altura(x, z)) - 3; y >= fim; y--) {
                if (x == r.x && z == r.z && y == r.y) continue;
                BlockState e = n.getBlockState(b.set(x, y, z));
                if (e.isAir() || !e.getFluidState().isEmpty() && e.getCollisionShape(n, b).isEmpty()) continue;
                if (original(s, x, y, z).is(e.getBlock())) continue;
                if (e.hasBlockEntity() || !e.getCollisionShape(n, b).isEmpty() && !solto(e)) return true;
            }
            return false;
        });
    }

    private static BlockState original(Servico s, int x, int y, int z) {
        return GeradorDaIlha.estado(gerado(s, x, y, z));
    }

    /** Terra, areia e pedra solta não contam como construção. */
    private static boolean solto(BlockState e) {
        return e.is(BlockTags.DIRT) || e.is(BlockTags.SAND) || e.is(BlockTags.BASE_STONE_OVERWORLD) || e.is(BlockTags.LEAVES) || e.is(BlockTags.SNOW) || e.is(Blocks.GRAVEL);
    }

    // ---------------------------------------------------------------- o serviço

    private static void coluna(ServerLevel n, Reino r, Servico s, int x, int z) {
        if (protegida(n, r, s, x, z)) return;
        int natural = Ilha.altura(x, z), chao = Terreno.altura(r, x, z);
        boolean rampa = anel(r, x, z) > r.plano, trono = x == r.x && z == r.z;
        BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
        if (!trono) for (int y = topo(n, x, z); y > chao; y--) {
            BlockState e = n.getBlockState(b.set(x, y, z));
            if (e.isAir() || rampa && arvoreDeFora(r, s, x, y, z)) continue;
            // Caixa e barril que já eram da ilha entregam o que têm dentro.
            if (e.hasBlockEntity()) n.destroyBlock(b, true);
            n.setBlock(b, Blocks.AIR.defaultBlockState(), QUIETO);
        }
        Bloco pele = gerado(s, x, natural, z), carne = gerado(s, x, natural - 2, z);
        if (!piso(pele)) pele = carne;
        for (int y = chao, firmes = 0; y > n.getMinBuildHeight() + 5 && (y > chao - 4 || firmes < 3 && y > Math.min(chao, natural) - 7); y--) {
            BlockState e = n.getBlockState(b.set(x, y, z));
            boolean vazio = e.canBeReplaced() || !e.getFluidState().isEmpty() || e.is(BlockTags.LEAVES) || e.is(BlockTags.LOGS) || e.getCollisionShape(n, b).isEmpty();
            firmes = vazio ? 0 : firmes + 1;
            Bloco quero = y == chao ? pele : y > chao - 4 ? carne : Bloco.PEDRA;
            // Terra que já estava no lugar certo fica como está.
            if (vazio || y > natural || y == chao && natural != chao || y > chao - 4 && natural > chao && !solto(e)) n.setBlock(b, GeradorDaIlha.estado(quero), QUIETO);
        }
        for (Entity e : n.getEntities((Entity) null, new AABB(x, Math.min(chao, natural) - 2, z, x + 1, chao + 1, z + 1), k -> !k.isSpectator())) if (e.getY() < chao + 1 && e.getY() > chao - 14) e.teleportTo(e.getX(), chao + 1.0, e.getZ());
    }

    /** Escombro e madeira caída não servem de chão. */
    private static boolean piso(Bloco b) {
        BlockState e = GeradorDaIlha.estado(b);
        return e.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO) && !e.is(BlockTags.LOGS) && !e.is(BlockTags.LEAVES) && !e.is(BlockTags.PLANKS) && !e.hasBlockEntity();
    }

    private static boolean verde(Bloco b) {
        BlockState e = GeradorDaIlha.estado(b);
        return e.is(BlockTags.LEAVES) || e.is(BlockTags.LOGS);
    }

    /** Folha ou galho de uma árvore plantada fora da área: ela fica inteira. */
    private static boolean arvoreDeFora(Reino r, Servico s, int x, int y, int z) {
        if (!verde(gerado(s, x, y, z))) return false;
        for (int dx = -SOBRA; dx <= SOBRA; dx++) for (int dz = -SOBRA; dz <= SOBRA; dz++) {
            if (anel(r, x + dx, z + dz) <= r.plano + Terreno.BORDA) continue;
            int pe = Ilha.altura(x + dx, z + dz) + 1;
            if (GeradorDaIlha.estado(gerado(s, x + dx, pe, z + dz)).is(BlockTags.LOGS)) return true;
        }
        return false;
    }

    /** Folha que ficou no ar do lado de fora porque a árvore dela foi embora. */
    private static void sobras(ServerLevel n, Reino r, Servico s) {
        int d = r.plano + Terreno.BORDA;
        BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
        for (int x = r.x - d - SOBRA; x <= r.x + d + SOBRA; x++) for (int z = r.z - d - SOBRA; z <= r.z + d + SOBRA; z++) {
            if (anel(r, x, z) <= d || !n.hasChunk(x >> 4, z >> 4)) continue;
            for (int y = topo(n, x, z), chao = Ilha.altura(x, z); y > chao; y--) {
                BlockState e = n.getBlockState(b.set(x, y, z));
                if ((e.is(BlockTags.LEAVES) || e.is(BlockTags.LOGS)) && verde(gerado(s, x, y, z)) && !arvoreDeFora(r, s, x, y, z)) n.setBlock(b, Blocks.AIR.defaultBlockState(), QUIETO);
            }
        }
    }
}
