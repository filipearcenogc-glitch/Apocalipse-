package br.aquiaindacresce.gente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.maquinas.Blocos;
import br.aquiaindacresce.maquinas.Muralhas;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Zona;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** Povoa a ilha em volta dos jogadores. Longe deles, tudo vira conta no {@link Mundo}. */
public final class Populacao {
    private Populacao() {}

    /** Guardas fixos fora dos reinos: pontes e cidades do caminho. */
    private record Posto(String reino, Papel papel, int x, int z, int quantos, int raio) {}

    private static final List<Posto> POSTOS = List.of(
            new Posto("A", Papel.COBRADOR, 1910, -685, 4, 7), new Posto("A", Papel.COBRADOR, -30, 1610, 4, 7),
            new Posto("B", Papel.SOLDADO, -1880, -640, 8, 40), new Posto("N", Papel.SOLDADO, 0, -925, 9, 40));

    static void segundo(ServerLevel n, Mundo m) {
        List<ServerPlayer> js = n.players();
        if (js.isEmpty()) return;
        for (Reino r : m.reinos.values()) if (perto(js, r.x, r.z, r.raio + 80)) guarnicao(n, m, r);
        for (Posto p : POSTOS) if (perto(js, p.x, p.z, p.raio + 70)) posto(n, m, p);
        for (ServerPlayer j : js) {
            Pedagio.vigiar(j);
            Jardim.vigiar(j, m);
            if (!j.isSpectator() && n.getRandom().nextInt(5) == 0) selvagens(n, m, j);
        }
    }

    private static boolean perto(List<ServerPlayer> js, double x, double z, double d) {
        for (ServerPlayer j : js) if (Math.hypot(j.getX() - x, j.getZ() - z) < d) return true;
        return false;
    }

    /** Nulo quando não há onde pôr. */
    static Sobrevivente criar(ServerLevel n, int x, int z, Papel p, String reino) {
        BlockPos b = chao(n, x, z);
        return b == null ? null : criarEm(n, b, p, reino);
    }

    static Sobrevivente criarEm(ServerLevel n, BlockPos b, Papel p, String reino) {
        Sobrevivente s = Gentes.SOBREVIVENTE.get().create(n);
        if (s == null) return null;
        s.moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, n.getRandom().nextFloat() * 360, 0);
        s.preparar(p, reino);
        n.addFreshEntity(s);
        return s;
    }

    private static BlockPos chao(ServerLevel n, int x, int z) {
        if (!n.hasChunk(x >> 4, z >> 4)) return null;
        BlockPos b = new BlockPos(x, n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return n.getFluidState(b.below()).isEmpty() && n.getBlockState(b).getCollisionShape(n, b).isEmpty() && n.getBlockState(b.above()).getCollisionShape(n, b.above()).isEmpty() ? b : null;
    }

    private static void guarnicao(ServerLevel n, Mundo m, Reino r) {
        Muralhas.avancar(n, r);
        // Reino fundado por jogador só tem os aliados que ele juntou.
        if (r.novo() && r.deJogador()) return;
        RandomSource a = n.getRandom();
        AABB area = new AABB(r.x - r.raio, r.y - 20, r.z - r.raio, r.x + r.raio, r.y + 40, r.z + r.raio).inflate(24);
        List<Sobrevivente> gente = n.getEntitiesOfClass(Sobrevivente.class, area, s -> s.reino.equals(r.id) && s.papel != Papel.PRISIONEIRO);
        boolean rei = false, loja = false;
        int soldados = 0;
        for (Sobrevivente s : gente) {
            if (s.papel == Papel.REI && r.deJogador()) s.soltar(Papel.ANDARILHO);
            rei |= s.papel == Papel.REI;
            loja |= s.papel == Papel.COMERCIANTE;
            if (s.papel == Papel.SOLDADO) soldados++;
        }
        // Reino nascido de um bando também precisa de um trono para ser tomado.
        BlockPos assento = new BlockPos(r.x, r.y, r.z);
        if (r.novo() && n.isLoaded(assento) && !n.getBlockState(assento).is(Blocos.TRONO.get())) n.setBlock(assento, Blocos.TRONO.get().defaultBlockState(), 3);
        BlockPos sala = new BlockPos(r.x, r.y + 1, r.z - (r.novo() ? -2 : 3));
        if (!rei && !r.deJogador() && n.hasChunk(r.x >> 4, r.z >> 4)) {
            Sobrevivente s = criarEm(n, r.novo() ? n.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sala) : sala, Papel.REI, r.id);
            if (s != null) s.restrictTo(sala, 4);
        }
        if (!loja && !r.novo() && n.hasChunk(r.x >> 4, (r.z + 18) >> 4)) {
            Sobrevivente s = criar(n, r.x + 6, r.z + 16, Papel.COMERCIANTE, r.id);
            if (s != null) s.restrictTo(s.blockPosition(), 2);
        }
        if (soldados < Math.min(13, r.forca)) {
            int x = r.x + a.nextInt(2 * r.raio - 10) - r.raio + 5, z = r.z + a.nextInt(2 * r.raio - 10) - r.raio + 5;
            BlockPos b = chao(n, x, z);
            // Nada de nascer em telhado nem na cara do jogador.
            if (b == null || Math.abs(b.getY() - r.y - 1) > (r.novo() ? 12 : 1) || n.getNearestPlayer(x, b.getY(), z, 14, false) != null) return;
            Sobrevivente s = criarEm(n, b, Papel.SOLDADO, r.id);
            if (s != null) s.restrictTo(soldados < 3 ? sala.offset(a.nextInt(7) - 3, 0, 5) : new BlockPos(r.x, r.y + 1, r.z), soldados < 3 ? 6 : r.raio - 4);
        }
    }

    private static void posto(ServerLevel n, Mundo m, Posto p) {
        Reino r = m.reinos.get(p.reino);
        if (r == null || r.forca < 3 || n.getRandom().nextInt(3) != 0) return;
        AABB area = new AABB(p.x - p.raio, 50, p.z - p.raio, p.x + p.raio, 110, p.z + p.raio).inflate(20);
        if (n.getEntitiesOfClass(Sobrevivente.class, area, s -> s.reino.equals(p.reino) && s.papel == p.papel).size() >= p.quantos) return;
        int e = Math.min(p.raio, p.papel == Papel.COBRADOR ? 5 : p.raio);
        int x = p.x + n.getRandom().nextInt(2 * e + 1) - e, z = p.z + n.getRandom().nextInt(2 * e + 1) - e;
        if (n.getNearestPlayer(x, 72, z, 18, false) != null) return;
        BlockPos b = chao(n, x, z);
        if (b == null || b.getY() > 74) return;
        Sobrevivente s = criarEm(n, b, p.papel, p.reino);
        if (s != null) s.restrictTo(b, p.papel == Papel.COBRADOR ? 5 : 16);
    }

    private static void selvagens(ServerLevel n, Mundo m, ServerPlayer j) {
        if (n.getDifficulty() == Difficulty.PEACEFUL) return;
        RandomSource a = n.getRandom();
        Zona zona = Ilha.zona(j.getX(), j.getZ());
        if (zona == Zona.MAR || m.em(j.getX(), j.getZ()) != null || Jardim.dentro(j.getX(), j.getZ())) return;
        boolean noite = !n.isDay(), fogo = noite && fogueiraPerto(n, j);
        double ang = a.nextDouble() * Math.PI * 2, d = 26 + a.nextInt(24);
        int x = (int) (j.getX() + Math.cos(ang) * d), z = (int) (j.getZ() + Math.sin(ang) * d);
        if (Ilha.costa(x, z) < 8 || m.em(x, z) != null || Jardim.dentro(x, z)) return;
        BlockPos b = chao(n, x, z);
        if (b == null) return;

        int limite = switch (zona) { case A -> 2; case B -> 3; case C, D -> 4; default -> 9; };
        for (Ilha.Sitio s : Ilha.SITIOS) if (s.tipo() == Ilha.Tipo.CIDADE && Math.hypot(j.getX() - s.x(), j.getZ() - s.z()) < s.raio() + 20) limite += 4;
        if (noite) limite = limite * 2 + 1;
        if (fogo) limite += 4;
        AABB volta = j.getBoundingBox().inflate(64, 40, 64);
        if (n.getEntitiesOfClass(Monster.class, volta).size() < limite) {
            int s = a.nextInt(100);
            boolean brabo = zona == Zona.NUCLEO;
            Mob bicho;
            if (s < (brabo ? 14 : zona == Zona.B ? 12 : 3)) bicho = Gentes.JAVALI.get().create(n);
            else if (s < (brabo ? 38 : zona == Zona.A ? 12 : 26)) bicho = Gentes.CAO.get().create(n);
            else bicho = Gentes.INFECTADO.get().create(n);
            if (bicho != null) {
                int grupo = bicho instanceof Bicho c && !c.ehJavali() ? 2 + a.nextInt(2) : 1;
                for (int i = 0; i < grupo; i++) {
                    Mob q = i == 0 ? bicho : Gentes.CAO.get().create(n);
                    if (q == null) continue;
                    q.moveTo(b.getX() + 0.5 + i * 0.6, b.getY(), b.getZ() + 0.5, a.nextFloat() * 360, 0);
                    if (q instanceof Infectado z2) z2.preparar(a.nextInt(100) < (brabo ? 25 : 12) ? 1 : a.nextInt(100) < (brabo ? 20 : 6) ? 2 : 0);
                    n.addFreshEntity(q);
                    if (fogo && a.nextInt(2) == 0) q.setTarget(j);
                }
            }
        }

        // Uma vez a cada vários minutos passa alguém.
        int g = a.nextInt(1000);
        if (n.getEntitiesOfClass(Sobrevivente.class, volta, s -> s.papel.bandido() || s.papel == Papel.ANDARILHO).size() < 4) {
            if (g < (fogo ? 40 : 12)) bando(n, b, Papel.SAQUEADOR, 2 + a.nextInt(3));
            else if (g < (fogo ? 46 : 17) && noite) emboscada(n, j, b);
            else if (g < 75 && zona != Zona.NUCLEO) criarEm(n, b, Papel.ANDARILHO, "");
        }
        // Bicho saudável solto é quase um milagre.
        if (g == 999 && (zona == Zona.A || zona == Zona.B) && n.getEntitiesOfClass(Animal.class, volta).isEmpty()) {
            Mob v = List.of(EntityType.CHICKEN, EntityType.PIG, EntityType.SHEEP, EntityType.COW).get(a.nextInt(4)).create(n);
            if (v != null) {
                v.moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 0, 0);
                v.setPersistenceRequired();
                n.addFreshEntity(v);
            }
        }
    }

    private static void bando(ServerLevel n, BlockPos b, Papel p, int quantos) {
        for (int i = 0; i < quantos; i++) criar(n, b.getX() + n.getRandom().nextInt(7) - 3, b.getZ() + n.getRandom().nextInt(7) - 3, p, "");
    }

    /** Um rádio velho pedindo socorro, e gente escondida em volta. */
    private static void emboscada(ServerLevel n, ServerPlayer j, BlockPos b) {
        n.setBlock(b, Blocos.RADIO.get().defaultBlockState(), 3);
        bando(n, b.offset(9, 0, 6), Papel.COLETOR, 2);
        bando(n, b.offset(-8, 0, 7), Papel.COLETOR, 1 + n.getRandom().nextInt(2));
        j.sendSystemMessage(Component.literal("Voz distante: ").withStyle(ChatFormatting.DARK_GRAY).append(Component.literal("\"Moço... me ajuda... eu tô com frio...\"").withStyle(ChatFormatting.ITALIC)));
    }

    private static boolean fogueiraPerto(ServerLevel n, ServerPlayer j) {
        BlockPos p = j.blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-8, -2, -8), p.offset(8, 3, 8))) {
            BlockState b = n.getBlockState(q);
            if (b.is(BlockTags.CAMPFIRES) && b.getValue(BlockStateProperties.LIT)) return true;
        }
        return false;
    }
}
