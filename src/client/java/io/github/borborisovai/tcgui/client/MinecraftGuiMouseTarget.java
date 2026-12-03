package io.github.borborisovai.tcgui.client;

import io.github.borborisovai.tcgui.input.GuiMouseTarget;
import io.github.borborisovai.tcgui.input.TouchSettings;
import io.github.borborisovai.tcgui.mixin.HandledScreenAccessor;
import io.github.borborisovai.tcgui.mixin.MouseAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.util.Window;
import net.minecraft.item.ItemStack;

/**
 * {@link GuiMouseTarget} backed by the real game: forwards the synthesized events to the
 * currently open {@link Screen} and moves the virtual mouse cursor.
 *
 * <p>Container screens (inventory, chests, ...) get the semantics of a mouse rather than those of
 * the game's own touch mode. Vanilla touch mode never picks a stack up on a tap - it only moves
 * items when the finger is dragged to another slot and spreads them one by one when the finger
 * lingers over a slot - which is awkward with the event stream of a real finger. With mouse
 * semantics a tap picks the stack up onto the cursor (and shows its tooltip), the next tap puts
 * it down, and a deliberate drag spreads it like a mouse drag does. What touch mode gets right
 * is kept: tapping next to the GUI closes it.</p>
 */
public final class MinecraftGuiMouseTarget implements GuiMouseTarget {
	private TouchSettings settings;

	/** The stack on the cursor was picked up by a finger (not by a real mouse): show its tooltip. */
	private boolean heldByTouch;

	public MinecraftGuiMouseTarget(TouchSettings settings) {
		this.settings = settings;
	}

	public TouchSettings settings() {
		return settings;
	}

	/** Settings may change while the game runs (settings screen); takes effect with the next event. */
	public void updateSettings(TouchSettings settings) {
		this.settings = settings;
	}

	public boolean isHeldByTouch() {
		return heldByTouch;
	}

	public void clearHeldByTouch() {
		heldByTouch = false;
	}

	@Override
	public Object currentScreen() {
		return MinecraftClient.getInstance().currentScreen;
	}

	@Override
	public boolean overlayActive() {
		return MinecraftClient.getInstance().getOverlay() != null;
	}

	@Override
	public double scaledWidth() {
		return MinecraftClient.getInstance().getWindow().getScaledWidth();
	}

	@Override
	public double scaledHeight() {
		return MinecraftClient.getInstance().getWindow().getScaledHeight();
	}

	/**
	 * {@code Mouse#x}/{@code Mouse#y} hold window pixels, just like GLFW reports them, and
	 * {@code GameRenderer} scales them down for the screen it renders.
	 */
	@Override
	public void moveCursor(double normX, double normY) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (!(client.mouse instanceof MouseAccessor accessor)) {
			return;
		}

		Window window = client.getWindow();
		accessor.touchcontrollergui$setX(clamp01(normX) * window.getWidth());
		accessor.touchcontrollergui$setY(clamp01(normY) * window.getHeight());
	}

	@Override
	public void press(double x, double y, int button) {
		MinecraftClient client = MinecraftClient.getInstance();
		Screen screen = client.currentScreen;
		if (screen == null) {
			return;
		}

		if (!(screen instanceof HandledScreenAccessor handled)) {
			screen.mouseClicked(x, y, button);
			return;
		}

		if (settings.tapOutsideCloses()
				&& handled.touchcontrollergui$isClickOutsideBounds(x, y, handled.touchcontrollergui$getX(), handled.touchcontrollergui$getY(), button)) {
			// Next to the GUI: the game's own touch mode handles this exactly as we want - it closes the
			// screen when nothing is held, drops the held stack otherwise, and container screens that
			// have clickable parts outside of their panel (creative tabs) deal with them first.
			withTouchscreen(client, true, () -> screen.mouseClicked(x, y, button));
			return;
		}

		ItemStack before = handled.touchcontrollergui$getHandler().getCursorStack();
		withTouchscreen(client, false, () -> screen.mouseClicked(x, y, button));
		if (before.isEmpty() && !handled.touchcontrollergui$getHandler().getCursorStack().isEmpty()) {
			heldByTouch = true;
		}
	}

	@Override
	public void move(double x, double y) {
		Screen screen = MinecraftClient.getInstance().currentScreen;
		if (screen != null) {
			screen.mouseMoved(x, y);
		}
	}

	@Override
	public void drag(double x, double y, int button, double deltaX, double deltaY) {
		MinecraftClient client = MinecraftClient.getInstance();
		Screen screen = client.currentScreen;
		if (screen instanceof HandledScreen) {
			withTouchscreen(client, false, () -> screen.mouseDragged(x, y, button, deltaX, deltaY));
		} else if (screen != null) {
			screen.mouseDragged(x, y, button, deltaX, deltaY);
		}
	}

	@Override
	public void release(double x, double y, int button) {
		MinecraftClient client = MinecraftClient.getInstance();
		Screen screen = client.currentScreen;
		if (screen instanceof HandledScreen) {
			withTouchscreen(client, false, () -> screen.mouseReleased(x, y, button));
		} else if (screen != null) {
			screen.mouseReleased(x, y, button);
		}
	}

	@Override
	public void scroll(double x, double y, double horizontalAmount, double verticalAmount) {
		Screen screen = MinecraftClient.getInstance().currentScreen;
		if (screen != null) {
			screen.mouseScrolled(x, y, horizontalAmount, verticalAmount);
		}
	}

	/**
	 * Runs {@code action} with the "Touch Mode" option forced to {@code touchscreen}. {@code HandledScreen}
	 * reads the option while handling the mouse events, so this is what switches between its touch
	 * and mouse semantics without touching the user's setting.
	 */
	private static void withTouchscreen(MinecraftClient client, boolean touchscreen, Runnable action) {
		SimpleOption<Boolean> option = client.options.getTouchscreen();
		boolean previous = option.getValue();
		option.setValue(touchscreen);
		try {
			action.run();
		} finally {
			option.setValue(previous);
		}
	}

	private static double clamp01(double value) {
		return value < 0.0D ? 0.0D : Math.min(value, 1.0D);
	}
}
