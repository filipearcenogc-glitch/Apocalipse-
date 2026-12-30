package br.aquiaindacresce.maquinas;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Armas;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum Tipo {
    GERADOR("Gerador", 0), SOLAR("Painel solar", 0), FABRICA("Fábrica de munição", 2), HOLOFOTE("Holofote", 1), CERCA("Cerca elétrica", 1), TORRETA("Torreta", 2);

    public final String nome;
    /** Energia que consome. Gerador fornece 8 e painel fornece 2. */
    public final int gasto;

    Tipo(String nome, int gasto) {
        this.nome = nome;
        this.gasto = gasto;
    }

    /** O que se põe dentro da máquina com a mão. */
    public boolean aceita(ItemStack i) {
        return switch (this) {
            case GERADOR -> i.is(Items.COAL) || i.is(Items.CHARCOAL) || i.is(Items.COAL_BLOCK);
            case FABRICA -> i.is(Items.GUNPOWDER) || i.is(Items.COPPER_INGOT) || i.is(AquiAindaCresce.RETALHO.get());
            case TORRETA -> i.is(Armas.LEVE.get());
            default -> false;
        };
    }

    public boolean fonte() {
        return this == GERADOR || this == SOLAR;
    }
}
