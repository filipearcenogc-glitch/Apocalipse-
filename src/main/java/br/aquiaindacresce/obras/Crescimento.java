package br.aquiaindacresce.obras;

import br.aquiaindacresce.geracao.GeradorDaIlha;
import br.aquiaindacresce.mundo.Bloco;
import br.aquiaindacresce.mundo.Gerador;
import br.aquiaindacresce.mundo.Pedaco;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Predio;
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
        for (Reino r : m.visiveis()) {
            if (!r.novo() || !r.deJogador()) {
                dosReis(n, m, r);
                continue;
            }
            if (Terreno.pendente(r) || br.aquiaindacresce.gente.Defesa.sobAtaque(r) || ESPERA.getOrDefault(r.id, 0L) > n.getGameTime()) continue;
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

    // ---------------------------------------------------------------- os reinos da ilha

    private static void dosReis(ServerLevel n, Mundo m, Reino r) {
        if (ESPERA.getOrDefault(r.id, 0L) > n.getGameTime()) return;
        double d = Double.MAX_VALUE;
        for (ServerPlayer j : n.players()) d = Math.min(d, Math.hypot(j.getX() - r.x, j.getZ() - r.z));
        if (d > r.raio + 70 || br.aquiaindacresce.gente.Vigilancia.alarmado(n, r)) return;
        for (Predio k : Predio.values()) {
            int tem = r.predios.containsKey(k) ? r.predios.get(k)[0] : 0;
            // Trono de jogador: quem manda crescer é ele.
            if (r.deJogador() || tem >= k.alvo(r)) continue;
            boolean fez = erguer(n, r, k);
            ESPERA.put(r.id, n.getGameTime() + (fez ? d > r.raio ? 15 : RITMO * 20 : 1200));
            if (fez) return;
        }
        for (Marco k : Marco.values()) {
            if (!k.merece(r) || (r.vila & k.bit()) != 0) continue;
            boolean fez = erguer(n, r, k);
            // De longe ninguém vê a obra: quando a pessoa chega, está pronta. De perto, uma coisa de cada vez.
            ESPERA.put(r.id, n.getGameTime() + (fez ? d > r.raio ? 15 : RITMO * 20 : 1200));
            if (!fez) continue;
            if (d < r.raio) for (ServerPlayer j : n.players()) if (Math.hypot(j.getX() - r.x, j.getZ() - r.z) < r.raio)
                j.displayClientMessage(Component.literal(r.nome + " está maior").withStyle(ChatFormatting.GOLD), true);
            return;
        }
    }

    /** Ergue o prédio, ou aumenta o que já existe. Devolve false quando não há lugar. */
    public static boolean erguer(ServerLevel n, Reino r, Predio k) {
        int[] v = r.predios.get(k);
        if (v != null) {
            if (!n.hasChunk(v[1] - 5 >> 4, v[3] - 5 >> 4) || !n.hasChunk(v[1] + 5 >> 4, v[3] + 5 >> 4)) return false;
            Map<BlockPos, Bloco> antes = new HashMap<>();
            for (Planta.Peca p : doRei(r, k, v[0], v[1], v[2], v[3])) antes.put(new BlockPos(p.x(), p.y(), p.z()), p.bloco());
            for (Planta.Peca p : doRei(r, k, v[0] + 1, v[1], v[2], v[3])) {
                BlockPos b = new BlockPos(p.x(), p.y(), p.z());
                BlockState e = n.getBlockState(b);
                // O que alguém pôs ou trocou ali fica como está.
                if (e.canBeReplaced() || antes.containsKey(b) && e.is(GeradorDaIlha.estado(antes.get(b)).getBlock())) n.setBlock(b, GeradorDaIlha.estado(p.bloco()), 2);
            }
            v[0]++;
            pronto(n, new BlockPos(v[1], v[2], v[3]), Industria.LADO, 8);
            return true;
        }
        BlockPos b = lugar(n, r, k.ordinal() * 67 + 11, Industria.LADO, Industria.altura(2));
        if (b == null) return false;
        for (Planta.Peca p : doRei(r, k, 1, b.getX(), b.getY(), b.getZ())) n.setBlock(new BlockPos(p.x(), p.y(), p.z()), GeradorDaIlha.estado(p.bloco()), 2);
        pronto(n, b, Industria.LADO, 8);
        r.predios.put(k, new int[] {1, b.getX(), b.getY(), b.getZ()});
        return true;
    }

    /** A mesma planta, com os materiais da terra dele. */
    private static List<Planta.Peca> doRei(Reino r, Predio k, int tamanho, int x, int y, int z) {
        Obra o = new Obra(r.id, Projeto.de(k), tamanho - 1, 0, x, y, z);
        o.plano = true;
        Marco.Tema t = Marco.tema(r.id);
        return Planta.desenhar(o).stream().filter(p -> !p.abrir()).map(p -> new Planta.Peca(p.x(), p.y(), p.z(), switch (p.bloco()) {
            case TRONCO, SUCATA -> t.parede();
            case CHAPA, TABUA -> t.detalhe();
            case LA_VERMELHA -> t.pano();
            case TOCHA -> t.luz();
            default -> p.bloco();
        }, false)).toList();
    }

    private static void pronto(ServerLevel n, BlockPos b, int lado, int altura) {
        for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, new AABB(b).inflate(lado, altura, lado))) e.teleportTo(b.getX() + lado + 1.5, b.getY() + 1, b.getZ() + lado + 1.5);
        n.sendParticles(ParticleTypes.CLOUD, b.getX() + 0.5, b.getY() + 2, b.getZ() + 0.5, 50, lado * 0.6, altura * 0.25, lado * 0.6, 0.02);
        n.playSound(null, b, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1, 0.7F);
    }

    /** Ergue um marco num lugar aberto dentro dos muros. Devolve false quando não há. */
    public static boolean erguer(ServerLevel n, Reino r, Marco k) {
        BlockPos b = lugar(n, r, k.ordinal() * 53, k.lado, k.altura);
        if (b == null) return false;
        for (Planta.Peca p : k.blocos(Marco.tema(r.id))) n.setBlock(b.offset(p.x(), p.y(), p.z()), GeradorDaIlha.estado(p.bloco()), 3);
        pronto(n, b, k.lado, k.altura);
        r.vila |= k.bit();
        return true;
    }

    private static BlockPos lugar(ServerLevel n, Reino r, int sorte, int lado, int altura) {
        Map<Long, Pedaco> gerados = new HashMap<>();
        for (int d = 9 + lado; d <= r.raio * 0.8 - lado; d++) {
            int voltas = 8 * d, comeco = (sorte + r.id.charAt(0) * 17) % voltas;
            for (int i = 0; i < voltas; i++) {
                int[] q = anel(d, (comeco + i * 5) % voltas);
                if (aberto(n, r, lado, altura, q[0], q[1], gerados)) return new BlockPos(r.x + q[0], piso(r), r.z + q[1]);
            }
        }
        return null;
    }

    /** Nos cinco grandes o trono fica afundado no chão; nas vilas, em cima dele. */
    private static int piso(Reino r) {
        return r.novo() ? r.y - 1 : r.y;
    }

    /** Chão do próprio reino, a céu aberto, sem nada de ninguém e fora do caminho de quem trabalha ali. */
    private static boolean aberto(ServerLevel n, Reino r, int l, int altura, int dx, int dz, Map<Long, Pedaco> gerados) {
        int chao = piso(r);
        if (Math.min(Math.abs(dx), Math.abs(dz)) <= l + 3) return false;
        // Mercadores, carro de guarda, soldados e canhões.
        if (dz > 11 - l && dz < 21 + l && dx > -9 - l && dx < 11 + l || Math.max(Math.abs(dx + 9), Math.abs(dz - 18)) < l + 5) return false;
        for (int[] p : br.aquiaindacresce.gente.Populacao.postos(r)) if (Math.max(Math.abs(p[0] - dx), Math.abs(p[1] - dz)) < l + 2) return false;
        double longe = Math.min(r.raio * 0.42, 24);
        int canhoes = Math.max(4, r.defesas);
        for (int i = 0; i < canhoes; i++) {
            double a = Math.PI / 4 + i * Math.PI * 2 / canhoes;
            if (Math.max(Math.abs(Math.cos(a) * longe - dx), Math.abs(Math.sin(a) * longe - dz)) < l + 3) return false;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = -l - 1; i <= l + 1; i++) for (int j = -l - 1; j <= l + 1; j++) {
            int x = r.x + dx + i, z = r.z + dz + j;
            if (!n.hasChunk(x >> 4, z >> 4)) return false;
            int y = n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            while (y > chao && mato(n.getBlockState(p.set(x, y, z)))) y--;
            if (y != chao || !n.getBlockState(p.set(x, y, z)).isFaceSturdy(n, p, net.minecraft.core.Direction.UP)) return false;
        }
        for (int i = -l - 1; i <= l + 1; i++) for (int j = -l - 1; j <= l + 1; j++) {
            int x = r.x + dx + i, z = r.z + dz + j;
            Pedaco g = gerados.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(x >> 4, z >> 4), c -> Gerador.gerar(x >> 4, z >> 4));
            if (!n.getBlockState(p.set(x, chao, z)).is(GeradorDaIlha.estado(g.ler(x, chao, z)).getBlock())) return false;
        }
        for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, new AABB(r.x + dx - l - 1, r.y, r.z + dz - l - 1, r.x + dx + l + 2, r.y + altura + 1, r.z + dz + l + 2)))
            if (e instanceof net.minecraft.world.entity.player.Player || e instanceof br.aquiaindacresce.guerra.Maquina) return false;
        return true;
    }

    // ---------------------------------------------------------------- os reinos fundados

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
