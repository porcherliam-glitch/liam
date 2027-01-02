package de.novaclient.feature.bot;

import java.util.Arrays;

import de.novaclient.Modules;
import de.novaclient.fx.Marks;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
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
	private BoolSetting loop;
	private int stop;
	private double far;

	public TravelModule() {
		super("travel", "Auto Walker", "Läuft von selbst zu Koordinaten, auch über mehrere Ziele im Kreis, zum nächsten Wegpunkt oder einem Spieler hinterher.");
	}

	@Override
	protected void describe() {
		mode = mode("mode", "Wohin", "Zum Ziel", "Zum nächsten Wegpunkt", "Spieler folgen");
		goal = text("goal", "Ziel (X Z oder X Y Z)", "", "mehrere mit Strichpunkt: 100 50; 200 80");
		goal.showIf(() -> mode.index() == 0);
		player = text("player", "Spieler", "", "leer = der nächste");
		player.showIf(() -> mode.index() == 2);
		distance = number("distance", "Abstand am Ziel", 2, 1, 20, 1);
		stay = bool("stay", "Am Ziel weiter warten", false);
		stay.showIf(() -> mode.index() != 2);
		loop = bool("loop", "Mehrere Ziele immer wieder ablaufen (Patrouille)", false);
		loop.showIf(() -> mode.index() == 0);
		dig = bool("dig", "Darf Blöcke abbauen", false);
		leaves = bool("leaves", "Darf Blätter abbauen", true);
		build = bool("build", "Darf Brücken und Stufen bauen", false);
		fall = number("fall", "Darf fallen (Blöcke)", 3, 1, 10, 1);
	}

	@Override
	protected void onEnable(Minecraft client) {
		super.onEnable(client);
		stop = 0;
		far = 0;
	}

	private String[] stops() {
		return Arrays.stream(goal.get().split(";")).map(String::trim).filter(part -> !part.isEmpty()).toArray(String[]::new);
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
				String[] stops = stops();
				int[] parts = Arrays.stream((stops.length == 0 ? "" : stops[stop % stops.length]).split("[\\s,;]+")).filter(part -> !part.isEmpty()).mapToInt(part -> (int) Math.floor(Double.parseDouble(part))).toArray();
				target = parts.length == 2 ? Goal.column(parts[0], parts[1], distance.get()) : parts.length == 3 ? Goal.near(new BlockPos(parts[0], parts[1], parts[2]), distance.get()) : null;
				name = stops.length > 1 ? "Ziel " + (stop % stops.length + 1) + " von " + stops.length : "Ziel";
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
		double rest = target.estimate(Navigator.feet(client)) + distance.get();
		far = Math.max(far, rest);
		progress(mode.index() == 2 || far <= 0 ? 0 : 1 - (rest - distance.get()) / Math.max(1, far - distance.get()));
		// A player sprints 5.6 blocks per second, and no way is quite straight
		long seconds = Math.round(rest / 4.6);
		status("Läuft zu: " + name + ", noch " + Math.round(rest) + " m" + (mode.index() == 2 ? "" : seconds < 60 ? " (" + seconds + " Sek.)" : " (" + (seconds + 30) / 60 + " Min.)"));
		switch (navigator.go(client, target)) {
			case ARRIVED -> {
				int stops = mode.index() == 0 ? stops().length : 1;
				if (stop + 1 < stops || loop.on() && mode.index() == 0 && stops > 1) {
					Toasts.success(name(), name + " erreicht");
					stop = (stop + 1) % (loop.on() ? stops : Integer.MAX_VALUE);
					far = 0;
					navigator.stop();
				} else if (mode.index() != 2 && !stay.on()) {
					Marks.arrival(self.position(), argb(), 1.3F);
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
