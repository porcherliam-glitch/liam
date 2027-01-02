package de.novaclient.feature.cosmetic;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import de.novaclient.Modules;
import de.novaclient.config.ClientSettings;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.Setting;
import net.minecraft.client.Minecraft;

/** Whole looks with one click: sword, sky, aura, cuts, cape and sounds that fit together. */
public final class LookPackModule extends Module {
	private record Part(Module module, String[] values) {
	}

	private record Look(int primary, int secondary, List<Part> parts) {
	}

	private record Before(boolean enabled, Map<Setting<?>, JsonElement> values) {
	}

	private static final String[] NAMES = {"Anime", "Inferno", "Frost", "Schatten", "Galaxie", "Engel"};

	private final ModeSetting pack = mode("pack", "Paket", NAMES);
	private final BoolSetting colors = bool("colors", "Farben vom Theme mit ändern", true);
	private final BoolSetting sky = bool("sky", "Himmel mit ändern", true);
	private final BoolSetting sounds = bool("sounds", "Töne mit ändern", true);
	private final Map<Module, Before> before = new LinkedHashMap<>();
	private int[] theme;
	private int shown = -1;

	public LookPackModule() {
		super("look_pack", "Look-Pakete", Category.COSMETICS, "Ein Klick, ein ganzer Look: Anime, Inferno, Frost, Schatten, Galaxie oder Engel. Ausschalten stellt alles zurück.");
		// After a restart the look stays; this is the way out.
		action("clear", "Alle Effekte aus diesem Paket ausschalten", () -> {
			before.clear();
			setEnabled(false);
			look(pack.index()).parts.forEach(part -> part.module.setEnabled(false));
		});
	}

	public String[] names() {
		return NAMES.clone();
	}

	/** Shows a look at once; -1 brings everything back. */
	public void choose(int index) {
		if (index < 0) {
			setEnabled(false);
			return;
		}
		pack.set(NAMES[index]);
		if (!isEnabled()) {
			setEnabled(true);
		} else {
			restore();
			apply();
		}
	}

	/** The look that is on right now, or -1. */
	public int shownLook() {
		return isEnabled() ? pack.index() : -1;
	}

	/** Everything stays as it looks now, even when this module is switched off. */
	public void keep() {
		before.clear();
		theme = null;
		setEnabled(false);
	}

	private static Part part(Module module, String... values) {
		return new Part(module, values);
	}

	/** Setting and value take turns; the module itself is switched on. */
	private static Look look(int index) {
		return switch (index) {
			case 1 -> new Look(0xFFFF6A1F, 0xFFFFC04D, List.of(part(Modules.SWORDS, "design", "Dämonenschwert"), part(Modules.SLASH_FX, "element", "Feuer", "form", "Kreuz"),
					part(Modules.POWER_AURA, "style", "Feuer", "who", "Bei beiden"), part(Modules.WEAPON_TRAIL, "type", "Feuer"), part(Modules.FLAME_HANDS, "type", "Flammen"),
					part(Modules.HIT_PARTICLES, "type", "Flammen"), part(Modules.KILL_EFFECT, "type", "Explosion"), part(Modules.CAPE, "design", "Phönix"), part(Modules.WINGS, "type", "Drache"),
					part(Modules.HIT_IMPACT, "style", "Wucht"), part(Modules.SKY, "style", "HD Abendrot"), part(Modules.HIT_SOUNDS, "sound", "Wucht", "kill_sound", "Explosion")));
			case 2 -> new Look(0xFF6FD8FF, 0xFFB9F0FF, List.of(part(Modules.SWORDS, "design", "Eisklinge"), part(Modules.SLASH_FX, "element", "Eis", "form", "Drei Klauen"),
					part(Modules.POWER_AURA, "style", "Energie", "who", "Bei beiden"), part(Modules.WEAPON_TRAIL, "type", "Lichtbogen"), part(Modules.HIT_PARTICLES, "type", "Schneeflocken"),
					part(Modules.KILL_EFFECT, "type", "Sternenregen"), part(Modules.CAPE, "design", "Gletscher"), part(Modules.HIT_IMPACT, "style", "Farben"), part(Modules.SKY, "style", "HD Nordlicht"),
					part(Modules.HIT_SOUNDS, "sound", "Eis", "kill_sound", "Glocken")));
			case 3 -> new Look(0xFF8B3DFF, 0xFFFF3D7F, List.of(part(Modules.SWORDS, "design", "Seelensense"), part(Modules.SLASH_FX, "element", "Schatten", "form", "Wirbel"),
					part(Modules.POWER_AURA, "style", "Schatten", "who", "Bei beiden"), part(Modules.WEAPON_TRAIL, "type", "Lichtbogen"), part(Modules.HIT_PARTICLES, "type", "Seelen"),
					part(Modules.KILL_EFFECT, "type", "Seele"), part(Modules.CAPE, "design", "Totenkopf"), part(Modules.CHINA_HAT, "type", "Hörner"), part(Modules.HIT_IMPACT, "style", "Schnitt durchs Bild"),
					part(Modules.SKY, "style", "HD Ringplanet"), part(Modules.HIT_SOUNDS, "sound", "Tiefbass", "kill_sound", "Seele")));
			case 4 -> new Look(0xFF7B6CFF, 0xFF4FD8FF, List.of(part(Modules.SWORDS, "design", "Nova-Klinge"), part(Modules.SLASH_FX, "element", "Licht", "form", "Wechselt ab"),
					part(Modules.SWORD_ORBIT, "form", "Kreisen um dich", "sword", "Nova-Klinge"), part(Modules.WEAPON_TRAIL, "type", "Regenbogen"), part(Modules.HIT_PARTICLES, "type", "Sterne"),
					part(Modules.KILL_EFFECT, "type", "Magiekreis"), part(Modules.CAPE, "design", "Galaxie"), part(Modules.PET, "type", "Planet"), part(Modules.HIT_IMPACT, "style", "Farben"),
					part(Modules.SKY, "style", "HD Sternennebel"), part(Modules.HIT_SOUNDS, "sound", "Synthesizer", "kill_sound", "Level geschafft")));
			case 5 -> new Look(0xFFFFD36B, 0xFFFFF3CF, List.of(part(Modules.SWORDS, "design", "Engelsschwert"), part(Modules.SLASH_FX, "element", "Licht", "form", "Ein Schnitt"),
					part(Modules.WINGS, "type", "Engel"), part(Modules.CHINA_HAT, "type", "Heiligenschein"), part(Modules.SWORD_ORBIT, "form", "Fächer hinter dem Rücken", "sword", "Engelsschwert"),
					part(Modules.HIT_PARTICLES, "type", "Funken"), part(Modules.KILL_EFFECT, "type", "Sternenregen"), part(Modules.CAPE, "design", "König"), part(Modules.SKY, "style", "HD Sommerhimmel"),
					part(Modules.HIT_SOUNDS, "sound", "Glocke", "kill_sound", "Glocken")));
			default -> new Look(0xFFFF4D8D, 0xFF6FC3FF, List.of(part(Modules.SWORDS, "design", "Katana"), part(Modules.SLASH_FX, "element", "Blitz", "form", "Kreuz"),
					part(Modules.SLOW_SWING, "style", "Weiter Bogen"), part(Modules.POWER_AURA, "style", "Blitze", "who", "Bei beiden"), part(Modules.WEAPON_TRAIL, "type", "Lichtbogen"),
					part(Modules.HIT_PARTICLES, "type", "Funken"), part(Modules.KILL_EFFECT, "type", "Blitz"), part(Modules.CAPE, "design", "Fuji"), part(Modules.HIT_IMPACT, "style", "Anime"),
					part(Modules.JUMP_CIRCLES, "type", "Magiekreis"), part(Modules.SKY, "style", "HD Abendrot"), part(Modules.HIT_SOUNDS, "sound", "Katana", "kill_sound", "Gong")));
		};
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		before.clear();
		theme = new int[] {ClientSettings.INSTANCE.primary(), ClientSettings.INSTANCE.secondary()};
		apply();
	}

	@Override
	public void onTick(Minecraft client) {
		if (shown != choice()) {
			restore();
			apply();
		}
	}

	private int choice() {
		return pack.index() * 8 + (colors.on() ? 4 : 0) + (sky.on() ? 2 : 0) + (sounds.on() ? 1 : 0);
	}

	private void apply() {
		shown = choice();
		Look look = look(pack.index());
		if (colors.on()) {
			ClientSettings.INSTANCE.colors(look.primary, look.secondary);
		}
		for (Part part : look.parts) {
			Module module = part.module;
			if (module == Modules.SKY && !sky.on() || module == Modules.HIT_SOUNDS && !sounds.on()) {
				continue;
			}
			Map<Setting<?>, JsonElement> values = new LinkedHashMap<>();
			for (Setting<?> setting : module.settings()) {
				if (setting.isStored()) {
					values.put(setting, setting.toJson());
				}
			}
			before.put(module, new Before(module.isEnabled(), values));
			for (int i = 0; i < part.values.length; i += 2) {
				String id = part.values[i];
				Setting<?> setting = module.settings().stream().filter(one -> one.id().equals(id)).findFirst().orElseThrow();
				setting.fromJson(new JsonPrimitive(part.values[i + 1]));
				if (!setting.get().equals(part.values[i + 1])) {
					throw new IllegalStateException(module.id() + " has no " + part.values[i + 1]);
				}
			}
			module.setEnabled(true);
		}
	}

	/** Everything back to how it was before. */
	private void restore() {
		before.forEach((module, state) -> {
			state.values.forEach(Setting::fromJson);
			module.setEnabled(state.enabled);
		});
		before.clear();
		if (theme != null) {
			ClientSettings.INSTANCE.colors(theme[0], theme[1]);
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		restore();
		shown = -1;
	}
}
