package de.novaclient.feature.render;

import java.util.Locale;

import de.novaclient.fx.Shape;
import de.novaclient.fx.SoundFx;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Explosions;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.phys.Vec3;

/** When something explodes, how far it reaches and how much it hurts. */
public final class TntTimerModule extends Module implements WorldEffect {
	private final BoolSetting circle = bool("circle", "Reichweite zeigen", true);
	private final BoolSetting damage = bool("damage", "Schaden an dir zeigen", true);
	private final BoolSetting timer = bool("timer", "Zeit zeigen", true);
	private final BoolSetting carts = bool("carts", "Auch TNT-Loren", true);
	private final BoolSetting creepers = bool("creepers", "Auch Creeper, die gleich platzen", true);
	private final BoolSetting crystals = bool("crystals", "Auch Endkristalle (nur Schaden)", false);
	private final BoolSetting warn = bool("warn", "Warnen, wenn es dich töten würde", true);
	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 48, 8, 128, 4);
	private int pause;

	public TntTimerModule() {
		super("tnt_timer", "TNT Timer", Category.RENDER, "Zeigt, wann TNT, Loren und Creeper explodieren, wie weit es reicht und ob es dich trifft.");
	}

	@Override
	public void onTick(Minecraft client) {
		pause--;
		if (!warn.on() || pause > 0) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			float left = left(entity, 0);
			if (left >= 0 && left < 2.2F && entity.distanceTo(client.player) < 12 && Explosions.damage(client.player, middle(entity, 1), power(entity)) >= client.player.getHealth() + client.player.getAbsorptionAmount()) {
				Toasts.error(name(), "Lauf weg! Die Explosion würde dich töten");
				SoundFx.play("hit.bell", 0.8F, 0.7F);
				pause = 60;
				return;
			}
		}
	}

	/** Seconds until it explodes, -1 for never by itself, -2 for things that do not matter here. */
	private float left(Entity entity, float partialTick) {
		if (entity instanceof PrimedTnt tnt) {
			return Math.max(0, tnt.getFuse() - partialTick) / 20;
		}
		if (entity instanceof MinecartTNT cart && carts.on()) {
			return cart.isPrimed() ? Math.max(0, cart.getFuse() - partialTick) / 20 : -1;
		}
		if (entity instanceof Creeper creeper && creepers.on()) {
			float swelling = creeper.getSwelling(partialTick);
			return swelling > 0.05F ? (1 - swelling) * 1.5F : -2;
		}
		return entity instanceof EndCrystal && crystals.on() ? -1 : -2;
	}

	private static double power(Entity entity) {
		return entity instanceof EndCrystal ? Explosions.CRYSTAL : entity instanceof Creeper creeper ? creeper.isPowered() ? 6 : 3 : 4;
	}

	private static Vec3 middle(Entity entity, float partialTick) {
		return entity.getPosition(partialTick).add(0, entity instanceof Creeper ? 0 : 0.06, 0);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity.distanceTo(client.player) > range.get()) {
				continue;
			}
			float seconds = left(entity, partialTick);
			if (seconds == -2) {
				continue;
			}
			double power = power(entity);
			Vec3 at = middle(entity, partialTick);
			double hurt = damage.on() ? Explosions.damage(client.player, at, power) : 0;
			if (seconds == -1 && hurt < 0.5) {
				continue;
			}
			float most = entity instanceof Creeper ? 1.5F : 4;
			int color = seconds < 0 ? ThemeManager.WARNING : Colors.mix(ThemeManager.ERROR, seconds > most / 2 ? ThemeManager.SUCCESS : ThemeManager.WARNING, Mth.clamp(seconds / most * 2 - (seconds > most / 2 ? 1 : 0), 0, 1));
			double top = at.y + entity.getBbHeight();
			canvas.throughWalls(true);
			if (seconds >= 0) {
				// A ring that runs out
				float share = Mth.clamp(seconds / most, 0, 1);
				canvas.billboard(Shape.RING, at.x, top + 0.55, at.z, 0.42F, 0, 0x60FFFFFF, 0.3F, 0.72F, 0.07F, 0);
				canvas.billboard(Shape.ARC, at.x, top + 0.55, at.z, 0.42F, Mth.HALF_PI - share * Mth.PI, color, 0.9F, 0.72F, 0.09F, share);
				if (timer.on()) {
					canvas.text(UiFont.SEMIBOLD, String.format(Locale.GERMANY, "%.1f", seconds), at.x, top + 0.55, at.z, 0.23F, 0, 0, 0xFFFFFFFF, true);
				}
			}
			if (hurt > 0.5) {
				boolean deadly = hurt >= client.player.getHealth() + client.player.getAbsorptionAmount();
				canvas.label(new Vec3(at.x, top + 1.25, at.z), Math.round(hurt) + " Schaden", deadly ? "Das tötet dich!" : null, deadly ? ThemeManager.ERROR : color);
			}
			canvas.throughWalls(false);
			if (circle.on() && seconds >= 0) {
				float reach = (float) power * 2 / 0.9F;
				float pulse = 1 - seconds * 2 % 1;
				canvas.ground(Shape.DISC, at.x, at.y + 0.03, at.z, (float) power * 2, 0, Colors.fade(color, 0.10F), 0.6F, 0.35F, 0, 0);
				canvas.ground(Shape.RING, at.x, at.y + 0.04, at.z, reach, 0, Colors.fade(color, 0.7F), 1, 0.9F, 0.008F, 0);
				canvas.ground(Shape.SHOCKWAVE, at.x, at.y + 0.04, at.z, reach, 0, Colors.fade(color, 0.5F * (1 - pulse)), 1, 0.9F * pulse, 0, 0);
			}
		}
	}
}
