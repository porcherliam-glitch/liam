package de.novaclient.feature.cosmetic;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import de.novaclient.NovaClient;
import de.novaclient.fx.SharpTexture;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.PlayerSkin;

/** A cape that only you see. The skin mixin asks this module. */
public final class CapeModule extends Module {
	private static final String[] FILES = {"nova", "galaxy", "aurora", "dragon", "blossom", "ocean", "ember", "fuji", "circuit", "glacier", "royal", "storm", "skull", "holo", "toxic", "phoenix"};

	private final ModeSetting design = mode("design", "Motiv", "Nova", "Galaxie", "Polarlicht", "Drachenschuppen", "Kirschblüte", "Ozean", "Glut", "Fuji", "Platine", "Gletscher", "König", "Gewitter", "Totenkopf", "Hologramm", "Gift", "Phönix");
	private final BoolSetting elytra = bool("elytra", "Auch auf der Elytra", true);
	private final ClientAsset.Texture[] textures = new ClientAsset.Texture[FILES.length];
	private final Map<Integer, CompletableFuture<List<NativeImage>>> loading = new HashMap<>();
	private final Set<Integer> ready = new HashSet<>();
	private int worn = -1;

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
		int index = design.index();
		if (ready.contains(index)) {
			worn = index;
		} else {
			load(index);
			if (worn < 0) {
				return skin;
			}
			// The old one stays on until the new one has been loaded.
			index = worn;
		}
		ClientAsset.Texture texture = textures[index];
		return new PlayerSkin(skin.body(), texture, elytra.on() ? texture : skin.elytra(), skin.model(), skin.secure());
	}

	/** Once per cape, in the background, with smaller copies against flickering from far away. */
	private void load(int index) {
		Identifier path = textures[index].texturePath();
		CompletableFuture<List<NativeImage>> picture = loading.computeIfAbsent(index, key -> CompletableFuture.supplyAsync(() -> {
			try (InputStream stream = Minecraft.getInstance().getResourceManager().open(path)) {
				return SharpTexture.levels(NativeImage.read(stream), 5);
			} catch (IOException exception) {
				throw new UncheckedIOException(exception);
			}
		}, Util.backgroundExecutor()));
		if (picture.isDone() && RenderSystem.isOnRenderThread()) {
			loading.remove(index);
			if (!picture.isCompletedExceptionally()) {
				Minecraft.getInstance().getTextureManager().register(path, new SharpTexture("NOVA cape " + FILES[index], picture.join()));
			}
			// A broken file is left to the game, which shows its own pattern for it.
			ready.add(index);
		}
	}
}
