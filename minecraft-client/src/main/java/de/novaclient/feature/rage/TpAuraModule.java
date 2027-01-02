package de.novaclient.feature.rage;

import java.util.List;

import de.novaclient.feature.combat.TargetingModule;
import de.novaclient.fx.Combat;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Targets;
import de.novaclient.util.Warp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Hits opponents far away: for a blink you stand next to them, then you are back. */
public final class TpAuraModule extends TargetingModule implements WorldEffect {
	private final NumberSetting range = number("range", "Reichweite", 16, 4, 18, 1);
	private final ModeSetting when = mode("when", "Wann", "Von selbst", "Wenn du Linksklick drückst");
	private final NumberSetting charge = number("charge", "Zuschlagen bei Ladung (%)", 95, 50, 100, 5);
	private final BoolSetting critical = bool("critical", "Kritisch", true);
	private final BoolSetting stay = bool("stay", "Danach beim Gegner bleiben", false);
	private final BoolSetting show = bool("show", "Weg zeigen", true);
	private final ThemedColor color = themedColor();
	private List<Vec3> trail = List.of();
	private Vec3 start = Vec3.ZERO;
	private int age;

	public TpAuraModule() {
		super("tp_aura", "TP Aura", Category.RAGE, "Trifft Gegner bis 18 Blöcke weit weg: kurz hin, zuschlagen, wieder zurück.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		age++;
		if (client.screen != null || player.isPassenger() || player.isSpectator() || when.index() == 1 && !client.options.keyAttack.isDown()
				|| player.getAttackStrengthScale(0.5F) * 100 < charge.get()) {
			return;
		}
		LivingEntity target = pick(client, range.get(), true);
		if (target == null || Targets.reachDistance(player, target) < 3) {
			return;
		}
		List<Vec3> way = way(client, player, target);
		if (way == null) {
			forget();
			return;
		}
		Combat.fight(target);
		start = player.position();
		trail = way;
		age = 0;
		Vec3 end = way.getLast();
		boolean room = Warp.hasRoom(player.position(), way);
		Runnable hit = () -> {
			if (critical.on() && room) {
				Warp.send(player, end.add(0, 0.0625, 0));
				Warp.send(player, end);
			}
			Targets.attack(client, target);
		};
		if (stay.on()) {
			Warp.idle(player, way);
			way.forEach(place -> Warp.send(player, place));
			player.setPos(end);
			hit.run();
			Warp.landSoftly(player, end);
		} else {
			Warp.strike(client, way, hit);
		}
	}

	/** A free place next to the opponent that can be reached. */
	private static List<Vec3> way(Minecraft client, LocalPlayer player, LivingEntity target) {
		Vec3 home = player.position();
		double toward = Math.atan2(home.z - target.getZ(), home.x - target.getX());
		for (double reach : new double[] {1.6, 2.4, 1.0}) {
			for (int i = 0; i < 8; i++) {
				double angle = toward + (i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * 0.785;
				Vec3 place = target.position().add(Math.cos(angle) * reach, 0.05, Math.sin(angle) * reach);
				if (client.level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(place).deflate(1.0E-5))) {
					List<Vec3> way = Warp.way(client, home, place);
					if (way != null) {
						return way;
					}
				}
			}
		}
		return null;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float fade = 1 - (age + partialTick) / 10;
		if (!show.on() || trail.isEmpty() || fade <= 0) {
			return;
		}
		canvas.throughWalls(true);
		Vec3 from = start.add(0, 1, 0);
		for (Vec3 place : trail) {
			Vec3 to = place.add(0, 1, 0);
			canvas.ribbon(from, to, 0.05F, 0.05F, Colors.fade(color.argb(), fade * 0.3F), Colors.fade(color.argb(), fade), 1);
			from = to;
		}
		canvas.glow(from.x, from.y, from.z, 0.9F * fade, color.argb());
	}
}
