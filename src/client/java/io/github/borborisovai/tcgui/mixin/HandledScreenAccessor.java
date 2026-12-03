package io.github.borborisovai.tcgui.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * What {@code MinecraftGuiMouseTarget} and {@code StackSplitGesture} need from container screens
 * (inventory, chests, crafting tables, the creative inventory, ...) to give them touch semantics.
 */
@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
	@Accessor("x")
	int touchcontrollergui$getX();

	@Accessor("y")
	int touchcontrollergui$getY();

	@Accessor("backgroundHeight")
	int touchcontrollergui$getBackgroundHeight();

	@Accessor("handler")
	ScreenHandler touchcontrollergui$getHandler();

	/** The slot under the mouse (what the screen highlights and shows the tooltip of). */
	@Accessor("focusedSlot")
	Slot touchcontrollergui$getFocusedSlot();

	/** Virtual: the creative inventory overrides it so that its tabs do not count as "outside". */
	@Invoker("isClickOutsideBounds")
	boolean touchcontrollergui$isClickOutsideBounds(double mouseX, double mouseY, int left, int top, int button);

	@Invoker("getSlotAt")
	Slot touchcontrollergui$getSlotAt(double mouseX, double mouseY);
}
