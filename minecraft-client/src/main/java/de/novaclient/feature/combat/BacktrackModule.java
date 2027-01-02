package de.novaclient.feature.combat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import de.novaclient.fx.Combat;
import de.novaclient.fx.Marks;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Shows the movements of your opponent a little later, so you can hit where the server saw them before. */
public final class BacktrackModule extends Module implements WorldEffect {
	private record Waiting(Runnable packet, long time) {
	}

	private final NumberSetting delay = number("delay", "Verzögerung (ms)", 150, 50, 400, 10);
	private final NumberSetting far = number("far", "Sofort zeigen, wenn er weiter weg ist als (Blöcke)", 3, 1, 6, 0.5);
	private final BoolSetting flee = bool("flee", "Nur wenn er sich von dir entfernt", false);
	private final ModeSetting look = mode("look", "Anzeige", "Lichtfigur", "Kasten", "Spur der letzten Plätze");
	private final BoolSetting show = bool("show", "Echte Position zeigen", true);
	private final ThemedColor color = themedColor();
	private final Deque<Waiting> packets = new ArrayDeque<>();
	private boolean replaying;
	private final List<Vec3> trail = new ArrayList<>();
	private Vec3 real;

	public BacktrackModule() {
		super("backtrack", "Backtrack", Category.RAGE, "Du siehst und triffst Gegner dort, wo sie kurz vorher waren.");
	}

	/** Called for every movement packet. Returns true if it must wait. */
	public boolean holds(Entity entity, Vec3 newPlace, Runnable packet) {
		if (replaying || !isEnabled() || entity == null || entity != Combat.target()) {
			return false;
		}
		if (newPlace != null) {
			real = newPlace;
			trail.add(newPlace);
			if (trail.size() > 12) {
				trail.removeFirst();
			}
			LocalPlayer player = Minecraft.getInstance().player;
			boolean nearer = player != null && newPlace.distanceTo(player.position()) < entity.position().distanceTo(player.position());
			if (newPlace.distanceTo(entity.position()) > far.get() || flee.on() && nearer) {
				release(0);
				return false;
			}
		}
		packets.add(new Waiting(packet, System.nanoTime()));
		return true;
	}

	@Override
	public void onTick(Minecraft client) {
		boolean fighting = Combat.target() != null;
		release(fighting ? delay.asInt() : 0);
		if (!fighting) {
			real = null;
			trail.clear();
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		release(0);
		real = null;
	}

	private void release(int millis) {
		replaying = true;
		while (!packets.isEmpty() && System.nanoTime() - packets.peek().time() >= millis * 1_000_000L) {
			Runnable packet = packets.poll().packet();
			if (Minecraft.getInstance().level != null) {
				packet.run();
			}
		}
		replaying = false;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		LivingEntity target = Combat.target();
		if (show.on() && target != null && real != null) {
			if (real.distanceTo(target.position()) < 0.12) {
				return;
			}
			canvas.throughWalls(true);
			if (look.index() == 1) {
				canvas.box(target.getDimensions(target.getPose()).makeBoundingBox(real), color.argb(), 0.14F, 0.016F);
			} else {
				Marks.figure(canvas, target, real, color.argb(), 0.9F);
			}
			if (look.index() == 2) {
				Marks.path(canvas, List.copyOf(trail), 0.1, 0.035F, color.argb(), 0.9F);
			}
			Vec3 now = target.getPosition(partialTick);
			canvas.ribbon(now.add(0, 1, 0), real.add(0, 1, 0), 0.02F, 0.02F, Colors.fade(color.argb(), 0.2F), color.argb(), 1);
		}
	}
}
