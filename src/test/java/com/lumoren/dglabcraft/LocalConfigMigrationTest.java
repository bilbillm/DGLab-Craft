package com.lumoren.dglabcraft;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.lumoren.dglabcraft.config.DGLabConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalConfigMigrationTest {
    @Test
    void previousCommonSettingsSurviveLocalConfigSave(@TempDir Path directory) throws IOException {
        Path previous = directory.resolve("dglabcraft-common.toml");
        Files.writeString(previous, """
                [general]
                maxIntensityPercentage = 37.5
                syncChannels = false

                [websocket]
                enabled = false
                relayEnabled = false
                port = 18877
                """);

        try (var file = CommentedFileConfig.builder(directory.resolve(DGLabCraft.CONFIG_FILE)).sync().build()) {
            file.load();
            DGLabConfig.SPEC.correct(file);
            assertTrue(DGLabConfig.SPEC.isCorrect(file));
            assertEquals(37.5, read(file, DGLabConfig.MAX_INTENSITY_PERCENTAGE));
            assertFalse(read(file, DGLabConfig.SYNC_CHANNELS));
            assertFalse(read(file, DGLabConfig.WS_ENABLED));
            assertFalse(read(file, DGLabConfig.WS_RELAY_ENABLED));
            assertEquals(18877, read(file, DGLabConfig.WS_PORT));
            file.set(DGLabConfig.WS_PORT.getPath(), 18878);
            file.save();
        }
        try (var saved = CommentedFileConfig.of(previous)) {
            saved.load();
            assertEquals(18878, saved.getInt("websocket.port"));
            assertEquals(37.5, saved.<Double>get("general.maxIntensityPercentage"));
            assertFalse(saved.<Boolean>get("websocket.relayEnabled"));
        }
    }

    private static <T> T read(Config file, ModConfigSpec.ConfigValue<T> field) {
        return field.getRaw(file, field.getPath(), field::getDefault);
    }
}
