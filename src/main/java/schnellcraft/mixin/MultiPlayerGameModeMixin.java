package schnellcraft.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import schnellcraft.AutoCraft;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
    // Reiner Beobachter: aendert nichts am Paket, merkt sich nur das platzierte Rezept.
    @Inject(method = "handlePlaceRecipe", at = @At("HEAD"))
    private void schnellcraft$onPlaceRecipe(int containerId, RecipeDisplayId recipe,
                                            boolean useMaxItems, CallbackInfo ci) {
        AutoCraft.onPlace(containerId, recipe, useMaxItems);
    }
}
