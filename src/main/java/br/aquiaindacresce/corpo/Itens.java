package br.aquiaindacresce.corpo;

import br.aquiaindacresce.AquiAindaCresce;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tudo que mantém um sobrevivente vivo. */
public final class Itens {
    private Itens() {}

    public static final DeferredRegister<ArmorMaterial> MATERIAIS = DeferredRegister.create(Registries.ARMOR_MATERIAL, AquiAindaCresce.ID);

    private static final Holder<ArmorMaterial> INVERNO = material("inverno", 1, 2, 3, 1, () -> Ingredient.of(Itens.TRAPO.get()));
    private static final Holder<ArmorMaterial> GAS = material("mascara", 0, 0, 0, 1, () -> Ingredient.of(AquiAindaCresce.RETALHO.get()));

    public static final DeferredItem<Item> AGUA_LIMPA = cuidado("agua_limpa", 16, 32, UseAnim.DRINK, () -> Items.GLASS_BOTTLE, (j, m) -> m.beber(9));
    public static final DeferredItem<Item> BANDAGEM = cuidado("bandagem", 16, 40, UseAnim.BOW, () -> null, (j, m) -> {
        j.heal(4);
        j.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
    });
    public static final DeferredItem<Item> IODO = cuidado("comprimido_de_iodo", 16, 24, UseAnim.EAT, () -> null, (j, m) -> m.irradiar(-35));
    public static final DeferredItem<Item> TRAPO = AquiAindaCresce.ITENS.registerSimpleItem("trapo");
    public static final DeferredItem<Item> FILTRO = AquiAindaCresce.ITENS.registerSimpleItem("filtro_de_pano");
    public static final DeferredItem<Item> RACAO = AquiAindaCresce.ITENS.registerSimpleItem("racao_enlatada",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.5F).build()));
    public static final DeferredItem<Item> GEIGER = AquiAindaCresce.ITENS.registerSimpleItem("contador_geiger", new Item.Properties().stacksTo(1));

    public static final DeferredItem<ArmorItem> GORRO = roupa("gorro", INVERNO, ArmorItem.Type.HELMET);
    public static final DeferredItem<ArmorItem> CASACO = roupa("casaco_de_frio", INVERNO, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> CALCA = roupa("calca_grossa", INVERNO, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> BOTAS = roupa("botas_forradas", INVERNO, ArmorItem.Type.BOOTS);
    public static final DeferredItem<ArmorItem> MASCARA = roupa("mascara_de_gas", GAS, ArmorItem.Type.HELMET);

    /** Chamado pelo mod só para garantir que os registros acima aconteçam na hora certa. */
    public static void carregar() {}

    private static DeferredItem<Item> cuidado(String nome, int pilha, int duracao, UseAnim gesto, Supplier<Item> sobra,
            java.util.function.BiConsumer<net.minecraft.server.level.ServerPlayer, Medidores> acao) {
        return AquiAindaCresce.ITENS.register(nome, () -> new ItemDeCuidado(new Item.Properties().stacksTo(pilha), duracao, gesto, sobra.get(), acao));
    }

    private static DeferredItem<ArmorItem> roupa(String nome, Holder<ArmorMaterial> material, ArmorItem.Type tipo) {
        return AquiAindaCresce.ITENS.register(nome, () -> new ArmorItem(material, tipo, new Item.Properties().durability(tipo.getDurability(9))));
    }

    private static Holder<ArmorMaterial> material(String nome, int botas, int calca, int peito, int cabeca, Supplier<Ingredient> conserto) {
        return MATERIAIS.register(nome, () -> {
            Map<ArmorItem.Type, Integer> defesa = new EnumMap<>(ArmorItem.Type.class);
            defesa.put(ArmorItem.Type.BOOTS, botas);
            defesa.put(ArmorItem.Type.LEGGINGS, calca);
            defesa.put(ArmorItem.Type.CHESTPLATE, peito);
            defesa.put(ArmorItem.Type.HELMET, cabeca);
            defesa.put(ArmorItem.Type.BODY, peito);
            return new ArmorMaterial(defesa, 8, SoundEvents.ARMOR_EQUIP_LEATHER, conserto,
                    List.of(new ArmorMaterial.Layer(AquiAindaCresce.id(nome))), 0.0F, 0.0F);
        });
    }
}
