package br.aquiaindacresce.maquinas;

import static br.aquiaindacresce.AquiAindaCresce.BLOCOS;
import static br.aquiaindacresce.AquiAindaCresce.ITENS;

import br.aquiaindacresce.AquiAindaCresce;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Blocos {
    private Blocos() {}

    public static final DeferredRegister<BlockEntityType<?>> ENTIDADES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AquiAindaCresce.ID);

    public static final DeferredBlock<MaquinaBlock> GERADOR = maquina("gerador", Tipo.GERADOR, 7);
    public static final DeferredBlock<MaquinaBlock> SOLAR = maquina("painel_solar", Tipo.SOLAR, 0);
    public static final DeferredBlock<MaquinaBlock> FABRICA = maquina("fabrica_de_municao", Tipo.FABRICA, 5);
    public static final DeferredBlock<MaquinaBlock> HOLOFOTE = maquina("holofote", Tipo.HOLOFOTE, 15);
    public static final DeferredBlock<MaquinaBlock> CERCA = maquina("cerca_eletrica", Tipo.CERCA, 3);
    public static final DeferredBlock<MaquinaBlock> TORRETA = maquina("torreta", Tipo.TORRETA, 4);
    public static final DeferredBlock<Block> CABO = bloco("cabo", Block::new, metal(1));
    public static final DeferredBlock<Block> BONECO = bloco("boneco_de_treino", Block::new, BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.WOOL));
    public static final DeferredBlock<BarricadaBlock> BARRICADA = bloco("barricada", BarricadaBlock::new, metal(4).noOcclusion());
    public static final DeferredBlock<ArmadilhaBlock> ARMADILHA = bloco("armadilha_de_vergalhao", ArmadilhaBlock::new, metal(4).noOcclusion());
    public static final DeferredBlock<TronoBlock> TRONO = bloco("trono", TronoBlock::new, BlockBehaviour.Properties.of().strength(6, 1200).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<br.aquiaindacresce.guerra.EstandarteBlock> ESTANDARTE = bloco("estandarte_de_cerco", br.aquiaindacresce.guerra.EstandarteBlock::new, BlockBehaviour.Properties.of().strength(2, 1200).sound(SoundType.WOOD).noOcclusion());
    /** O portão dos reinos: fecha à noite e quando há guerra. Só explosivo, aríete ou kit de sabotagem passam por ele. */
    public static final DeferredBlock<br.aquiaindacresce.guerra.PortaoBlock> PORTAO = BLOCOS.register("portao_do_reino",
            () -> new br.aquiaindacresce.guerra.PortaoBlock(BlockBehaviour.Properties.of().strength(-1, 3600000).sound(SoundType.METAL).noLootTable()));
    public static final DeferredBlock<RadioBlock> RADIO = bloco("radio_velho", RadioBlock::new, BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.METAL).noOcclusion());

    public static final Supplier<BlockEntityType<MaquinaBE>> MAQUINA = ENTIDADES.register("maquina",
            () -> BlockEntityType.Builder.of(MaquinaBE::new, GERADOR.get(), SOLAR.get(), FABRICA.get(), HOLOFOTE.get(), CERCA.get(), TORRETA.get()).build(null));

    public static void carregar() {}

    private static BlockBehaviour.Properties metal(float d) {
        return BlockBehaviour.Properties.of().strength(d, 8).sound(SoundType.METAL);
    }

    private static DeferredBlock<MaquinaBlock> maquina(String nome, Tipo t, int luz) {
        return bloco(nome, p -> new MaquinaBlock(t, p), metal(3).noOcclusion().lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? luz : 0));
    }

    private static <B extends Block> DeferredBlock<B> bloco(String nome, Function<BlockBehaviour.Properties, B> f, BlockBehaviour.Properties p) {
        DeferredBlock<B> b = BLOCOS.register(nome, () -> f.apply(p));
        ITENS.registerSimpleBlockItem(b);
        return b;
    }
}
