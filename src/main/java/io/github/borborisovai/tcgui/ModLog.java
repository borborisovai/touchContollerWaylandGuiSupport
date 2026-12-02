package io.github.borborisovai.tcgui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared logger, usable from the common and the client source set. */
public final class ModLog {
	public static final Logger LOGGER = LoggerFactory.getLogger("TouchController GUI");

	private ModLog() {
	}
}
