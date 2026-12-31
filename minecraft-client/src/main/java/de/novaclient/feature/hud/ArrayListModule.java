package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.novaclient.Modules;
import de.novaclient.module.HudModule;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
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
	private final Map<Module, Anim> presence = new LinkedHashMap<>();
	private List<Entry> entries = List.of();
	private long updated = -1;

	public ArrayListModule() {
		super("array_list", "Aktive Module", "Liste der eingeschalteten Module.", 0.992, 0.012, true);
	}

	private List<Entry> entries(boolean preview) {
		if (updated != AnimationManager.frame()) {
			updated = AnimationManager.frame();
			List<Module> active = Modules.active();
			active.forEach(module -> presence.computeIfAbsent(module, key -> new Anim(0)));
			presence.forEach((module, visible) -> visible.to(active.contains(module), Anim.NORMAL));
			presence.values().removeIf(visible -> visible.get() <= 0);
			List<Entry> result = new ArrayList<>();
			presence.forEach((module, visible) -> result.add(new Entry(module.name(), rowWidth(module.name()), visible.get())));
			result.sort(Comparator.comparingDouble((Entry entry) -> entry.width).reversed());
			entries = result;
		}
		return entries.isEmpty() && preview ? List.of(new Entry("Aktive Module", rowWidth("Aktive Module"), 1)) : entries;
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
			height += ROW * entry.visible;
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
			int color = ThemeManager.accentWave(index * 0.42F);
			canvas.rect(right ? x + entry.width - 5 : x + 2.5F, y + 4, 2.5F, ROW - 10, 1.25F, color);
			canvas.textCentered(UiFont.SEMIBOLD, SIZE, entry.name, x + (right ? 8 : 11), y + ROW / 2 - 1,
					colorful.on() ? Colors.mix(color, 0xFFFFFFFF, 0.3F) : ThemeManager.TEXT);
			canvas.restore();
			y += ROW * entry.visible;
			index++;
		}
	}
}
