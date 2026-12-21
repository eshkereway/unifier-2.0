package com.example.createunifier;

import com.mojang.logging.LogUtils;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Mod(CreateUnifierMod.MOD_ID)
public class CreateUnifierMod {
    public static final String MOD_ID = "createunifier";
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final List<String> MOD_PRIORITY = List.of(
            "minecraft",
            "create",
            "create_connected",
            "createaddition",
            "create_new_age",
            "createdieselgenerators",
            "createbigcannons",
            "cbc_at",
            "alloyed",
            "tfmg",
            "createnuclear",
            "cgs",
            "create_dd",
            "create_sa",
            "create_things_and_misc",
            "create_more_additions",
            "create_copper_zinc",
            "create_aeronautics",
            "create_aeroworks",
            "create_propulsion",
            "create_the_air_war",
            "create_radars",
            "create_enchantment_industry",
            "create_dragons_plus",
            "create_ore_excavation",
            "create_simple_ore_doubling",
            "create_ultimate_factory",
            "create_factory",
            "create_ca",
            "petrolsparts",
            "petrolpark",
            "powergrid",
            "create_deep_dark",
            "create_liquid_fuel",
            "create_netherless",
            "create_compressed",
            "railways",
            "copycats"
    );

    private static final List<String> UNIFIED_TAG_PREFIXES = List.of(
            "ingots/",
            "plates/",
            "sheets/",
            "nuggets/",
            "wires/",
            "rods/",
            "gears/",
            "springs/",
            "raw_materials/",
            "crushed_raw_materials/",
            "storage_blocks/",
            "coal_coke/",
            "fuels/",
            "rubber/"
    );

    private static final Map<Item, Item> UNIFICATION_MAP = new HashMap<>();
    private static final Map<Item, Integer> ITEM_SIMPLICITY_SCORE = new HashMap<>();

    public CreateUnifierMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, CreateUnifierConfig.SPEC);
        NeoForge.EVENT_BUS.register(this);
        LOGGER.info("[CreateUnifier] Initialized for 1.21.1 NeoForge.");
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        try {
            RecipeManager recipeManager = event.getServer().getRecipeManager();
            analyzeAndUnifyRecipes(recipeManager);
        } catch (Exception e) {
            LOGGER.error("[CreateUnifier] Error analyzing recipes: ", e);
        }
    }

    @SubscribeEvent
    public void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new PreparableReloadListener() {
            @Override
            public CompletableFuture<Void> reload(
                    PreparationBarrier barrier,
                    ResourceManager resourceManager,
                    ProfilerFiller preparationsProfiler,
                    ProfilerFiller reloadProfiler,
                    Executor backgroundExecutor,
                    Executor gameExecutor
            ) {
                return barrier.wait(null).thenRunAsync(() -> {
                    UNIFICATION_MAP.clear();
                    ITEM_SIMPLICITY_SCORE.clear();
                    LOGGER.info("[CreateUnifier] Cleared cache after /reload.");
                }, gameExecutor);
            }
        });
    }

    private void analyzeAndUnifyRecipes(RecipeManager recipeManager) {
        UNIFICATION_MAP.clear();
        ITEM_SIMPLICITY_SCORE.clear();

        Collection<RecipeHolder<?>> allRecipes = recipeManager.getRecipes();
        for (RecipeHolder<?> holder : allRecipes) {
            Recipe<?> recipe = holder.value();
            ItemStack result = getRecipeResultSafe(recipe);
            if (result.isEmpty()) continue;

            int complexity = calculateRecipeComplexity(recipe);
            ITEM_SIMPLICITY_SCORE.merge(result.getItem(), complexity, Math::min);
        }

        unifyByTags();
        LOGGER.info("[CreateUnifier] Analysis complete! Unified items (tags only): {}", UNIFICATION_MAP.size());
    }

    private int calculateRecipeComplexity(Recipe<?> recipe) {
        int baseCost = 10;
        ResourceLocation typeId = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
        if (typeId != null) {
            String path = typeId.getPath();
            if (path.contains("crafting")) baseCost = 10;
            else if (path.contains("smelting") || path.contains("blasting")) baseCost = 15;
            else if (path.contains("pressing") || path.contains("cutting") || path.contains("milling")) baseCost = 20;
            else if (path.contains("mixing") || path.contains("compacting")) baseCost = 25;
            else if (path.contains("crushing") || path.contains("splashing")) baseCost = 30;
            else if (path.contains("sequenced_assembly") || path.contains("mechanical_crafting")) baseCost = 50;
        }

        int ingredientCount = (int) recipe.getIngredients().stream()
                .filter(ing -> !ing.isEmpty())
                .count();

        int heatPenalty = 0;
        if (recipe instanceof ProcessingRecipe<?, ?> processingRecipe) {
            HeatCondition requiredHeat = processingRecipe.getRequiredHeat();
            if (requiredHeat == HeatCondition.HEATED) {
                heatPenalty = CreateUnifierConfig.HEATED_PENALTY.get();
            } else if (requiredHeat == HeatCondition.SUPERHEATED) {
                heatPenalty = CreateUnifierConfig.SUPERHEATED_PENALTY.get();
            }
        }

        return baseCost + (ingredientCount * 5) + heatPenalty;
    }

    private Item pickCanonicalItem(Set<Item> items) {
        return items.stream()
                .min(Comparator
                        .comparingInt((Item item) -> ITEM_SIMPLICITY_SCORE.getOrDefault(item, 9999))
                        .thenComparingInt(this::getModPriority))
                .orElse(null);
    }

    private int getModPriority(Item item) {
        String namespace = BuiltInRegistries.ITEM.getKey(item).getNamespace();
        int idx = MOD_PRIORITY.indexOf(namespace);
        return idx >= 0 ? idx : Integer.MAX_VALUE;
    }

    private void unifyByTags() {
        Map<TagKey<Item>, Set<Item>> tagToItems = new HashMap<>();

        BuiltInRegistries.ITEM.getTags().forEach(pair -> {
            TagKey<Item> tagKey = pair.getFirst();
            ResourceLocation tagId = tagKey.location();

            if (!"c".equals(tagId.getNamespace())) return;

            String path = tagId.getPath();
            boolean matchesPrefix = UNIFIED_TAG_PREFIXES.stream().anyMatch(path::startsWith);
            if (!matchesPrefix) return;

            Set<Item> items = new LinkedHashSet<>();
            for (Holder<Item> holder : pair.getSecond()) {
                items.add(holder.value());
            }

            if (items.size() > 1) {
                tagToItems.put(tagKey, items);
            }
        });

        for (Map.Entry<TagKey<Item>, Set<Item>> entry : tagToItems.entrySet()) {
            Set<Item> items = entry.getValue();
            Item canonical = pickCanonicalItem(items);
            if (canonical == null) continue;

            for (Item item : items) {
                if (item != canonical) {
                    UNIFICATION_MAP.putIfAbsent(item, canonical);
                }
            }
        }
    }

    private ItemStack getRecipeResultSafe(Recipe<?> recipe) {
        try {
            return recipe.getResultItem(null);
        } catch (Exception e) {
            return ItemStack.EMPTY;
        }
    }

    public static Item getCanonicalItem(Item original) {
        if (original == null) return null;
        if (CreateUnifierConfig.SPEC.isLoaded()) {
            String id = BuiltInRegistries.ITEM.getKey(original).toString();
            if (CreateUnifierConfig.BLACKLIST.get().contains(id)) {
                return original;
            }
        }
        return UNIFICATION_MAP.getOrDefault(original, original);
    }

    public static Map<Item, Item> getUnificationMap() {
        return Collections.unmodifiableMap(UNIFICATION_MAP);
    }
}