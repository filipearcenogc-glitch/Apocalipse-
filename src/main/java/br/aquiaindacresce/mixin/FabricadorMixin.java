package br.aquiaindacresce.mixin;

import br.aquiaindacresce.guerra.Bancada;
import java.util.Optional;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CrafterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** O fabricador automático não tem dono nem reino, então não faz material de guerra. */
@Mixin(CrafterBlock.class)
abstract class FabricadorMixin {
    @Inject(method = "getPotentialResults", at = @At("RETURN"), cancellable = true)
    private static void aac$oficina(Level n, CraftingInput i, CallbackInfoReturnable<Optional<RecipeHolder<CraftingRecipe>>> c) {
        if (c.getReturnValue().filter(r -> Bancada.nivel(r.value().getResultItem(n.registryAccess())) > 0).isPresent()) c.setReturnValue(Optional.empty());
    }
}
