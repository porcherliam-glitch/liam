package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import de.novaclient.Modules;
import de.novaclient.module.Category;
import de.novaclient.module.HudModule;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.Setting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.ModuleIcons;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** The names of all active modules, longest first. New ones slide in. */
public final class ArrayListModule extends HudModule {
	private static final float ROW = 21;
	private static final float SIZE = 12;

	private record Entry(Module module, String name, String mode, float width, float visible) {
	}

	private final ModeSetting paint = mode("paint", "Farben", "Thema", "Regenbogen", "Nach Kategorie", "Weiß");
	private final BoolSetting icons = bool("icons", "Symbole zeigen", false);
	private final BoolSetting modes = bool("modes", "Gewählte Art dahinter zeigen", true);
	private final BoolSetting glow = bool("glow", "Leuchten hinter dem Text", false);
	private final ModeSetting order = mode("order", "Reihenfolge", "Nach Länge", "Nach Alphabet", "Zuletzt eingeschaltet");
	private final ModeSetting bar = mode("bar", "Farbstreifen", "Am Rand", "Gegenüber", "Ohne");
	private final BoolSetting small = bool("small", "Alles klein schreiben", false);
	private final NumberSetting space = number("space", "Abstand der Zeilen", 2, 0, 8, 1);
	private final BoolSetting looks = bool("looks", "Auch Aussehen und Anzeigen", true);
	private final NumberSetting wave = number("wave", "Länge des Farbverlaufs", 42, 0, 150, 5);
	private final Map<Module, Anim> presence = new LinkedHashMap<>();
	private List<Entry> entries = List.of();
	private long updated = -1;

	public ArrayListModule() {
		super("array_list", "Aktive Module", "Liste der eingeschalteten Module.", 0.992, 0.012, true);
	}

	private List<Entry> entries(boolean preview) {
		if (updated != AnimationManager.frame()) {
			updated = AnimationManager.frame();
			List<Module> active = Modules.active().stream().filter(module -> looks.on() || module.category() != Category.COSMETICS && module.category() != Category.HUD && module.category() != Category.RENDER).toList();
			active.forEach(module -> presence.computeIfAbsent(module, key -> new Anim(0)));
			presence.forEach((module, visible) -> visible.to(active.contains(module), Anim.NORMAL));
			presence.values().removeIf(visible -> visible.get() <= 0);
			List<Entry> result = new ArrayList<>();
			presence.forEach((module, visible) -> {
				String name = label(module.name());
				String mode = mode(module);
				result.add(new Entry(module, name, mode, rowWidth(name, mode), visible.get()));
			});
			if (order.index() == 2) {
				Collections.reverse(result);
			} else {
				result.sort(order.index() == 1 ? Comparator.comparing(Entry::name) : Comparator.comparingDouble((Entry entry) -> entry.width).reversed());
			}
			entries = result;
		}
		return entries.isEmpty() && preview ? List.of(new Entry(Modules.ARRAY_LIST, "Aktive Module", "", rowWidth("Aktive Module", ""), 1)) : entries;
	}

	private String label(String name) {
		return small.on() ? name.toLowerCase(Locale.ROOT) : name;
	}

	/** What is chosen in the first list of a module, for example how a speed works. */
	private String mode(Module module) {
		if (!modes.on()) {
			return "";
		}
		for (Setting<?> setting : module.settings()) {
			if (setting instanceof ModeSetting choice && choice.isShown()) {
				return label(choice.get());
			}
		}
		return "";
	}

	private float rowWidth(String name, String mode) {
		return UiFont.SEMIBOLD.width(name, SIZE) + (mode.isEmpty() ? 0 : UiFont.MEDIUM.width(mode, SIZE - 1.5F) + 5) + (icons.on() ? 17 : 0) + 20;
	}

	private int color(Entry entry, int index) {
		float phase = index * wave.asFloat() / 100;
		return switch (paint.index()) {
			case 1 -> Mth.hsvToRgb(Mth.positiveModulo(AnimationManager.time() * 0.08F - phase * 0.14F, 1), 0.58F, 1) | 0xFF000000;
			case 2 -> entry.module.category().color();
			case 3 -> 0xFFF2F3FA;
			default -> ThemeManager.accentWave(phase);
		};
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return entries(preview).stream().map(Entry::width).max(Float::compare).orElse(0F);
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		float height = 0;
		for (Entry entry : entries(preview)) {
			height += (19 + space.asFloat()) * entry.visible;
		}
		return Math.max(1, height);
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		boolean right = relativeX() > 0.5;
		float y = 0;
		int index = 0;
		for (Entry entry : entries(preview)) {
			float eased = Anim.easeOut(entry.visible);
			float x = right ? width - entry.width + (1 - eased) * 30 : (eased - 1) * 30;
			canvas.save();
			canvas.opacity(entry.visible);
			plate(canvas, x, y, entry.width, ROW - 2, 6);
			int color = color(entry, index);
			if (glow.on()) {
				canvas.shadow(x + 8, y + 5, entry.width - 16, ROW - 12, 5, 11, Colors.fade(color, 0.42F));
			}
			boolean edge = right == (bar.index() == 0);
			if (bar.index() != 2) {
				float line = edge ? x + entry.width - 5 : x + 2.5F;
				canvas.shadow(line, y + 4, 2.5F, ROW - 10, 1.25F, 5, Colors.fade(color, 0.7F));
				canvas.rect(line, y + 4, 2.5F, ROW - 10, 1.25F, color);
			}
			float textX = x + (bar.index() == 2 ? 9.5F : edge ? 8 : 11);
			if (icons.on()) {
				canvas.icon(ModuleIcons.of(entry.module), textX + 5.5F, y + ROW / 2 - 1, 12, color);
				textX += 17;
			}
			textX += canvas.textCentered(UiFont.SEMIBOLD, SIZE, entry.name, textX, y + ROW / 2 - 1, paint.index() == 3 ? ThemeManager.TEXT : Colors.mix(color, 0xFFFFFFFF, 0.3F)) + 5;
			if (!entry.mode.isEmpty()) {
				canvas.textCentered(UiFont.MEDIUM, SIZE - 1.5F, entry.mode, textX, y + ROW / 2 - 1, 0xFF9CA0B4);
			}
			canvas.restore();
			y += (19 + space.asFloat()) * entry.visible;
			index++;
		}
	}
}
