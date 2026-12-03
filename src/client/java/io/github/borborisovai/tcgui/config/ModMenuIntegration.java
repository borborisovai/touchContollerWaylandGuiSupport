package io.github.borborisovai.tcgui.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Adds a "Configure" button to this mod's entry in Mod Menu. Only loaded when Mod Menu is
 * installed, which is why Mod Menu is a compile time only dependency.
 */
public final class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return GuiTouchSettingsScreen::new;
	}
}
