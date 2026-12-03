package io.github.borborisovai.tcgui.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonIOException;
import com.google.gson.JsonSyntaxException;
import io.github.borborisovai.tcgui.ModLog;
import io.github.borborisovai.tcgui.input.TouchSettings;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Tiny JSON config, stored in {@code config/touchcontroller-gui.json} (created with defaults
 * on first launch). Fields are public so Gson can (de)serialize them without boilerplate.
 *
 * <p>Edited in game through the settings screen (Mod Menu), or by hand in the file; values edited
 * by hand apply after a restart.</p>
 */
public final class GuiTouchConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final String FILE_NAME = "touchcontroller-gui.json";

	/** Master switch for the whole mod. */
	public boolean enabled = true;
	/** Move the (invisible) virtual mouse together with the finger, so hover highlights and tooltips follow it. */
	public boolean moveVirtualCursor = true;
	/** Draw a small ring at every finger position while a GUI is open. */
	public boolean showTouchIndicator = true;
	/** Second finger scrolls the widget under the first finger (lists, creative inventory, chat, ...). */
	public boolean twoFingerScroll = true;
	/** Scroll speed multiplier, use a negative value to invert the direction. */
	public float scrollSensitivity = 1.0F;
	/** Mouse button emulated by a touch: 0 = left, 1 = right, 2 = middle. */
	public int clickButton = 0;
	/** Scaled pixels a finger has to travel before its movement counts as a drag (jitter of a tap must not). */
	public double dragThreshold = 8.0D;
	/** Tapping next to a container GUI (inventory, chest, ...) closes it, like the game's own touch mode. */
	public boolean tapOutsideCloses = true;
	/** Show the tooltip of the item picked up with a finger while it floats on the cursor. */
	public boolean heldItemTooltip = true;
	/** Press and hold a stack in a container GUI: a bar above the slot selects how many items to take (Bedrock). */
	public boolean longPressSplit = true;
	/** How long the finger has to rest on a stack for that, in milliseconds. */
	public int longPressMillis = 500;
	/** Item tooltips of container GUIs appear on the action bar (bottom center) instead of under the finger (Bedrock). */
	public boolean actionBarTooltips = true;
	/** Log every touch event (spammy, only for debugging). */
	public boolean debugLogging = false;

	private transient Path path;

	public static GuiTouchConfig load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
		GuiTouchConfig config = null;

		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				config = GSON.fromJson(reader, GuiTouchConfig.class);
			} catch (IOException | JsonIOException | JsonSyntaxException e) {
				ModLog.LOGGER.error("Cannot read {}, using defaults", path, e);
			}
		}

		if (config == null) {
			config = new GuiTouchConfig();
		}

		config.path = path;
		config.save();
		return config;
	}

	/** Snapshot of the settings the pointer state machine works with. */
	public TouchSettings toSettings() {
		return new TouchSettings(enabled, moveVirtualCursor, twoFingerScroll, scrollSensitivity, clickButton, debugLogging,
				dragThreshold, tapOutsideCloses, heldItemTooltip, showTouchIndicator,
				longPressSplit, longPressMillis, actionBarTooltips);
	}

	public void save() {
		if (path == null) {
			return;
		}

		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			ModLog.LOGGER.error("Cannot save {}", path, e);
		}
	}
}
