package com.example.createunifier;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public class CreateUnifierConfig {
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue HEATED_PENALTY;
    public static final ModConfigSpec.IntValue SUPERHEATED_PENALTY;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;

    static {
        BUILDER.push("complexity");
        HEATED_PENALTY = BUILDER
                .comment("Penalty for HEATED recipes (Blaze Burner).")
                .defineInRange("heatedPenalty", 15, 0, 1000);
        SUPERHEATED_PENALTY = BUILDER
                .comment("Penalty for SUPERHEATED recipes (Blaze Cake).")
                .defineInRange("superheatedPenalty", 60, 0, 1000);
        BUILDER.pop();

        BUILDER.push("unification");
        BLACKLIST = BUILDER
                .comment("List of item IDs (e.g., 'createnuclear:steel_ingot') to ignore.")
                .defineListAllowEmpty("blacklist", List.of(), obj -> obj instanceof String);
        BUILDER.pop();

        SPEC = BUILDER.build();
    }
}