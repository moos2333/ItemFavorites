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
		// Only the local player joining a world should trigger a per-world lock reload.
		if (e.getEntity() == Minecraft.getMinecraft().player) {
			LockHandler.readFromFile();
		}
	}

	@SubscribeEvent
	public void onGuiKeyboardInputEvent(KeyboardInputEvent.Pre e) {
		if (!(e.getGui() instanceof GuiContainer)) {
			return;
		}

		// React only to fresh presses of the bound keys. Physical key state on every event
		// (including key repeats and unrelated keys held together) used to spam toggles and
		// cancel unrelated input.
		if (!Keyboard.getEventKeyState() || Keyboard.isRepeatEvent()) {
			return;
		}

		Slot slot = ((GuiContainer) e.getGui()).getSlotUnderMouse();
		if (slot == null || LockHandler.resolveSlotIndex(slot) < 0) {
			return;
		}

		int eventKey = Keyboard.getEventKey();
		if (Main.KEY_NEW_DROP.isActiveAndMatches(eventKey)) {
			if (LockHandler.isSlotLocked(slot)) {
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
		if (!(e.getGui() instanceof GuiContainer)) {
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
		// EXPERIENCE and JUMPBAR are mutually exclusive in vanilla (jump bar replaces the
		// experience bar while riding), so exactly one fires per frame. Keeping the original
		// trigger avoids relying on an element whose injection cannot be verified here.
		RenderGameOverlayEvent.ElementType type = e.getType();
		if (type != RenderGameOverlayEvent.ElementType.EXPERIENCE && type != RenderGameOverlayEvent.ElementType.JUMPBAR) {
			return;
		}

		Minecraft mc = Minecraft.getMinecraft();
		EntityPlayer player = mc.player;
		if (player != null && mc.world != null && !player.isSpectator()) {
			// Pass the event's resolution instead of constructing a new ScaledResolution.
			RenderOverlay.drawHotbar(e.getResolution());
		}
	}

	@SubscribeEvent
	public void onContainerForegroundEvent(GuiContainerEvent.DrawForeground e) {
		GuiContainer gui = e.getGuiContainer();
		if (gui != null) {
			RenderOverlay.drawScreen(gui);
		}
	}
}
