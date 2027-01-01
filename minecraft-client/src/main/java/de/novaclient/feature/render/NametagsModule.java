package de.novaclient.feature.render;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Clean name plates with a health bar instead of the ones of the game. */
public final class NametagsModule extends Module implements WorldEffect {
	private final BoolSetting players = bool("players", "Spieler", true);
	private final BoolSetting mobs = bool("mobs", "Mobs", false);
	private final BoolSetting health = bool("health", "Leben anzeigen", true);
	private final BoolSetting distance = bool("distance", "Entfernung anzeigen", true);
	private final BoolSetting walls = bool("walls", "Durch Wände", true);
	private final BoolSetting ping = bool("ping", "Ping von Spielern zeigen", false);
	private final BoolSetting bar = bool("bar", "Balken für das Leben", true);
	private final NumberSetting opacity = number("opacity", "Hintergrund (%)", 78, 0, 100, 2);
	private final BoolSetting invisible = bool("invisible", "Auch Unsichtbare", false);
	private final NumberSetting size = number("size", "Größe (%)", 100, 60, 200, 10);
	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 64, 16, 128, 8);

	public NametagsModule() {
		super("nametags", "Nametags", Category.RENDER, "Schöne Namensschilder mit Leben und Entfernung.");
	}

	/** True if this module draws the name, so the game must not. */
	public boolean replaces(Entity entity) {
		if (!isEnabled() || !(entity instanceof LivingEntity living) || entity instanceof ArmorStand || !living.isAlive() || living.isInvisible() && !invisible.on()) {
			return false;
		}
		return entity instanceof Player ? players.on() : mobs.on();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(walls.on());
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!replaces(entity) || entity == client.getCameraEntity() && client.options.getCameraType().isFirstPerson()) {
				continue;
			}
			Vec3 place = entity.getPosition(partialTick).add(0, entity.getBbHeight() + 0.45, 0);
			double away = canvas.distance(place.x, place.y, place.z);
			if (away <= range.get()) {
				draw(canvas, (LivingEntity) entity, place, away);
			}
		}
	}

	private static String ping(LivingEntity entity) {
		PlayerInfo info = entity instanceof Player player ? Minecraft.getInstance().player.connection.getPlayerInfo(player.getUUID()) : null;
		return info == null ? "" : "  " + info.getLatency() + "ms";
	}

	private void draw(WorldCanvas canvas, LivingEntity entity, Vec3 place, double away) {
		// Names keep about the same size on screen, so they stay readable far away.
		float unit = (float) (0.0165 * Math.max(1, away / 7)) * size.asFloat() / 100;
		String name = entity.getDisplayName().getString();
		boolean friend = entity instanceof Player player && Targets.isFriend(player);
		float share = Mth.clamp(entity.getHealth() / Math.max(1, entity.getMaxHealth()), 0, 1);
		String hearts = health.on() ? String.valueOf(Math.round(entity.getHealth() + entity.getAbsorptionAmount())) : "";
		String meters = (distance.on() ? Math.round(away) + "m" : "") + (ping.on() ? ping(entity) : "");
		float nameWidth = UiFont.SEMIBOLD.width(name, 12);
		float heartsWidth = hearts.isEmpty() ? 0 : UiFont.SEMIBOLD.width(hearts, 11) + 7;
		float metersWidth = meters.isEmpty() ? 0 : UiFont.MEDIUM.width(meters, 10) + 7;
		float width = nameWidth + heartsWidth + metersWidth + 16;
		float height = health.on() ? 23 : 19;
		float middle = health.on() ? 2 : 0;
		canvas.plate(place.x, place.y, place.z, 0, 0, width * unit, height * unit, 6 * unit, Colors.fade(0xFF0B0C14, opacity.asFloat() / 100));
		float left = -width / 2 + 8;
		int lifeColor = share > 0.5F ? Colors.mix(ThemeManager.WARNING, ThemeManager.SUCCESS, share * 2 - 1)
				: Colors.mix(ThemeManager.ERROR, ThemeManager.WARNING, share * 2);
		canvas.text(UiFont.SEMIBOLD, name, place.x, place.y, place.z, 12 * unit, (left + nameWidth / 2) * unit, middle * unit,
				friend ? ThemeManager.SUCCESS : ThemeManager.TEXT, false);
		left += nameWidth;
		if (!hearts.isEmpty()) {
			canvas.text(UiFont.SEMIBOLD, hearts, place.x, place.y, place.z, 11 * unit, (left + 7 + (heartsWidth - 7) / 2) * unit, middle * unit,
					lifeColor, false);
			left += heartsWidth;
		}
		if (!meters.isEmpty()) {
			canvas.text(UiFont.MEDIUM, meters, place.x, place.y, place.z, 10 * unit, (left + 7 + (metersWidth - 7) / 2) * unit, middle * unit,
					ThemeManager.MUTED, false);
		}
		if (health.on()) {
			float bar = width - 12;
			float y = -height / 2 + 4;
			canvas.plate(place.x, place.y, place.z, 0, y * unit, bar * unit, 2.4F * unit, 1.2F * unit, 0x30FFFFFF);
			if (share > 0) {
				canvas.plate(place.x, place.y, place.z, (-bar * (1 - share) / 2) * unit, y * unit, Math.max(2.4F, bar * share) * unit, 2.4F * unit,
						1.2F * unit, lifeColor);
			}
		}
	}
}
