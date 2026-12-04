package com.akd;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AkdClient implements ClientModInitializer {
	public static final String MOD_ID = "akd";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static KeyBinding FLICK_KEY;
	public static KeyBinding.Category CATEGORY;

	@Override
	public void onInitializeClient() {
		AkdConfig.get();

		CATEGORY = KeyBinding.Category.create(Identifier.of(MOD_ID, "flick"));
		FLICK_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.akd.flick",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_Z,
				CATEGORY
		));

		ClientTickEvents.START_CLIENT_TICK.register(KnockbackDisplacer::tick);

		// Do not resolve the key's localized text here: InputUtil asks GLFW for the key name
		// (GLFW.glfwGetKeyName) while GLFW is still uninitialised, which leaves a "GLFW error
		// before init" behind and crashes the game when the render backend starts.
		LOGGER.info("akd v2 loaded: flick key = {} (change it in Options > Controls)",
				FLICK_KEY.getBoundKeyTranslationKey());
	}
}
