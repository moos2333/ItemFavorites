package mrunknown404.itemfav.handler;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import mrunknown404.itemfav.Main;
import mrunknown404.itemfav.client.gui.RenderOverlay;
import mrunknown404.itemfav.utils.LockHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraftforge.client.event.GuiContainerEvent;
import net.minecraftforge.client.event.GuiScreenEvent.KeyboardInputEvent;
import net.minecraftforge.client.event.GuiScreenEvent.MouseInputEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class MasterEventHandler {
	@SubscribeEvent
	public void onConnect(EntityJoinWorldEvent e) {
		if (e.getEntity() == Minecraft.getMinecraft().player) {
			LockHandler.readFromFile();
		}
	}

	@SubscribeEvent
	public void onGuiKeyboardInputEvent(KeyboardInputEvent.Pre e) {
		if (!(e.getGui() instanceof GuiContainer)) {
			return;
		}

		if (!Keyboard.getEventKeyState() || Keyboard.isRepeatEvent()) {
			return;
		}

		GuiContainer gui = (GuiContainer) e.getGui();
		Slot slot = gui.getSlotUnderMouse();
		int eventKey = Keyboard.getEventKey();

		// Number keys swap the hovered slot with a hotbar slot (ClickType.SWAP), bypassing
		// the mouse guard. Block only when a locked slot is on either side of the swap,
		// matching the vanilla trigger (empty cursor, hovered slot present).
		if (LockHandler.hasLocks() && slot != null && Minecraft.getMinecraft().player != null
				&& Minecraft.getMinecraft().player.inventory.getItemStack().isEmpty()) {
			net.minecraft.client.settings.KeyBinding[] hotbar = Minecraft.getMinecraft().gameSettings.keyBindsHotbar;
			for (int i = 0; i < hotbar.length; i++) {
				if (hotbar[i].isActiveAndMatches(eventKey) && (LockHandler.isSlotLocked(slot) || LockHandler.isSlotLocked(i))) {
					e.setCanceled(true);
					return;
				}
			}
		}

		if (slot == null || LockHandler.resolveSlotIndex(slot) < 0) {
			return;
		}

		if (Main.KEY_NEW_DROP.isActiveAndMatches(eventKey)) {
			if (LockHandler.hasLocks() && LockHandler.isSlotLocked(slot)) {
				e.setCanceled(true);
			}
			return;
		}

		if (Main.KEY_LOCK_ITEM.isActiveAndMatches(eventKey) && slot.getHasStack()) {
			LockHandler.toggleSlot(slot);
		}
	}

	@SubscribeEvent
	public void onGuiScreenEvent(MouseInputEvent e) {
		if (!LockHandler.hasLocks() || !(e.getGui() instanceof GuiContainer)) {
			return;
		}

		int button = Mouse.getEventButton();
		if (button != 0 && button != 1) {
			return;
		}

		Slot slot = ((GuiContainer) e.getGui()).getSlotUnderMouse();
		if (slot != null && LockHandler.isSlotLocked(slot)) {
			e.setCanceled(true);
		}
	}

	@SubscribeEvent
	public void onRenderOverlayEvent(RenderGameOverlayEvent.Post e) {
		if (!LockHandler.hasLocks()) {
			return;
		}

		RenderGameOverlayEvent.ElementType type = e.getType();
		if (type != RenderGameOverlayEvent.ElementType.EXPERIENCE && type != RenderGameOverlayEvent.ElementType.JUMPBAR) {
			return;
		}

		Minecraft mc = Minecraft.getMinecraft();
		EntityPlayer player = mc.player;
		if (player != null && mc.world != null && !player.isSpectator()) {
			RenderOverlay.drawHotbar(e.getResolution());
		}
	}

	@SubscribeEvent
	public void onContainerForegroundEvent(GuiContainerEvent.DrawForeground e) {
		if (LockHandler.hasLocks() && e.getGuiContainer() != null) {
			RenderOverlay.drawScreen(e.getGuiContainer());
		}
	}
}
