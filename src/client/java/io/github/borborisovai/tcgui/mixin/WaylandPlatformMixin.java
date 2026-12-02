package io.github.borborisovai.tcgui.mixin;

import io.github.borborisovai.tcgui.input.TouchControllerBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Observes every message TouchController polls from its native Wayland backend
 * ({@code proxy/server/linux/wayland.cpp} &rarr; {@code Interface.pollEvent} &rarr;
 * {@code WaylandPlatform.pollEvent}).
 *
 * <p>TouchController only uses those pointers for its own on-screen controls and drops them
 * while a GUI is open ({@code RenderEvents: if (GameState.inGui) touchStateModel.clearPointer()}),
 * which is exactly the gap this mod fills. The message itself is left untouched, so
 * TouchController keeps behaving as before.</p>
 *
 * <p>The target is a TouchController class, so this mixin is not remapped
 * ({@code remap = false}) and only passes the message on as {@link Object} - everything that
 * needs Minecraft classes lives in {@link TouchControllerBridge}'s callers.</p>
 */
@Mixin(targets = "top.fifthlight.touchcontroller.common.platform.wayland.WaylandPlatform", remap = false)
public abstract class WaylandPlatformMixin {
	@Inject(method = "pollEvent", at = @At("RETURN"))
	private void touchcontrollergui$onPollEvent(CallbackInfoReturnable<Object> cir) {
		TouchControllerBridge.accept(cir.getReturnValue());
	}
}
