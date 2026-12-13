package dev.mordo.kairo.voidfx.mixin;

import dev.mordo.kairo.render.VoidSky;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Improved Transparency only: the depth of solid things is kept before Minecraft draws the see-through ones (see VoidSky). */
@Mixin(LevelRenderer.class)
abstract class LevelOitMixin {
	@Inject(method = "executeOit", at = @At("HEAD"))
	private void kairo$keepSolidDepth(CallbackInfo ci) {
		VoidSky.beforeOit();
	}
}
