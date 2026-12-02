package io.github.borborisovai.tcgui.client;

import io.github.borborisovai.tcgui.input.GuiMouseTarget;
import io.github.borborisovai.tcgui.mixin.MouseAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.Window;

/**
 * {@link GuiMouseTarget} backed by the real game: forwards the synthesized events to the
 * currently open {@link Screen} and moves the virtual mouse cursor.
 */
public final class MinecraftGuiMouseTarget implements GuiMouseTarget {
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
		Screen screen = MinecraftClient.getInstance().currentScreen;
		if (screen != null) {
			screen.mouseClicked(x, y, button);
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
		Screen screen = MinecraftClient.getInstance().currentScreen;
		if (screen != null) {
			screen.mouseDragged(x, y, button, deltaX, deltaY);
		}
	}

	@Override
	public void release(double x, double y, int button) {
		Screen screen = MinecraftClient.getInstance().currentScreen;
		if (screen != null) {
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

	private static double clamp01(double value) {
		return value < 0.0D ? 0.0D : Math.min(value, 1.0D);
	}
}
