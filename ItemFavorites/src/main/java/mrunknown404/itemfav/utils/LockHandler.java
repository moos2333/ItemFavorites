package mrunknown404.itemfav.utils;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import mrunknown404.itemfav.Main;
import mrunknown404.itemfav.utils.compat.InvTweaksCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Stores which of the 41 player slots are locked. The on-disk JSON is a String array to stay
 * compatible with every previous version of the mod; a boolean cache avoids re-parsing it on
 * every render frame.
 */
@Config(modid = Main.MOD_ID)
@Config.LangKey(Main.MOD_ID + ".config.title")
public final class LockHandler {
	/** 36 main-inventory + 4 armor + 1 offhand slots, matching the original data format.
	 * Must be private: Forge's {@code @Config} reflects over public static fields and would try
	 * to write to a public static final constant. */
	private static final int SIZE = 41;
	private static final int OFFHAND_SLOT = 40;

	private static final Gson GSON = new GsonBuilder().create();
	private static final TypeToken<String[]> STRING_ARRAY = new TypeToken<String[]>() {};

	/** On-disk representation; keep as String[] for save compatibility. */
	private static String[] lockedArray = defaultArray();
	/** Parsed, read-optimized mirror of {@link #lockedArray}. */
	private static final boolean[] LOCKED = new boolean[SIZE];

	static {
		refreshCache();
	}

	@Config.Comment("Hex color for lock")
	public static String hexLockColor = "#33c0ff";

	public static int getOffhandSlot() {
		return OFFHAND_SLOT;
	}

	// ------------------------------------------------------------------
	// Slot resolution
	// ------------------------------------------------------------------

	/**
	 * Maps a GUI slot to a lock-array index. In 1.12.2 the slot index is global to
	 * {@link InventoryPlayer}: 0-35 main inventory, 36-39 armor, 40 offhand. Slots owned by
	 * other inventories (chests, crafting grids, etc.) are ignored.
	 *
	 * @return a valid index, or -1 if this slot cannot be locked
	 */
	public static int resolveSlotIndex(Slot slot) {
		if (slot == null || !(slot.inventory instanceof InventoryPlayer)) {
			return -1;
		}

		int idx = slot.getSlotIndex();
		return idx >= 0 && idx < SIZE ? idx : -1;
	}

	// ------------------------------------------------------------------
	// Queries
	// ------------------------------------------------------------------

	public static boolean isSlotLocked(Slot slot) {
		int idx = resolveSlotIndex(slot);
		return idx >= 0 && isSlotLocked(idx);
	}

	public static boolean isSlotLocked(int slot) {
		return slot >= 0 && slot < SIZE && LOCKED[slot];
	}

	/** Live lock state. Do not modify the returned array; use {@link #toggleSlot(int)} instead. */
	public static boolean[] getLockedArray() {
		return LOCKED;
	}

	public static void toggleSlot(Slot slot) {
		int idx = resolveSlotIndex(slot);
		if (idx >= 0) {
			toggleSlot(idx);
		}
	}

	public static void toggleSlot(int slot) {
		if (slot < 0 || slot >= SIZE) {
			return;
		}

		LOCKED[slot] = !LOCKED[slot];
		lockedArray[slot] = Boolean.toString(LOCKED[slot]);
		saveToFile();
	}

	// ------------------------------------------------------------------
	// Persistence
	// ------------------------------------------------------------------

	/** Clears locks on slots whose item is genuinely gone. Called once when a GUI closes,
	 * never during rendering: clearing mid-frame wiped locks whenever an item was briefly
	 * held on the cursor or moved by another mod, which made locks appear to be lost. */
	public static void clearStaleLocks() {
		InventoryPlayer inv = Minecraft.getMinecraft().player == null ? null : Minecraft.getMinecraft().player.inventory;
		if (inv == null || !inv.getItemStack().isEmpty()) {
			// Cursor still carrying an item; wait until the operation has settled.
			return;
		}

		boolean changed = false;
		for (int i = 0; i < SIZE; i++) {
			if (LOCKED[i] && slotStack(inv, i).isEmpty()) {
				LOCKED[i] = false;
				lockedArray[i] = "false";
				changed = true;
			}
		}

		if (changed) {
			saveToFile();
		}
	}

	/** Returns the stack in {@link InventoryPlayer}'s global slot numbering. */
	private static net.minecraft.item.ItemStack slotStack(InventoryPlayer inv, int slot) {
		if (slot < 36) {
			return inv.mainInventory.get(slot);
		}
		if (slot < 40) {
			return inv.armorInventory.get(slot - 36);
		}
		return inv.offHandInventory.get(0);
	}

	public static void saveToFile() {
		Path file = getSaveFile();

		try {
			Files.createDirectories(file.getParent());
			try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				GSON.toJson(lockedArray, w);
			}
		} catch (IOException e) {
			Main.logger.error("Failed to save lock data to " + file, e);
		}

		refreshInvTweaks();
	}

	public static void readFromFile() {
		Path file = getSaveFile();

		if (!Files.exists(file)) {
			Main.logger.info("No lock data found at " + file + ", creating it now");
			resetToDefault();
			saveToFile();
			return;
		}

		String[] arr;
		try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			arr = GSON.fromJson(r, STRING_ARRAY.getType());
		} catch (IOException | JsonParseException e) {
			Main.logger.error("Failed to read lock data from " + file + ", resetting to defaults", e);
			arr = null;
		}

		if (!isValid(arr)) {
			Main.logger.warn("Loaded lock data was invalid, resetting to defaults");
			resetToDefault();
			saveToFile();
		} else {
			lockedArray = arr;
			refreshCache();
		}

		refreshInvTweaks();
	}

	private static void refreshInvTweaks() {
		if (Loader.isModLoaded("inventorytweaks")) {
			InvTweaksCompat.reload();
		}
	}

	/** Per-world file name, identical naming rules to the original mod. */
	private static Path getSaveFile() {
		String name;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.getCurrentServerData() != null) {
			// Strip the port (IPv6 hosts are bracketed, so use the last colon).
			String ip = mc.getCurrentServerData().serverIP;
			int colon = ip.lastIndexOf(':');
			name = (colon > 0 ? ip.substring(0, colon) : ip).replace(".", "-");
		} else {
			String root = DimensionManager.getCurrentSaveRootDirectory().toString();
			name = new File(root).getName().replace(" ", "");
		}

		return Main.dir.toPath().resolve(name + ".dat");
	}

	// ------------------------------------------------------------------
	// Internal state helpers
	// ------------------------------------------------------------------

	private static String[] defaultArray() {
		String[] arr = new String[SIZE];
		for (int i = 0; i < SIZE; i++) {
			arr[i] = "false";
		}
		return arr;
	}

	private static boolean isValid(String[] arr) {
		return arr != null && arr.length == SIZE;
	}

	private static void resetToDefault() {
		lockedArray = defaultArray();
		refreshCache();
	}

	/** Rebuilds the boolean cache from the String array; null entries are treated as false. */
	private static void refreshCache() {
		for (int i = 0; i < SIZE; i++) {
			String s = lockedArray[i];
			LOCKED[i] = s != null && Boolean.parseBoolean(s);
			if (s == null) {
				lockedArray[i] = "false";
			}
		}
	}

	@EventBusSubscriber(modid = Main.MOD_ID)
	private static class EventHandler {
		/** True while the screen being replaced is a container. Only closing one of those
		 * should clear stale locks: entering a world also fires GuiOpenEvent(null) while the
		 * client inventory is still unsynchronized, which would otherwise wipe all locks. */
		private static boolean closingContainer;

		@SubscribeEvent
		public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent e) {
			if (Main.MOD_ID.equals(e.getModID())) {
				ConfigManager.sync(Main.MOD_ID, Config.Type.INSTANCE);
			}
		}

		/** Fires on the client whenever the screen changes. Using GuiOpenEvent rather than a
		 * per-frame check is what prevents locks from being lost mid-interaction. */
		@SubscribeEvent
		public static void onGuiChanged(GuiOpenEvent e) {
			GuiScreen next = e.getGui();
			if (next == null && closingContainer && Minecraft.getMinecraft().player != null) {
				clearStaleLocks();
			}
			closingContainer = next instanceof net.minecraft.client.gui.inventory.GuiContainer;
		}
	}
}
