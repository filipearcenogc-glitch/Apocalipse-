package br.aquiaindacresce.obras;

import br.aquiaindacresce.geracao.GeradorDaIlha;
import br.aquiaindacresce.mundo.Bloco;
import br.aquiaindacresce.mundo.Gerador;
import br.aquiaindacresce.mundo.Pedaco;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Predio;
import br.aquiaindacresce.poder.Reino;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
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
        contornos(n, m);
        for (Reino r : m.visiveis()) {
            if (r.novo() && r.deJogador()) ruas(n, r);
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
        int lx = Industria.lx(k), lz = Industria.lz(k);
        int[] v = r.predios.get(k);
        if (v != null) {
            if (!carregado(n, v[1], v[3], lx, lz)) return false;
            Map<BlockPos, Bloco> antes = new HashMap<>();
            for (Planta.Peca p : doRei(r, k, v[0], v[1], v[2], v[3])) if (!p.abrir()) antes.put(new BlockPos(p.x(), p.y(), p.z()), p.bloco());
            List<BlockPos> postos = new ArrayList<>();
            for (Planta.Peca p : doRei(r, k, v[0] + 1, v[1], v[2], v[3])) {
                BlockPos b = new BlockPos(p.x(), p.y(), p.z());
                BlockState e = n.getBlockState(b);
                // O que alguém pôs ou trocou ali fica como está.
                boolean era = antes.containsKey(b) && e.is(GeradorDaIlha.estado(antes.get(b)).getBlock()) && !(n.getBlockEntity(b) instanceof net.minecraft.world.Container c && !c.isEmpty());
                if (p.abrir() ? era : era && antes.get(b) != p.bloco() || e.canBeReplaced() && e.getFluidState().isEmpty()) {
                    n.setBlock(b, GeradorDaIlha.estado(p.bloco()), 2);
                    postos.add(b);
                }
            }
            emendar(n, postos);
            v[0]++;
            pronto(n, v, lx, lz);
            return true;
        }
        // Gado e cava pedem chão aberto: vão para fora dos muros. O resto só vai se não couber dentro.
        boolean campo = k == Predio.FAZENDA || k == Predio.MINA;
        BlockPos b = campo ? campo(n, r, k) : lugar(n, r, k.ordinal() * 67 + 11, lx, lz, Industria.altura(2));
        if (b == null) b = campo ? lugar(n, r, k.ordinal() * 67 + 11, lx, lz, Industria.altura(2)) : campo(n, r, k);
        if (r.novo() && r.deJogador()) {
            Obra o = lote(n, br.aquiaindacresce.poder.Estado.de(n.getServer()), r, k, 0);
            b = o == null ? null : new BlockPos(o.x, o.y, o.z);
        }
        if (b == null) return false;
        // Corta o barranco e as árvores; tudo ali já foi conferido, bloco por bloco, com a ilha como ela nasceu.
        for (int x = b.getX() - lx; x <= b.getX() + lx; x++) for (int z = b.getZ() - lz; z <= b.getZ() + lz; z++)
            for (int y = b.getY() + ALTO; y > b.getY(); y--) if (!n.getBlockState(new BlockPos(x, y, z)).isAir()) n.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        List<BlockPos> postos = new ArrayList<>();
        for (Planta.Peca p : doRei(r, k, 1, b.getX(), b.getY(), b.getZ())) {
            if (p.abrir() && p.y() > b.getY()) continue;
            BlockPos q = new BlockPos(p.x(), p.y(), p.z());
            n.setBlock(q, GeradorDaIlha.estado(p.bloco()), 2);
            if (!p.abrir()) postos.add(q);
        }
        emendar(n, postos);
        v = new int[] {1, b.getX(), b.getY(), b.getZ()};
        pronto(n, v, lx, lz);
        r.predios.put(k, v);
        return true;
    }

    private static void emendar(ServerLevel n, List<BlockPos> l) {
        for (BlockPos b : l) {
            BlockState s = n.getBlockState(b), q = Canteiro.ligado(n, b, s);
            if (q != s) n.setBlock(b, q, 2);
        }
    }

    private static boolean carregado(ServerLevel n, int x, int z, int lx, int lz) {
        for (int a = x - lx - 1 >> 4; a <= x + lx + 1 >> 4; a++) for (int c = z - lz - 1 >> 4; c <= z + lz + 1 >> 4; c++) if (!n.hasChunk(a, c)) return false;
        return true;
    }

    /** A mesma planta, com os materiais da terra dele. */
    private static List<Planta.Peca> doRei(Reino r, Predio k, int tamanho, int x, int y, int z) {
        Obra o = new Obra(r.id, Projeto.de(k), tamanho - 1, 0, x, y, z);
        // Fora dos muros o chão tem altos e baixos: a planta faz a fundação.
        o.plano = Math.max(Math.abs(x - r.x), Math.abs(z - r.z)) < (r.novo() && r.deJogador() ? r.plano : r.raio);
        List<Planta.Peca> p = new ArrayList<>();
        Industria.desenhar(o, k, r.deJogador() && r.novo() ? null : Marco.tema(r.id), p);
        return p;
    }

    /** Até que altura se limpa o lote: as árvores da ilha cabem nisso. */
    private static final int ALTO = 26;
    private static final java.util.Set<Bloco> CHAO = java.util.EnumSet.of(Bloco.GRAMA, Bloco.TERRA, Bloco.PODZOL, Bloco.TERRA_SECA, Bloco.AREIA, Bloco.CASCALHO, Bloco.NEVE, Bloco.CINZA, Bloco.PEDRA, Bloco.MUSGO, Bloco.BASALTO),
            MATO = java.util.EnumSet.of(Bloco.AR, Bloco.CAPIM, Bloco.ARBUSTO_MORTO, Bloco.FLOR, Bloco.FOLHA, Bloco.PINHO, Bloco.TRONCO, Bloco.TRONCO_CARVALHO, Bloco.TRONCO_MORTO);

    /** Um lote em campo aberto, encostado nos muros pelo lado de fora. Nulo quando não há. */
    private static BlockPos campo(ServerLevel n, Reino r, Predio k) {
        int lx = Industria.lx(k), lz = Industria.lz(k), folga = Math.max(lx, lz);
        Map<Long, Pedaco> gerados = new HashMap<>();
        for (int d = r.raio + folga + 5; d <= r.raio + folga + 45; d += 4) for (int i = 0; i < 48; i++) {
            double a = (i * 7 + k.ordinal() * 13 + r.id.charAt(0)) % 48 * Math.PI / 24;
            int x = r.x + (int) Math.round(Math.cos(a) * d), z = r.z + (int) Math.round(Math.sin(a) * d);
            int y = virgem(n, r, x, z, lx, lz, k == Predio.MINA ? Industria.FUNDO : 0, gerados);
            if (y != Integer.MIN_VALUE) return new BlockPos(x, y, z);
        }
        return null;
    }

    /** Altura do piso, se o lote inteiro ainda está como a ilha nasceu: chão natural, sem água, rua nem coisa de alguém. */
    private static int virgem(ServerLevel n, Reino r, int cx, int cz, int lx, int lz, int fundo, Map<Long, Pedaco> gerados) {
        int nada = Integer.MIN_VALUE, baixo = Integer.MAX_VALUE, alto = nada;
        if (!carregado(n, cx, cz, lx, lz) || ocupado(r, cx, cz, lx, lz)) return nada;
        for (int[] q : new int[][] {{-lx, -lz}, {lx, -lz}, {-lx, lz}, {lx, lz}, {0, 0}}) {
            int y = br.aquiaindacresce.mundo.Ilha.altura(cx + q[0], cz + q[1]);
            baixo = Math.min(baixo, y);
            alto = Math.max(alto, y);
        }
        if (alto - baixo > 4) return nada;
        for (int x = cx - lx; x <= cx + lx; x++) for (int z = cz - lz; z <= cz + lz; z++) {
            int y = br.aquiaindacresce.mundo.Ilha.altura(x, z);
            baixo = Math.min(baixo, y);
            alto = Math.max(alto, y);
        }
        if (alto - baixo > 4) return nada;
        int piso = (alto + baixo + 1) / 2;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cx - lx; x <= cx + lx; x++) for (int z = cz - lz; z <= cz + lz; z++) {
            int a = x >> 4, c = z >> 4, y = br.aquiaindacresce.mundo.Ilha.altura(x, z);
            Pedaco g = gerados.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(a, c), q -> Gerador.gerar(a, c));
            for (int h = Math.min(y, piso - fundo - 1); h <= piso + ALTO; h++) {
                Bloco b = g.ler(x, h, z);
                BlockState e = n.getBlockState(p.set(x, h, z));
                if (h == y ? !CHAO.contains(b) : h > y && !MATO.contains(b)) return nada;
                if (h < y && !Canteiro.natural(GeradorDaIlha.estado(b))) return nada;
                // Árvore derrubada e mato que nasceu não contam como obra de ninguém.
                if (!e.is(GeradorDaIlha.estado(b).getBlock()) && !(h > y && (e.isAir() || mato(e))) && !(h == y && e.is(BlockTags.DIRT))) return nada;
            }
        }
        for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, new AABB(cx - lx - 1, piso - 4, cz - lz - 1, cx + lx + 2, piso + ALTO, cz + lz + 2)))
            if (e instanceof net.minecraft.world.entity.player.Player || e instanceof br.aquiaindacresce.guerra.Maquina) return nada;
        return piso;
    }

    /** Já tem prédio neste pedaço? */
    private static boolean ocupado(Reino r, int x, int z, int lx, int lz) {
        for (var e : r.predios.entrySet())
            if (Math.abs(x - e.getValue()[1]) < lx + Industria.lx(e.getKey()) + 3 && Math.abs(z - e.getValue()[3]) < lz + Industria.lz(e.getKey()) + 3) return true;
        return false;
    }

    private static void pronto(ServerLevel n, int[] v, int lx, int lz) {
        AABB a = new AABB(v[1] - lx, v[2] - Industria.FUNDO, v[3] - lz, v[1] + lx + 1, v[2] + 20, v[3] + lz + 1);
        // Gente e bicho de fora não ficam dentro da parede; o gado continua no cercado.
        for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, a, e -> e.isInWall() || v[0] == 1)) e.teleportTo(v[1] + 0.5, v[2] + 1, v[3] + lz + 2.5);
        n.sendParticles(ParticleTypes.CLOUD, v[1] + 0.5, v[2] + 3, v[3] + 0.5, 160, lx * 0.6, 2, lz * 0.6, 0.02);
        n.playSound(null, new BlockPos(v[1], v[2], v[3]), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.5F, 0.7F);
    }

    private static void pronto(ServerLevel n, BlockPos b, int lado, int altura) {
        for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, new AABB(b).inflate(lado, altura, lado))) e.teleportTo(b.getX() + lado + 1.5, b.getY() + 1, b.getZ() + lado + 1.5);
        n.sendParticles(ParticleTypes.CLOUD, b.getX() + 0.5, b.getY() + 2, b.getZ() + 0.5, 50, lado * 0.6, altura * 0.25, lado * 0.6, 0.02);
        n.playSound(null, b, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1, 0.7F);
    }

    /** Ergue um marco num lugar aberto dentro dos muros. Devolve false quando não há. */
    public static boolean erguer(ServerLevel n, Reino r, Marco k) {
        BlockPos b = lugar(n, r, k.ordinal() * 53, k.lado, k.lado, k.altura);
        if (b == null) return false;
        for (Planta.Peca p : k.blocos(Marco.tema(r.id))) n.setBlock(b.offset(p.x(), p.y(), p.z()), GeradorDaIlha.estado(p.bloco()), 3);
        pronto(n, b, k.lado, k.altura);
        r.vila |= k.bit();
        return true;
    }

    private static BlockPos lugar(ServerLevel n, Reino r, int sorte, int lx, int lz, int altura) {
        Map<Long, Pedaco> gerados = new HashMap<>();
        for (int d = 9 + Math.min(lx, lz); d <= r.raio * 0.8 - Math.min(lx, lz); d++) {
            int voltas = 8 * d, comeco = (sorte + r.id.charAt(0) * 17) % voltas;
            for (int i = 0; i < voltas; i++) {
                int[] q = anel(d, (comeco + i * 5) % voltas);
                if (aberto(n, r, lx, lz, altura, q[0], q[1], gerados)) return new BlockPos(r.x + q[0], piso(r), r.z + q[1]);
            }
        }
        return null;
    }

    /** Nos cinco grandes o trono fica afundado no chão; nas vilas, em cima dele. */
    private static int piso(Reino r) {
        return r.novo() ? r.y - 1 : r.y;
    }

    /** Chão do próprio reino, a céu aberto, sem nada de ninguém e fora do caminho de quem trabalha ali. */
    private static boolean aberto(ServerLevel n, Reino r, int lx, int lz, int altura, int dx, int dz, Map<Long, Pedaco> gerados) {
        int chao = piso(r);
        if (Math.abs(dx) <= lx + 3 || Math.abs(dz) <= lz + 3) return false;
        if (ocupado(r, r.x + dx, r.z + dz, lx, lz)) return false;
        // Mercadores, carro de guarda, soldados e canhões.
        if (dz > 11 - lz && dz < 21 + lz && dx > -9 - lx && dx < 11 + lx || Math.abs(dx + 9) < lx + 5 && Math.abs(dz - 18) < lz + 5) return false;
        for (int[] p : br.aquiaindacresce.gente.Populacao.postos(r)) if (Math.abs(p[0] - dx) < lx + 2 && Math.abs(p[1] - dz) < lz + 2) return false;
        double longe = Math.min(r.raio * 0.42, 24);
        int canhoes = Math.max(4, r.defesas);
        for (int i = 0; i < canhoes; i++) {
            double a = Math.PI / 4 + i * Math.PI * 2 / canhoes;
            if (Math.abs(Math.cos(a) * longe - dx) < lx + 3 && Math.abs(Math.sin(a) * longe - dz) < lz + 3) return false;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = -lx - 1; i <= lx + 1; i++) for (int j = -lz - 1; j <= lz + 1; j++) {
            int x = r.x + dx + i, z = r.z + dz + j;
            if (!n.hasChunk(x >> 4, z >> 4)) return false;
            int y = n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            while (y > chao && mato(n.getBlockState(p.set(x, y, z)))) y--;
            if (y != chao || !n.getBlockState(p.set(x, y, z)).isFaceSturdy(n, p, net.minecraft.core.Direction.UP)) return false;
        }
        for (int i = -lx - 1; i <= lx + 1; i++) for (int j = -lz - 1; j <= lz + 1; j++) {
            int x = r.x + dx + i, z = r.z + dz + j;
            Pedaco g = gerados.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(x >> 4, z >> 4), c -> Gerador.gerar(x >> 4, z >> 4));
            if (!n.getBlockState(p.set(x, chao, z)).is(GeradorDaIlha.estado(g.ler(x, chao, z)).getBlock())) return false;
        }
        for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, new AABB(r.x + dx - lx - 1, r.y, r.z + dz - lz - 1, r.x + dx + lx + 2, r.y + altura + 1, r.z + dz + lz + 2)))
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

    /** Um lote livre para o prédio, o mais perto possível do trono. Nulo quando não há. */
    public static Obra lote(ServerLevel n, Mundo m, Reino r, Predio k, int nivel) {
        int lx = Industria.lx(k), lz = Industria.lz(k), muro = br.aquiaindacresce.guerra.Brechas.tamanho(n, r);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // Encostado nos eixos primeiro: os lotes ficam juntos e sobra lugar para os próximos.
        List<int[]> pontos = new ArrayList<>();
        for (int x = lx - r.plano; x <= r.plano - lx; x++) for (int z = lz - r.plano; z <= r.plano - lz; z++) pontos.add(new int[] {x, z});
        pontos.sort(java.util.Comparator.comparingInt(q -> Math.abs(q[0]) + Math.abs(q[1])));
        for (int[] q : pontos) {
            int dx = Math.abs(q[0]), dz = Math.abs(q[1]);
            // Longe das duas ruas do trono, sem atravessar a muralha nem encostar na borda.
            if (dx <= lx + 2 || dz <= lz + 2) continue;
            if (muro > 0 && Math.max(dx + lx, dz + lz) > muro - 3 && Math.max(dx - lx, dz - lz) < muro + 3) continue;
            Obra o = new Obra(r.id, Projeto.de(k), nivel, 0, r.x + q[0], r.y - 1, r.z + q[1]);
            o.plano = true;
            if (ocupado(r, o.x, o.z, lx, lz) || m.obras.stream().anyMatch(x -> x.reino.equals(r.id) && x.projeto != Projeto.MURALHA && o.encosta(x.x, x.z, x.lx() + 1, x.lz() + 1))) continue;
            if (vazio(n, r, p, o, lx, lz)) return o;
        }
        // Não coube na área plana: um campo por perto, do lado de fora.
        Map<Long, Pedaco> gerados = new HashMap<>();
        for (int d = r.plano + (r.plano > 0 ? Terreno.BORDA : 8) + Math.min(lx, lz) + 1; d <= r.raio + Industria.ALEM; d += 2) for (int i = 0; i < 8 * d; i += 3) {
            int[] q = anel(d, i);
            int x = r.x + q[0], z = r.z + q[1];
            if (Terreno.recusa(r, x, z, br.aquiaindacresce.mundo.Ilha.altura(x, z), lx, lz) != null || Math.abs(q[0]) <= lx + 4 && Math.abs(q[1]) <= lz + 4) continue;
            if (muro > 0 && Math.max(Math.abs(q[0]) - lx, Math.abs(q[1]) - lz) < muro + 3) continue;
            int y = virgem(n, r, x, z, lx, lz, k == Predio.MINA ? Industria.FUNDO : 0, gerados);
            if (y == Integer.MIN_VALUE) continue;
            Obra o = new Obra(r.id, Projeto.de(k), nivel, 0, x, y, z);
            if (m.obras.stream().noneMatch(w -> w.reino.equals(r.id) && w.projeto != Projeto.MURALHA && o.encosta(w.x, w.z, w.lx(), w.lz()))) return o;
        }
        return null;
    }

    private static boolean vazio(ServerLevel n, Reino r, BlockPos.MutableBlockPos p, Obra o, int lx, int lz) {
        for (int i = -lx; i <= lx; i++) for (int j = -lz; j <= lz; j++)
            if (!n.hasChunk(o.x + i >> 4, o.z + j >> 4) || chao(n, p, o.x + i, r.y, o.z + j) != r.y - 1) return false;
        return true;
    }

    // ---------------------------------------------------------------- ruas e contornos

    /** Longe dos bits de {@link Vila} e de {@link Marco}. */
    public static int rua(Predio k) {
        return 1 << 24 + k.ordinal();
    }

    /** Cada prédio pronto ganha uma rua com lampiões até a rua do trono. Só troca grama e terra a céu aberto. */
    private static void ruas(ServerLevel n, Reino r) {
        for (var e : r.predios.entrySet()) {
            int[] v = e.getValue();
            if ((r.vila & rua(e.getKey())) != 0) continue;
            if (!n.hasChunk(v[1] >> 4, v[3] >> 4) || !n.hasChunk(r.x >> 4, r.z >> 4)) continue;
            r.vila |= rua(e.getKey());
            if (v[2] != r.y - 1) continue;
            int z = v[3] + Industria.lz(e.getKey()) + 2, lado = Integer.signum(r.x - v[1]);
            for (int a = -1; a <= 1; a++) calcar(n, r, v[1] + a, z - 1);
            for (int x = v[1] - lado; x != r.x + lado * 2; x += lado) {
                for (int a = 0; a <= 2; a++) calcar(n, r, x, z + a);
                if (Math.floorMod(x - r.x, 9) == 5) lampiao(n, r, x, z + 3);
            }
            int passo = Integer.signum(r.z - z);
            for (int q = z; passo != 0 && Math.abs(q - r.z) > 2; q += passo) {
                for (int a = -1; a <= 1; a++) calcar(n, r, r.x + a, q);
                if (Math.floorMod(q - r.z, 9) == 5) lampiao(n, r, r.x + 3, q);
            }
            return;
        }
    }

    private static boolean deLote(Reino r, int x, int z) {
        for (var e : r.predios.entrySet()) if (Industria.contem(e.getKey(), e.getValue(), x, z, 0)) return true;
        return false;
    }

    private static void calcar(ServerLevel n, Reino r, int x, int z) {
        if (!n.hasChunk(x >> 4, z >> 4) || deLote(r, x, z)) return;
        BlockPos b = new BlockPos(x, r.y - 1, z);
        BlockState s = n.getBlockState(b), cima = n.getBlockState(b.above());
        if (!s.is(BlockTags.DIRT) || !cima.isAir() && !mato(cima) || !n.canSeeSky(b.above())) return;
        n.setBlock(b, (br.aquiaindacresce.mundo.Ruido.acaso(x, z, 81) < 0.1 ? Blocks.GRAVEL : Blocks.DIRT_PATH).defaultBlockState(), 3);
        if (!cima.isAir()) n.removeBlock(b.above(), false);
    }

    private static void lampiao(ServerLevel n, Reino r, int x, int z) {
        BlockPos b = new BlockPos(x, r.y, z);
        if (!n.hasChunk(x >> 4, z >> 4) || deLote(r, x, z) || !n.getBlockState(b.below()).is(BlockTags.DIRT)) return;
        for (int y = 0; y < 4; y++) if (!n.getBlockState(b.above(y)).isAir() && !mato(n.getBlockState(b.above(y)))) return;
        for (int y = 0; y < 3; y++) n.setBlock(b.above(y), Blocks.SPRUCE_FENCE.defaultBlockState(), 3);
        n.setBlock(b.above(3), Blocks.LANTERN.defaultBlockState(), 3);
    }

    private record Mostra(Obra obra, long ate) {}

    private static final Map<String, Mostra> MOSTRAS = new HashMap<>();

    /** Risca o lote no chão por uns segundos, antes de decidir. */
    public static void mostrar(ServerLevel n, Obra o) {
        MOSTRAS.put(o.reino, new Mostra(o, n.getGameTime() + 400));
    }

    private static void contornos(ServerLevel n, Mundo m) {
        MOSTRAS.values().removeIf(x -> x.ate < n.getGameTime());
        for (Mostra x : MOSTRAS.values()) contorno(n, x.obra, ParticleTypes.END_ROD);
        for (Obra o : m.obras) if (o.projeto.predio != null) contorno(n, o, ParticleTypes.HAPPY_VILLAGER);
    }

    private static void contorno(ServerLevel n, Obra o, net.minecraft.core.particles.SimpleParticleType t) {
        if (n.getNearestPlayer(o.x, o.y, o.z, 48, false) == null) return;
        int lx = o.lx(), lz = o.lz();
        for (int i = -lx; i <= lx; i += 2) for (int l : new int[] {-lz, lz}) if (l < 0 || Math.abs(i) > 1) ponto(n, o.x + i, o.y, o.z + l, t);
        for (int i = -lz; i <= lz; i += 2) for (int l : new int[] {-lx, lx}) ponto(n, o.x + l, o.y, o.z + i, t);
    }

    private static void ponto(ServerLevel n, int x, int y, int z, net.minecraft.core.particles.SimpleParticleType t) {
        if (n.hasChunk(x >> 4, z >> 4)) n.sendParticles(t, x + 0.5, Math.max(y + 1, n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)) + 0.3, z + 0.5, 1, 0, 0.1, 0, 0);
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
        for (Obra o : m.obras) if (o.reino.equals(r.id) && o.projeto != Projeto.MURALHA && Math.abs(o.x - x) < o.lx() + 3 + l && Math.abs(o.z - z) < o.lz() + 3 + l) return nada;
        if (ocupado(r, x, z, l, l)) return nada;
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
