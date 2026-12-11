package dev.mordo.kairo.gui.preview;

import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.mixin.AbstractContainerScreenAccessor;
import dev.mordo.kairo.mods.InventoryGlass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.jspecify.annotations.Nullable;

/** Your real inventory screen, drawn small (with the Inventory mod's glass panel when it's on). */
public final class InventoryPreview extends HudSlice {
	private @Nullable InventoryScreen screen;
	private int builtW;
	private int builtH;

	public InventoryPreview() {
		super(0.5f, 0.5f, -98, -93, 196, 186, 1.6f);
	}

	@Override
	public float previewHeight() {
		return 260;
	}

	@Override
	public String previewLabel() {
		return "PREVIEW · YOUR INVENTORY";
	}

	@Override
	protected void drawSlice(GuiGraphicsExtractor g, Minecraft mc) {
		if (screen == null || builtW != g.guiWidth() || builtH != g.guiHeight()) {
			screen = new InventoryScreen(mc.player);
			screen.init(g.guiWidth(), g.guiHeight());
			builtW = g.guiWidth();
			builtH = g.guiHeight();
		}
		InventoryGlass glass = ModuleManager.get(InventoryGlass.class);
		if (glass.activeFor(screen)) {
			AbstractContainerScreenAccessor c = (AbstractContainerScreenAccessor) screen;
			glass.drawPanel(g, c.kairo$leftPos(), c.kairo$topPos(), c.kairo$imageWidth(), c.kairo$imageHeight());
		}
		screen.extractRenderState(g, -1000, -1000, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
	}
}
