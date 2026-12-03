package io.github.borborisovai.tcgui.config;

import io.github.borborisovai.tcgui.TouchControllerGuiClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Function;

/**
 * The settings, on vanilla widgets, reachable through Mod Menu (or any other mod that opens it).
 * Changes apply immediately and are saved to {@code config/touchcontroller-gui.json} on close.
 *
 * <p>Like every other GUI, this screen is operated by touch - that is what this mod does.</p>
 */
public final class GuiTouchSettingsScreen extends Screen {
	private static final int COLUMN_WIDTH = 150;
	private static final int COLUMN_GAP = 10;
	private static final int ROW_HEIGHT = 24;
	private static final int TOP = 36;
	/** The long press delay slider moves in steps of this many milliseconds. */
	private static final double LONG_PRESS_STEP = 50.0D;

	private final Screen parent;
	private final GuiTouchConfig config;

	public GuiTouchSettingsScreen(Screen parent) {
		super(Text.literal("TouchController Wayland GUI Support"));
		this.parent = parent;
		this.config = TouchControllerGuiClient.config();
	}

	@Override
	protected void init() {
		int left = this.width / 2 - COLUMN_WIDTH - COLUMN_GAP / 2;
		int right = this.width / 2 + COLUMN_GAP / 2;

		int row = TOP;
		addDrawableChild(toggle(left, row, "Touch input in GUIs", config.enabled, v -> config.enabled = v));
		addDrawableChild(toggle(right, row, "Cursor follows the finger", config.moveVirtualCursor, v -> config.moveVirtualCursor = v));
		row += ROW_HEIGHT;
		addDrawableChild(toggle(left, row, "Touch indicator", config.showTouchIndicator, v -> config.showTouchIndicator = v));
		addDrawableChild(toggle(right, row, "Two finger scroll", config.twoFingerScroll, v -> config.twoFingerScroll = v));
		row += ROW_HEIGHT;
		addDrawableChild(toggle(left, row, "Tap outside closes GUI", config.tapOutsideCloses, v -> config.tapOutsideCloses = v));
		addDrawableChild(toggle(right, row, "Held item tooltip", config.heldItemTooltip, v -> config.heldItemTooltip = v));
		row += ROW_HEIGHT;
		addDrawableChild(toggle(left, row, "Long press splits stacks", config.longPressSplit, v -> config.longPressSplit = v));
		addDrawableChild(toggle(right, row, "Tooltips at the action bar", config.actionBarTooltips, v -> config.actionBarTooltips = v));
		row += ROW_HEIGHT;
		addDrawableChild(CyclingButtonWidget.<Integer>builder(button -> switch (button) {
			case 1 -> Text.literal("Right");
			case 2 -> Text.literal("Middle");
			default -> Text.literal("Left");
		}).values(List.of(0, 1, 2))
				.initially(Math.max(0, Math.min(config.clickButton, 2)))
				.build(left, row, COLUMN_WIDTH, 20, Text.literal("Emulated button"), (button, value) -> {
					config.clickButton = value;
					TouchControllerGuiClient.applySettings();
				}));
		addDrawableChild(toggle(right, row, "Debug logging", config.debugLogging, v -> config.debugLogging = v));
		row += ROW_HEIGHT;
		addDrawableChild(slider(left, row, "Scroll speed", 0.25D, 3.0D, config.scrollSensitivity,
				v -> config.scrollSensitivity = (float) v, v -> String.format("%.2f", v)));
		addDrawableChild(slider(right, row, "Drag threshold", 0.0D, 24.0D, config.dragThreshold,
				v -> config.dragThreshold = v, v -> String.format("%.0f px", v)));
		row += ROW_HEIGHT;
		addDrawableChild(slider(left, row, "Long press delay", 200.0D, 1500.0D, config.longPressMillis,
				v -> config.longPressMillis = (int) (Math.round(v / LONG_PRESS_STEP) * LONG_PRESS_STEP),
				v -> String.format("%.0f ms", Math.round(v / LONG_PRESS_STEP) * LONG_PRESS_STEP)));

		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), button -> close())
				.dimensions(this.width / 2 - COLUMN_WIDTH / 2, this.height - 28, COLUMN_WIDTH, 20).build());
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		this.renderBackground(context, mouseX, mouseY, delta);
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFF);
	}

	@Override
	public void close() {
		config.save();
		super.close();
	}

	private CyclingButtonWidget<Boolean> toggle(int x, int y, String label, boolean initial, Consumer<Boolean> setter) {
		return CyclingButtonWidget.onOffBuilder(Text.literal("ON"), Text.literal("OFF"))
				.initially(initial)
				.build(x, y, COLUMN_WIDTH, 20, Text.literal(label), (button, value) -> {
					setter.accept(value);
					TouchControllerGuiClient.applySettings();
				});
	}

	private SliderWidget slider(int x, int y, String label, double min, double max, double current,
	                            DoubleConsumer setter, Function<Double, String> format) {
		double value = Math.max(0.0D, Math.min(1.0D, (current - min) / (max - min)));
		return new SliderWidget(x, y, COLUMN_WIDTH, 20, Text.literal(label + ": " + format.apply(current)), value) {
			@Override
			protected void updateMessage() {
				setMessage(Text.literal(label + ": " + format.apply(scaled())));
			}

			@Override
			protected void applyValue() {
				setter.accept(scaled());
				TouchControllerGuiClient.applySettings();
			}

			private double scaled() {
				return min + (max - min) * this.value;
			}
		};
	}
}
