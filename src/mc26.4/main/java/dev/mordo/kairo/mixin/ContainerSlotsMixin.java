package dev.mordo.kairo.mixin;

import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.mods.InventoryGlass;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Inventory mod: the client's slot cells, drawn under the hover highlight and the items. */
@Mixin(AbstractContainerScreen.class)
abstract class ContainerSlotsMixin {
	@Shadow
	protected int leftPos;
	@Shadow
	protected int topPos;

	@Inject(method = "extractSlots", at = @At("HEAD"))
	private void kairo$slotCells(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		InventoryGlass glass = ModuleManager.get(InventoryGlass.class);
		if (glass.activeFor(this)) {
			// 26.4 draws its slots in the screen's coordinates; the cells are placed in the container's.
			graphics.pose().pushMatrix();
			graphics.pose().translate(leftPos, topPos);
			glass.drawSlots(graphics, ((AbstractContainerScreen<?>) (Object) this).getMenu().slots);
			graphics.pose().popMatrix();
		}
	}
}
