package dev.mordo.kairo.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.mods.InventoryGlass;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.ItemTabButton;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Inventory mod: the creative menu's tabs (buttons of their own in 26.4) become glass tabs that belong to the glass panel. */
@Mixin(ItemTabButton.class)
abstract class CreativeTabsMixin {
	@WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void kairo$glassTab(GuiGraphicsExtractor g, GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h, Operation<Void> original) {
		InventoryGlass glass = ModuleManager.get(InventoryGlass.class);
		// The recipe book has tabs like these too: those stay Minecraft's.
		if (!glass.isEnabled() || !sprite.getPath().startsWith("container/creative_inventory/tab_")) {
			original.call(g, pipeline, sprite, x, y, w, h);
			return;
		}
		glass.drawTab(g, x, y, w, h, sprite.getPath().contains("tab_top"), ((ItemTabButton) (Object) this).isSelected());
	}
}
