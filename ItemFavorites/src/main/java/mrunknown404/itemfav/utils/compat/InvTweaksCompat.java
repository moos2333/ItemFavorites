package mrunknown404.itemfav.utils.compat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import mrunknown404.itemfav.Main;
import mrunknown404.itemfav.utils.LockHandler;

/** Keeps InventoryTweaks' lock rules in sync with the mod's locked slots. */
public final class InvTweaksCompat {
	public static final String START_LINE = "# ItemFavorites Config (Warning! Everything past this line will be deleted!) ->";
	public static Path dir;

	private InvTweaksCompat() {
	}

	public static void reload() {
		List<String> lockLines = new ArrayList<String>();
		boolean[] locks = LockHandler.getLockedArray();
		for (int i = 0; i < 36; i++) {
			if (!locks[i]) {
				continue;
			}

			// D = hotbar, A/B/C = main rows 1/2/3; matches InventoryTweaks' slot naming.
			char prefix = i < 9 ? 'D' : i < 18 ? 'A' : i < 27 ? 'B' : 'C';
			lockLines.add(prefix + ((i % 9) + 1) + " LOCKED");
		}

		try {
			// A missing or empty rules file is normal on first run; create it rather than bailing out.
			List<String> lines = Files.exists(dir)
					? new ArrayList<String>(Files.readAllLines(dir, StandardCharsets.UTF_8))
					: new ArrayList<String>();

			int marker = lines.indexOf(START_LINE);
			if (marker >= 0) {
				lines = new ArrayList<String>(lines.subList(0, marker));
			} else if (!lines.isEmpty()) {
				lines.add("");
			}

			lines.add(START_LINE);
			lines.addAll(lockLines);
			Files.write(dir, lines, StandardCharsets.UTF_8);
		} catch (IOException e) {
			Main.logger.error("Failed to update InvTweaks rules at " + dir, e);
		}
	}
}
