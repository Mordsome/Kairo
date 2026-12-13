package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.mordo.kairo.render.BowCharge;
import dev.mordo.kairo.render.EventLights;
import dev.mordo.kairo.render.ShieldFlare;
import dev.mordo.kairo.render.VoidActionFx;
import dev.mordo.kairo.render.VoidColors;
import dev.mordo.kairo.render.VoidGlow;
import dev.mordo.kairo.render.VoidWorldFx;
import dev.mordo.kairo.render.XpMotionState;
import dev.mordo.kairo.core.VoidSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ExperienceOrbRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** The little 3D scenes of the visuals added in 0.5.0. Each draws with the code the world uses, in a world of its own. */
public final class VoidScenes {
	private VoidScenes() {
	}

	/** What they share: this row's settings, their own effects world, and drawing an entity or the lights. */
	private abstract static class Scene implements PreviewScene {
		final PreviewShow show;
		final PreviewWorld world = new PreviewWorld();
		final Floor floor = new Floor();
		float last = -1;

		Scene(PreviewShow show) {
			this.show = show;
		}

		/** Seconds since the last frame; 0 on the first. */
		float step(float time) {
			float dt = last < 0 ? 0 : Math.clamp(time - last, 0, 0.1f);
			last = time;
			return dt;
		}

		/** True when {@code time} has just passed a multiple of {@code every} (plus {@code at}). */
		static boolean passed(float time, float dt, float every, float at) {
			return dt > 0 && Math.floor((time - at) / every) > Math.floor((time - dt - at) / every);
		}

		void inside(Runnable run) {
			show.during(() -> world.within(run));
		}

		void lights(PoseStack pose, SubmitNodeCollector collector, Vec3 cam) {
			collector.submitCustomGeometry(pose, VoidGlow.type(), (p, b) -> inside(() -> VoidActionFx.lights(p, b, cam, VoidWorldFx.now(), false)));
		}

		static void entity(PoseStack pose, SubmitNodeCollector collector, EntityRenderState state, Vec3 at, Vec3 cam) {
			CameraRenderState camera = new CameraRenderState();
			Vec3 to = cam.subtract(at);
			camera.orientation = new org.joml.Quaternionf().rotationYXZ((float) Math.atan2(to.x, to.z), (float) -Math.asin(to.y / Math.max(1e-4, to.length())), 0);
			try {
				Minecraft.getInstance().getEntityRenderDispatcher().submit(state, camera, at.x - cam.x, at.y - cam.y, at.z - cam.z, pose, collector);
			} catch (RuntimeException ignored) {
				// Still loading: nothing this frame.
			}
		}

		/** Minecraft can't make items before the first world. */
		static boolean ready(Item item) {
			return item.builtInRegistryHolder().areComponentsBound();
		}

		@Override
		public void reset() {
			last = -1;
			world.clear();
		}
	}

	private static AvatarRenderState you(float time) {
		return PlayerScene.you(time);
	}

	// ---- shield ----

	/** A raised shield from the side you see it: hits land on it here and there. */
	public static PreviewScene shield(PreviewShow show) {
		return new Scene(show) {
			private final ShieldFlare.State state = new ShieldFlare.State();
			private final ItemStackRenderState item = new ItemStackRenderState();
			private final float[][] hits = {{-0.6f, 0.45f}, {0.5f, 0.1f}, {0, -0.5f}};
			private int next;

			@Override
			public boolean turns() {
				return false;
			}

			@Override
			public float[] view() {
				return new float[] {0, 0};
			}

			@Override
			public Vec3 target() {
				return Vec3.ZERO;
			}

			@Override
			public float span() {
				return 2.5f;
			}

			@Override
			public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
				float dt = step(time);
				if (!ready(Items.SHIELD)) {
					return;
				}
				if (passed(time, dt, 1.5f, 0.7f)) {
					float[] h = hits[next++ % hits.length];
					state.hit(h[0], h[1]);
				}
				Minecraft mc = Minecraft.getInstance();
				mc.getItemModelResolver().updateForTopItem(item, new ItemStack(Items.SHIELD), ItemDisplayContext.NONE, mc.level, null, 0);
				pose.pushPose();
				pose.translate((float) -cam.x, (float) -cam.y, (float) -cam.z);
				// Its front towards you, swaying a little.
				Vec3 to = cam.normalize();
				pose.rotate(Axis.YP, (float) (Math.atan2(to.x, to.z) + Math.PI + 0.3 * Math.sin(time * 0.8)));
				pose.translate(0.5f, 0.5f, 0.5f); // an item is drawn round its block's middle
				item.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
				show.during(() -> ShieldFlare.draw(pose, collector, item, state, true));
				pose.popPose();
			}

			@Override
			public void reset() {
				super.reset();
				state.clear();
			}
		};
	}

	// ---- bow ----

	/** Someone drawing a bow: Minecraft picks the bow's picture by who holds it and for how long. */
	private static final class Archer extends ArmorStand {
		private final ItemStack bow;
		private int ticks;

		Archer(Level level, ItemStack bow) {
			super(level, 0, 0, 0);
			this.bow = bow;
		}

		@Override
		public boolean isUsingItem() {
			return ticks > 0;
		}

		@Override
		public ItemStack getUseItem() {
			return ticks > 0 ? bow : ItemStack.EMPTY;
		}

		@Override
		public int getUseItemRemainingTicks() {
			return bow.getUseDuration(this) - ticks;
		}
	}

	/** A bow in your right hand, drawn, held and let go, as you see it yourself. */
	public static PreviewScene bow(PreviewShow show) {
		return new Scene(show) {
			private static final float LOOP = 2.7f;
			private static final float LET_GO = 1.75f;
			private final BowCharge.State state = new BowCharge.State();
			private final ItemStackRenderState item = new ItemStackRenderState();
			private @Nullable ItemStack bow;
			private @Nullable Archer archer;

			@Override
			public boolean turns() {
				return false;
			}

			@Override
			public com.mojang.blaze3d.platform.Lighting.Entry lighting() {
				return com.mojang.blaze3d.platform.Lighting.Entry.ITEMS_3D;
			}

			@Override
			public float[] view() {
				return new float[] {68, 12};
			}

			@Override
			public Vec3 target() {
				return new Vec3(0.3, -0.16, -0.95);
			}

			@Override
			public float span() {
				return 1.9f;
			}

			@Override
			public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
				if (!ready(Items.BOW)) {
					return;
				}
				Minecraft mc = Minecraft.getInstance();
				if (bow == null) {
					bow = new ItemStack(Items.BOW);
				}
				if (mc.level != null && (archer == null || archer.level() != mc.level)) {
					archer = new Archer(mc.level, bow);
				}
				float k = time % LOOP;
				float ticks = k < 0.35f || k > LET_GO ? 0 : (k - 0.35f) * 20;
				float power = BowCharge.power(ticks);
				if (archer != null) {
					archer.ticks = (int) ticks;
				}
				mc.getItemModelResolver().updateForTopItem(item, bow, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, mc.level, mc.level == null ? null : archer, 0);
				pose.pushPose();
				pose.translate((float) -cam.x, (float) -cam.y, (float) -cam.z);
				pose.translate(0.56f, -0.52f, -0.72f);
				if (ticks > 0) {
					// How Minecraft holds a bow being drawn.
					pose.translate(-0.2785682f, 0.18344387f, 0.15731531f);
					pose.rotate(Axis.XP, (float) Math.toRadians(-13.935));
					pose.rotate(Axis.YP, (float) Math.toRadians(35.3));
					pose.rotate(Axis.ZP, (float) Math.toRadians(-9.785));
					pose.translate(0, 0, power * 0.04f);
					pose.scale(1, 1, 1 + power * 0.2f);
					pose.rotate(Axis.YP, (float) Math.toRadians(-45));
				}
				item.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
				show.during(() -> BowCharge.draw(pose, collector, item, state, power, false, false));
				pose.popPose();
			}

			@Override
			public void reset() {
				super.reset();
				state.clear();
				archer = null; // it holds on to the level
			}
		};
	}

	// ---- mace ----

	/** You fall on a zombie with a mace. */
	public static PreviewScene smash(PreviewShow show) {
		return new Scene(show) {
			private static final float LOOP = 3.2f;
			private static final float HIT = 0.95f;
			private @Nullable ItemStack mace;

			@Override
			public Vec3 target() {
				return new Vec3(0.2, 1.25, 0);
			}

			@Override
			public float span() {
				return 6.2f;
			}

			@Override
			public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
				float dt = step(time);
				if (!ready(Items.MACE)) {
					return;
				}
				floor.floor(pose, collector, cam, Blocks.POLISHED_DEEPSLATE, -3, -2, 2, 2);
				float k = time % LOOP;
				Vec3 feet = new Vec3(0, 0, 0);
				if (passed(time, dt, LOOP, HIT)) {
					EventLights.Ground ground = (x, z) -> x > -3 && x < 3 && z > -2 && z < 3 ? 0 : Double.NaN;
					inside(() -> VoidActionFx.scope.events.slam(feet, 8, ground));
				}
				// The zombie: hurt, knocked over, then back.
				if (k < HIT + 0.9f || k > LOOP - 0.25f) {
					ZombieRenderState z = new ZombieRenderState();
					z.entityType = EntityTypes.ZOMBIE;
					z.ageInTicks = time * 20;
					z.boundingBoxWidth = 0.6f;
					z.boundingBoxHeight = 1.95f;
					z.eyeHeight = 1.74f;
					z.bodyRot = -90;
					z.scale = 1;
					z.ageScale = 1;
					z.pose = Pose.STANDING;
					z.lightCoords = 0xF000F0;
					boolean down = k >= HIT && k < HIT + 0.9f;
					z.hasRedOverlay = down;
					z.deathTime = down ? Math.min(20, (k - HIT) * 22) : 0;
					entity(pose, collector, z, feet, cam);
				}
				// You: down from above, then standing beside it.
				float fall = Math.max(0, 1 - k / (HIT + 0.08f));
				double y = k < HIT + 0.08f ? 5.2 * (1 - (1 - fall) * (1 - fall)) : 0;
				AvatarRenderState you = you(time);
				you.bodyRot = 90; // facing the zombie
				if (mace == null) {
					mace = new ItemStack(Items.MACE);
				}
				Minecraft mc = Minecraft.getInstance();
				you.rightHandItemStack = mace;
				mc.getItemModelResolver().updateForTopItem(you.rightHandItemState, mace, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, mc.level, null, 0);
				float swing = (k - HIT + 0.12f) / 0.32f;
				if (swing > 0 && swing < 1) {
					you.swingAnimation = swing;
				}
				entity(pose, collector, you, new Vec3(1.15, y, 0), cam);
				lights(pose, collector, cam);
			}
		};
	}

	// ---- respawn ----

	/** You, coming back in a beam of light. */
	public static PreviewScene respawn(PreviewShow show) {
		return new Scene(show) {
			private static final float LOOP = 3.1f;

			@Override
			public Vec3 target() {
				return new Vec3(0, 1.2, 0);
			}

			@Override
			public float span() {
				return 4.4f;
			}

			@Override
			public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
				float dt = step(time);
				if (!ready(Blocks.GRASS_BLOCK.asItem())) {
					return;
				}
				floor.floor(pose, collector, cam, Blocks.GRASS_BLOCK, -1, -1, 1, 1);
				if (passed(time, dt, LOOP, 0.5f)) {
					inside(() -> VoidActionFx.scope.events.beam(new Vec3(0.5, 0, 0.5), 0));
				}
				if (time % LOOP > 0.6f || time > LOOP) {
					entity(pose, collector, you(time), new Vec3(0.5, 0, 0.5), cam);
				}
				lights(pose, collector, cam);
			}
		};
	}

	// ---- XP ----

	/** Orbs flying to you and, now and then, a new level. */
	public static PreviewScene orbs(PreviewShow show) {
		return new Scene(show) {
			private static final float LOOP = 2.6f;
			private static final int N = 8;
			private static final Vec3 YOU = new Vec3(0.5, 0, 0.5);

			@Override
			public Vec3 target() {
				return new Vec3(0.5, 0.85, 0.5);
			}

			@Override
			public float span() {
				return 4.2f;
			}

			private Vec3 at(int i, float k) {
				double a = i * 2.4 + 0.6;
				double r = 1.9 * (1 - k * k * k) + 0.15;
				return YOU.add(Math.cos(a + k * 1.2) * r, 0.1 + k * k * 0.85 + 0.16 * Math.abs(Math.sin(k * 5)), Math.sin(a + k * 1.2) * r);
			}

			@Override
			public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
				float dt = step(time);
				if (!ready(Blocks.GRASS_BLOCK.asItem())) {
					return;
				}
				floor.floor(pose, collector, cam, Blocks.GRASS_BLOCK, -1, -1, 1, 1);
				entity(pose, collector, you(time), YOU, cam);
				for (int i = 0; i < N; i++) {
					float start = i * LOOP / N;
					float k = (time + start) % LOOP / LOOP;
					Vec3 at = at(i, k);
					if (passed(time + start, dt, LOOP, 0)) {
						Vec3 end = at(i, 1);
						inside(() -> {
							if (VoidSettings.INSTANCE.xpStyle.get() != VoidSettings.XpStyle.VANILLA) {
								VoidActionFx.scope.events.sparkle(end);
							}
						});
					}
					ExperienceOrbRenderState orb = new ExperienceOrbRenderState();
					orb.entityType = EntityTypes.EXPERIENCE_ORB;
					orb.ageInTicks = time * 20 + i * 7;
					orb.icon = 1 + i;
					orb.lightCoords = 0xF000F0;
					((XpMotionState) orb).kairo$setMotion(at(i, Math.min(1, k + 0.02f)).subtract(at));
					show.during(() -> entity(pose, collector, orb, at, cam));
				}
				if (passed(time, dt, 3.4f, 1)) {
					inside(() -> {
						if (VoidSettings.INSTANCE.xpLevelRing.isOn()) {
							VoidActionFx.scope.events.levelUp(YOU);
						}
					});
				}
				lights(pose, collector, cam);
			}
		};
	}

	// ---- elytra ----

	/** You gliding, with a firework now and then. */
	public static PreviewScene glide(PreviewShow show) {
		return new Scene(show) {
			private static final float SPEED = 11;
			private Vec3 feet = Vec3.ZERO;
			private @Nullable ItemStack wings;

			@Override
			public Vec3 target() {
				return new Vec3(feet.x - 0.6, feet.y + 0.3, feet.z);
			}

			@Override
			public float span() {
				return 6.4f;
			}

			@Override
			public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
				float dt = step(time);
				if (!ready(Items.ELYTRA)) {
					return;
				}
				if (wings == null) {
					wings = new ItemStack(Items.ELYTRA);
				}
				feet = new Vec3(time * SPEED, 0.35 * Math.sin(time * 1.3), 0.5 * Math.sin(time * 0.9));
				Vec3 look = new Vec3(SPEED, 0.35 * 1.3 * Math.cos(time * 1.3), 0.5 * 0.9 * Math.cos(time * 0.9)).normalize();
				AvatarRenderState you = you(time);
				you.isFallFlying = true;
				you.fallFlyingTimeInTicks = 40;
				you.chestEquipment = wings;
				you.elytraRotX = 0.349f;
				you.elytraRotY = 0;
				you.elytraRotZ = -1.45f;
				you.xRot = (float) -Math.toDegrees(Math.asin(look.y));
				entity(pose, collector, you, feet, cam);
				inside(() -> {
					VoidActionFx.scope.elytra.glide(1, feet, look, 40, 1);
					if (passed(time, dt, 3.2f, 1.2f)) {
						VoidActionFx.scope.elytra.boost(feet, look);
					}
				});
				lights(pose, collector, cam);
			}
		};
	}

	// ---- teleport ----

	/** You, taken from one side to the other and back. */
	public static PreviewScene teleport(PreviewShow show) {
		return new Scene(show) {
			private static final float EVERY = 1.9f;

			@Override
			public Vec3 target() {
				return new Vec3(0.5, 0.95, 0.5);
			}

			@Override
			public float span() {
				return 5.2f;
			}

			private Vec3 at(int n) {
				return new Vec3(0.5, 0, n % 2 == 0 ? -0.9 : 1.9);
			}

			@Override
			public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
				float dt = step(time);
				if (!ready(Blocks.POLISHED_DEEPSLATE.asItem())) {
					return;
				}
				floor.floor(pose, collector, cam, Blocks.POLISHED_DEEPSLATE, -1, -2, 1, 2);
				int n = (int) (time / EVERY);
				if (passed(time, dt, EVERY, 0)) {
					inside(() -> VoidActionFx.scope.events.warp(at(n + 1), at(n),
						VoidColors.color(VoidSettings.INSTANCE.teleportColor.get(), 0.3f, VoidWorldFx.now())));
				}
				entity(pose, collector, you(time), at(n), cam);
				lights(pose, collector, cam);
			}
		};
	}

	// ---- several in turn ----

	/** A row whose parts need different scenes: the ones that are on (all of them if none is), one after another. */
	public static final class InTurn implements PreviewScene {
		private record Part(PreviewScene scene, BooleanSupplier on, float seconds) {
		}

		private final List<Part> parts = new ArrayList<>();
		private @Nullable Part now;
		private float since;

		public InTurn add(PreviewScene scene, float seconds, BooleanSupplier on) {
			parts.add(new Part(scene, on, seconds));
			return this;
		}

		private Part now() {
			return now == null ? parts.getFirst() : now;
		}

		@Override
		public Vec3 target() {
			return now().scene().target();
		}

		@Override
		public float span() {
			return now().scene().span();
		}

		@Override
		public boolean turns() {
			return now().scene().turns();
		}

		@Override
		public com.mojang.blaze3d.platform.Lighting.Entry lighting() {
			return now().scene().lighting();
		}

		@Override
		public float[] view() {
			return now().scene().view();
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
			now().scene().submit(pose, collector, cam, Math.max(0, time - since));
			// The next one takes over from the next frame, so the camera is already on it.
			List<Part> on = parts.stream().filter(p -> p.on().getAsBoolean()).toList();
			if (on.isEmpty()) {
				on = parts;
			}
			int i = on.indexOf(now());
			if (now == null || i < 0 || on.size() > 1 && time - since > now.seconds()) {
				Part next = on.get((i + 1) % on.size());
				if (next != now) {
					now().scene().reset();
					now = next;
					since = time;
				}
			}
		}

		@Override
		public void overlay(net.minecraft.client.gui.GuiGraphicsExtractor g, Projector projector, float x, float y, float w, float h, float time) {
			now().scene().overlay(g, projector, x, y, w, h, Math.max(0, time - since));
		}

		@Override
		public void reset() {
			parts.forEach(p -> p.scene().reset());
			now = null;
			since = 0;
		}
	}
}
