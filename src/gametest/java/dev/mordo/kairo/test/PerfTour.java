package dev.mordo.kairo.test;

import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.ClientSettings;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import java.lang.management.ManagementFactory;

/**
 * Before-and-after numbers for the release notes: time from start to the main menu, and the frame rate in the same
 * test world at default settings (no frame limit, no vsync). Run with build/tour-perf, in both editions.
 */
final class PerfTour {
	void run(ClientGameTestContext ctx) {
		ctx.waitFor(mc -> mc.gui.overlay() == null && mc.gui.screen() != null, 20 * 120);
		long menuMs = System.currentTimeMillis() - ManagementFactory.getRuntimeMXBean().getStartTime();
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.onboarded.set(true);
			Kairo.LOGGER.info("CHECK perf: main menu {} ms after start ({})", menuMs, mc.gui.screen().getClass().getSimpleName());
			mc.options.framerateLimit().set(260);
			mc.options.enableVsync().set(false);
			mc.options.pauseOnLostFocus = false;
		});
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 6000");
			server.runCommand("gamemode creative @p");
			server.runCommand("tp @p 0 -58 0 45 10");
			world.getConnection().waitForChunksRender();
			ctx.waitTicks(100);
			int[] samples = new int[10];
			for (int i = 0; i < samples.length; i++) {
				ctx.waitTicks(20);
				samples[i] = ctx.computeOnClient(mc -> mc.getFps());
			}
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK perf: screen {} overlay {} limit {} focused {}", mc.gui.screen(), mc.gui.overlay(),
				mc.options.framerateLimit().get(), mc.isWindowActive()));
			ctx.takeScreenshot("perf-" + dev.mordo.kairo.core.Edition.current());
			java.util.Arrays.sort(samples);
			double mean = java.util.Arrays.stream(samples).average().orElse(0);
			Kairo.LOGGER.info("CHECK perf: fps mean {} median {} min {} max {}", Math.round(mean), samples[samples.length / 2], samples[0],
				samples[samples.length - 1]);
		}
	}
}
