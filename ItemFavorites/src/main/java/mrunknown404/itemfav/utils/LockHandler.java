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
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(modid = Main.MOD_ID)
@Config.LangKey(Main.MOD_ID + ".config.title")
public final class LockHandler {
	private static final int SIZE = 41;
	private static final int OFFHAND_SLOT = 40;

	private static final Gson GSON = new GsonBuilder().create();
	private static final TypeToken<String[]> STRING_ARRAY = new TypeToken<String[]>() {};

	private static String[] lockedArray = defaultArray();
	private static final boolean[] LOCKED = new boolean[SIZE];
	/** Locked-slot count for zero-cost idle short-circuiting. */
	private static int lockedCount;

	static {
		refreshCache();
	}

	@Config.Comment("Hex color for lock")
	public static String hexLockColor = "#33c0ff";

	public static int getOffhandSlot() {
		return OFFHAND_SLOT;
	}

	public static boolean hasLocks() {
		return lockedCount != 0;
	}

	public static int resolveSlotIndex(Slot slot) {
		if (slot == null || !(slot.inventory instanceof InventoryPlayer)) {
			return -1;
		}

		int idx = slot.getSlotIndex();
		return idx >= 0 && idx < SIZE ? idx : -1;
	}

	public static boolean isSlotLocked(Slot slot) {
		int idx = resolveSlotIndex(slot);
		return idx >= 0 && isSlotLocked(idx);
	}

	public static boolean isSlotLocked(int slot) {
		return slot >= 0 && slot < SIZE && LOCKED[slot];
	}

	/** Live state; do not modify. */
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

		if (LOCKED[slot]) {
			LOCKED[slot] = false;
			lockedCount--;
		} else {
			LOCKED[slot] = true;
			lockedCount++;
		}
		lockedArray[slot] = Boolean.toString(LOCKED[slot]);
		saveToFile();
	}

	/** Clears locks on empty slots; called once when a container GUI closes. */
	public static void clearStaleLocks() {
		if (lockedCount == 0) {
			return;
		}

		Minecraft mc = Minecraft.getMinecraft();
		InventoryPlayer inv = mc.player == null ? null : mc.player.inventory;
		if (inv == null || !inv.getItemStack().isEmpty()) {
			return;
		}

		boolean changed = false;
		for (int i = 0; i < SIZE; i++) {
			if (LOCKED[i] && slotStack(inv, i).isEmpty()) {
				LOCKED[i] = false;
				lockedArray[i] = "false";
				lockedCount--;
				changed = true;
			}
		}

		if (changed) {
			saveToFile();
		}
	}

	private static ItemStack slotStack(InventoryPlayer inv, int slot) {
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

		if (Loader.isModLoaded("inventorytweaks")) {
			InvTweaksCompat.reload();
		}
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
			return;
		}

		lockedArray = arr;
		refreshCache();

		if (Loader.isModLoaded("inventorytweaks")) {
			InvTweaksCompat.reload();
		}
	}

	private static Path getSaveFile() {
		String name;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.getCurrentServerData() != null) {
			String ip = mc.getCurrentServerData().serverIP;
			int colon = ip.lastIndexOf(':');
			if (colon > 0 && ip.indexOf(']') < colon) {
				ip = ip.substring(0, colon);
			}
			name = ip.replace(".", "-").replace(':', '-').replace('[', '-').replace(']', '-');
		} else {
			String root = DimensionManager.getCurrentSaveRootDirectory().toString();
			name = new File(root).getName().replace(" ", "");
		}

		return Main.dir.toPath().resolve(name + ".dat");
	}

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

	private static void refreshCache() {
		lockedCount = 0;
		for (int i = 0; i < SIZE; i++) {
			String s = lockedArray[i];
			LOCKED[i] = s != null && Boolean.parseBoolean(s);
			if (LOCKED[i]) {
				lockedCount++;
			}
			if (s == null) {
				lockedArray[i] = "false";
			}
		}
	}

	@EventBusSubscriber(modid = Main.MOD_ID)
	private static class EventHandler {
		private static boolean closingContainer;

		@SubscribeEvent
		public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent e) {
			if (Main.MOD_ID.equals(e.getModID())) {
				ConfigManager.sync(Main.MOD_ID, Config.Type.INSTANCE);
			}
		}

		@SubscribeEvent
		public static void onGuiChanged(GuiOpenEvent e) {
			GuiScreen next = e.getGui();
			boolean nextIsContainer = next instanceof GuiContainer;
			// Clear on open too: after respawn the server syncs the inventory (soulbound items
			// may move), so the first GUI view must already show the correct state. The inventory
			// is guaranteed synced by the time a container opens, unlike on world join.
			if (Minecraft.getMinecraft().player != null && (nextIsContainer || (next == null && closingContainer))) {
				clearStaleLocks();
			}
			closingContainer = nextIsContainer;
		}
	}
}
