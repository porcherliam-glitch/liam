package de.novaclient.feature.render;

import com.mojang.blaze3d.textures.GpuTextureView;
import de.novaclient.Modules;
import de.novaclient.fx.Silhouettes;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Creatures shine through walls. The game draws their silhouettes as for the glowing effect, only you see it. */
public final class EspModule extends Module {
	private final BoolSetting players = bool("players", "Spieler", true);
	private final BoolSetting monsters = bool("monsters", "Monster", true);
	private final BoolSetting animals = bool("animals", "Tiere", false);
	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 128, 8, 256, 8);
	private final BoolSetting invisible = bool("invisible", "Unsichtbare", true);
	private final BoolSetting hurt = bool("hurt", "Rot bei Schaden, Farbe nach Leben", false);
	private final ModeSetting style = mode("style", "Aussehen", "Leuchten", "Farbe", "Hologramm", "Nebel", "Glas", "Farbverlauf", "Einfacher Umriss");
	private final NumberSetting edge = number("edge", "Rand", 1.5, 0, 6, 0.5);
	private final NumberSetting light = number("light", "Leuchten (%)", 100, 0, 200, 10);
	private final NumberSetting fill = number("fill", "Füllung (%)", 45, 0, 100, 5);
	private final ColorSetting playerColor = color("player_color", "Farbe Spieler", 0xFFFF3355, false);
	private final ColorSetting friendColor = color("friend_color", "Farbe Freunde", 0xFF55FF55, false);
	private final ColorSetting monsterColor = color("monster_color", "Farbe Monster", 0xFFFF8833, false);
	private final ColorSetting animalColor = color("animal_color", "Farbe Tiere", 0xFFFFEE55, false);

	public EspModule() {
		super("esp", "ESP", Category.RENDER, "Spieler und Mobs leuchten durch Wände (PlayerESP, Chams, Glow).");
	}

	public boolean shows(Entity entity) {
		if (entity == Minecraft.getInstance().player) {
			return Modules.SELF_VISUALS.isEnabled() && !Minecraft.getInstance().options.getCameraType().isFirstPerson();
		}
		if (!isEnabled() || !(entity instanceof LivingEntity)) {
			return false;
		}
		if (entity.distanceTo(Minecraft.getInstance().player) > range.get() || entity.isInvisible() && !invisible.on()) {
			return false;
		}
		// Friends are shown too, just in another color.
		if (entity instanceof Player player && Targets.isFriend(player)) {
			return players.on();
		}
		return Targets.matches(entity, players.on(), monsters.on(), animals.on());
	}

	/** False for the plain outline of the game. */
	public boolean hasOwnStyle() {
		return !style.is("Einfacher Umriss") && (isEnabled() || Modules.ITEM_ESP.isEnabled() || Modules.SELF_VISUALS.isEnabled());
	}

	public void drawSilhouettes(GpuTextureView mask) {
		Silhouettes.draw(mask, "creature light", style.index(), edge, light, fill);
	}

	/** Outline color without alpha. */
	public int color(Entity entity) {
		if (entity == Minecraft.getInstance().player) {
			return ThemeManager.primary() & 0xFFFFFF;
		}
		ColorSetting color;
		if (entity instanceof Player player) {
			color = Targets.isFriend(player) ? friendColor : playerColor;
		} else {
			color = entity instanceof Enemy ? monsterColor : animalColor;
		}
		if (hurt.on() && entity instanceof LivingEntity living) {
			float share = Mth.clamp(living.getHealth() / Math.max(1, living.getMaxHealth()), 0, 1);
			return (living.hurtTime > 0 ? 0xFF2020 : Colors.mix(0xFFFF2828, color.argb(), share)) & 0xFFFFFF;
		}
		return color.argb() & 0xFFFFFF;
	}
}
