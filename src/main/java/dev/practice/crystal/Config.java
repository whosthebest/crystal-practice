package dev.practice.crystal;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public enum Scenario { OBSIDIAN, CRYSTAL_PLACE, CRYSTAL_BREAK }

    public boolean anchorEnabled = true, charge = true, shield = true;
    public int anchorDelay = 2, count = 4, radius = 3, interval = 5, respawn = 20;
    public Scenario scenario = Scenario.CRYSTAL_BREAK;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("crystalpractice.json");

    static Config load() {
        Config c = null;
        try {
            if (Files.exists(FILE)) c = new GsonBuilder().create().fromJson(Files.readString(FILE), Config.class);
        } catch (Exception e) {
            CrystalPractice.LOG.warn("Bad config, using defaults", e);
        }
        if (c == null) c = new Config();
        c.anchorDelay = Math.clamp(c.anchorDelay, 1, 20);
        c.count = Math.clamp(c.count, 1, 8);
        c.radius = Math.clamp(c.radius, 2, 4);
        c.interval = Math.clamp(c.interval, 1, 40);
        c.respawn = Math.clamp(c.respawn, 1, 100);
        if (c.scenario == null) c.scenario = Scenario.CRYSTAL_BREAK;
        return c;
    }

    void save() {
        try {
            Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(this));
        } catch (Exception e) {
            CrystalPractice.LOG.error("Could not save config", e);
        }
    }
}
