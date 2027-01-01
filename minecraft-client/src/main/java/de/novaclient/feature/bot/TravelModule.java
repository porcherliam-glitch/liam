package de.novaclient.feature.bot;

import java.util.Arrays;

import de.novaclient.Modules;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.util.path.Goal;
import de.novaclient.util.path.Navigator;
import de.novaclient.util.path.PathFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Walks to a place through the whole world: around lakes and cliffs, over bridges, through caves. */
public final class TravelModule extends BotModule {
	private ModeSetting mode;
	private TextSetting goal;
	private TextSetting player;
	private NumberSetting distance;
	private BoolSetting dig;
	private BoolSetting build;
	private BoolSetting leaves;
	private NumberSetting fall;
	private BoolSetting stay;

	public TravelModule() {
		super("travel", "Auto Walker", "Läuft von selbst zu Koordinaten, zum nächsten Wegpunkt oder einem Spieler hinterher.");
	}

	@Override
	protected void describe() {
		mode = mode("mode", "Wohin", "Zum Ziel", "Zum nächsten Wegpunkt", "Spieler folgen");
		goal = text("goal", "Ziel (X Z oder X Y Z)", "", "zum Beispiel 1000 -500");
		goal.showIf(() -> mode.index() == 0);
		player = text("player", "Spieler", "", "leer = der nächste");
		player.showIf(() -> mode.index() == 2);
		distance = number("distance", "Abstand am Ziel", 2, 1, 20, 1);
		stay = bool("stay", "Am Ziel weiter warten", false);
		stay.showIf(() -> mode.index() != 2);
		dig = bool("dig", "Darf Blöcke abbauen", false);
		leaves = bool("leaves", "Darf Blätter abbauen", true);
		build = bool("build", "Darf Brücken und Stufen bauen", false);
		fall = number("fall", "Darf fallen (Blöcke)", 3, 1, 10, 1);
	}

	@Override
	protected void work(Minecraft client, LocalPlayer self) {
		Goal target = null;
		String name = "";
		if (mode.index() == 2) {
			Player best = null;
			for (Player other : client.level.players()) {
				if (other != self && (player.get().isBlank() || other.getGameProfile().name().equalsIgnoreCase(player.get().trim())) && (best == null || other.distanceTo(self) < best.distanceTo(self))) {
					best = other;
				}
			}
			if (best != null) {
				target = Goal.near(best.blockPosition(), Math.max(1.5, distance.get()));
				name = best.getGameProfile().name();
			}
		} else if (mode.index() == 1) {
			Vec3 point = Modules.WAYPOINTS.nearest();
			target = point == null ? null : Goal.column(Mth.floor(point.x), Mth.floor(point.z), distance.get());
			name = "Wegpunkt";
		} else {
			try {
				int[] parts = Arrays.stream(goal.get().trim().split("[\\s,;]+")).filter(part -> !part.isEmpty()).mapToInt(part -> (int) Math.floor(Double.parseDouble(part))).toArray();
				target = parts.length == 2 ? Goal.column(parts[0], parts[1], distance.get()) : parts.length == 3 ? Goal.near(new BlockPos(parts[0], parts[1], parts[2]), distance.get()) : null;
				name = "Ziel";
			} catch (NumberFormatException exception) {
				target = null;
			}
		}
		if (target == null) {
			if (mode.index() == 2) {
				status("Kein Spieler in Sicht");
				navigator.stop();
			} else {
				finish(mode.index() == 0 ? "Trag zuerst ein Ziel ein, zum Beispiel 1000 -500" : "Kein Wegpunkt in dieser Welt", false);
			}
			return;
		}
		navigator.rules(new PathFinder.Rules(dig.on(), build.on(), leaves.on(), fall.asInt()));
		status("Läuft zu: " + name + ", noch " + Math.round(target.estimate(Navigator.feet(client)) + distance.get()) + " m");
		switch (navigator.go(client, target)) {
			case ARRIVED -> {
				if (mode.index() != 2 && !stay.on()) {
					finish("Angekommen", true);
				} else {
					status("Ist da");
				}
			}
			case UNREACHABLE -> {
				if (mode.index() == 2) {
					navigator.stop();
				} else {
					finish("Kein Weg dorthin gefunden", false);
				}
			}
			default -> {
			}
		}
	}
}
