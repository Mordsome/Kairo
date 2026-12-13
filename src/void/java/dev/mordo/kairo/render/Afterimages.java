package dev.mordo.kairo.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.VoidSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;

/** Player trail "Afterimage": see-through copies of you, as you were, fading out behind you while you sprint. */
public final class Afterimages {
	private record Ghost(AvatarRenderState state, Vec3 at, long time) {
	}

	/** Blocks between two copies. */
	private static final double GAP = 0.95;
	private final Deque<Ghost> ghosts = new ArrayDeque<>();
	private static int drawing;

	public static boolean on() {
		return Visuals.on() && VoidSettings.INSTANCE.playerTrail.get() == VoidSettings.TrailStyle.AFTERIMAGE && !VoidComfort.pvp();
	}

	/** The colour (with how solid it is) of the copy being drawn now, or 0. */
	static int drawing() {
		return drawing;
	}

	/** Your own player in the world, this frame. */
	public void world(Minecraft mc, LocalPlayer player, Vec3 feet, float partial) {
		if (!on() || mc.options.getCameraType().isFirstPerson() || player.isInvisible() || player.isSpectator()) {
			ghosts.clear();
			return;
		}
		if (player.isSprinting() && wants(feet) && mc.getEntityRenderDispatcher().extractEntity(player, partial) instanceof AvatarRenderState state) {
			add(state, feet);
		}
	}

	public boolean wants(Vec3 feet) {
		return ghosts.isEmpty() || ghosts.peekLast().at().distanceToSqr(feet) > GAP * GAP;
	}

	public void add(AvatarRenderState state, Vec3 feet) {
		state.nameTag = null;
		state.scoreText = null;
		state.shadowPieces.clear();
		state.leashStates = null;
		state.displayFireAnimation = false;
		state.outlineColor = EntityRenderState.NO_OUTLINE;
		ghosts.addLast(new Ghost(state, feet, System.nanoTime()));
		while (ghosts.size() > 24) {
			ghosts.removeFirst();
		}
	}

	public void clear() {
		ghosts.clear();
	}

	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, Vec3 feet, float t) {
		VoidSettings s = VoidSettings.INSTANCE;
		float keep = s.trailLength.floatValue();
		long now = System.nanoTime();
		ghosts.removeIf(g -> (now - g.time()) / 1e9f > keep);
		CameraRenderState camera = new CameraRenderState();
		for (Ghost g : ghosts) {
			float k = (now - g.time()) / 1e9f / keep;
			// The newest one would sit right on you.
			float near = (float) Math.clamp((g.at().distanceTo(feet) - 0.35) / 0.6, 0, 1);
			float a = 0.95f * (1 - k) * near;
			if (a < 0.02f) {
				continue;
			}
			drawing = Colors.withAlpha(VoidColors.color(s.trailColor.get(), k, t), a);
			boolean spectator = g.state().isSpectator;
			g.state().isSpectator = true; // only while it's handed over: the body alone, without armour or things in hand
			try {
				Minecraft.getInstance().getEntityRenderDispatcher().submit(g.state(), camera, g.at().x - cam.x, g.at().y - cam.y, g.at().z - cam.z, pose, collector);
			} catch (RuntimeException ignored) {
				// The skin can still be loading.
			} finally {
				g.state().isSpectator = spectator;
				drawing = 0;
			}
		}
	}
}
