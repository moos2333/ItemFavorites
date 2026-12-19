package mrunknown404.itemfav.utils;

import org.lwjgl.util.Color;

/** Inlined color parsing; removes the UnknownLibs dependency. Licensed under GPLv3. */
public final class ColorUtils {
	public static final String DEFAULT_HEX = "#33c0ff";
	private static final Color DEFAULT_COLOR = parseRgb(DEFAULT_HEX);

	private ColorUtils() {
	}

	/** Parses #RRGGBB into a color; malformed values fall back to the default. */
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
