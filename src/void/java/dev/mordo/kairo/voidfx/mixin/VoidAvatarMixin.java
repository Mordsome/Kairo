package dev.mordo.kairo.voidfx.mixin;

import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.render.Visuals;
import dev.mordo.kairo.render.VoidLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Kairo Void on your own player: "Your look: Outline", and your own nametag in third person. */
@Mixin(AvatarRenderer.class)
abstract class VoidAvatarMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
		at = @At("TAIL"))
	private void kairo$look(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		VoidLook.extract(state); // your own player only
	}

	/** "Your own nametag in F5": vanilla never shows your own name; this shows it in third person. */
	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z", at = @At("HEAD"), cancellable = true)
	private void kairo$ownName(Avatar entity, double distance, CallbackInfoReturnable<Boolean> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (entity == mc.player && Visuals.on() && VoidSettings.INSTANCE.ownNametag.isOn()
			&& !mc.options.getCameraType().isFirstPerson() && !entity.isInvisible()) {
			cir.setReturnValue(true);
		}
	}
}
