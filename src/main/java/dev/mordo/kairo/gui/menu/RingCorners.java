package dev.mordo.kairo.gui.menu;

import dev.mordo.kairo.core.ClientSettings;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Where each ring section sits (0.5.0): on the ring, in one of the ring screen's four corners, or hidden. The ring's
 * order stays in {@code ring_segments}; the corners are saved in {@code ring_corners} as four lists, top left, top right,
 * bottom left and bottom right, split by "|". A section on neither is hidden.
 */
public final class RingCorners {
	public enum Spot {
		RING("On the ring"),
		TOP_LEFT("Top left"),
		TOP_RIGHT("Top right"),
		BOTTOM_LEFT("Bottom left"),
		BOTTOM_RIGHT("Bottom right"),
		HIDDEN("Hidden");

		public final String label;

		Spot(String label) {
			this.label = label;
		}

		public boolean corner() {
			return this != RING && this != HIDDEN;
		}

		/** Right-hand corners put the icon after the name. */
		public boolean right() {
			return this == TOP_RIGHT || this == BOTTOM_RIGHT;
		}

		public boolean bottom() {
			return this == BOTTOM_LEFT || this == BOTTOM_RIGHT;
		}

		public static final Spot[] CORNERS = {TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT};
	}

	/** The corners a new player gets. */
	public static final String DEFAULT = "SETTINGS,SCREENSHOTS|WAYPOINTS,EMOTES|PROFILES|";
	/** At most this many buttons in one corner. */
	public static final int MAX_PER_CORNER = 6;

	private static String cachedFrom = "";
	private static String cachedRing = "";
	private static Map<Spot, List<RingSection>> cached = new EnumMap<>(Spot.class);

	private RingCorners() {
	}

	/** The sections in {@code corner}, in order (none that are also on the ring, none twice). */
	public static List<RingSection> in(Spot corner) {
		return all().getOrDefault(corner, List.of());
	}

	/** The hidden sections, in the enum's order. */
	public static List<RingSection> hidden() {
		List<RingSection> list = new ArrayList<>();
		for (RingSection s : RingSection.values()) {
			if (s.available() && spotOf(s) == Spot.HIDDEN) {
				list.add(s);
			}
		}
		return list;
	}

	public static Spot spotOf(RingSection section) {
		if (RingSection.isShown(section)) {
			return Spot.RING;
		}
		for (Spot corner : Spot.CORNERS) {
			if (in(corner).contains(section)) {
				return corner;
			}
		}
		return Spot.HIDDEN;
	}

	/** True when any corner has a button. */
	public static boolean any() {
		for (Spot corner : Spot.CORNERS) {
			if (!in(corner).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private static Map<Spot, List<RingSection>> all() {
		String saved = ClientSettings.INSTANCE.ringCorners.get();
		String ring = ClientSettings.INSTANCE.ringSegments.get();
		if (!saved.equals(cachedFrom) || !ring.equals(cachedRing)) {
			cached = parse(saved);
			cachedFrom = saved;
			cachedRing = ring;
		}
		return cached;
	}

	static Map<Spot, List<RingSection>> parse(String saved) {
		Map<Spot, List<RingSection>> map = new EnumMap<>(Spot.class);
		String[] parts = saved.split("\\|", -1);
		List<RingSection> seen = new ArrayList<>(List.of(RingSection.active()));
		for (int i = 0; i < Spot.CORNERS.length; i++) {
			List<RingSection> list = new ArrayList<>();
			if (i < parts.length) {
				for (String name : parts[i].split(",")) {
					try {
						RingSection s = RingSection.valueOf(name.trim().toUpperCase(Locale.ROOT));
						if (s.available() && !seen.contains(s) && list.size() < MAX_PER_CORNER) {
							list.add(s);
							seen.add(s);
						}
					} catch (IllegalArgumentException ignored) {
						// a removed section, or an empty corner
					}
				}
			}
			map.put(Spot.CORNERS[i], List.copyOf(list));
		}
		return map;
	}

	private static void saveCorners(Map<Spot, List<RingSection>> map) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < Spot.CORNERS.length; i++) {
			if (i > 0) {
				sb.append('|');
			}
			List<RingSection> list = map.getOrDefault(Spot.CORNERS[i], List.of());
			for (int k = 0; k < list.size(); k++) {
				if (k > 0) {
					sb.append(',');
				}
				sb.append(list.get(k).name());
			}
		}
		ClientSettings.INSTANCE.ringCorners.set(sb.toString());
	}

	/**
	 * Moves {@code section} to {@code spot}, at {@code index} in it (-1 = the end). Returns null when done, or why it
	 * can't (the ring holds 3 to 8, a corner 6).
	 */
	public static String move(RingSection section, Spot spot, int index) {
		Spot from = spotOf(section);
		List<RingSection> ring = new ArrayList<>(List.of(RingSection.active()));
		Map<Spot, List<RingSection>> corners = new EnumMap<>(Spot.class);
		for (Spot c : Spot.CORNERS) {
			corners.put(c, new ArrayList<>(in(c)));
		}
		if (from == Spot.RING && spot != Spot.RING && ring.size() <= RingSection.MIN) {
			return "The ring holds 3 to 8 sections";
		}
		if (spot == Spot.RING && from != Spot.RING && ring.size() >= RingSection.MAX) {
			return "The ring holds 3 to 8 sections";
		}
		if (spot.corner() && from != spot && corners.get(spot).size() >= MAX_PER_CORNER) {
			return spot.label + " is full (" + MAX_PER_CORNER + " at most)";
		}
		ring.remove(section);
		for (List<RingSection> list : corners.values()) {
			list.remove(section);
		}
		if (spot == Spot.RING) {
			ring.add(index < 0 || index > ring.size() ? ring.size() : index, section);
		} else if (spot.corner()) {
			List<RingSection> list = corners.get(spot);
			list.add(index < 0 || index > list.size() ? list.size() : index, section);
		}
		// Corners first: the ring's list is what decides "on the ring", and corners never hold a ring section.
		saveCorners(corners);
		RingSection.save(ring);
		return null;
	}

	/** Moves {@code section} one place earlier ({@code -1}) or later ({@code 1}) where it is. */
	public static String shift(RingSection section, int by) {
		Spot spot = spotOf(section);
		List<RingSection> list = spot == Spot.RING ? List.of(RingSection.active()) : in(spot);
		int at = list.indexOf(section);
		if (at < 0 || spot == Spot.HIDDEN) {
			return null;
		}
		int to = Math.clamp(at + by, 0, list.size() - 1);
		return to == at ? null : move(section, spot, to);
	}

	/** The corner a section goes to by default (or HIDDEN, or RING for the ring's own). */
	public static Spot defaultSpot(RingSection section) {
		return switch (section) {
			case SETTINGS, SCREENSHOTS -> Spot.TOP_LEFT;
			case WAYPOINTS, EMOTES -> Spot.TOP_RIGHT;
			case PROFILES -> Spot.BOTTOM_LEFT;
			case PVP_OPTIONS -> Spot.HIDDEN;
			default -> Spot.RING;
		};
	}

	/**
	 * The corners for a player who made their own ring before 0.5.0: their ring stays as it is, Look goes first in the
	 * top left, and every section not on their ring goes to its default corner (or stays hidden).
	 */
	public static String forOwnRing(String ringSegments) {
		List<String> ring = new ArrayList<>();
		for (String name : ringSegments.split(",")) {
			ring.add(name.trim().toUpperCase(Locale.ROOT));
		}
		Map<Spot, List<String>> map = new EnumMap<>(Spot.class);
		for (Spot c : Spot.CORNERS) {
			map.put(c, new ArrayList<>());
		}
		if (!ring.contains("LOOK")) {
			map.get(Spot.TOP_LEFT).add("LOOK");
		}
		for (RingSection s : RingSection.values()) {
			Spot spot = defaultSpot(s);
			if (spot.corner() && !ring.contains(s.name())) {
				map.get(spot).add(s.name());
			}
		}
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < Spot.CORNERS.length; i++) {
			if (i > 0) {
				sb.append('|');
			}
			sb.append(String.join(",", map.get(Spot.CORNERS[i])));
		}
		return sb.toString();
	}
}
