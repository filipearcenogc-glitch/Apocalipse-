package br.aquiaindacresce.armas;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Contas simples com o inventário. */
public final class Bolso {
    private Bolso() {}

    public static int contar(Player j, Item i) {
        return j.getInventory().countItem(i);
    }

    /** Tira só se houver tudo. */
    public static boolean tirar(Player j, Item i, int n) {
        if (contar(j, i) < n) return false;
        Inventory v = j.getInventory();
        for (int k = 0; k < v.getContainerSize() && n > 0; k++) {
            ItemStack s = v.getItem(k);
            if (!s.is(i)) continue;
            int t = Math.min(n, s.getCount());
            s.shrink(t);
            n -= t;
        }
        return true;
    }

    public static void dar(Player j, Item i, int n) {
        while (n > 0) {
            ItemStack s = new ItemStack(i, Math.min(n, new ItemStack(i).getMaxStackSize()));
            n -= s.getCount();
            if (!j.getInventory().add(s)) j.drop(s, false);
        }
    }
}
