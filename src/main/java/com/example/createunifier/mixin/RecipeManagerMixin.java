package com.example.createunifier.mixin;

import com.example.createunifier.CreateUnifierMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({
        ShapedRecipe.class,
        ShapelessRecipe.class,
        AbstractCookingRecipe.class,
        SingleItemRecipe.class
})
public abstract class RecipeManagerMixin implements Recipe<RecipeInput> {

    @Inject(method = "getResultItem", at = @At("RETURN"), cancellable = true)
    private void createunifier$replaceResultItem(HolderLookup.Provider registries, CallbackInfoReturnable<ItemStack> cir) {
        try {
            ItemStack original = cir.getReturnValue();
            if (original == null || original.isEmpty()) return;

            Item canonical = CreateUnifierMod.getCanonicalItem(original.getItem());
            if (canonical != original.getItem()) {
                ItemStack unified = new ItemStack(canonical, original.getCount());
                unified.applyComponents(original.getComponents());
                cir.setReturnValue(unified);
            }
        } catch (Exception ignored) {
        }
    }
}