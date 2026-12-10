package dev.mordo.kairo.voidfx.mixin;

import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.render.Visuals;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Kairo Void: the energy slash replaces vanilla's grey sweep particle (only the picture; the sweep still hits), and more crit sparks. */
@Mixin(ParticleEngine.class)
abstract class VoidParticleMixin {
	@Shadow
	public abstract void createTrackingEmitter(Entity entity, ParticleOptions particle, int lifeTime);

	@Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
	private void kairo$noSweep(ParticleOptions options, double x, double y, double z, double xa, double ya, double za,
								 CallbackInfoReturnable<Particle> cir) {
		if (options.getType() == ParticleTypes.SWEEP_ATTACK && Visuals.on() && VoidSettings.INSTANCE.slashes.isOn()) {
			cir.setReturnValue(null);
		}
	}

	/** "Crit sparks": more crit and magic sparks on hits. */
	@Inject(method = "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;)V", at = @At("HEAD"))
	private void kairo$moreCrits(Entity entity, ParticleOptions particle, CallbackInfo ci) {
		if (!Visuals.on() || (particle.getType() != ParticleTypes.CRIT && particle.getType() != ParticleTypes.ENCHANTED_HIT)) {
			return;
		}
		int extra = Math.round(VoidSettings.INSTANCE.particleBoost.floatValue()) - 1;
		for (int i = 0; i < extra; i++) {
			createTrackingEmitter(entity, particle, 3);
		}
	}
}
