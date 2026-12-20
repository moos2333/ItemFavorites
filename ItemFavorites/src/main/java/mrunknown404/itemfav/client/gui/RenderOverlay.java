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

	public static void drawScreen(GuiContainer gui) {
		if (!LockHandler.hasLocks()) {
			return;
		}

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
				gui.drawTexturedModalRect(slot.xPos * 2, slot.yPos * 2, 0, 0, 7, 9);
			}
		}

		GlStateManager.popMatrix();
		GlStateManager.color(1, 1, 1, 1);
		// DrawForeground fires right after vanilla enables GUI item lighting, which is still
		// needed to render the dragged stack. Restore it before returning.
		GlStateManager.enableLighting();
	}

	public static void drawHotbar(ScaledResolution res) {
		if (!LockHandler.hasLocks()) {
			return;
		}

		EntityPlayer player = mc().player;
		if (player == null) {
			return;
		}

		mc().getTextureManager().bindTexture(LOCK_ICON);

		GlStateManager.pushMatrix();
		applyLockColor();
		GlStateManager.translate(0, 0, 300);
		GlStateManager.scale(0.5f, 0.5f, 0.5f);

		final int center = res.getScaledWidth() / 2;
		final int y = res.getScaledHeight() - 18;
		for (int i = 0; i < 9; i++) {
			if (LockHandler.isSlotLocked(i)) {
				int x = center - 87 + i * 20;
				mc().ingameGUI.drawTexturedModalRect(x * 2f, y * 2f, 0, 0, 7, 9);
			}
		}

		if (LockHandler.isSlotLocked(LockHandler.getOffhandSlot()) && !player.inventory.offHandInventory.get(0).isEmpty()) {
			int offhandX = player.getPrimaryHand().opposite() == EnumHandSide.LEFT
					? center - 91 - 26 + 1 : center + 91 + 10 + 1;
			mc().ingameGUI.drawTexturedModalRect(offhandX * 2f, y * 2f, 0, 0, 7, 9);
		}

		GlStateManager.popMatrix();
		GlStateManager.color(1, 1, 1, 1);
	}
}
