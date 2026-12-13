package dev.mordo.kairo.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.mordo.kairo.core.VoidSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Portal glow on Nether portals, End portals and gateways. A Nether portal is part of the terrain (which Sodium draws its own way), so the vortex is a
 * layer just in front of it: the portals near you are looked up once a second, and only while this is on.
 */
public final class PortalGlow {
	/** One portal: its middle, half its width and height, and which way it runs. */
	private record Portal(Vec3 middle, float halfWidth, float halfHeight, boolean alongX, List<BlockPos> blocks) {
	}

	private static final int CHUNKS = 4;
	private static final int UP_DOWN = 40;
	private static final double FADE_FROM = 44;
	private static final double FADE_TO = 60;
	private static List<Portal> portals = List.of();
	private static int wait;
	private static @Nullable RenderType type;

	private PortalGlow() {
	}

	public static boolean nether() {
		return Visuals.on() && VoidSettings.INSTANCE.netherGlow.isOn();
	}

	public static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null || !nether()) {
			portals = List.of();
			wait = 0;
			return;
		}
		ClientLevel level = mc.level;
		// A portal that broke goes at once, the rest are looked for again every second.
		if (!portals.isEmpty()) {
			portals = portals.stream().filter(p -> p.blocks().stream().allMatch(b -> level.getBlockState(b).is(Blocks.NETHER_PORTAL))).toList();
		}
		if (--wait <= 0) {
			wait = 20;
			portals = find(level, mc.player.blockPosition());
		}
	}

	private static List<Portal> find(ClientLevel level, BlockPos near) {
		Set<BlockPos> found = new HashSet<>();
		int cx = SectionPos.blockToSectionCoord(near.getX());
		int cz = SectionPos.blockToSectionCoord(near.getZ());
		for (int x = cx - CHUNKS; x <= cx + CHUNKS; x++) {
			for (int z = cz - CHUNKS; z <= cz + CHUNKS; z++) {
				if (!level.hasChunk(x, z)) {
					continue;
				}
				LevelChunk chunk = level.getChunk(x, z);
				LevelChunkSection[] sections = chunk.getSections();
				for (int i = 0; i < sections.length; i++) {
					int y0 = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
					LevelChunkSection section = sections[i];
					if (y0 > near.getY() + UP_DOWN || y0 + 16 < near.getY() - UP_DOWN || section.hasOnlyAir()
						|| !section.maybeHas(s -> s.is(Blocks.NETHER_PORTAL))) {
						continue;
					}
					for (int b = 0; b < 4096; b++) {
						if (section.getBlockState(b & 15, b >> 8, (b >> 4) & 15).is(Blocks.NETHER_PORTAL)) {
							found.add(new BlockPos((x << 4) + (b & 15), y0 + (b >> 8), (z << 4) + ((b >> 4) & 15)));
						}
					}
				}
			}
		}
		List<Portal> out = new ArrayList<>();
		while (!found.isEmpty() && out.size() < 16) {
			out.add(portal(level, found, found.iterator().next()));
		}
		return List.copyOf(out);
	}

	/** Takes the portal that {@code first} is part of out of {@code found}. */
	private static Portal portal(ClientLevel level, Set<BlockPos> found, BlockPos first) {
		boolean alongX = level.getBlockState(first).getValue(NetherPortalBlock.AXIS) == Direction.Axis.X;
		Direction[] ways = {Direction.UP, Direction.DOWN, alongX ? Direction.EAST : Direction.SOUTH, alongX ? Direction.WEST : Direction.NORTH};
		ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(first));
		found.remove(first);
		List<BlockPos> blocks = new ArrayList<>();
		BlockPos lo = first;
		BlockPos hi = first;
		while (!open.isEmpty()) {
			BlockPos at = open.poll();
			blocks.add(at);
			lo = BlockPos.min(lo, at);
			hi = BlockPos.max(hi, at);
			for (Direction d : ways) {
				BlockPos next = at.relative(d);
				if (found.remove(next)) {
					open.add(next);
				}
			}
		}
		Vec3 middle = new Vec3((lo.getX() + hi.getX() + 1) / 2.0, (lo.getY() + hi.getY() + 1) / 2.0, (lo.getZ() + hi.getZ() + 1) / 2.0);
		float width = (alongX ? hi.getX() - lo.getX() : hi.getZ() - lo.getZ()) + 1;
		return new Portal(middle, width / 2, (hi.getY() - lo.getY() + 1) / 2f, alongX, blocks);
	}

	private static RenderType type() {
		if (type == null) {
			type = RenderType.create("kairo_nether_portal", RenderSetup.builder(VoidPipelines.NETHER_PORTAL)
				.setOitPipelines(VoidPipelines.OIT_NETHER_PORTAL).createRenderSetup());
		}
		return type;
	}

	private static float fade(Portal p, Vec3 cam) {
		double d = p.middle().distanceTo(cam);
		return (float) Math.clamp((FADE_TO - d) / (FADE_TO - FADE_FROM), 0, 1);
	}

	/** The vortex in each portal. */
	public static void submit(PoseStack poseStack, SubmitNodeCollector collector, Vec3 cam) {
		if (portals.isEmpty() || !nether()) {
			return;
		}
		float strength = VoidSettings.INSTANCE.portalStrength.floatValue();
		float speed = VoidComfort.still() ? 0.4f : 1;
		List<Portal> shown = portals;
		collector.submitCustomGeometry(poseStack, type(), (pose, b) -> {
			for (Portal p : shown) {
				float a = strength * fade(p, cam);
				if (a <= 0.01f) {
					continue;
				}
				Vector3f c = new Vector3f((float) (p.middle().x - cam.x), (float) (p.middle().y - cam.y), (float) (p.middle().z - cam.z));
				// On the side that faces you, a hair in front of the portal's own face.
				float off = 0.128f * ((p.alongX() ? c.z : c.x) > 0 ? -1 : 1);
				float w = p.halfWidth();
				float h = p.halfHeight();
				float[][] at = {{-w, -h}, {w, -h}, {w, h}, {-w, h}};
				for (float[] q : at) {
					float x = p.alongX() ? c.x + q[0] : c.x + off;
					float z = p.alongX() ? c.z + off : c.z + q[0];
					b.addVertex(pose, x, c.y + q[1], z).setUv(q[0], q[1]).setColor(Math.min(1, w / 16), Math.min(1, h / 16), speed, a);
				}
			}
		});
	}

	private static @Nullable RenderType endType;

	public static boolean end() {
		return Visuals.on() && VoidSettings.INSTANCE.endGlow.isOn();
	}

	/**
	 * An End portal or gateway block in place of Minecraft's own: {@code low} and {@code high} are where its faces are in
	 * the block. With light rising from it.
	 */
	public static void end(java.util.Set<Direction> faces, BlockPos at, float low, float high, PoseStack poseStack, SubmitNodeCollector collector) {
		if (endType == null) {
			endType = RenderType.create("kairo_end_portal", RenderSetup.builder(VoidPipelines.END_PORTAL).createRenderSetup());
		}
		float strength = VoidSettings.INSTANCE.portalStrength.floatValue();
		float speed = VoidComfort.still() ? 0.35f : 1;
		List<Direction> shown = List.copyOf(faces);
		// Near 0, so the stars keep their detail far out.
		float x = at.getX() & 255;
		float y = at.getY() & 255;
		float z = at.getZ() & 255;
		collector.submitCustomGeometry(poseStack, endType, (pose, b) -> {
			for (Direction d : shown) {
				float side = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
				float[][] q = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
				for (float[] c : q) {
					switch (d.getAxis()) {
						case X -> b.addVertex(pose, side, low + c[1] * (high - low), c[0]).setUv(z + c[0], y + c[1]).setColor(0, speed, 0, strength);
						case Y -> b.addVertex(pose, c[0], side > 0 ? high : low, c[1]).setUv(x + c[0], z + c[1]).setColor(0.5f, speed, 0, strength);
						case Z -> b.addVertex(pose, c[0], low + c[1] * (high - low), side).setUv(x + c[0], y + c[1]).setColor(1f, speed, 0, strength);
					}
				}
			}
		});
		if (!shown.contains(Direction.UP)) {
			return;
		}
		ClientLevel level = Minecraft.getInstance().level;
		float t = VoidWorldFx.now();
		boolean[] edge = new boolean[4];
		Direction[] ways = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
		for (int i = 0; i < 4; i++) {
			edge[i] = level != null && high < 1 && !level.getBlockState(at.relative(ways[i])).is(Blocks.END_PORTAL);
		}
		collector.submitCustomGeometry(poseStack, VoidGlow.type(), (pose, b) -> {
			// A low curtain of light along the portal's edge.
			int foot = Colors.withAlpha(0xFF58FFD8, 0.42f * strength);
			float[][] sides = {{0, 0, 1, 0}, {0, 1, 1, 1}, {0, 0, 0, 1}, {1, 0, 1, 1}};
			for (int i = 0; i < 4; i++) {
				if (edge[i]) {
					float[] s = sides[i];
					GlowGeo.quad(pose, b, new Vector3f(s[0], high, s[1]), new Vector3f(s[0], high + 0.75f, s[1]), new Vector3f(s[2], high + 0.75f, s[3]),
						new Vector3f(s[2], high, s[3]), foot, 0x007A5CFF, 0x007A5CFF, foot);
				}
			}
			// Threads of light rising, each with a bright head.
			Random random = new Random(at.asLong());
			for (int i = 0; i < VoidComfort.count(5); i++) {
				float life = 3 + random.nextFloat() * 3;
				float k = (t / life + random.nextFloat()) % 1;
				float px = random.nextFloat();
				float pz = random.nextFloat();
				float rise = 1.6f + random.nextFloat() * 1.8f;
				float py = high + k * rise;
				float a = (float) Math.sin(k * Math.PI) * strength;
				int col = Colors.lerp(0xFF4CFFD2, 0xFFB58CFF, random.nextFloat());
				float w = 0.02f + random.nextFloat() * 0.02f;
				float tail = Math.min(0.55f, k * rise);
				for (int turned = 0; turned < 2; turned++) {
					float dx = turned == 0 ? w : 0;
					float dz = turned == 0 ? 0 : w;
					int head = Colors.withAlpha(Colors.lerp(col, 0xFFFFFFFF, 0.2f), 0.9f * a);
					GlowGeo.quad(pose, b, new Vector3f(px - dx, py, pz - dz), new Vector3f(px, py + w * 2, pz), new Vector3f(px + dx, py, pz + dz),
						new Vector3f(px, py - tail, pz), head, head, head, col & 0xFFFFFF);
				}
			}
		});
	}

	/** Motes of light drifting out of each portal (with the other lights in the world). */
	public static void motes(PoseStack.Pose pose, VertexConsumer b, Vec3 cam, float t) {
		if (portals.isEmpty() || !nether()) {
			return;
		}
		float strength = VoidSettings.INSTANCE.portalStrength.floatValue();
		for (Portal p : portals) {
			float fade = fade(p, cam) * strength;
			if (fade <= 0.01f) {
				continue;
			}
			Random random = new Random(p.blocks().getFirst().asLong());
			int n = Math.min(60, VoidComfort.count(p.blocks().size() * 3));
			for (int i = 0; i < n; i++) {
				float life = 3.5f + random.nextFloat() * 3;
				float k = (t / life + random.nextFloat()) % 1;
				float across = (random.nextFloat() * 2 - 1) * p.halfWidth() * 0.9f;
				float up = (random.nextFloat() * 2 - 1) * p.halfHeight() * 0.9f + k * (0.3f + random.nextFloat() * 0.8f);
				float out = (random.nextBoolean() ? 1 : -1) * (0.15f + (1 - (1 - k) * (1 - k)) * (0.7f + random.nextFloat() * 1.5f));
				float sway = (float) Math.sin(t * 0.9 + i * 2.1) * 0.18f * k;
				Vector3f at = new Vector3f((float) (p.middle().x - cam.x) + (p.alongX() ? across + sway : out),
					(float) (p.middle().y - cam.y) + up, (float) (p.middle().z - cam.z) + (p.alongX() ? out : across + sway));
				float a = (float) Math.sin(k * Math.PI) * fade;
				int col = Colors.lerp(0xFF8A3CFF, 0xFFE9B8FF, random.nextFloat());
				Vector3f[] axes = GlowGeo.facing(at);
				float size = 0.03f + random.nextFloat() * 0.035f;
				GlowGeo.disc(pose, b, at, axes[0], axes[1], size * 2.6f, Colors.withAlpha(col, 0.35f * a), 8);
				GlowGeo.disc(pose, b, at, axes[0], axes[1], size, Colors.withAlpha(Colors.lerp(col, 0xFFFFFFFF, 0.6f), a), 6);
			}
		}
	}
}
