package dev.mordo.kairo.port;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

import java.util.IdentityHashMap;
import java.util.Map;

/** Something on the GUI that Kairo draws with a pipeline of its own. */
public interface GuiElement extends GuiElementRenderState {
	/** 26.4's GUI wants its own kind of pipeline: one for each of Kairo's, made once. */
	Map<RenderPipeline, GuiPipeline> KNOWN = new IdentityHashMap<>();

	RenderPipeline drawnWith();

	@Override
	default GuiPipeline pipeline() {
		RenderPipeline ours = drawnWith();
		GuiPipeline known = KNOWN.get(ours);
		if (known == null) {
			known = GuiPipeline.of(() -> ours);
			KNOWN.put(ours, known);
		}
		return known;
	}
}
