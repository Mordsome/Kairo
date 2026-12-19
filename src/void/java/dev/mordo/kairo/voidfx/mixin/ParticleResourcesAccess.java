package dev.mordo.kairo.voidfx.mixin;

import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A sky preview's own particle engine uses the game's particle sprites. */
@Mixin(ParticleEngine.class)
public interface ParticleResourcesAccess {
	@Accessor("resourceManager")
	ParticleResources kairo$resources();
}
