package dev.mordo.kairo.voidfx.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.render.PortalGlow;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.TheEndGatewayRenderer;
import net.minecraft.client.renderer.blockentity.state.EndGatewayRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.sugar.Local;
import java.util.Collection;

/** Portal glow: End gateways drawn as a deeper starfield (their beam stays Minecraft's). */
@Mixin(TheEndGatewayRenderer.class)
abstract class EndGatewayMixin {
	@WrapOperation(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/EndGatewayRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/TheEndGatewayRenderer;submitCube(Ljava/util/Collection;Lnet/minecraft/client/renderer/rendertype/RenderType;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"))
	private void kairo$glow(Collection<Direction> faces, RenderType type, PoseStack pose, SubmitNodeCollector collector, Operation<Void> original,
							@Local(argsOnly = true) EndGatewayRenderState state) {
		if (PortalGlow.end()) {
			PortalGlow.end(state.facesToShow, state.blockPos, 0, 1, pose, collector);
		} else {
			original.call(faces, type, pose, collector);
		}
	}
}
