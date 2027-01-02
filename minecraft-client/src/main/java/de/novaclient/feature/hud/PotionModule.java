package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Effects with their pictures, the time that is left and a bar that runs out. */
public final class PotionModule extends ListHudModule {
	private final BoolSetting hide = bool("hide", "Symbole von Minecraft ausblenden", true);
	private final BoolSetting warn = bool("warn", "Warnen, bevor ein guter Effekt endet", false);
	private final NumberSetting early = number("early", "So viele Sekunden vorher", 10, 3, 60, 1);
	/** How long an effect was when it began. */
	private final Map<String, Integer> longest = new HashMap<>();
	private final Set<String> warned = new HashSet<>();

	public PotionModule() {
		super("potions", "Effekte", "Effekte", "Aktive Trank-Effekte mit Bild, Restzeit und Balken.", 0.008, 0.52);
		early.showIf(warn::on);
	}

	/** Read by the mixin: the same twice would only take room. */
	public boolean replacesIcons() {
		return isEnabled() && hide.on();
	}

	@Override
	public void onTick(Minecraft client) {
		if (!warn.on()) {
			return;
		}
		for (MobEffectInstance effect : client.player.getActiveEffects()) {
			String id = effect.getDescriptionId();
			boolean ends = !effect.isInfiniteDuration() && effect.getEffect().value().isBeneficial() && effect.getDuration() < early.asInt() * 20;
			if (ends && effect.getDuration() > 20 && warned.add(id)) {
				Toasts.error(name(), I18n.get(id) + " endet gleich");
			} else if (!ends) {
				warned.remove(id);
			}
		}
	}

	@Override
	protected List<Row> rows(Minecraft client) {
		List<Row> rows = new ArrayList<>();
		if (client.player == null) {
			return rows;
		}
		List<MobEffectInstance> effects = new ArrayList<>(client.player.getActiveEffects());
		effects.sort(Comparator.comparingInt((MobEffectInstance effect) -> effect.isInfiniteDuration() ? Integer.MAX_VALUE : effect.getDuration()).reversed());
		Set<String> present = new HashSet<>();
		for (MobEffectInstance effect : effects) {
			String name = I18n.get(effect.getDescriptionId());
			if (effect.getAmplifier() > 0) {
				name += " " + (effect.getAmplifier() + 1);
			}
			present.add(name);
			int seconds = effect.getDuration() / 20;
			String time = effect.isInfiniteDuration() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
			int whole = longest.merge(name, effect.getDuration(), Math::max);
			float share = effect.isInfiniteDuration() ? 1 : (float) effect.getDuration() / Math.max(1, whole);
			int color = 0xFF000000 | effect.getEffect().value().getColor();
			// The last seconds blink.
			boolean bright = effect.isInfiniteDuration() || seconds >= 10 || (int) (AnimationManager.time() * 3) % 2 == 0;
			rows.add(new Row(name, time, bright, Gui.getMobEffectSprite(effect.getEffect()), share, seconds < 10 && !effect.isInfiniteDuration() ? ThemeManager.ERROR : Colors.mix(color, 0xFFFFFFFF, 0.25F)));
		}
		longest.keySet().retainAll(present);
		return rows;
	}

	@Override
	protected List<Row> previewRows() {
		return List.of(new Row("Stärke 2", "1:30", true, Gui.getMobEffectSprite(MobEffects.STRENGTH), 0.8F, 0xFFFFC700), new Row("Tempo", "0:45", true, Gui.getMobEffectSprite(MobEffects.SPEED), 0.4F, 0xFF33EBFF));
	}
}
