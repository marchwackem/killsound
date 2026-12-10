package march.killsound.mixin;

import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.HealthUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import march.killsound.KillEvents;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    @Inject(method = "onEntityDamage", at = @At("TAIL"))
    private void killsound$onEntityDamage(EntityDamageS2CPacket packet, CallbackInfo ci) {
        KillEvents.onEntityDamage(packet);
    }

    @Inject(method = "onEntityStatus", at = @At("TAIL"))
    private void killsound$onEntityStatus(EntityStatusS2CPacket packet, CallbackInfo ci) {
        KillEvents.onEntityStatus(packet);
    }

    @Inject(method = "onHealthUpdate", at = @At("TAIL"))
    private void killsound$onHealthUpdate(HealthUpdateS2CPacket packet, CallbackInfo ci) {
        KillEvents.onHealthUpdate(packet);
    }
}
