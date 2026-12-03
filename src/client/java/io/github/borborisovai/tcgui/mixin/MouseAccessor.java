package io.github.borborisovai.tcgui.mixin;

import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Lets the mod move the invisible virtual mouse together with the finger. {@code GameRenderer}
 * derives the {@code mouseX}/{@code mouseY} handed to screens from these fields, so hover
 * highlights and tooltips work without a physical mouse.
 */
@Mixin(Mouse.class)
public interface MouseAccessor {
	@Accessor("x")
	double touchcontrollergui$getX();

	@Accessor("y")
	double touchcontrollergui$getY();

	@Accessor("x")
	void touchcontrollergui$setX(double x);

	@Accessor("y")
	void touchcontrollergui$setY(double y);
}
