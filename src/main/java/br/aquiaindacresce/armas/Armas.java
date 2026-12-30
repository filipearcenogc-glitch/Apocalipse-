package br.aquiaindacresce.armas;

import static br.aquiaindacresce.AquiAindaCresce.ITENS;

import br.aquiaindacresce.AquiAindaCresce;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Armas {
    private Armas() {}

    public static final DeferredRegister<DataComponentType<?>> COMPONENTES = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, AquiAindaCresce.ID);
    /** Balas no pente. */
    public static final Supplier<DataComponentType<Integer>> BALAS = COMPONENTES.register("balas",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final DeferredItem<Item> LEVE = ITENS.registerSimpleItem("municao_leve");
    public static final DeferredItem<Item> PESADA = ITENS.registerSimpleItem("municao_pesada");
    public static final DeferredItem<Item> CARTUCHO = ITENS.registerSimpleItem("cartucho");
    public static final DeferredItem<Item> PECA = ITENS.registerSimpleItem("peca_de_arma");
    /** O dinheiro da ilha: chapinhas cunhadas pelos Cobradores. */
    public static final DeferredItem<Item> FICHA = ITENS.registerSimpleItem("ficha");

    public static final DeferredItem<Arma> PISTOLA = arma("pistola", new Arma.Ficha(6, 40, 8, 10, 30, 1, 0.012, 1.5F, 1.7F), LEVE);
    public static final DeferredItem<Arma> METRALHADORA = arma("submetralhadora", new Arma.Ficha(4, 32, 3, 25, 45, 1, 0.035, 0.9F, 1.9F), LEVE);
    public static final DeferredItem<Arma> ESPINGARDA = arma("espingarda", new Arma.Ficha(3.2F, 16, 20, 5, 50, 8, 0.075, 5, 0.9F), CARTUCHO);
    public static final DeferredItem<Arma> FUZIL = arma("fuzil", new Arma.Ficha(8, 60, 5, 24, 55, 1, 0.02, 1.4F, 1.3F), PESADA);
    public static final DeferredItem<Arma> PRECISAO = arma("rifle_de_precisao", new Arma.Ficha(20, 110, 32, 5, 60, 1, 0.002, 6, 0.8F), PESADA);

    public static final DeferredItem<SwordItem> FACA = corte("faca", 2, -1.6F, 180);
    public static final DeferredItem<SwordItem> TACO = corte("taco_com_pregos", 4, -2.8F, 160);
    public static final DeferredItem<SwordItem> FACAO = corte("facao", 5, -2.5F, 320);

    public static void carregar() {}

    private static DeferredItem<Arma> arma(String nome, Arma.Ficha f, DeferredItem<Item> municao) {
        return ITENS.register(nome, () -> new Arma(new Item.Properties().stacksTo(1), f, municao));
    }

    private static DeferredItem<SwordItem> corte(String nome, int dano, float ritmo, int usos) {
        return ITENS.register(nome, () -> new SwordItem(Tiers.STONE, new Item.Properties().durability(usos).attributes(SwordItem.createAttributes(Tiers.STONE, dano, ritmo))));
    }
}
