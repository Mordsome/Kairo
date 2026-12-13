package dev.mordo.kairo.voidfx.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.mordo.kairo.render.VoidClouds;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kairo Void's cloud styles. Minecraft (or Sodium) still builds the clouds; only the pipeline that colours them changes. */
@Mixin(CloudRenderer.class)
abstract class CloudRendererMixin {
	@Shadow
	private int prevCellX;
	@Shadow
	private int prevCellZ;
	@Shadow
	private CloudRenderer.@Nullable TextureData texture;

	@Inject(method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V", at = @At("TAIL"))
	private void kairo$prepare(int color, CloudStatus status, float height, int range, Vec3 camera, long time, float partial, CallbackInfo ci) {
		if (texture != null) {
			VoidClouds.prepare(texture.cells(), texture.width(), texture.height(), prevCellX, prevCellZ);
		}
	}

	@ModifyVariable(method = "render(Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;)V",
		at = @At("HEAD"), argsOnly = true)
	private RenderPipeline kairo$pipeline(RenderPipeline pipeline) {
		return VoidClouds.pipeline(pipeline);
	}

	@Inject(method = "render(Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;)V",
		at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;drawIndexed(IIIII)V"))
	private void kairo$bind(RenderPass pass, RenderPipeline pipeline, CallbackInfo ci) {
		VoidClouds.bind(pass, pipeline);
	}
}
