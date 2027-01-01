package br.aquiaindacresce.armas;

import static br.aquiaindacresce.AquiAindaCresce.ITENS;

import br.aquiaindacresce.AquiAindaCresce;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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

    /** Munição que já existe no jogo ou que só uma arma usa. */
    public static final DeferredItem<Item> GASOLINA = ITENS.registerSimpleItem("galao_de_gasolina");
    public static final DeferredItem<Item> DARDO = ITENS.registerSimpleItem("dardo_toxico");

    public static final DeferredItem<Arma> REVOLVER = arma("revolver", new Arma.Ficha(9, 45, 12, 6, 45, 1, 0.01, 3, 1.2F), LEVE);
    public static final DeferredItem<Arma> SERRADA = arma("cano_serrado", new Arma.Ficha(3.4F, 11, 8, 2, 35, 10, 0.13, 8, 0.8F), CARTUCHO);
    public static final DeferredItem<Arma> CARABINA = arma("carabina", new Arma.Ficha(12, 80, 16, 8, 50, 1, 0.006, 3, 1.1F), PESADA);
    public static final DeferredItem<Arma> PESADONA = arma("metralhadora_pesada", new Arma.Ficha(7, 60, 3, 60, 110, 1, 0.045, 1.3F, 1.0F), PESADA);
    public static final DeferredItem<Arma> PREGADOR = arma("pistola_de_pregos", new Arma.Ficha(3.5F, 24, 4, 20, 35, 1, 0.03, 0.5F, 1.8F, Arma.Efeito.PREGO), () -> Items.IRON_NUGGET);
    public static final DeferredItem<Arma> BESTA = arma("besta_de_sucata", new Arma.Ficha(14, 50, 24, 1, 24, 1, 0.006, 1, 0.9F, Arma.Efeito.FLECHA), () -> Items.ARROW);

    // Uma para cada rei. Não têm receita: só saem da mão deles.
    public static final DeferredItem<Arma> MOEDA = arma("revolver_do_barao", new Arma.Ficha(16, 60, 9, 6, 35, 1, 0.006, 3, 1.4F, Arma.Efeito.OURO), LEVE);
    public static final DeferredItem<Arma> ARAPUCA = arma("besta_da_arapuca", new Arma.Ficha(24, 75, 18, 3, 40, 1, 0.003, 1.5F, 0.7F, Arma.Efeito.CACA), () -> Items.ARROW);
    public static final DeferredItem<Arma> FORNALHA = arma("lanca_chamas_da_fornalha", new Arma.Ficha(2.6F, 12, 3, 50, 60, 3, 0.1, 0.2F, 0.7F, Arma.Efeito.FOGO), GASOLINA);
    public static final DeferredItem<Arma> LOBO = arma("rifle_magnetico_do_lobo", new Arma.Ficha(26, 120, 26, 6, 60, 1, 0.001, 5, 1.7F, Arma.Efeito.IMA), PESADA);
    public static final DeferredItem<Arma> PROFESSOR = arma("injetor_do_professor", new Arma.Ficha(8, 45, 10, 8, 45, 1, 0.012, 1, 0.8F, Arma.Efeito.TOXICO), DARDO);

    public static final DeferredItem<Bomba> GRANADA = ITENS.register("granada", () -> new Bomba(new Item.Properties().stacksTo(8), false, 3.2F));
    public static final DeferredItem<Bomba> MOLOTOV = ITENS.register("coquetel_molotov", () -> new Bomba(new Item.Properties().stacksTo(8), true, 0));
    /** Pesada: cai perto. Feita para derrubar canhão. */
    public static final DeferredItem<Bomba> CARGA = ITENS.register("carga_de_demolicao", () -> new Bomba(new Item.Properties().stacksTo(4), false, 5.2F, 0));
    public static final DeferredItem<Bomba> PERFURANTE = ITENS.register("carga_perfurante", () -> new Bomba(new Item.Properties().stacksTo(4), false, 5.4F, 1));
    public static final DeferredItem<Bomba> TERMICA = ITENS.register("carga_termica", () -> new Bomba(new Item.Properties().stacksTo(2), false, 6F, 2));
    public static final DeferredItem<br.aquiaindacresce.guerra.Gancho> GANCHO = ITENS.register("gancho_de_escalada", () -> new br.aquiaindacresce.guerra.Gancho(new Item.Properties().durability(12)));
    public static final DeferredItem<br.aquiaindacresce.guerra.Sabotagem> SABOTAGEM = ITENS.register("kit_de_sabotagem", () -> new br.aquiaindacresce.guerra.Sabotagem(new Item.Properties().durability(4)));
    public static final DeferredItem<Item> FOGUETE = ITENS.registerSimpleItem("foguete", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Arma> LANCA_FOGUETES = arma("lanca_foguetes", new Arma.Ficha(28, 70, 30, 1, 60, 1, 0.006, 5, 0.7F, Arma.Efeito.FOGUETE), FOGUETE);

    public static final DeferredItem<SwordItem> PE_DE_CABRA = corte("pe_de_cabra", 3, -2.2F, 400);
    public static final DeferredItem<AxeItem> MACHADO = ITENS.register("machado_de_incendio", () -> new AxeItem(Tiers.IRON, new Item.Properties().durability(380).attributes(AxeItem.createAttributes(Tiers.IRON, 6, -3))));
    public static final DeferredItem<SwordItem> MARRETA = corte("marreta", 9, -3.3F, 360);
    public static final DeferredItem<SwordItem> LANCA = ITENS.register("lanca_de_sucata", () -> new SwordItem(Tiers.STONE, new Item.Properties().durability(260).attributes(
            SwordItem.createAttributes(Tiers.STONE, 4, -2.7F).withModifierAdded(Attributes.ENTITY_INTERACTION_RANGE,
                    new AttributeModifier(AquiAindaCresce.id("lanca"), 1.75, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND))));
    public static final DeferredItem<SwordItem> MOTOSSERRA = corte("motosserra", 4, -0.8F, 700);

    /** Só há quando um Colosso cai. */
    public static final DeferredItem<Item> CORACAO = ITENS.registerSimpleItem("coracao_do_colosso", new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC));
    public static final DeferredItem<Punho> PUNHO = ITENS.register("punho_do_colosso", () -> new Punho(Tiers.NETHERITE, new Item.Properties().durability(1400).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC).attributes(SwordItem.createAttributes(Tiers.NETHERITE, 11, -3.1F))));

    public static final DeferredItem<SwordItem> FACA = corte("faca", 2, -1.6F, 180);
    public static final DeferredItem<SwordItem> TACO = corte("taco_com_pregos", 4, -2.8F, 160);
    public static final DeferredItem<SwordItem> FACAO = corte("facao", 5, -2.5F, 320);

    public static void carregar() {}

    /** Arma que conta no arsenal de um reino. */
    public static boolean forte(ItemStack s) {
        return s.getItem() instanceof Arma a && (a.municao.get() == PESADA.get() || a.municao.get() == FOGUETE.get());
    }

    /** A arma que é só daquele rei. */
    public static Arma doRei(String reino) {
        return (switch (reino) { case "A" -> MOEDA; case "B" -> ARAPUCA; case "C" -> FORNALHA; case "D" -> LOBO; case "N" -> PROFESSOR; default -> PESADONA; }).get();
    }

    private static DeferredItem<Arma> arma(String nome, Arma.Ficha f, Supplier<Item> municao) {
        return ITENS.register(nome, () -> new Arma(new Item.Properties().stacksTo(1), f, municao));
    }

    private static DeferredItem<SwordItem> corte(String nome, int dano, float ritmo, int usos) {
        return ITENS.register(nome, () -> new SwordItem(Tiers.STONE, new Item.Properties().durability(usos).attributes(SwordItem.createAttributes(Tiers.STONE, dano, ritmo))));
    }
}
