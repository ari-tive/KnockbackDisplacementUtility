package com.akd;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Settings stored in {@code config/akd.json}.
 *
 * <p>All durations are in milliseconds; they are rounded to whole ticks, because the server only
 * ever sees one rotation per tick.
 */
public final class AkdConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("akd.json");
	private static AkdConfig instance;

	/** Master switch. */
	public boolean enabled = true;

	/** Whether the keybind, your own left clicks, or both start a flick. */
	public TriggerMode trigger = TriggerMode.KEYBIND;

	/** Angle the knockback is displaced by, in degrees. */
	public int flickDegrees = 90;
	/** Right, left or random on every flick. */
	public FlickDirection direction = FlickDirection.RIGHT;
	/** Random spread added to (or taken from) the angle on every flick, in degrees. */
	public int angleRandomization = 0;

	/** Turn the view out over {@link #flickTimeMs} instead of snapping straight to the angle. */
	public boolean visibleFlick = true;
	/** Ease the turn out instead of moving at a constant speed. */
	public boolean smoothFlick = true;
	/** Time to turn from the aim to the flick angle. */
	public int flickTimeMs = 200;
	/** How long the flicked view is held before the view goes back and the click fires. */
	public int flickBackIntervalMs = 100;

	/** Hold forward and sprint through the hit so it counts as a sprint knockback hit. */
	public boolean alwaysKbHit = true;
	/** Extra time the flick is held before the click. */
	public int waitBeforeClickMs = 50;
	/** Time the forward and sprint keys stay down after the click. */
	public int moveForwardOverheadMs = 10;

	/**
	 * Signed angle for one flick: the configured angle plus its randomization, flipped by the
	 * direction setting.
	 */
	public float pickAngle() {
		float degrees = flickDegrees;
		if (angleRandomization > 0) {
			degrees += (float) ((Math.random() * 2.0D - 1.0D) * angleRandomization);
		}
		return Math.clamp(degrees * direction.pickSign(), -180.0F, 180.0F);
	}

	public static AkdConfig get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	private static AkdConfig load() {
		AkdConfig config = new AkdConfig();
		if (Files.exists(PATH)) {
			try {
				AkdConfig stored = GSON.fromJson(Files.readString(PATH, StandardCharsets.UTF_8), AkdConfig.class);
				if (stored != null) {
					config = stored;
				}
			} catch (Exception e) {
				AkdClient.LOGGER.warn("Could not read {}, using defaults", PATH, e);
			}
		}
		config.clamp();
		return config;
	}

	/** Keeps hand-edited or corrupted values inside the ranges the screen allows. */
	public void clamp() {
		flickDegrees = Math.clamp(flickDegrees, 1, 180);
		angleRandomization = Math.clamp(angleRandomization, 0, 180);
		flickTimeMs = Math.clamp(flickTimeMs, 0, 5_000);
		flickBackIntervalMs = Math.clamp(flickBackIntervalMs, 0, 5_000);
		waitBeforeClickMs = Math.clamp(waitBeforeClickMs, 0, 5_000);
		moveForwardOverheadMs = Math.clamp(moveForwardOverheadMs, 0, 1_000);
		if (direction == null) {
			direction = FlickDirection.RIGHT;
		}
		if (trigger == null) {
			trigger = TriggerMode.KEYBIND;
		}
	}

	public void save() {
		clamp();
		try {
			Files.createDirectories(PATH.getParent());
			Files.writeString(PATH, GSON.toJson(this), StandardCharsets.UTF_8);
		} catch (IOException e) {
			AkdClient.LOGGER.warn("Could not write {}", PATH, e);
		}
	}
}
