package de.novaclient.feature.render;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Remembers where players left the server. */
public final class LogoutSpotsModule extends Module implements WorldEffect {
	private record Spot(String name, Vec3 place, AABB box, float health, long time) {
	}

	private final NumberSetting minutes = number("minutes", "Merken (Minuten)", 15, 1, 120, 1);
	private final BoolSetting message = bool("message", "Meldung", true);
	private final BoolSetting beam = bool("beam", "Lichtstrahl zeigen", false);
	private final ThemedColor color = themedColor();
	private final Map<UUID, Spot> seen = new HashMap<>();
	private final Map<UUID, Spot> spots = new HashMap<>();
	private ClientLevel level;

	public LogoutSpotsModule() {
		super("logout_spots", "Logout Spots", Category.RENDER, "Zeigt, wo Spieler den Server verlassen haben.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		seen.clear();
		spots.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		if (level != client.level) {
			level = client.level;
			onDisable(client);
		}
		for (Map.Entry<UUID, Spot> entry : seen.entrySet()) {
			// Gone from the list of players, not only out of sight
			if (client.player.connection.getPlayerInfo(entry.getKey()) == null) {
				spots.put(entry.getKey(), entry.getValue());
				if (message.on()) {
					Toasts.success(entry.getValue().name(), "Hat sich in deiner Nähe ausgeloggt");
				}
			}
		}
		spots.values().removeIf(spot -> client.level.getGameTime() - spot.time > minutes.asInt() * 1200L);
		seen.clear();
		for (Player player : client.level.players()) {
			if (player != client.player && client.player.connection.getPlayerInfo(player.getUUID()) != null) {
				seen.put(player.getUUID(), new Spot(player.getGameProfile().name(), player.position(), player.getBoundingBox(), player.getHealth(), client.level.getGameTime()));
				spots.remove(player.getUUID());
			}
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		for (Spot spot : spots.values()) {
			canvas.box(spot.box, color.argb(), 0.14F, 0.02F);
			if (beam.on()) {
				canvas.beam(spot.place.x, spot.place.y, spot.place.z, 0.3F, 60, Colors.fade(color.argb(), 0.5F), AnimationManager.time() * 0.3F);
			}
			long seconds = (client.level.getGameTime() - spot.time) / 20;
			canvas.label(spot.place.add(0, 2.35, 0), spot.name, Math.round(spot.health) + " HP  vor " + seconds / 60 + ":" + String.format("%02d", seconds % 60),
					color.argb());
		}
	}
}
