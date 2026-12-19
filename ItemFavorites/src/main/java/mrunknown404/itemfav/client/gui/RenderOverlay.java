package mrunknown404.itemfav.client.gui;

import java.util.List;

import org.lwjgl.util.Color;

import mrunknown404.itemfav.Main;
import mrunknown404.itemfav.utils.ColorUtils;
import mrunknown404.itemfav.utils.LockHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;

public final class RenderOverlay {
	public static final ResourceLocation LOCK_ICON = new ResourceLocation(Main.MOD_ID, "textures/gui/lock.png");

	/** Cached color state: recomputed only when the config value changes, not every frame. */
	private static String cachedHex;
	private static float cachedR;
	private static float cachedG;
	private static float cachedB;

	private static Minecraft mc() {
		return Minecraft.getMinecraft();
	}

	private static void applyLockColor() {
		String hex = LockHandler.hexLockColor == null ? ColorUtils.DEFAULT_HEX : LockHandler.hexLockColor;
		if (!hex.equals(cachedHex)) {
			Color c = ColorUtils.hex2Color(hex);
			cachedHex = hex;
			cachedR = c.getRed() / 255f;
			cachedG = c.getGreen() / 255f;
			cachedB = c.getBlue() / 255f;
		}
		GlStateManager.color(cachedR, cachedG, cachedB, 1);
	}

	/** Draws lock icons on player-inventory slots inside a container GUI. */
	public static void drawScreen(GuiContainer gui) {
		List<Slot> slots = gui.inventorySlots.inventorySlots;
		mc().getTextureManager().bindTexture(LOCK_ICON);

		GlStateManager.pushMatrix();
		GlStateManager.disableLighting();
		applyLockColor();
		GlStateManager.translate(0, 0, 300);
		GlStateManager.scale(0.5f, 0.5f, 0.5f);

		for (int i = 0; i < slots.size(); i++) {
			Slot slot = slots.get(i);
			int idx = LockHandler.resolveSlotIndex(slot);
			if (idx >= 0 && LockHandler.isSlotLocked(idx)) {
				// x2 coordinates compensate for the 0.5 scale above; the icon renders at half size.
				gui.drawTexturedModalRect(slot.xPos * 2, slot.yPos * 2, 0, 0, 7, 9);
			}
		}

		// popMatrix restores the modelview stack exactly; no manual inverse transforms needed.
		GlStateManager.popMatrix();
		GlStateManager.color(1, 1, 1, 1);
	}

	/** Draws lock icons over the hotbar and offhand slot. */
	public static void drawHotbar(ScaledResolution res) {
		EntityPlayer player = mc().player;
		if (player == null) {
			return;
		}

		mc().getTextureManager().bindTexture(LOCK_ICON);

		GlStateManager.pushMatrix();
		applyLockColor();
		GlStateManager.translate(0, 0, 300);
		GlStateManager.scale(0.5f, 0.5f, 0.5f);

		// Match the vanilla hotbar layout: slot i starts at scaledWidth/2 - 88 + i*20.
		final int center = res.getScaledWidth() / 2;
		final int y = res.getScaledHeight() - 18;
		for (int i = 0; i < 9; i++) {
			if (LockHandler.isSlotLocked(i)) {
				int x = center - 87 + i * 20;
				mc().ingameGUI.drawTexturedModalRect(x * 2f, y * 2f, 0, 0, 7, 9);
			}
		}

		// Offhand slot position follows the primary hand, exactly like vanilla renderHotbar:
		//   left-handed offhand  -> center - 91 - 29 (background), item at center - 91 - 26
		//   right-handed offhand -> center + 91      (background), item at center + 91 + 10
		if (LockHandler.isSlotLocked(LockHandler.getOffhandSlot()) && !player.inventory.offHandInventory.get(0).isEmpty()) {
			boolean offhandOnLeft = player.getPrimaryHand().opposite() == EnumHandSide.LEFT;
			int offhandX = offhandOnLeft ? center - 91 - 26 + 1 : center + 91 + 10 + 1;
			mc().ingameGUI.drawTexturedModalRect(offhandX * 2f, y * 2f, 0, 0, 7, 9);
		}

		GlStateManager.popMatrix();
		GlStateManager.color(1, 1, 1, 1);
	}
}
