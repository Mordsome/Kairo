package dev.mordo.kairo.render;

import dev.mordo.kairo.core.VoidSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Teleport warp: your own ender pearl landed and the server moved you there. */
public final class TeleportFx {
	private static @Nullable Vec3 lastPearl;
	private static long lastPearlAt;

	private TeleportFx() {
	}

	private static boolean mine(Entity e) {
		return e instanceof ThrownEnderpearl pearl && pearl.getOwner() != null && pearl.getOwner() == Minecraft.getInstance().player;
	}

	/** An entity left the client world (a pearl can go just before you're moved). */
	public static void removed(Entity e) {
		if (mine(e)) {
			lastPearl = e.position();
			lastPearlAt = System.nanoTime();
		}
	}

	/** The server put you somewhere: an ender pearl if one of yours was there. */
	public static void moved(Vec3 from, Vec3 to) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || !Visuals.on() || !VoidSettings.INSTANCE.teleportWarp.isOn() || from.distanceToSqr(to) < 2.25) {
			return;
		}
		boolean pearl = lastPearl != null && (System.nanoTime() - lastPearlAt) / 1e9 < 0.6 && lastPearl.distanceToSqr(to) < 144;
		if (!pearl) {
			for (Entity e : mc.level.entitiesForRendering()) {
				// A little behind or ahead of where the server had it.
				if (mine(e) && e.distanceToSqr(to) < 144) {
					pearl = true;
					break;
				}
			}
		}
		if (pearl) {
			lastPearl = null;
			play(from, to);
		}
	}

	private static void play(Vec3 from, Vec3 to) {
		VoidSettings s = VoidSettings.INSTANCE;
		VoidActionFx.WORLD.events.warp(from, to, VoidColors.color(s.teleportColor.get(), 0.3f, VoidWorldFx.now()));
		if (s.teleportScreen.isOn() && Minecraft.getInstance().options.getCameraType().isFirstPerson() && !VoidComfort.still() && !VoidComfort.pvp()) {
			VoidFx.warp();
		}
	}

	/** Try it: as if you came from a few blocks ahead of you. */
	public static void sample() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null) {
			play(player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(4)), player.position());
		}
	}
}
