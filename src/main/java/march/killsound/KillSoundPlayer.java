package march.killsound;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.Sound;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.sound.WeightedSoundSet;
import net.minecraft.resource.InputSupplier;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourcePack;
import net.minecraft.resource.ResourcePackInfo;
import net.minecraft.resource.ResourcePackSource;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.metadata.ResourceMetadataSerializer;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.floatprovider.ConstantFloatProvider;
import net.minecraft.util.math.random.Random;
import march.killsound.mixin.SoundManagerAccessor;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.CRC32;

/**
 * Играет произвольный Ogg Vorbis из config/killsound без ресурспака.
 * Звук подсовывается прямо в загрузчик SoundManager как обычный Sound с
 * RegistrationType.FILE, а файл отдаётся через одноразовый ResourcePack.
 */
public final class KillSoundPlayer {
    private static byte[] cachedData;
    private static long cachedModified = Long.MIN_VALUE;
    private static long cachedSize = -1;

    private KillSoundPlayer() {
    }

    public static void invalidate() {
        cachedData = null;
        cachedModified = Long.MIN_VALUE;
        cachedSize = -1;
    }

    public static boolean play(MinecraftClient client) {
        if (client == null || client.getSoundManager() == null) {
            return false;
        }
        Config cfg = Config.get();
        byte[] data = readSound(cfg.soundPath());
        if (data == null || data.length < 4
                || data[0] != 'O' || data[1] != 'g' || data[2] != 'g' || data[3] != 'S') {
            KillSoundClient.LOGGER.warn("KillSound: нет валидного Ogg Vorbis файла: {}", cfg.soundPath());
            return false;
        }

        CRC32 crc32 = new CRC32();
        crc32.update(data);
        String suffix = Long.toHexString(crc32.getValue());

        Identifier soundId = Identifier.of("killsound", "custom_" + suffix);
        Sound sound = new Sound(
                soundId,
                ConstantFloatProvider.create(1.0f),
                ConstantFloatProvider.create(1.0f),
                1,
                Sound.RegistrationType.FILE,
                true,
                false,
                16);

        Identifier resourceId = sound.getLocation();
        SingleFilePack pack = new SingleFilePack(resourceId, data);
        Resource resource = new Resource(pack, () -> new ByteArrayInputStream(data));

        Map<Identifier, Resource> resources = ((SoundManagerAccessor) client.getSoundManager()).killsound$getSoundResources();
        resources.put(resourceId, resource);

        client.getSoundManager().play(new CustomSoundInstance(sound, cfg.volume, cfg.pitch));
        return true;
    }

    private static byte[] readSound(Path path) {
        try {
            if (!Files.isRegularFile(path)) {
                return null;
            }
            long modified = Files.getLastModifiedTime(path).toMillis();
            long size = Files.size(path);
            if (cachedData != null && modified == cachedModified && size == cachedSize) {
                return cachedData;
            }
            byte[] data = Files.readAllBytes(path);
            cachedData = data;
            cachedModified = modified;
            cachedSize = size;
            return data;
        } catch (IOException e) {
            KillSoundClient.LOGGER.warn("KillSound: не смог прочитать {}", path, e);
            return null;
        }
    }

    /**
     * Минимальный ресурспак, отдающий ровно один файл — наш ogg.
     */
    private static final class SingleFilePack implements ResourcePack {
        private final ResourcePackInfo info =
                new ResourcePackInfo("killsound", Text.literal("KillSound"), ResourcePackSource.BUILTIN, Optional.empty());
        private final Identifier target;
        private final byte[] data;

        private SingleFilePack(Identifier target, byte[] data) {
            this.target = target;
            this.data = data;
        }

        @Override
        public InputSupplier<InputStream> openRoot(String... segments) {
            return null;
        }

        @Override
        public InputSupplier<InputStream> open(ResourceType type, Identifier id) {
            if (type == ResourceType.CLIENT_RESOURCES && id.equals(target)) {
                return () -> new ByteArrayInputStream(data);
            }
            return null;
        }

        @Override
        public void findResources(ResourceType type, String namespace, String path, ResultConsumer consumer) {
            // Пак однофайловый, поиск по дереву не нужен.
        }

        @Override
        public Set<String> getNamespaces(ResourceType type) {
            return Set.of("killsound");
        }

        @Override
        public <T> T parseMetadata(ResourceMetadataSerializer<T> serializer) {
            return null;
        }

        @Override
        public ResourcePackInfo getInfo() {
            return info;
        }

        @Override
        public void close() {
        }
    }

    private static final class CustomSoundInstance implements SoundInstance {
        private final Identifier id;
        private final Sound sound;
        private final WeightedSoundSet soundSet;
        private final float volume;
        private final float pitch;

        private CustomSoundInstance(Sound sound, float volume, float pitch) {
            this.id = sound.getIdentifier();
            this.sound = sound;
            this.volume = volume;
            this.pitch = pitch;
            this.soundSet = new WeightedSoundSet(this.id, null);
            this.soundSet.add(sound);
        }

        @Override
        public Identifier getId() {
            return id;
        }

        @Override
        public Sound getSound() {
            return sound;
        }

        @Override
        public WeightedSoundSet getSoundSet(SoundManager soundManager) {
            return soundSet;
        }

        @Override
        public SoundCategory getCategory() {
            return SoundCategory.PLAYERS;
        }

        @Override
        public boolean isRepeatable() {
            return false;
        }

        @Override
        public int getRepeatDelay() {
            return 0;
        }

        @Override
        public float getVolume() {
            return volume;
        }

        @Override
        public float getPitch() {
            return pitch;
        }

        @Override
        public double getX() {
            return 0.0;
        }

        @Override
        public double getY() {
            return 0.0;
        }

        @Override
        public double getZ() {
            return 0.0;
        }

        @Override
        public AttenuationType getAttenuationType() {
            return AttenuationType.NONE;
        }

        @Override
        public boolean isRelative() {
            return true;
        }

        @Override
        public boolean canPlay() {
            return true;
        }

        @Override
        public boolean shouldAlwaysPlay() {
            return true;
        }
    }
}
