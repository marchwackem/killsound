package march.killsound;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Настройки мода. Лежат в config/killsound/config.json.
 * Сам звук — config/killsound/sound.ogg.
 */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("killsound");
    private static final Path FILE = DIR.resolve("config.json");

    private static volatile Config instance = new Config();

    public String soundFile = "sound.ogg";
    public float volume = 1.0f;
    public float pitch = 1.0f;
    /** Любое убийство игрока: чем угодно, включая добивание после удара. */
    public boolean playerKill = true;
    public boolean maceKill = true;
    public boolean minecartKill = true;
    public boolean crystalKill = true;
    /** Засчитывать убийство, если враг умер от падения после нашего удара. */
    public boolean fallKill = true;
    /** Проигрывать, когда сам умираешь от падения. По умолчанию выключено: это не твоё убийство. */
    public boolean ownFallDeath = false;

    public static Config get() {
        return instance;
    }

    public static Path directory() {
        return DIR;
    }

    public Path soundPath() {
        Path direct = DIR.resolve(soundFile).normalize();
        // Не позволяем вылезти из папки мода через ../ в конфиге.
        if (!direct.startsWith(DIR)) {
            return DIR.resolve("sound.ogg");
        }
        return direct;
    }

    public static void load() {
        try {
            Files.createDirectories(DIR);
            if (Files.exists(FILE)) {
                String json = Files.readString(FILE, StandardCharsets.UTF_8);
                Config loaded = GSON.fromJson(json, Config.class);
                if (loaded != null) {
                    instance = loaded.sanitized();
                }
            } else {
                instance = new Config();
                instance.save();
            }
        } catch (IOException | RuntimeException e) {
            KillSoundClient.LOGGER.warn("Не удалось прочитать конфиг KillSound, использую значения по умолчанию", e);
            instance = new Config();
        }
    }

    public void save() {
        Config fixed = sanitized();
        instance = fixed;
        try {
            Files.createDirectories(DIR);
            Files.writeString(FILE, GSON.toJson(fixed), StandardCharsets.UTF_8);
        } catch (IOException e) {
            KillSoundClient.LOGGER.warn("Не удалось сохранить конфиг KillSound", e);
        }
    }

    private Config sanitized() {
        Config c = new Config();
        c.soundFile = (soundFile == null || soundFile.isBlank()) ? "sound.ogg" : soundFile;
        c.volume = clamp(volume, 0.0f, 1.0f, 1.0f);
        c.pitch = clamp(pitch, 0.5f, 2.0f, 1.0f);
        c.playerKill = playerKill;
        c.maceKill = maceKill;
        c.minecartKill = minecartKill;
        c.crystalKill = crystalKill;
        c.fallKill = fallKill;
        c.ownFallDeath = ownFallDeath;
        return c;
    }

    private static float clamp(float value, float min, float max, float fallback) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }
}
