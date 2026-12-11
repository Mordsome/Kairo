package dev.mordo.kairo.test;

import dev.mordo.kairo.core.VoidSettings;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Kairo Void's cosmic sky must tilt with the world when you're hurt (run with build/tour-050 and
 * build/tour-050-skytilt, -Pvoid): one shot standing still, one just after taking damage.
 */
final class SkyTiltProbe {
	void run(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1280, 720);
		ctx.waitFor(mc -> mc.gui.overlay() == null);
		ctx.runOnClient(mc -> dev.mordo.kairo.core.ClientSettings.INSTANCE.onboarded.set(true));
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 18000");
			world.getServer().runCommand("tp @p 0 -60 0 0 -4");
			world.getServer().runCommand("gamemode survival");
			world.getConnection().waitForChunksRender();
			ctx.runOnClient(mc -> VoidSettings.INSTANCE.cosmicSky.set(true));
			ctx.waitTicks(40);
			ctx.takeScreenshot("skytilt_0_still");
			world.getServer().runCommand("damage @p 2 minecraft:generic");
			ctx.waitTicks(2);
			ctx.takeScreenshot("skytilt_1_hurt");
			ctx.runOnClient(mc -> VoidSettings.INSTANCE.cosmicSky.reset());
		}
	}
}
