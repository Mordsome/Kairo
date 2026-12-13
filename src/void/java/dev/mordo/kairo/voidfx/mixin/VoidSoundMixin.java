package dev.mordo.kairo.voidfx.mixin;

import dev.mordo.kairo.render.ShieldFlare;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A fully blocked hit tells the client nothing but its sound: that's what the shield flare goes by. */
@Mixin(ClientLevel.class)
abstract class VoidSoundMixin {
	@Inject(method = "playSeededSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V", at = @At("HEAD"))
	private void kairo$block(@Nullable Entity except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume,
							 float pitch, long seed, CallbackInfo ci) {
		if (sound.value().location().equals(SoundEvents.SHIELD_BLOCK.value().location())) {
			ShieldFlare.blockSound((ClientLevel) (Object) this, x, y, z);
		}
	}

	@Inject(method = "playSeededSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V",
		at = @At("HEAD"))
	private void kairo$blockOn(@Nullable Entity except, Entity on, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed, CallbackInfo ci) {
		if (sound.value().location().equals(SoundEvents.SHIELD_BLOCK.value().location())) {
			ShieldFlare.blockSound((ClientLevel) (Object) this, on.getX(), on.getY(), on.getZ());
		}
	}
}
