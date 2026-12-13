package dev.mordo.kairo.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.gui.welcome.FirstStart;
import dev.mordo.kairo.gui.welcome.IntroScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** The first start: the warning, the intro moment by moment, every setup step and the finish, then the skipped path. */
final class FirstStartTour {
	/** Void: the rift, one moment in each of the five cuts, the pull into the middle, the slam and the button. */
	private static final float[] VOID_MOMENTS = {0.5f, 1.4f, 2.2f, 2.56f, 2.75f, 3.1f, 3.45f, 3.72f, 3.95f, 4.2f, 4.45f, 4.6f, 5.0f, 5.8f};
	private static final float[] MOMENTS = {0.5f, 1.4f, 2.2f, 2.7f, 3.6f, 4.8f, 5.6f, 6.3f, 6.75f, 7.0f, 7.4f, 7.8f, 8.2f, 9.5f};

	void run(ClientGameTestContext ctx, String e) {
		var input = ctx.getInput();
		input.setCursorPos(800, 880);
		ctx.runOnClient(mc -> mc.gui.setScreen(FirstStart.begin(null, null)));
		ctx.waitTicks(50);
		ctx.takeScreenshot("first_" + e + "_00_before");
		input.pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RETURN));
		ctx.waitTicks(10);
		float[] moments = e.equals("void") ? VOID_MOMENTS : MOMENTS;
		for (int i = 0; i < moments.length; i++) {
			float at = moments[i];
			ctx.runOnClient(mc -> IntroScreen.testTime = at);
			ctx.waitTicks(i == 0 ? 20 : 4);
			ctx.takeScreenshot(String.format("first_%s_10_intro_%02d_%s", e, i, Float.toString(at).replace('.', '_')));
		}
		ctx.runOnClient(mc -> IntroScreen.testTime = -1);
		input.pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_SPACE));
		for (int step = 0; step < 4; step++) {
			ctx.waitTicks(step == 3 ? 50 : 30);
			ctx.takeScreenshot("first_" + e + "_20_setup_" + step);
			if (step < 3) {
				input.pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RETURN));
			}
		}
		// Skipping the intro: setup starts calm, and the comfort step says so.
		ctx.runOnClient(mc -> mc.gui.setScreen(FirstStart.begin(null, null)));
		ctx.waitTicks(20);
		input.pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_ESCAPE));
		ctx.waitTicks(20);
		input.pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RETURN));
		ctx.waitTicks(10);
		input.pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RETURN));
		ctx.waitTicks(30);
		ctx.takeScreenshot("first_" + e + "_30_skipped_comfort");
		// The real first launch: Minecraft's own first screen is replaced, and marked done at the end.
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.onboarded.set(false);
			mc.options.onboardAccessibility = true;
			dev.mordo.kairo.gui.main.MainScreens.testOverride = true;
			mc.gui.setScreen(new net.minecraft.client.gui.screens.AccessibilityOnboardingScreen(mc.options,
				() -> mc.gui.setScreen(new net.minecraft.client.gui.screens.TitleScreen())));
		});
		ctx.waitTicks(20);
		boolean swapped = ctx.computeOnClient(mc -> mc.gui.screen() instanceof dev.mordo.kairo.gui.welcome.BeforeWeStartScreen);
		input.pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_ESCAPE));
		ctx.waitTicks(20);
		for (int i = 0; i < 4; i++) {
			input.pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RETURN));
			ctx.waitTicks(15);
		}
		ctx.waitTicks(30);
		String after = ctx.computeOnClient(mc -> mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getSimpleName());
		boolean done = ctx.computeOnClient(mc -> !mc.options.onboardAccessibility && ClientSettings.INSTANCE.onboarded.isOn());
		dev.mordo.kairo.Kairo.LOGGER.info("CHECK first start: replaced vanilla={} then={} done={}", swapped, after, done);
		ctx.takeScreenshot("first_" + e + "_40_after_vanilla_path");
		ctx.runOnClient(mc -> dev.mordo.kairo.gui.main.MainScreens.testOverride = false);
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.reduceFlashing.reset();
			ClientSettings.INSTANCE.onboarded.set(true);
			mc.gui.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
		});
		ctx.waitTicks(10);
	}
}
