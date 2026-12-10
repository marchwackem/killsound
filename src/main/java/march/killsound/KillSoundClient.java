package march.killsound;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class KillSoundClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("KillSound");

    private static final float VOLUME_STEP = 0.05f;
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("killsound", "main"));
    private static KeyBinding volumeUp;
    private static KeyBinding volumeDown;

    @Override
    public void onInitializeClient() {
        Config.load();
        KillSoundPlayer.invalidate();

        volumeUp = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.killsound.volume_up", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, CATEGORY));
        volumeDown = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.killsound.volume_down", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_BRACKET, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(KillSoundClient::tickVolumeKeys);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("killsound")
                        .then(ClientCommandManager.literal("test")
                                .executes(ctx -> KillSoundPlayer.play(MinecraftClient.getInstance()) ? 1 : 0))
                        .then(ClientCommandManager.literal("reload")
                                .executes(ctx -> {
                                    Config.load();
                                    KillSoundPlayer.invalidate();
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("volume")
                                .then(ClientCommandManager.argument("percent", IntegerArgumentType.integer(0, 100))
                                        .executes(ctx -> {
                                            setVolume(IntegerArgumentType.getInteger(ctx, "percent") / 100.0f);
                                            return 1;
                                        })))
                ));
    }

    private static void tickVolumeKeys(MinecraftClient client) {
        boolean changed = false;
        float volume = Config.get().volume;
        while (volumeUp.wasPressed()) {
            volume = Math.min(1.0f, volume + VOLUME_STEP);
            changed = true;
        }
        while (volumeDown.wasPressed()) {
            volume = Math.max(0.0f, volume - VOLUME_STEP);
            changed = true;
        }
        if (changed) {
            setVolume(volume);
        }
    }

    private static void setVolume(float volume) {
        Config cfg = Config.get();
        cfg.volume = Math.max(0.0f, Math.min(1.0f, volume));
        cfg.save();

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.inGameHud.setOverlayMessage(
                    Text.literal("Громкость KillSound: " + Math.round(cfg.volume * 100.0f) + "%"), false);
        }
    }
}
