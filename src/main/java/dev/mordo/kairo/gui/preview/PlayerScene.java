package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.cosmetics.Cosmetics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Your player sprinting over a strip of floor that scrolls past, jumping now and then: for the aura, glyphs, player
 * trail, your look, footsteps, rush streaks and jump effects. The camera follows; what reacts to the movement goes to an
 * {@link Effects}, which draws with the code the world uses.
 */
public final class PlayerScene implements PreviewScene {
	/** Blocks per second (a sprint). */
	private static final float SPEED = 5.6f;
	/** A jump starts every 2.6 s and takes 0.6 s. */
	private static final float JUMP_EVERY = 2.6f;
	private static final float JUMP_TIME = 0.6f;
	private static final float JUMP_HEIGHT = 1.25f;
	private static final float JUMP_GAIN = 1.4f;

	/** Where the runner is this frame and what changed. */
	public record Runner(Vec3 feet, float yaw, boolean onGround, boolean sprinting, float dt, float time) {
	}

	public interface Effects {
		/** Draws the player ({@code draw}); things on the model (your look) wrap it. */
		default void player(AvatarRenderState state, Runnable draw) {
			draw.run();
		}

		void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, Runner runner);

		void reset();
	}

	private final @Nullable Effects effects;
	private final Block floor;
	private final ItemStackRenderState floorItem = new ItemStackRenderState();
	private static @Nullable Supplier<PlayerSkin> skin;
	private float lastTime = -1;
	private Vec3 feet = Vec3.ZERO;

	public PlayerScene(@Nullable Effects effects) {
		this(Blocks.POLISHED_DEEPSLATE, effects);
	}

	public PlayerScene(Block floor, @Nullable Effects effects) {
		this(floor, effects, true);
	}

	/** {@code runs} false: you stand still on a small floor (a totem popping). */
	public PlayerScene(Block floor, @Nullable Effects effects, boolean runs) {
		this.floor = floor;
		this.effects = effects;
		this.runs = runs;
	}

	private final boolean runs;

	@Override
	/** The camera follows the player, up into jumps too, so they stay in the frame. */
	public Vec3 target() {
		return new Vec3(feet.x, 0.95 + feet.y, 0);
	}

	/** The player fills most of the frame's height; a little floor round the feet. */
	@Override
	public float span() {
		return span;
	}

	private float span = 3.9f;

	/** A closer frame (the first start's finish: your player, big). */
	public PlayerScene span(float span) {
		this.span = span;
		return this;
	}

	@Override
	public void reset() {
		lastTime = -1;
		if (effects != null) {
			effects.reset();
		}
	}

	/** Where the feet are at {@code time}: along +x, up in a jump now and then. */
	private static Vec3 feetAt(float time) {
		float u = (time % JUMP_EVERY - (JUMP_EVERY - JUMP_TIME)) / JUMP_TIME;
		boolean up = u > 0 && u < 1;
		double y = up ? 4 * JUMP_HEIGHT * u * (1 - u) : 0;
		// A sprint-jump goes faster: each one gains JUMP_GAIN blocks.
		double gained = Math.floor(time / JUMP_EVERY) * JUMP_GAIN + (up ? u * JUMP_GAIN : u >= 1 ? JUMP_GAIN : 0);
		return new Vec3(time * SPEED + gained, y, 0);
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
		float dt = lastTime < 0 ? 0 : Math.clamp(time - lastTime, 0, 0.1f);
		lastTime = time;
		feet = runs ? feetAt(time) : Vec3.ZERO;
		boolean ground = feet.y < 1e-3;
		Minecraft mc = Minecraft.getInstance();

		// The floor: the blocks round the runner, so it seems to scroll past. None for air (or before Minecraft can make
		// items, outside a world on a first start).
		boolean floored = floor != net.minecraft.world.level.block.Blocks.AIR && floor.asItem().builtInRegistryHolder().areComponentsBound();
		if (floored) {
			mc.getItemModelResolver().updateForTopItem(floorItem, new ItemStack(floor), ItemDisplayContext.NONE, mc.level, null, 0);
		}
		int fx = (int) Math.floor(feet.x);
		for (int x = fx - 3; floored && x <= fx + 3; x++) {
			for (int z = -1; z <= 1; z++) {
				pose.pushPose();
				pose.translate((float) (x + 0.5 - cam.x), (float) (-0.5 - cam.y), (float) (z - cam.z));
				floorItem.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
				pose.popPose();
			}
		}

		AvatarRenderState state = avatar(time);
		{
			CameraRenderState camera = new CameraRenderState();
			Runnable draw = () -> {
				try {
					mc.getEntityRenderDispatcher().submit(state, camera, feet.x - cam.x, feet.y - cam.y, feet.z - cam.z, pose, collector);
				} catch (RuntimeException ignored) {
					// The skin can still be loading.
				}
			};
			if (effects != null) {
				effects.player(state, draw);
			} else {
				draw.run();
			}
		}
		if (effects != null) {
			// Facing +x is a yaw of -90 in Minecraft's terms.
			effects.submit(pose, collector, cam, new Runner(feet, -90, ground, runs, dt, time));
		}
	}

	/** Your player standing still, facing +x, for another scene. */
	public static AvatarRenderState you(float time) {
		Minecraft mc = Minecraft.getInstance();
		if (skin == null) {
			skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
		}
		AvatarRenderState state = new AvatarRenderState();
		state.entityType = EntityTypes.PLAYER;
		state.id = Cosmetics.PREVIEW_ID;
		state.skin = skin.get();
		state.ageInTicks = time * 20;
		state.boundingBoxWidth = 0.6f;
		state.boundingBoxHeight = 1.8f;
		state.eyeHeight = 1.62f;
		state.bodyRot = -90;
		state.yRot = 0;
		state.xRot = 0;
		state.lightCoords = 0xF000F0;
		state.shadowPieces.clear();
		Cosmetics cosmetics = Cosmetics.get();
		if (cosmetics.isEnabled()) {
			dev.mordo.kairo.cosmetics.Capes.apply(cosmetics, state);
		}
		return state;
	}

	private AvatarRenderState avatar(float time) {
		AvatarRenderState state = you(time);
		state.walkAnimationPos = runs ? time * SPEED * 1.5f : 0;
		state.walkAnimationSpeed = !runs ? 0 : feet.y < 1e-3 ? 1 : 0.4f;
		return state;
	}
}
