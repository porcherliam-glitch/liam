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
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** The names of all active modules, longest first. New ones slide in. */
public final class ArrayListModule extends HudModule {
	private static final float ROW = 20;
	private static final float SIZE = 12;

	private record Entry(String name, float width, float visible) {
	}

	private final BoolSetting colorful = bool("colorful", "Farbverlauf im Text", true);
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
			presence.forEach((module, visible) -> result.add(new Entry(label(module.name()), rowWidth(label(module.name())), visible.get())));
			if (order.index() == 2) {
				Collections.reverse(result);
			} else {
				result.sort(order.index() == 1 ? Comparator.comparing(Entry::name) : Comparator.comparingDouble((Entry entry) -> entry.width).reversed());
			}
			entries = result;
		}
		return entries.isEmpty() && preview ? List.of(new Entry("Aktive Module", rowWidth("Aktive Module"), 1)) : entries;
	}

	private String label(String name) {
		return small.on() ? name.toLowerCase(Locale.ROOT) : name;
	}

	private static float rowWidth(String name) {
		return UiFont.SEMIBOLD.width(name, SIZE) + 19;
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return entries(preview).stream().map(Entry::width).max(Float::compare).orElse(0F);
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		float height = 0;
		for (Entry entry : entries(preview)) {
			height += (18 + space.asFloat()) * entry.visible;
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
			int color = ThemeManager.accentWave(index * wave.asFloat() / 100);
			boolean edge = right == (bar.index() == 0);
			if (bar.index() != 2) {
				canvas.rect(edge ? x + entry.width - 5 : x + 2.5F, y + 4, 2.5F, ROW - 10, 1.25F, color);
			}
			canvas.textCentered(UiFont.SEMIBOLD, SIZE, entry.name, x + (bar.index() == 2 ? 9.5F : edge ? 8 : 11), y + ROW / 2 - 1,
					colorful.on() ? Colors.mix(color, 0xFFFFFFFF, 0.3F) : ThemeManager.TEXT);
			canvas.restore();
			y += (18 + space.asFloat()) * entry.visible;
			index++;
		}
	}
}
