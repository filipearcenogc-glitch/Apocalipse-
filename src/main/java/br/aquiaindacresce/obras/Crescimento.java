package br.aquiaindacresce.obras;

import br.aquiaindacresce.geracao.GeradorDaIlha;
import br.aquiaindacresce.mundo.Bloco;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import com.mojang.authlib.GameProfile;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** O reino fundado muda de cara a cada nível. Só ocupa chão vazio: nada que alguém ergueu sai do lugar, e o que for desmontado não volta. */
public final class Crescimento {
    private Crescimento() {}

    private static final int RITMO = 4, PERTO = 6;
    /** Quando procurar lugar de novo, para quem não achou. */
    private static final Map<String, Long> ESPERA = new HashMap<>();

    public static void zerar() {
        ESPERA.clear();
    }

    private static String chave(Reino r) {
        return "r:" + r.id + ":estatua";
    }

    public static void segundo(ServerLevel n, Mundo m) {
        for (Reino r : m.reinos.values()) {
            if (!r.novo() || !r.deJogador() || Terreno.pendente(r) || br.aquiaindacresce.gente.Defesa.sobAtaque(r) || ESPERA.getOrDefault(r.id, 0L) > n.getGameTime()) continue;
            ServerPlayer j = n.getServer().getPlayerList().getPlayer(UUID.fromString(r.dono));
            if (j == null || j.level() != n || j.distanceToSqr(r.x, r.y, r.z) > 60 * 60) continue;
            boolean fez = false, falta = false;
            for (Vila v : Vila.values()) {
                if (v.nivel > r.nivel || (r.vila & v.bit()) != 0) continue;
                falta = true;
                if (erguer(n, m, r, v, j)) {
                    fez = true;
                    break;
                }
            }
            // Uma coisa de cada vez, para dar tempo de ver. Sem lugar, tenta daqui a um minuto.
            if (falta || fez) ESPERA.put(r.id, n.getGameTime() + (fez ? RITMO * 20 : 1200));
        }
    }

    /** Ergue no lugar livre mais perto do trono. Devolve false quando não há lugar. */
    public static boolean erguer(ServerLevel n, Mundo m, Reino r, Vila v, ServerPlayer j) {
        int ate = (r.plano > 0 ? r.plano : 16) - v.lado - 1;
        for (int d = PERTO + v.lado; d <= ate; d++) {
            int voltas = 8 * d, comeco = v.ordinal() * 37 % voltas;
            for (int i = 0; i < voltas; i += 2) {
                int[] q = anel(d, (comeco + i * 5) % voltas);
                int x = r.x + q[0], z = r.z + q[1];
                int y = livre(n, m, r, v, x, z);
                if (y == Integer.MIN_VALUE) continue;
                por(n, r, v, new BlockPos(x, y, z), j);
                r.vila |= v.bit();
                if (v == Vila.ESTATUA) m.vagas.put(chave(r), new BlockPos(x, y, z).asLong());
                if (v == Vila.ESTATUA && m.senhorDaIlha.equals(r.dono)) dourar(n, m, r);
                return true;
            }
        }
        return false;
    }

    private static int[] anel(int d, int i) {
        int l = i / (2 * d), p = i % (2 * d);
        return switch (l) {
            case 0 -> new int[] {-d + p, -d};
            case 1 -> new int[] {d, -d + p};
            case 2 -> new int[] {d - p, d};
            default -> new int[] {-d, d - p};
        };
    }

    /** Altura do chão, se couber com uma volta de folga; senão, MIN_VALUE. */
    private static int livre(ServerLevel n, Mundo m, Reino r, Vila v, int x, int z) {
        int l = v.lado, nada = Integer.MIN_VALUE, dx = Math.abs(x - r.x), dz = Math.abs(z - r.z), anel = Math.max(dx, dz);
        // As duas ruas que levam ao trono, e por onde a muralha passa ou vai passar, ficam livres.
        if (Math.min(dx, dz) <= l + 2) return nada;
        for (int t : new int[] {16, 26, 38, r.plano - 2, r.muralha}) if (t >= 10 && Math.abs(anel - t) <= l + 1) return nada;
        for (Obra o : m.obras) if (o.reino.equals(r.id) && o.projeto != Projeto.MURALHA && Math.max(Math.abs(o.x - x), Math.abs(o.z - z)) < 9 + l) return nada;
        int y = nada;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = -l - 1; i <= l + 1; i++) for (int k = -l - 1; k <= l + 1; k++) {
            if (!n.hasChunk(x + i >> 4, z + k >> 4)) return nada;
            int c = chao(n, p, x + i, r.y, z + k);
            if (c == nada || y != nada && c != y) return nada;
            y = c;
        }
        for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, new AABB(x - l - 1, y, z - l - 1, x + l + 2, y + v.altura + 1, z + l + 2))) if (e instanceof ServerPlayer) return nada;
        return y;
    }

    /** O bloco de chão natural desta coluna com céu por cima. Piso, trilha, lavoura e telhado contam como coisa de alguém. */
    private static int chao(ServerLevel n, BlockPos.MutableBlockPos p, int x, int perto, int z) {
        for (int y = perto + 9; y >= perto - 5; y--) {
            BlockState s = n.getBlockState(p.set(x, y, z));
            if (s.isAir() || mato(s)) continue;
            return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.GRAVEL) || s.is(Blocks.SNOW_BLOCK) || s.is(GeradorDaIlha.estado(Bloco.CINZA).getBlock()) ? y : Integer.MIN_VALUE;
        }
        return Integer.MIN_VALUE;
    }

    private static boolean mato(BlockState s) {
        return s.getFluidState().isEmpty() && (s.canBeReplaced() || s.is(BlockTags.FLOWERS));
    }

    private static void por(ServerLevel n, Reino r, Vila v, BlockPos b, ServerPlayer j) {
        List<Planta.Peca> l = v.blocos();
        // Gente parada no lugar sobe; ninguém fica dentro da parede.
        for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, new AABB(b).inflate(v.lado, v.altura, v.lado))) e.teleportTo(b.getX() + v.lado + 1.5, b.getY() + 1, b.getZ() + v.lado + 1.5);
        for (Planta.Peca q : l) n.setBlock(b.offset(q.x(), q.y(), q.z()), GeradorDaIlha.estado(q.bloco()), 3);
        if (v == Vila.ESTATUA) cabeca(n, r, b, j.getGameProfile());
        if (v == Vila.BANDEIRA_1 || v == Vila.BANDEIRA_2) for (int y = 5; y <= 7; y += 2) n.setBlock(b.offset(0, y == 7 ? 8 : y, y == 7 ? 0 : 1), (y == 7 ? Blocks.RED_BANNER : Blocks.RED_WALL_BANNER).defaultBlockState()
                .trySetValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, net.minecraft.core.Direction.SOUTH), 3);
        n.sendParticles(ParticleTypes.CLOUD, b.getX() + 0.5, b.getY() + 1.5, b.getZ() + 0.5, 20 + 12 * v.lado, v.lado * 0.6 + 0.2, v.altura * 0.25, v.lado * 0.6 + 0.2, 0.02);
        n.playSound(null, b, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.5F, 0.8F);
        String t = switch (v) {
            case BARRACA_1 -> "Gente armou barraca perto do seu trono.";
            case POSTE_1 -> "Acenderam lampiões nas ruas de " + r.nome + ".";
            case OFICINA -> "A chaminé da oficina está soltando fumaça. Dá para ver da estrada.";
            case ESTATUA -> "O povo de " + r.nome + " ergueu uma estátua sua.";
            case BANDEIRA_1 -> "Bandeiras de " + r.nome + " ao vento. A praça está cheia.";
            default -> null;
        };
        if (t != null) j.sendSystemMessage(Component.literal(t).withStyle(ChatFormatting.GREEN));
    }

    private static void cabeca(ServerLevel n, Reino r, BlockPos b, GameProfile quem) {
        BlockPos c = b.above(6);
        // Olha para o trono.
        int giro = Math.floorMod(Math.round((float) Math.toDegrees(Math.atan2(r.z - b.getZ(), r.x - b.getX())) + 90) * 16 / 360, 16);
        n.setBlock(c, Blocks.PLAYER_HEAD.defaultBlockState().setValue(SkullBlock.ROTATION, giro), 3);
        if (n.getBlockEntity(c) instanceof SkullBlockEntity e) e.setOwner(new ResolvableProfile(quem));
    }

    /** A estátua do coroado vira ouro. O que alguém mexeu nela fica como está. */
    public static void dourar(ServerLevel n, Mundo m, Reino r) {
        Long onde = m.vagas.get(chave(r));
        if (onde == null) return;
        BlockPos b = BlockPos.of(onde);
        if (!n.hasChunk(b.getX() >> 4, b.getZ() >> 4)) return;
        Map<BlockPos, Bloco> antes = new HashMap<>();
        for (Planta.Peca q : Vila.ESTATUA.blocos()) antes.put(new BlockPos(q.x(), q.y(), q.z()), q.bloco());
        for (Planta.Peca q : Vila.estatuaDeOuro()) {
            BlockPos d = new BlockPos(q.x(), q.y(), q.z()), p = b.offset(d);
            if (antes.containsKey(d) && n.getBlockState(p).is(GeradorDaIlha.estado(antes.get(d)).getBlock())) n.setBlock(p, q.bloco() == Bloco.OURO_BLOCO ? Blocks.GOLD_BLOCK.defaultBlockState() : GeradorDaIlha.estado(q.bloco()), 3);
        }
    }
}
