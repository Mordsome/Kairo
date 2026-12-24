package dev.mordo.kairo.voidfx.mixin;

import dev.mordo.kairo.render.TeleportFx;
import dev.mordo.kairo.render.XpGlow;
import dev.mordo.kairo.port.Game;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kairo Void listens in on what the game is told anyway: XP picked up, a new level, an ender pearl's teleport. */
@Mixin(ClientPacketListener.class)
abstract class VoidPacketMixin {
	@Unique
	private Vec3 kairo$before = Vec3.ZERO;

	@Inject(method = "handleTakeItemEntity", at = @At(value = "INVOKE", ordinal = 0,
		target = "Lnet/minecraft/client/multiplayer/ClientLevel;getEntity(I)Lnet/minecraft/world/entity/Entity;"))
	private void kairo$collect(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.level != null && Game.collector(packet) == mc.player.getId()) {
			XpGlow.collected(mc.level.getEntity(Game.collected(packet)));
		}
	}

	@Inject(method = "handleSetExperience", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/player/LocalPlayer;setExperienceValues(FII)V"))
	private void kairo$level(ClientboundSetExperiencePacket packet, CallbackInfo ci) {
		XpGlow.level(Minecraft.getInstance().player.experienceLevel, packet.getExperienceLevel());
	}

	@Inject(method = "handleMovePlayer", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;setValuesFromPositionPacket(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Z"))
	private void kairo$from(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
		kairo$before = Minecraft.getInstance().player.position();
	}

	@Inject(method = "handleMovePlayer", at = @At("RETURN"))
	private void kairo$to(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
		var player = Minecraft.getInstance().player;
		if (player != null) {
			TeleportFx.moved(kairo$before, player.position());
		}
	}
}
