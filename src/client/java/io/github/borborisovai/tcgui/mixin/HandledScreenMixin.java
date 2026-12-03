package io.github.borborisovai.tcgui.mixin;

import io.github.borborisovai.tcgui.render.TooltipPlacement;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Item tooltips of container GUIs are drawn where the action bar is instead of under the finger,
 * when the hover comes from a finger - see {@link TooltipPlacement}.
 */
@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin extends Screen {
	protected HandledScreenMixin(Text title) {
		super(title);
	}

	@Inject(method = "drawMouseoverTooltip", at = @At("HEAD"), cancellable = true)
	private void touchcontrollergui$tooltipAtTheActionBar(DrawContext context, int x, int y, CallbackInfo ci) {
		Slot slot = ((HandledScreenAccessor) this).touchcontrollergui$getFocusedSlot();
		if (slot == null || !slot.hasStack()) {
			return;
		}

		int[] position = TooltipPlacement.actionBarOrVanilla(this, this.textRenderer, slot.getStack());
		if (position == null) {
			return;
		}

		context.drawItemTooltip(this.textRenderer, slot.getStack(), position[0], position[1]);
		ci.cancel();
	}
}
