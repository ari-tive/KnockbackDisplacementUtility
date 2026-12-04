package com.akd;

/** What is allowed to start a flick. */
public enum TriggerMode {
	/** Every left click you make on an entity starts a flick. */
	ALWAYS,
	/** Only the keybind starts a flick. */
	KEYBIND,
	/** Both the keybind and your own left clicks start a flick. */
	BOTH;

	public boolean allowsKeybind() {
		return this != ALWAYS;
	}

	public boolean allowsAuto() {
		return this != KEYBIND;
	}
}
