package br.com.runeorigins.rune;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Properties;

final class RuneConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("runeorigins");
    private static final String ATTACK_SPEED = "lethalTempo.attackSpeedPerStackPercent";
    private static final double DEFAULT_ATTACK_SPEED = 10;
    private static double attackSpeedPerStackPercent = DEFAULT_ATTACK_SPEED;

    static void load() {
        var path = FabricLoader.getInstance().getConfigDir().resolve("runeorigins-runes.properties");
        var properties = new Properties();
        try {
            if (Files.notExists(path)) {
                Files.createDirectories(path.getParent());
                properties.setProperty(ATTACK_SPEED, Double.toString(DEFAULT_ATTACK_SPEED));
                try (var writer = Files.newBufferedWriter(path, StandardOpenOption.CREATE_NEW)) {
                    properties.store(writer, "Origens Runicas: balanceamento do servidor");
                }
            } else {
                try (var reader = Files.newBufferedReader(path)) { properties.load(reader); }
            }
            double percent = Double.parseDouble(properties.getProperty(ATTACK_SPEED, Double.toString(DEFAULT_ATTACK_SPEED)));
            if (!Double.isFinite(percent) || percent < 0) throw new IllegalArgumentException(ATTACK_SPEED);
            attackSpeedPerStackPercent = percent;
        } catch (IOException | IllegalArgumentException exception) {
            LOGGER.warn("Could not load rune balancing from {}. Using defaults.", path, exception);
        }
    }

    static double attackSpeedPerStackPercent() { return attackSpeedPerStackPercent; }

    private RuneConfig() { }
}
