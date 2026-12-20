package com.quickmine;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue MAX_BLOCKS = BUILDER
            .comment("Hard limit for blocks broken in one action (vein mining and tree chopping). The menu slider cannot exceed this.")
            .defineInRange("maxBlocksPerAction", 512, 1, 4096);

    static final ModConfigSpec SPEC = BUILDER.build();
}
