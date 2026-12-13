package dev.mordo.kairo.render;

import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The names of Kairo's constellations (void_sky.fsh draws the stars and lines): a name fades in under the one you
 * look straight at, when nothing stands in the way.
 */
public final class Constellations {
	/** Compass direction and height in degrees where each stands at midnight: the same numbers as in the shader. */
	private record One(String name, float azimuth, float height) {
	}

	private static final One[] ALL = {new One("The Ring", 0, 44), new One("The Blade", 52, 52), new One("The Crystal", 98, 34),
		new One("The Crown", 156, 48), new One("The Pearl", 214, 36), new One("The Totem", 285, 42)};
	private static final double LOOK = Math.cos(Math.toRadians(9));
	private static final float[] SHOWN = new float[ALL.length];
	private static float starAngle;
	private static float light;
	private static long last;

	private Constellations() {
	}

	/** The sky pass tells how far the stars have turned and how clearly they show (0..1). */
	static void sky(float angle, float strength) {
		starAngle = angle;
		light = strength;
	}

	/** Where a constellation stands now. The stars turn round the north-south line; at midnight they've gone half way. */
	private static Vec3 direction(One c) {
		double az = Math.toRadians(c.azimuth());
		double el = Math.toRadians(c.height());
		Vector3f w = new Vector3f((float) (Math.sin(az) * Math.cos(el)), (float) Math.sin(el), (float) (-Math.cos(az) * Math.cos(el)));
		w.rotateZ(starAngle - (float) Math.PI);
		return new Vec3(w.x, w.y, w.z);
	}

	/** For the visual tours: where one of them stands now. */
	public static Vec3 where(int i) {
		return direction(ALL[i]);
	}

	/** Every frame with the HUD: the names. */
	public static void draw(GuiGraphicsExtractor g) {
		VoidSettings s = VoidSettings.INSTANCE;
		Minecraft mc = Minecraft.getInstance();
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - last) / 1e9f);
		last = now;
		boolean on = Visuals.on() && s.constellations.isOn() && s.constellationNames.isOn() && light > 0.05f && mc.level != null && mc.player != null;
		float strength = light;
		light = 0; // until the next sky pass says otherwise
		if (!on) {
			return;
		}
		var camera = mc.gameRenderer.mainCamera();
		Vec3 eye = camera.position();
		Vec3 look = Vec3.directionFromRotation(camera.xRot(), camera.yRot());
		for (int i = 0; i < ALL.length; i++) {
			Vec3 dir = direction(ALL[i]);
			boolean looked = look.dot(dir) > LOOK && mc.level.clip(new ClipContext(eye, eye.add(dir.scale(96)), ClipContext.Block.VISUAL,
				ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS;
			SHOWN[i] = Math.clamp(SHOWN[i] + (looked ? dt * 1.4f : -dt * 2), 0, 1);
			if (SHOWN[i] <= 0.01f) {
				continue;
			}
			Vec3 ndc = mc.gameRenderer.projectPointToScreen(eye.add(dir.scale(100)));
			if (Math.abs(ndc.x) > 1.2 || Math.abs(ndc.y) > 1.2) {
				continue;
			}
			float x = (float) (ndc.x * 0.5 + 0.5) * g.guiWidth();
			float y = (float) (0.5 - ndc.y * 0.5) * g.guiHeight() + g.guiHeight() * 0.15f;
			float a = SHOWN[i] * SHOWN[i] * (3 - 2 * SHOWN[i]) * strength;
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, ALL[i].name(), x, y, 9, Colors.withAlpha(0xFFE6EEF6, 0.85f * a), Fonts.Align.CENTER, 1.2f, false);
		}
	}
}
