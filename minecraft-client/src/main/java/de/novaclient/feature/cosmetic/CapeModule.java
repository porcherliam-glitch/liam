package de.novaclient.feature.cosmetic;

import de.novaclient.NovaClient;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/** A cape that only you see. The skin mixin asks this module. */
public final class CapeModule extends Module {
	private static final String[] FILES = {"nova", "galaxy", "aurora", "dragon", "blossom", "ocean", "ember", "fuji", "circuit", "glacier", "royal", "storm", "skull", "holo", "toxic", "phoenix"};

	private final ModeSetting design = mode("design", "Motiv", "Nova", "Galaxie", "Polarlicht", "Drachenschuppen", "Kirschblüte", "Ozean", "Glut", "Fuji", "Platine", "Gletscher", "König", "Gewitter", "Totenkopf", "Hologramm", "Gift", "Phönix");
	private final BoolSetting elytra = bool("elytra", "Auch auf der Elytra", true);
	private final ClientAsset.Texture[] textures = new ClientAsset.Texture[FILES.length];

	public CapeModule() {
		super("cape", "Capes", Category.COSMETICS, "Sechzehn eigene HD-Umhänge (nur für dich sichtbar).");
		for (int i = 0; i < FILES.length; i++) {
			Identifier path = NovaClient.id("textures/cape/" + FILES[i] + ".png");
			textures[i] = new ClientAsset.ResourceTexture(path, path);
		}
	}

	public PlayerSkin dress(PlayerSkin skin) {
		if (!isEnabled()) {
			return skin;
		}
		ClientAsset.Texture texture = textures[design.index()];
		return new PlayerSkin(skin.body(), texture, elytra.on() ? texture : skin.elytra(), skin.model(), skin.secure());
	}
}
