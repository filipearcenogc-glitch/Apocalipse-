package br.aquiaindacresce.mixin;

import br.aquiaindacresce.guerra.Bancada;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Vale para a bancada e para o 2x2 da mochila: os dois passam por aqui. */
@Mixin(CraftingMenu.class)
abstract class BancadaMixin {
    @Redirect(method = "slotChangedCraftingGrid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/ResultContainer;setRecipeUsed(Lnet/minecraft/world/level/Level;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/crafting/RecipeHolder;)Z"))
    private static boolean aac$oficina(ResultContainer c, Level n, ServerPlayer j, RecipeHolder<?> r) {
        return Bancada.pode(j, r) && c.setRecipeUsed(n, j, r);
    }
}
