package de.novaclient.feature.combat;

import java.util.ArrayDeque;
import java.util.Deque;

import de.novaclient.fx.Combat;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Shows the movements of your opponent a little later, so you can hit where the server saw them before. */
public final class BacktrackModule extends Module implements WorldEffect {
	private record Waiting(Runnable packet, long time) {
	}

	private final NumberSetting delay = number("delay", "Verzögerung (ms)", 150, 50, 400, 10);
	private final BoolSetting show = bool("show", "Echte Position zeigen", true);
	private final ThemedColor color = themedColor();
	private final Deque<Waiting> packets = new ArrayDeque<>();
	private boolean replaying;
	private Vec3 real;

	public BacktrackModule() {
		super("backtrack", "Backtrack", Category.COMBAT, "Du siehst und triffst Gegner dort, wo sie kurz vorher waren.");
	}

	/** Called for every movement packet. Returns true if it must wait. */
	public boolean holds(Entity entity, Vec3 newPlace, Runnable packet) {
		if (replaying || !isEnabled() || entity == null || entity != Combat.target()) {
			return false;
		}
		if (newPlace != null) {
			real = newPlace;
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
			canvas.throughWalls(true);
			canvas.box(target.getDimensions(target.getPose()).makeBoundingBox(real), color.argb(), 0.14F, 0.016F);
		}
	}
}
