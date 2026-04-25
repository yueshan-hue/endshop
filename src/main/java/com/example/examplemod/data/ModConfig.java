package com.example.examplemod.data;

import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.ModConfigSpec;

public class ModConfig {

    public static final ModConfigSpec SPEC;
    public static final ServerConfig SERVER;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        SERVER = new ServerConfig(builder);
        SPEC = builder.build();
    }

    public static class ServerConfig {
        public final ModConfigSpec.BooleanValue tianshizhuGenerate;

        ServerConfig(ModConfigSpec.Builder builder) {
            builder.push("general");

            tianshizhuGenerate = builder
                    .comment("天师柱是否生成")
                    .define("enableTianshizhuGeneration", true);

            builder.pop();
        }
    }

    public static void register(ModContainer modContainer) {
        modContainer.registerConfig(
                net.neoforged.fml.config.ModConfig.Type.COMMON,
                SPEC,
                "endfieldstore/" + modContainer.getModId() + ".toml"
        );
    }
}