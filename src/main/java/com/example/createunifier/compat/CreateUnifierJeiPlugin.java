package com.example.createunifier.compat;

import com.example.createunifier.CreateUnifierMod;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@JeiPlugin
public class CreateUnifierJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(
            CreateUnifierMod.MOD_ID, "jei_plugin"
    );

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        Map<Item, Item> unificationMap = CreateUnifierMod.getUnificationMap();
        if (unificationMap.isEmpty()) return;

        List<ItemStack> itemsToHide = new ArrayList<>();
        for (Item duplicateItem : unificationMap.keySet()) {
            if (duplicateItem != null) {
                itemsToHide.add(new ItemStack(duplicateItem));
            }
        }

        if (!itemsToHide.isEmpty()) {
            jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(
                    VanillaTypes.ITEM_STACK,
                    itemsToHide
            );
        }
    }
}