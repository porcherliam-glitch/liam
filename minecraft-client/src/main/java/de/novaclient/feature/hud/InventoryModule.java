package de.novaclient.feature.hud;

import java.util.Arrays;
import java.util.stream.IntStream;

import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** The three inventory rows above the hotbar, visible while playing. */
public final class InventoryModule extends HudModule {
	private static final float CELL = 24;
	private final ModeSetting when = mode("when", "Zeigen", "Immer", "Nur wenn etwas drin ist", "Kurz, wenn sich etwas ändert");
	private final BoolSetting title = bool("title", "Mit freien Plätzen", true);
	private final BoolSetting flash = bool("flash", "Neue Items leuchten auf", true);
	private final int[] counts = new int[27];
	private final Anim[] lights = new Anim[27];
	private int shown;

	public InventoryModule() {
		super("inventory_hud", "Inventar", "Zeigt dein Inventar auf dem Bildschirm. Neue Items leuchten auf.", 0.008, 0.985, false);
		for (int i = 0; i < lights.length; i++) {
			lights[i] = new Anim(0);
		}
	}

	private static int hash(ItemStack stack) {
		return stack.isEmpty() ? 0 : stack.getItem().hashCode() * 31 + stack.getCount();
	}

	@Override
	public void onTick(Minecraft client) {
		shown--;
		for (int i = 0; i < 27; i++) {
			int now = hash(client.player.getInventory().getItem(9 + i));
			if (now != counts[i]) {
				if (now != 0) {
					lights[i].set(1);
				}
				counts[i] = now;
				shown = 60;
			}
		}
	}

	private boolean isVisible(Minecraft client, boolean preview) {
		if (preview || when.index() == 0 || client.player == null) {
			return true;
		}
		return when.index() == 2 ? shown > 0 : Arrays.stream(counts).anyMatch(count -> count != 0);
	}

	private float top() {
		return title.on() ? 25 : 5;
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return isVisible(client, preview) ? 9 * CELL + 10 : 0;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return 3 * CELL + 5 + top();
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 12);
		if (title.on()) {
			long free = client.player == null ? 27 : IntStream.range(0, 27).filter(i -> client.player.getInventory().getItem(9 + i).isEmpty()).count();
			canvas.icon("backpack", 14, 14, 13, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F));
			canvas.textCentered(UiFont.SEMIBOLD, 11, "Inventar", 25, 14, ThemeManager.TEXT);
			canvas.textRight(UiFont.MEDIUM, 10, free == 0 ? "voll" : free + " frei", width - 10, 14, free == 0 ? ThemeManager.ERROR : ThemeManager.MUTED);
		}
		for (int i = 0; i < 27; i++) {
			float x = 5 + i % 9 * CELL + 1;
			float y = top() + i / 9 * CELL + 1;
			canvas.rect(x, y, CELL - 2, CELL - 2, 6, 0x10FFFFFF);
			float light = lights[i].to(0, 2.2F);
			if (flash.on() && light > 0.01F) {
				canvas.rect(x, y, CELL - 2, CELL - 2, 6, Colors.fade(ThemeManager.accent(0), 0.55F * light));
				canvas.outline(x, y, CELL - 2, CELL - 2, 6, 1, Colors.fade(Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.5F), light));
			}
		}
		if (client.player != null) {
			for (int i = 0; i < 27; i++) {
				canvas.item(client.player.getInventory().getItem(9 + i), 5 + i % 9 * CELL + 3, top() + i / 9 * CELL + 3, CELL - 6, true);
			}
		}
	}
}
