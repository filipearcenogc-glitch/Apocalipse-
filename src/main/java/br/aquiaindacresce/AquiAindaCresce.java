package br.aquiaindacresce;

import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.corpo.Corpo;
import br.aquiaindacresce.corpo.EstadoDoCorpo;
import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.geracao.GeradorDaIlha;
import br.aquiaindacresce.geracao.BiomasDaIlha;
import br.aquiaindacresce.gente.Diversos;
import br.aquiaindacresce.gente.Gentes;
import br.aquiaindacresce.gente.MenuDeBotoes;
import br.aquiaindacresce.jogo.FogueiraMundialBlock;
import br.aquiaindacresce.maquinas.Blocos;
import br.aquiaindacresce.rede.AbrirConversa;
import br.aquiaindacresce.rede.Escolha;
import br.aquiaindacresce.rede.EstadoDoMapa;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(AquiAindaCresce.ID)
public final class AquiAindaCresce {
    public static final String ID = "aqui_ainda_cresce";

    public static final DeferredRegister.Blocks BLOCOS = DeferredRegister.createBlocks(ID);
    public static final DeferredRegister.Items ITENS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<CreativeModeTab> ABAS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GERADORES = DeferredRegister.create(Registries.CHUNK_GENERATOR, ID);
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> FONTES_DE_BIOMA = DeferredRegister.create(Registries.BIOME_SOURCE, ID);

    public static final DeferredBlock<Block> CINZA = bloco("cinza", BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.SAND));
    public static final DeferredBlock<Block> ASFALTO = bloco("asfalto_rachado", pedra(1.8F));
    public static final DeferredBlock<Block> CONCRETO = bloco("concreto_rachado", pedra(1.8F));
    public static final DeferredBlock<Block> SUCATA = bloco("sucata", metal(3.0F));
    public static final DeferredBlock<Block> CHAPA = bloco("chapa_enferrujada", metal(4.0F));
    public static final DeferredBlock<Block> RESIDUO = bloco("residuo_radioativo",
            BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.SLIME_BLOCK).lightLevel(s -> 12));
    public static final DeferredBlock<FogueiraMundialBlock> FOGUEIRA = BLOCOS.register("fogueira_mundial",
            () -> new FogueiraMundialBlock(BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F)
                    .sound(SoundType.WOOD).lightLevel(s -> 15).noOcclusion().noLootTable()));

    public static final DeferredItem<Item> RETALHO = ITENS.registerSimpleItem("retalho_de_sucata");

    static {
        ITENS.registerSimpleBlockItem(FOGUEIRA);
        GERADORES.register("ilha", () -> GeradorDaIlha.CODEC);
        FONTES_DE_BIOMA.register("ilha", () -> BiomasDaIlha.CODEC);
        ABAS.register("principal", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.aqui_ainda_cresce"))
                .icon(() -> new ItemStack(FOGUEIRA.get()))
                .displayItems((p, saida) -> ITENS.getEntries().forEach(i -> saida.accept(i.get())))
                .build());
    }

    public AquiAindaCresce(IEventBus bus) {
        BLOCOS.register(bus);
        ITENS.register(bus);
        ABAS.register(bus);
        GERADORES.register(bus);
        FONTES_DE_BIOMA.register(bus);
        Itens.carregar();
        Itens.MATERIAIS.register(bus);
        Corpo.DADOS.register(bus);
        Armas.carregar();
        Armas.COMPONENTES.register(bus);
        Diversos.carregar();
        Blocos.carregar();
        br.aquiaindacresce.guerra.Guerra.carregar();
        br.aquiaindacresce.guerra.Guerra.SONS.register(bus);
        Blocos.ENTIDADES.register(bus);
        Gentes.TIPOS.register(bus);
        bus.addListener(Gentes::atributos);
        bus.addListener(AquiAindaCresce::rede);
    }

    /** Preenchido pelo cliente, para o servidor não conhecer telas. */
    public static java.util.function.Consumer<AbrirConversa> mostrarConversa = c -> {};

    private static void rede(RegisterPayloadHandlersEvent e) {
        e.registrar("5").playToClient(br.aquiaindacresce.rede.Neblina.TIPO, br.aquiaindacresce.rede.Neblina.CODEC, (dados, contexto) -> br.aquiaindacresce.rede.Neblina.atual = dados.densa())
                .playToClient(EstadoDoCorpo.TIPO, EstadoDoCorpo.CODEC, (dados, contexto) -> EstadoDoCorpo.atual = dados)
                .playToClient(EstadoDoMapa.TIPO, EstadoDoMapa.CODEC, (dados, contexto) -> EstadoDoMapa.atual = dados)
                .playToClient(AbrirConversa.TIPO, AbrirConversa.CODEC, (dados, contexto) -> mostrarConversa.accept(dados))
                .playToServer(Escolha.TIPO, Escolha.CODEC, (dados, contexto) -> MenuDeBotoes.escolheu((net.minecraft.server.level.ServerPlayer) contexto.player(), dados))
                .playToServer(br.aquiaindacresce.rede.Gatilho.TIPO, br.aquiaindacresce.rede.Gatilho.CODEC, (dados, contexto) -> dados.puxar((net.minecraft.server.level.ServerPlayer) contexto.player()));
    }

    public static ResourceLocation id(String caminho) {
        return ResourceLocation.fromNamespaceAndPath(ID, caminho);
    }

    private static BlockBehaviour.Properties pedra(float dureza) {
        return BlockBehaviour.Properties.of().strength(dureza, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties metal(float dureza) {
        return BlockBehaviour.Properties.of().strength(dureza, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static DeferredBlock<Block> bloco(String nome, BlockBehaviour.Properties p) {
        DeferredBlock<Block> b = BLOCOS.registerSimpleBlock(nome, p);
        ITENS.registerSimpleBlockItem(b);
        return b;
    }
}
