package br.aquiaindacresce.geracao;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.mundo.Bloco;
import br.aquiaindacresce.mundo.Gerador;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Pedaco;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

/** Leva para o Minecraft o que {@link Gerador} desenha. A seed do mundo é ignorada: a ilha é sempre a mesma. */
public final class GeradorDaIlha extends ChunkGenerator {
    public static final MapCodec<GeradorDaIlha> CODEC = RecordCodecBuilder.mapCodec(i -> i
            .group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.getBiomeSource()))
            .apply(i, i.stable(GeradorDaIlha::new)));

    private static BlockState[] estados;

    public GeradorDaIlha(BiomeSource biomas) {
        super(biomas);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    private static synchronized BlockState[] estados() {
        if (estados == null) {
            Bloco[] todos = Bloco.values();
            BlockState[] e = new BlockState[todos.length];
            for (Bloco b : todos) e[b.ordinal()] = ler(b.id);
            estados = e;
        }
        return estados;
    }

    public static BlockState estado(Bloco b) {
        return estados()[b.ordinal()];
    }

    /** Lê "mod:bloco" ou "mod:bloco[propriedade=valor]". */
    private static BlockState ler(String texto) {
        int c = texto.indexOf('[');
        ResourceLocation id = ResourceLocation.parse(c < 0 ? texto : texto.substring(0, c));
        if (!BuiltInRegistries.BLOCK.containsKey(id)) throw new IllegalStateException("Bloco inexistente no mapa da ilha: " + id);
        Block bloco = BuiltInRegistries.BLOCK.get(id);
        BlockState estado = bloco.defaultBlockState();
        if (c >= 0) for (String par : texto.substring(c + 1, texto.length() - 1).split(",")) {
            String[] kv = par.split("=");
            Property<?> p = bloco.getStateDefinition().getProperty(kv[0]);
            if (p != null) estado = com(estado, p, kv[1]);
        }
        return estado;
    }

    private static <T extends Comparable<T>> BlockState com(BlockState estado, Property<T> p, String valor) {
        return p.getValue(valor).map(v -> estado.setValue(p, v)).orElse(estado);
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState acaso, StructureManager estruturas, ChunkAccess chunk) {
        Pedaco p = Gerador.gerar(chunk.getPos().x, chunk.getPos().z);
        BlockState[] est = estados();
        Heightmap fundo = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap topo = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int lx = 0; lx < 16; lx++)
            for (int lz = 0; lz < 16; lz++) {
                int x = p.x0 + lx, z = p.z0 + lz, max = p.topo(x, z);
                for (int y = Pedaco.MIN_Y; y <= max; y++) {
                    Bloco b = p.ler(x, y, z);
                    if (b == Bloco.AR) continue;
                    BlockState e = est[b.ordinal()];
                    chunk.setBlockState(pos.set(x, y, z), e, false);
                    fundo.update(lx, y, lz, e);
                    topo.update(lx, y, lz, e);
                    // Cama, caveira e fogueira só aparecem se o jogo souber que têm entidade de bloco.
                    if (e.hasBlockEntity() && b != Bloco.BARRIL) {
                        CompoundTag nbt = new CompoundTag();
                        nbt.putString("id", "DUMMY");
                        nbt.putInt("x", x);
                        nbt.putInt("y", y);
                        nbt.putInt("z", z);
                        chunk.setBlockEntityNbt(nbt);
                    }
                }
            }
        for (Pedaco.Bau b : p.baus) {
            if (p.ler(b.x(), b.y(), b.z()) != Bloco.BARRIL) continue;
            CompoundTag nbt = new CompoundTag();
            nbt.putString("id", "minecraft:barrel");
            nbt.putInt("x", b.x());
            nbt.putInt("y", b.y());
            nbt.putInt("z", b.z());
            nbt.putString("LootTable", AquiAindaCresce.ID + ":chests/" + b.saque());
            nbt.putLong("LootTableSeed", 0L);
            chunk.setBlockEntityNbt(nbt);
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types tipo, LevelHeightAccessor nivel, RandomState acaso) {
        int h = Ilha.altura(x, z);
        return (tipo == Heightmap.Types.OCEAN_FLOOR || tipo == Heightmap.Types.OCEAN_FLOOR_WG ? h : Math.max(h, Ilha.NIVEL_MAR)) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor nivel, RandomState acaso) {
        int h = Ilha.altura(x, z), topo = Math.max(h, Ilha.NIVEL_MAR);
        BlockState[] c = new BlockState[topo - Pedaco.MIN_Y + 1];
        for (int i = 0; i < c.length; i++) c[i] = (i + Pedaco.MIN_Y <= h ? Blocks.STONE : Blocks.WATER).defaultBlockState();
        return new NoiseColumn(Pedaco.MIN_Y, c);
    }

    @Override
    public int getGenDepth() {
        return Pedaco.ALTURA;
    }

    @Override
    public int getSeaLevel() {
        return Ilha.NIVEL_MAR;
    }

    @Override
    public int getMinY() {
        return Pedaco.MIN_Y;
    }

    @Override
    public void applyCarvers(WorldGenRegion regiao, long seed, RandomState acaso, BiomeManager biomas, StructureManager estruturas,
            ChunkAccess chunk, GenerationStep.Carving etapa) {}

    @Override
    public void buildSurface(WorldGenRegion regiao, StructureManager estruturas, RandomState acaso, ChunkAccess chunk) {}

    @Override
    public void spawnOriginalMobs(WorldGenRegion regiao) {}

    @Override
    public void addDebugScreenInfo(List<String> linhas, RandomState acaso, BlockPos pos) {
        linhas.add("Ilha: " + Ilha.zona(pos.getX(), pos.getZ()).nome + ", costa a " + (int) Ilha.costa(pos.getX(), pos.getZ()) + " blocos");
    }
}
