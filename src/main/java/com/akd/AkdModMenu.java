package com.akd;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;
import java.util.function.IntConsumer;

/** Mod Menu entry point: builds the Cloth Config screen. */
public final class AkdModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return AkdModMenu::buildScreen;
	}

	private static Screen buildScreen(Screen parent) {
		AkdConfig config = AkdConfig.get();

		ConfigBuilder builder = ConfigBuilder.create()
				.setParentScreen(parent)
				.setTitle(Text.translatable("akd.config.title"))
				.setSavingRunnable(config::save);
		ConfigEntryBuilder entries = builder.entryBuilder();

		ConfigCategory flick = builder.getOrCreateCategory(Text.translatable("akd.config.category.flick"));
		ConfigCategory hit = builder.getOrCreateCategory(Text.translatable("akd.config.category.hit"));
		ConfigCategory controls = builder.getOrCreateCategory(Text.translatable("akd.config.category.controls"));

		flick.addEntry(entries
				.startIntSlider(Text.translatable("akd.config.flick_degrees"), config.flickDegrees, 1, 180)
				.setDefaultValue(90)
				.setTooltip(Text.translatable("akd.config.flick_degrees.tooltip"))
				.setSaveConsumer(value -> config.flickDegrees = value)
				.build());

		flick.addEntry(entries
				.startEnumSelector(Text.translatable("akd.config.direction"), FlickDirection.class, config.direction)
				.setDefaultValue(FlickDirection.RIGHT)
				.setEnumNameProvider(value -> Text.translatable("akd.config.direction." + value.name().toLowerCase(Locale.ROOT)))
				.setTooltip(Text.translatable("akd.config.direction.tooltip"))
				.setSaveConsumer(value -> config.direction = value)
				.build());

		flick.addEntry(entries
				.startIntSlider(Text.translatable("akd.config.angle_randomization"), config.angleRandomization, 0, 180)
				.setDefaultValue(0)
				.setTooltip(Text.translatable("akd.config.angle_randomization.tooltip"))
				.setSaveConsumer(value -> config.angleRandomization = value)
				.build());

		flick.addEntry(entries
				.startBooleanToggle(Text.translatable("akd.config.visible_flick"), config.visibleFlick)
				.setDefaultValue(true)
				.setTooltip(Text.translatable("akd.config.visible_flick.tooltip"))
				.setSaveConsumer(value -> config.visibleFlick = value)
				.build());

		flick.addEntry(entries
				.startBooleanToggle(Text.translatable("akd.config.smooth_flick"), config.smoothFlick)
				.setDefaultValue(true)
				.setTooltip(Text.translatable("akd.config.smooth_flick.tooltip"))
				.setSaveConsumer(value -> config.smoothFlick = value)
				.build());

		addMillisField(entries, flick, "akd.config.flick_time", config.flickTimeMs, 200, 5_000,
				value -> config.flickTimeMs = value);
		addMillisField(entries, flick, "akd.config.flick_back_interval", config.flickBackIntervalMs, 100, 5_000,
				value -> config.flickBackIntervalMs = value);

		hit.addEntry(entries
				.startBooleanToggle(Text.translatable("akd.config.always_kb_hit"), config.alwaysKbHit)
				.setDefaultValue(true)
				.setTooltip(Text.translatable("akd.config.always_kb_hit.tooltip"))
				.setSaveConsumer(value -> config.alwaysKbHit = value)
				.build());

		addMillisField(entries, hit, "akd.config.wait_before_click", config.waitBeforeClickMs, 50, 5_000,
				value -> config.waitBeforeClickMs = value);
		addMillisField(entries, hit, "akd.config.move_forward_overhead", config.moveForwardOverheadMs, 10, 1_000,
				value -> config.moveForwardOverheadMs = value);

		controls.addEntry(entries
				.startBooleanToggle(Text.translatable("akd.config.enabled"), config.enabled)
				.setDefaultValue(true)
				.setTooltip(Text.translatable("akd.config.enabled.tooltip"))
				.setSaveConsumer(value -> config.enabled = value)
				.build());

		controls.addEntry(entries
				.startEnumSelector(Text.translatable("akd.config.trigger"), TriggerMode.class, config.trigger)
				.setDefaultValue(TriggerMode.KEYBIND)
				.setEnumNameProvider(value -> Text.translatable("akd.config.trigger." + value.name().toLowerCase(Locale.ROOT)))
				.setTooltip(Text.translatable("akd.config.trigger.tooltip"))
				.setSaveConsumer(value -> config.trigger = value)
				.build());

		controls.addEntry(entries
				.startKeyCodeField(
						Text.translatable("akd.config.keybind"),
						InputUtil.fromTranslationKey(AkdClient.FLICK_KEY.getBoundKeyTranslationKey()))
				.setDefaultValue(InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_Z))
				.setTooltip(Text.translatable("akd.config.keybind.tooltip"))
				.setKeySaveConsumer(key -> {
					AkdClient.FLICK_KEY.setBoundKey(key);
					KeyBinding.updateKeysByCode();
					MinecraftClient.getInstance().options.write();
				})
				.build());

		return builder.build();
	}

	/**
	 * A box you type an exact number of milliseconds into, rather than a slider. The value is still
	 * clamped to {@code 0..max}, the same range the screen has always allowed.
	 */
	private static void addMillisField(ConfigEntryBuilder entries, ConfigCategory category, String key, int value,
									   int defaultValue, int max, IntConsumer saveConsumer) {
		category.addEntry(entries
				.startIntField(Text.translatable(key), value)
				.setDefaultValue(defaultValue)
				.setMin(0)
				.setMax(max)
				.setTooltip(Text.translatable(key + ".tooltip"))
				.setSaveConsumer(saveConsumer::accept)
				.build());
	}
}
