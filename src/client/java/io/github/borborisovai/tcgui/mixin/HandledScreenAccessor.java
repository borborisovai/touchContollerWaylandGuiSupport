package io.github.borborisovai.tcgui.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.ScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * What {@code MinecraftGuiMouseTarget} needs from container screens (inventory, chests, crafting
 * tables, the creative inventory, ...) to give them touch semantics, see there.
 */
@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
	@Accessor("x")
	int touchcontrollergui$getX();

	@Accessor("y")
	int touchcontrollergui$getY();

	@Accessor("handler")
	ScreenHandler touchcontrollergui$getHandler();

	/** Virtual: the creative inventory overrides it so that its tabs do not count as "outside". */
	@Invoker("isClickOutsideBounds")
	boolean touchcontrollergui$isClickOutsideBounds(double mouseX, double mouseY, int left, int top, int button);
}
