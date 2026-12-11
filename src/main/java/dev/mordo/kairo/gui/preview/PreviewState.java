package dev.mordo.kairo.gui.preview;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.jspecify.annotations.Nullable;

/** One frame of a 3D preview: which scene, from where, at what time, and where on the screen. */
record PreviewState(PreviewScene scene, float yaw, float pitch, float time, int x0, int y0, int x1, int y1, float scale,
					@Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements PictureInPictureRenderState {
}
