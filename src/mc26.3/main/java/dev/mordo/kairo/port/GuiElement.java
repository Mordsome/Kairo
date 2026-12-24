package dev.mordo.kairo.port;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

/** Something on the GUI that Kairo draws with a pipeline of its own. */
public interface GuiElement extends GuiElementRenderState {
	RenderPipeline drawnWith();

	@Override
	default RenderPipeline pipeline() {
		return drawnWith();
	}
}
