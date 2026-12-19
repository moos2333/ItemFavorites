package mrunknown404.itemfav.utils;

import org.lwjgl.util.Color;

/**
 * Local replacement for the tiny subset of {@code mrunknown404.unknownlibs.utils.ColorUtils}
 * used by ItemFavorites. Inlining it removes the hard runtime dependency on UnknownLibs while
 * keeping the original {@code #RRGGBB} parsing semantics.
 *
 * <p>This file is part of ItemFavorites and is licensed under the GNU GPL v3.0,
 * the same license as the original mod.</p>
 */
public final class ColorUtils {
	/** The mod's default lock color, used as a safe fallback for malformed config values. */
	public static final String DEFAULT_HEX = "#33c0ff";
	private static final Color DEFAULT_COLOR = parseRgb(DEFAULT_HEX);

	private ColorUtils() {
	}

	/** Parses a {@code #RRGGBB} string into an LWJGL color; malformed values fall back to {@link #DEFAULT_COLOR}. */
	public static Color hex2Color(String hex) {
		if (hex == null) {
			return DEFAULT_COLOR;
		}

		String s = hex.trim();
		if (s.startsWith("#")) {
			s = s.substring(1);
		}

		if (s.length() == 6) {
			try {
				// Single parse + bit extraction instead of three substrings / parseInt calls
				int rgb = Integer.parseInt(s, 16);
				Color c = new Color();
				c.setRed((rgb >> 16) & 0xFF);
				c.setGreen((rgb >> 8) & 0xFF);
				c.setBlue(rgb & 0xFF);
				return c;
			} catch (NumberFormatException ignored) {
				// fall through to the default below
			}
		}

		return DEFAULT_COLOR;
	}

	private static Color parseRgb(String hex) {
		int rgb = Integer.parseInt(hex.substring(1), 16);
		Color c = new Color();
		c.setRed((rgb >> 16) & 0xFF);
		c.setGreen((rgb >> 8) & 0xFF);
		c.setBlue(rgb & 0xFF);
		return c;
	}
}
