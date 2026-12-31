package br.aquiaindacresce.guerra;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Oficina;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Liga as regras da oficina de guerra aos itens do jogo. */
public final class Bancada {
    private Bancada() {}

    /** Nome curto do item, ou vazio se não for deste mod. */
    public static String nome(Item i) {
        ResourceLocation k = BuiltInRegistries.ITEM.getKey(i);
        return k.getNamespace().equals(AquiAindaCresce.ID) ? k.getPath() : "";
    }

    public static int nivel(ItemStack s) {
        return Oficina.nivel(nome(s.getItem()));
    }

    public static boolean pode(ServerPlayer j, RecipeHolder<?> r) {
        if (j.isCreative()) return true;
        Mundo m = Estado.de(j.server);
        String nao = Oficina.recusa(nome(r.value().getResultItem(j.registryAccess()).getItem()), m.em(j.getX(), j.getZ()), m, j.getStringUUID());
        if (nao != null) j.displayClientMessage(Component.literal(nao).withStyle(ChatFormatting.RED), true);
        return nao == null;
    }
}
