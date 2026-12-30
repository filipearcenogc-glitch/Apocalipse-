package br.aquiaindacresce.geracao;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Zona;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** Cada zona da ilha tem o seu bioma, com céu, neblina e clima próprios. */
public final class BiomasDaIlha extends BiomeSource {
    public static final MapCodec<BiomasDaIlha> CODEC = RecordCodecBuilder.mapCodec(i -> i
            .group(RegistryOps.retrieveGetter(Registries.BIOME))
            .apply(i, i.stable(BiomasDaIlha::new)));

    private final Map<Zona, Holder<Biome>> biomas = new EnumMap<>(Zona.class);
    private final Holder<Biome> jardim;

    public BiomasDaIlha(HolderGetter<Biome> registro) {
        for (Zona z : Zona.values()) biomas.put(z, registro.getOrThrow(ResourceKey.create(Registries.BIOME, AquiAindaCresce.id(z.bioma))));
        jardim = registro.getOrThrow(ResourceKey.create(Registries.BIOME, AquiAindaCresce.id("jardim")));
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(biomas.values().stream(), Stream.of(jardim)).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        // As coordenadas chegam em quartos de chunk (4 blocos).
        int bx = x * 4 + 2, bz = z * 4 + 2;
        // O último lugar vivo tem grama e folha verdes, mesmo dentro do Núcleo.
        if (Math.hypot(bx - Ilha.JARDIM_X, bz - Ilha.JARDIM_Z) < Ilha.JARDIM_RAIO + 4) return jardim;
        return biomas.get(Ilha.zona(bx, bz));
    }
}
