package march.killsound;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.HealthUpdateS2CPacket;
import net.minecraft.registry.entry.RegistryEntry;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class KillEvents {
    private static final int DAMAGE_WINDOW = 60;      // 3 секунды между ударом и смертью
    private static final int FALL_CREDIT_WINDOW = 200; // 10 секунд, чтобы засчитать падение после удара
    private static final int FALL_TYPE_WINDOW = 40;    // 2 секунды: последний урон должен быть падением

    private static final Map<Integer, KindRecord> LAST_KIND = new HashMap<>();
    private static final Map<Integer, TypeRecord> LAST_TYPE = new HashMap<>();
    private static final Map<Integer, Long> LAST_HIT_BY_SELF = new HashMap<>();
    private static final Map<Integer, Long> LAST_DAMAGE_BY_SELF = new HashMap<>();

    private static ClientWorld trackedWorld;
    private static RegistryEntry<DamageType> lastSelfType;
    private static long lastSelfTypeTick = Long.MIN_VALUE;
    private static boolean ownFallPlayed;

    private KillEvents() {
    }

    private enum Kind {
        MACE, CART, CRYSTAL
    }

    private record KindRecord(Kind kind, long tick) {
    }

    private record TypeRecord(RegistryEntry<DamageType> type, long tick) {
    }

    public static void onEntityDamage(EntityDamageS2CPacket packet) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientWorld world = mc.world;
        ClientPlayerEntity player = mc.player;
        if (world == null || player == null) {
            return;
        }
        ensureWorld(world);
        long now = world.getTime();
        int selfId = player.getId();
        int targetId = packet.entityId();

        RegistryEntry<DamageType> type = packet.sourceType();
        LAST_TYPE.put(targetId, new TypeRecord(type, now));

        if (targetId == selfId) {
            lastSelfType = type;
            lastSelfTypeTick = now;
            return;
        }

        int causeId = packet.sourceCauseId();
        int directId = packet.sourceDirectId();
        boolean bySelf = causeId == selfId || directId == selfId;
        if (bySelf) {
            LAST_HIT_BY_SELF.put(targetId, now);
            LAST_DAMAGE_BY_SELF.put(targetId, now);
        } else {
            // Последний урон уже не наш — прямой зачёт убийства снимаем.
            LAST_DAMAGE_BY_SELF.remove(targetId);
        }

        Entity cause = causeId != -1 ? world.getEntityById(causeId) : null;
        Entity direct = directId != -1 ? world.getEntityById(directId) : null;

        Kind kind = null;
        if (direct instanceof EndCrystalEntity || cause instanceof EndCrystalEntity) {
            kind = Kind.CRYSTAL;
        } else if (direct instanceof AbstractMinecartEntity || cause instanceof AbstractMinecartEntity) {
            kind = Kind.CART;
        } else if (bySelf && type != null && type.matchesKey(DamageTypes.MACE_SMASH)) {
            kind = Kind.MACE;
        } else if (bySelf && player.getMainHandStack().isOf(Items.MACE)) {
            kind = Kind.MACE;
        }

        if (kind != null) {
            LAST_KIND.put(targetId, new KindRecord(kind, now));
        }

        trim(now);
    }

    public static void onEntityStatus(EntityStatusS2CPacket packet) {
        if (packet.getStatus() != 3) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientWorld world = mc.world;
        ClientPlayerEntity player = mc.player;
        if (world == null || player == null) {
            return;
        }
        ensureWorld(world);
        Entity entity = packet.getEntity(world);
        if (entity == null || entity.getId() == player.getId()) {
            return;
        }
        long now = world.getTime();
        int id = entity.getId();

        Long direct = LAST_DAMAGE_BY_SELF.get(id);
        Long recent = LAST_HIT_BY_SELF.get(id);
        boolean killedByMe = (direct != null && valid(direct, now, DAMAGE_WINDOW))
                || (recent != null && valid(recent, now, FALL_CREDIT_WINDOW));

        // Чужие смерти не озвучиваем вообще: только урон, засчитанный игроку.
        if (!killedByMe) {
            clear(id);
            return;
        }

        KindRecord record = LAST_KIND.remove(id);
        boolean special = record != null
                && valid(record.tick(), now, DAMAGE_WINDOW)
                && enabled(record.kind());

        // Любое убийство игрока: ближний бой, лук, зелье, взрыв, падение — неважно.
        if (entity instanceof PlayerEntity) {
            if (Config.get().playerKill) {
                KillSoundPlayer.play(mc);
            }
            clear(id);
            return;
        }

        if (special) {
            KillSoundPlayer.play(mc);
            clear(id);
            return;
        }

        TypeRecord typeRecord = LAST_TYPE.get(id);
        Long lastHit = LAST_HIT_BY_SELF.get(id);
        boolean fall = typeRecord != null
                && typeRecord.type() != null
                && typeRecord.type().matchesKey(DamageTypes.FALL)
                && valid(typeRecord.tick(), now, FALL_TYPE_WINDOW)
                && lastHit != null
                && valid(lastHit, now, FALL_CREDIT_WINDOW);
        if (fall && Config.get().fallKill) {
            KillSoundPlayer.play(mc);
        }
        clear(id);
    }

    public static void onHealthUpdate(HealthUpdateS2CPacket packet) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientWorld world = mc.world;
        if (world == null || mc.player == null) {
            return;
        }
        ensureWorld(world);
        if (packet.getHealth() > 0.0f) {
            ownFallPlayed = false;
            return;
        }
        if (ownFallPlayed) {
            return;
        }
        ownFallPlayed = true;
        if (!Config.get().ownFallDeath) {
            return;
        }
        long now = world.getTime();
        if (lastSelfType != null
                && lastSelfType.matchesKey(DamageTypes.FALL)
                && valid(lastSelfTypeTick, now, DAMAGE_WINDOW)) {
            KillSoundPlayer.play(mc);
        }
    }

    private static boolean enabled(Kind kind) {
        Config c = Config.get();
        return switch (kind) {
            case MACE -> c.maceKill;
            case CART -> c.minecartKill;
            case CRYSTAL -> c.crystalKill;
        };
    }

    private static boolean valid(long tick, long now, int window) {
        return now >= tick && now - tick <= window;
    }

    private static void clear(int id) {
        LAST_KIND.remove(id);
        LAST_TYPE.remove(id);
        LAST_HIT_BY_SELF.remove(id);
        LAST_DAMAGE_BY_SELF.remove(id);
    }

    private static void ensureWorld(ClientWorld world) {
        if (trackedWorld != world) {
            trackedWorld = world;
            LAST_KIND.clear();
            LAST_TYPE.clear();
            LAST_HIT_BY_SELF.clear();
            LAST_DAMAGE_BY_SELF.clear();
            lastSelfType = null;
            lastSelfTypeTick = Long.MIN_VALUE;
            ownFallPlayed = false;
        }
    }

    private static void trim(long now) {
        if (LAST_TYPE.size() < 512) {
            return;
        }
        Iterator<Map.Entry<Integer, TypeRecord>> types = LAST_TYPE.entrySet().iterator();
        while (types.hasNext()) {
            if (!valid(types.next().getValue().tick(), now, FALL_CREDIT_WINDOW)) {
                types.remove();
            }
        }
        LAST_KIND.entrySet().removeIf(e -> !valid(e.getValue().tick(), now, DAMAGE_WINDOW));
        LAST_HIT_BY_SELF.entrySet().removeIf(e -> !valid(e.getValue(), now, FALL_CREDIT_WINDOW));
        LAST_DAMAGE_BY_SELF.entrySet().removeIf(e -> !valid(e.getValue(), now, DAMAGE_WINDOW));
    }
}
