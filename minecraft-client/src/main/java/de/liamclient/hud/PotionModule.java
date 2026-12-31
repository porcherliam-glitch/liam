package de.liamclient.hud;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.effect.MobEffectInstance;

public final class PotionModule extends ListHudModule {
	public PotionModule() {
		super("potions", "Trank-Anzeige", "Aktive Effekte mit Restzeit.", 0.99, 0.35);
	}

	@Override
	protected String title() {
		return "Effekte";
	}

	@Override
	protected List<Row> rows(Minecraft client) {
		List<Row> rows = new ArrayList<>();
		if (client.player == null) {
			return rows;
		}
		for (MobEffectInstance effect : client.player.getActiveEffects()) {
			String name = I18n.get(effect.getDescriptionId());
			if (effect.getAmplifier() > 0) {
				name += " " + (effect.getAmplifier() + 1);
			}
			int seconds = effect.getDuration() / 20;
			String time = effect.isInfiniteDuration() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
			rows.add(new Row(name, time, true));
		}
		return rows;
	}

	@Override
	protected List<Row> previewRows() {
		return List.of(new Row("Stärke 2", "1:30", true));
	}
}
