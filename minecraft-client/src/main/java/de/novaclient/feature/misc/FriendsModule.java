package de.novaclient.feature.misc;

import java.util.HashSet;
import java.util.Set;

import de.novaclient.NovaClient;
import de.novaclient.fx.Marks;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.SoundFx;
import de.novaclient.fx.Sparkle;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class FriendsModule extends Module implements WorldEffect {
	private static final int TINT = 0xFF6BE3A4;
	private final TextSetting name = text("name", "Name eines Spielers", "", "zum Beispiel Luna");
	private final BoolSetting heart = bool("heart", "Kleines Herz über Freunden", true);
	private final BoolSetting figure = bool("figure", "Freunde leuchten sanft", false);
	private final BoolSetting online = bool("online", "Melden, wenn ein Freund kommt oder geht", true);
	private final Set<String> present = new HashSet<>();
	private ClientLevel level;
	private int wait;

	public FriendsModule() {
		super("friends", "MCFriend", Category.MISC, "Mittlere Maustaste auf einen Spieler: Freund an/aus. Zeigt ein Herz über Freunden und meldet, wenn sie kommen.");
		action("toggle", "Freund hinzufügen oder entfernen", () -> {
			if (name.get().isBlank()) {
				Toasts.error(name(), "Trag oben zuerst einen Namen ein");
			} else {
				toggle(name.get().trim());
				name.set("");
			}
		});
		action("list", "Alle Freunde zeigen", () -> Toasts.info(name(), Friends.all().isEmpty() ? "Noch keine Freunde" : String.join(", ", Friends.all())));
		defaults(true, NO_KEY);
	}

	private static void toggle(String name) {
		boolean added = Friends.toggle(name);
		Toasts.success(name, added ? "Ist jetzt dein Freund" : "Ist kein Freund mehr");
		NovaClient.config().changed();
	}

	/** Called by the mouse mixin. */
	public void onMiddleClick(Minecraft client) {
		if (isEnabled() && client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player player) {
			String name = player.getGameProfile().name();
			toggle(name);
			if (Friends.contains(name)) {
				Sparkle.HEARTS.kind(TINT, 1).burst(player.getX(), player.getY() + 1.6, player.getZ(), 10, 0.10);
			}
		}
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0) {
			return;
		}
		wait = 20;
		Set<String> now = new HashSet<>();
		client.player.connection.getOnlinePlayers().forEach(player -> {
			if (Friends.contains(player.getProfile().name())) {
				now.add(player.getProfile().name());
			}
		});
		if (level == client.level && online.on()) {
			now.stream().filter(friend -> !present.contains(friend)).forEach(friend -> {
				Toasts.success(friend, "ist jetzt auch da");
				SoundFx.play("hit.pling", 0.4F, 1.4F);
			});
			present.stream().filter(friend -> !now.contains(friend)).forEach(friend -> Toasts.info(friend, "ist gegangen"));
		}
		level = client.level;
		present.clear();
		present.addAll(now);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!heart.on() && !figure.on()) {
			return;
		}
		for (Player player : client.level.players()) {
			if (player == client.player || player.isInvisible() || !Friends.contains(player.getGameProfile().name()) || player.distanceTo(client.player) > 64) {
				continue;
			}
			Vec3 at = player.getPosition(partialTick);
			if (heart.on()) {
				float beat = 1 + 0.12F * Math.max(0, Mth.sin(AnimationManager.time() * 5));
				double high = at.y + player.getBbHeight() + 0.72 + 0.04 * Mth.sin(AnimationManager.time() * 2);
				canvas.glow(at.x, high, at.z, 0.42F, Colors.fade(TINT, 0.35F));
				Vec3 camera = canvas.camera();
				Matrix4f place = new Matrix4f().translation((float) (at.x - camera.x), (float) (high - camera.y), (float) (at.z - camera.z)).rotateY(AnimationManager.time() * 1.4F).scale(0.15F * beat);
				canvas.draw(Model3d.HEART, place, TINT, AnimationManager.time(), 1, false);
			}
			if (figure.on()) {
				Marks.figure(canvas, player, at, TINT, 0.35F);
			}
		}
	}
}
