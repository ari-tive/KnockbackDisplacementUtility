package com.akd;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/**
 * The knockback displacement engine.
 *
 * <p>Vanilla computes a hit's knockback direction on the server from the attacker's yaw, using the
 * yaw it was last sent. This class does exactly what a player does by hand - flick the view to the
 * side, then click - and nothing else: it turns the camera, and it presses the attack key.
 *
 * <p>The flick is kept up for at least one full tick so the ordinary end-of-tick rotation packet has
 * carried the flicked yaw to the server. On the click tick the camera is put back on the player's
 * real aim before the crosshair is recalculated, so the click is an ordinary hit on the target,
 * while the server still holds the flicked yaw for the moment it resolves the attack.
 *
 * <p>No packets are built, modified or sent from this class. The rotation packets are the ones
 * vanilla sends from the camera every tick, and the attack is the one vanilla sends from its own
 * attack key handling, including the attack cooldown, reach and swing.
 */
public final class KnockbackDisplacer {
	/** One tick at the vanilla 20 ticks per second. */
	private static final float MS_PER_TICK = 50.0F;

	private static final FlickSequence sequence = new FlickSequence();

	/** True while the mod itself is holding the forward key down. */
	private static boolean holdingForward;
	/** True while the mod itself is the one that started the sprint. */
	private static boolean startedSprint;
	/** Millisecond timestamp until which those keys stay down. */
	private static long releaseKeysAtMs;

	private KnockbackDisplacer() {
	}

	// ---------------------------------------------------------------- tick

	public static void tick(MinecraftClient client) {
		// Always drain the key so a press is never replayed later.
		boolean pressed = false;
		while (AkdClient.FLICK_KEY.wasPressed()) {
			pressed = true;
		}

		if (client.player == null || client.world == null || client.currentScreen != null
				|| !client.player.isAlive()) {
			// Leaving mid-flick must not leave the camera turned away from where the player aims.
			float undo = sequence.cancel();
			if (undo != 0.0F && client.player != null) {
				turn(client, undo);
			}
			releaseMoveKeys(client);
			return;
		}

		if (sequence.isActive()) {
			float delta = sequence.update();
			if (delta != 0.0F) {
				// Applied before the tick's crosshair update, which is what lets the click land.
				turn(client, delta);
			}
			if (sequence.consumeClick()) {
				click(client);
			}
		} else {
			AkdConfig config = AkdConfig.get();
			if (config.enabled && shouldStart(client, config, pressed)) {
				start(client);
			}
		}

		updateMoveKeys(client);
	}

	/**
	 * Whether this tick starts a flick, according to the trigger setting. In the auto modes the
	 * player's own attack press is taken off the key here, before vanilla's attack handling runs,
	 * and {@link #click} puts it back on the click tick - so the hit is still vanilla's own click,
	 * just one flick later.
	 */
	private static boolean shouldStart(MinecraftClient client, AkdConfig config, boolean keyPressed) {
		boolean auto = config.trigger.allowsAuto() && takeAttackPress(client);
		boolean manual = config.trigger.allowsKeybind() && keyPressed;
		return auto || manual;
	}

	/**
	 * Takes this tick's press of the attack key, but only when the crosshair is on an entity, so a
	 * click that would not be a hit is left entirely to vanilla and never swallowed.
	 */
	private static boolean takeAttackPress(MinecraftClient client) {
		if (!(client.crosshairTarget instanceof EntityHitResult)) {
			return false;
		}
		boolean pressed = false;
		while (client.options.attackKey.wasPressed()) {
			pressed = true;
		}
		return pressed;
	}

	private static void start(MinecraftClient client) {
		AkdConfig config = AkdConfig.get();
		boolean animate = config.visibleFlick && config.smoothFlick;

		int outTicks = animate ? Math.max(1, ticks(config.flickTimeMs)) : 1;
		int holdTicks = ticks(config.flickBackIntervalMs + config.waitBeforeClickMs);

		sequence.start(config.pickAngle(), animate, outTicks, holdTicks);

		if (config.alwaysKbHit) {
			// Walk into the hit and be sprinting for it, the way a sprint hit is made. Vanilla owns
			// the sprint command and sends it, so the sprint state the server sees is genuine.
			pressKeys(client);
			releaseKeysAtMs = System.currentTimeMillis()
					+ (outTicks + holdTicks + 1) * 50L
					+ Math.max(0, config.moveForwardOverheadMs);
		}
	}

	private static int ticks(int ms) {
		return Math.max(0, Math.round(ms / MS_PER_TICK));
	}

	private static void turn(MinecraftClient client, float delta) {
		client.player.setYaw(MathHelper.wrapDegrees(client.player.getYaw() + delta));
	}

	/**
	 * Queues one left click the way the mouse does it: the vanilla attack key is marked as pressed
	 * for this tick, and {@code MinecraftClient#handleInputEvents} turns it into
	 * {@code doAttack()}, which fires at whatever the crosshair is on.
	 */
	private static void click(MinecraftClient client) {
		InputUtil.Key bound = InputUtil.fromTranslationKey(
				client.options.attackKey.getBoundKeyTranslationKey());
		KeyBinding.onKeyPressed(bound);

		// If the flick key is bound to the same key as attack, our own click would re-arm the mod.
		while (AkdClient.FLICK_KEY.wasPressed()) {
			// Discard.
		}
	}

	// -------------------------------------------------------------- movement keys

	private static void pressKeys(MinecraftClient client) {
		if (client.player == null) {
			return;
		}

		// Only take the forward key if the player is not already holding it, so it can be handed
		// back exactly as it was found instead of being forced up or down.
		KeyBinding forward = client.options.forwardKey;
		if (!forward.isPressed()) {
			forward.setPressed(true);
			holdingForward = true;
		}

		// The sprint key is never touched: autosprint and toggle-sprint mods watch its pressed
		// state, and clearing it while the player holds it is what stopped sprinting. The sprint
		// state is set the same way those mods set it, and vanilla sends the sprint command itself.
		if (!client.player.isSprinting()) {
			client.player.setSprinting(true);
			startedSprint = true;
		}
	}

	private static void updateMoveKeys(MinecraftClient client) {
		if (client.player != null && System.currentTimeMillis() < releaseKeysAtMs) {
			// Re-assert every tick: the game clears key states when the window loses focus.
			pressKeys(client);
			return;
		}
		releaseMoveKeys(client);
	}

	private static void releaseMoveKeys(MinecraftClient client) {
		if (holdingForward) {
			holdingForward = false;
			KeyBinding forward = client.options.forwardKey;
			// Never lift a key the player is holding themselves.
			if (!isPhysicallyPressed(client, forward)) {
				forward.setPressed(false);
			}
		}

		if (startedSprint) {
			startedSprint = false;
			// Only undo a sprint this mod started, and never one the player is asking for with
			// their sprint key. Sprint mods that keep sprint on will simply set it again.
			if (client.player != null && client.player.isSprinting()
					&& !client.options.sprintKey.isPressed()) {
				client.player.setSprinting(false);
			}
		}
	}

	private static boolean isPhysicallyPressed(MinecraftClient client, KeyBinding key) {
		InputUtil.Key bound = InputUtil.fromTranslationKey(key.getBoundKeyTranslationKey());
		if (bound.getCategory() == InputUtil.Type.KEYSYM) {
			return InputUtil.isKeyPressed(client.getWindow(), bound.getCode());
		}
		if (bound.getCategory() == InputUtil.Type.MOUSE) {
			return GLFW.glfwGetMouseButton(client.getWindow().getHandle(), bound.getCode()) == GLFW.GLFW_PRESS;
		}
		return false;
	}
}
