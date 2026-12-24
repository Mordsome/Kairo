package dev.mordo.kairo.port;

import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.item.DyeColor;

/** Small things the game keeps in another place in each version. */
public final class Game {
	private Game() {
	}

	/** Who picked something up. */
	public static int collector(ClientboundTakeItemEntityPacket packet) {
		return packet.getPlayerId();
	}

	/** The item or experience orb that was picked up. */
	public static int collected(ClientboundTakeItemEntityPacket packet) {
		return packet.getItemId();
	}

	/** The colour a dye gives to things (0xRRGGBB, maybe with alpha). */
	public static int dyeColor(DyeColor dye) {
		return dye.getTextureDiffuseColor();
	}
}
