package dev.mordo.kairo.test;

import net.minecraft.client.input.KeyEvent;

/** Key presses for the tests that hand one straight to a screen. */
final class Keys {
	private Keys() {
	}

	static KeyEvent event(int key) {
		return new KeyEvent(key, key, 0, false);
	}
}
