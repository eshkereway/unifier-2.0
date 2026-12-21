package com.example.createunifier.mixin;

import com.example.createunifier.CreateUnifierMod;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = ProcessingRecipe.class, remap = false)
public abstract class CreateProcessingRecipeMixin {

    @Inject(method = "getRollableResults", at = @At("RETURN"), cancellable = true)
    private void createunifier$replaceRollableResults(CallbackInfoReturnable<List<ProcessingOutput>> cir) {
        try {
            List<ProcessingOutput> originalResults = cir.getReturnValue();
            if (originalResults == null || originalResults.isEmpty()) return;

            boolean changed = false;
            List<ProcessingOutput> unifiedResults = new ArrayList<>(originalResults.size());

            for (ProcessingOutput output : originalResults) {
                if (output == null) continue;
                ItemStack stack = output.getStack();
                if (stack == null || stack.isEmpty()) {
                    unifiedResults.add(output);
                    continue;
                }

                Item canonical = CreateUnifierMod.getCanonicalItem(stack.getItem());
                if (canonical != stack.getItem()) {
                    ItemStack newStack = new ItemStack(canonical, stack.getCount());
                    newStack.applyComponents(stack.getComponents());
                    unifiedResults.add(new ProcessingOutput(newStack, output.getChance()));
                    changed = true;
                } else {
                    unifiedResults.add(output);
                }
            }

            if (changed) {
                cir.setReturnValue(unifiedResults);
            }
        } catch (Exception ignored) {
        }
    }
}