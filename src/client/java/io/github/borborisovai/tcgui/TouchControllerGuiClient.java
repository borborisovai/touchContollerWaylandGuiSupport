package io.github.borborisovai.tcgui;

import io.github.borborisovai.tcgui.client.MinecraftGuiMouseTarget;
import io.github.borborisovai.tcgui.config.GuiTouchConfig;
import io.github.borborisovai.tcgui.input.TouchControllerBridge;
import io.github.borborisovai.tcgui.input.TouchGuiController;
import io.github.borborisovai.tcgui.input.TouchSettings;
import io.github.borborisovai.tcgui.render.HeldStackTooltipRenderer;
import io.github.borborisovai.tcgui.render.TouchIndicatorRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Entry point of the mod.
 *
 * <p>Minecraft 1.21.1 uses GLFW, and GLFW has no touch input support at all. On Wayland the
 * compositor does not emulate a mouse for touch input either (unlike Windows or X11), so
 * touches never reach {@code Mouse}/{@code Screen}: the GUI simply ignores the touchscreen.</p>
 *
 * <p>TouchController works around this with its own native Wayland backend
 * ({@code proxy/server/linux/wayland.cpp}) that listens for {@code wl_touch} events next to
 * GLFW. But those pointers are only fed into TouchController's own on-screen controls - as
 * soon as a GUI is open TouchController throws them away
 * ({@code RenderEvents: if (GameState.inGui) touchStateModel.clearPointer()}).</p>
 *
 * <p>This mod taps that very same pointer stream and replays it as mouse events for the
 * currently open screen, so vanilla GUIs (inventories, crafting tables, buttons, chat, ...)
 * become touch enabled without reinventing any Wayland code.</p>
 */
public final class TouchControllerGuiClient implements ClientModInitializer {
	public static final String MOD_ID = "touchcontroller-gui";

	@Override
	public void onInitializeClient() {
		GuiTouchConfig config = GuiTouchConfig.load();
		TouchSettings settings = config.toSettings();
		MinecraftGuiMouseTarget target = new MinecraftGuiMouseTarget(settings);
		TouchGuiController controller = new TouchGuiController(target, settings);
		TouchControllerBridge.setHandler(controller);

		ClientTickEvents.END_CLIENT_TICK.register(client -> controller.onClientTick());
		TouchIndicatorRenderer.register(controller, config.showTouchIndicator);
		HeldStackTooltipRenderer.register(target, controller, config.heldItemTooltip);

		logDiagnostics(config);
	}

	private static void logDiagnostics(GuiTouchConfig config) {
		boolean touchController = FabricLoader.getInstance().isModLoaded("touchcontroller");
		boolean waylandPlatform = TouchControllerBridge.isWaylandPlatformAvailable();

		ModLog.LOGGER.info("Loaded (enabled: {}, touchcontroller: {}, wayland tap: {})",
				config.enabled, touchController, waylandPlatform);

		if (!touchController) {
			ModLog.LOGGER.warn("TouchController is not installed - GUI touch input stays inactive. "
					+ "Install TouchController (Fabric, 1.21.1) to use this mod.");
		}
		if (!waylandPlatform) {
			ModLog.LOGGER.warn("TouchController's WaylandPlatform class was not found. Either this is not "
					+ "TouchController's Wayland build, or TouchController changed internally - "
					+ "the mod needs an update in that case.");
		}
	}
}
