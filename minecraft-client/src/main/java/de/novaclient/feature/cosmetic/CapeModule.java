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
import de.novaclient.fx.OwnPicture;
import de.novaclient.fx.SharpTexture;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.PlayerSkin;

/** A cape that only you see. The skin mixin asks this module. */
public final class CapeModule extends Module {
	private static final String[] FILES = {"nova", "galaxy", "aurora", "dragon", "blossom", "ocean", "ember", "fuji", "circuit", "glacier", "royal", "storm", "skull", "holo", "toxic", "phoenix", "synthwave", "waves",
			"marble", "hearts", "hole", "carbon", "matrix", "prism"};
	private static final int OWN = FILES.length;

	private final ModeSetting design = mode("design", "Motiv", "Nova", "Galaxie", "Polarlicht", "Drachenschuppen", "Kirschblüte", "Ozean", "Glut", "Fuji", "Platine", "Gletscher", "König", "Gewitter", "Totenkopf", "Hologramm", "Gift", "Phönix",
			"Synthwave", "Große Wellen", "Gold-Marmor", "Herzen", "Schwarzes Loch", "Carbon", "Matrix", "Prisma", "Eigenes Bild (cape.png)");
	private final ModeSetting change = mode("change", "Wechseln", "Nie", "Alle 30 Sekunden", "Alle 5 Minuten", "Nach jedem Kill");
	private final BoolSetting elytra = bool("elytra", "Auch auf der Elytra", true);
	private final BoolSetting friends = bool("friends", "Auch bei Freunden", false);
	private final OwnPicture own = new OwnPicture("cape.png", CapeModule::layOut);
	private int shift;
	private long nextChange;
	private final ClientAsset.Texture[] textures = new ClientAsset.Texture[FILES.length];
	private final Map<Integer, CompletableFuture<List<NativeImage>>> loading = new HashMap<>();
	private final Set<Integer> ready = new HashSet<>();
	private int worn = -1;

	public CapeModule() {
		super("cape", "Capes", Category.COSMETICS, "24 HD-Umhänge oder dein eigenes Bild (nur für dich sichtbar).");
		for (int i = 0; i < FILES.length; i++) {
			Identifier path = NovaClient.id("textures/cape/" + FILES[i] + ".png");
			textures[i] = new ClientAsset.ResourceTexture(path, path);
		}
		action("open", "Ordner für cape.png öffnen", own::openFolder);
	}

	/** Any picture becomes a cape: pictures with the layout of the game stay as they are, others are put on the back. */
	private static NativeImage layOut(NativeImage image) {
		if (image.getWidth() == image.getHeight() * 2) {
			return image;
		}
		int k = 16;
		NativeImage cape = new NativeImage(64 * k, 32 * k, true);
		// The part with the right shape from the middle of the picture
		float wide = Math.min(image.getWidth(), image.getHeight() * 10F / 16);
		float high = wide * 16 / 10;
		float x = (image.getWidth() - wide) / 2;
		float y = (image.getHeight() - high) / 2;
		OwnPicture.paint(image, x, y, wide, high, cape, 0, 0, 22 * k, 17 * k);
		OwnPicture.paint(image, x, y, wide, high, cape, k, k, 10 * k, 16 * k);
		OwnPicture.paint(image, x, y, wide, high, cape, 12 * k, k, 10 * k, 16 * k);
		OwnPicture.paint(image, x, y, wide, high, cape, 22 * k, 0, 24 * k, 22 * k);
		OwnPicture.paint(image, x, y, wide, high, cape, 24 * k, 2 * k, 10 * k, 20 * k);
		OwnPicture.paint(image, x, y, wide, high, cape, 36 * k, 2 * k, 10 * k, 20 * k);
		image.close();
		return cape;
	}

	public void onKill() {
		if (change.index() == 3) {
			shift++;
		}
	}

	@Override
	public void onTick(Minecraft client) {
		long now = System.currentTimeMillis();
		if ((change.index() == 1 || change.index() == 2) && now > nextChange) {
			shift += nextChange == 0 ? 0 : 1;
			nextChange = now + (change.index() == 1 ? 30_000 : 300_000);
		} else if (change.index() == 0) {
			shift = 0;
			nextChange = 0;
		}
	}

	/** True for everybody who wears this cape on your screen. */
	public boolean fits(AbstractClientPlayer player, boolean you) {
		return isEnabled() && (you || friends.on() && Targets.isFriend(player));
	}

	public PlayerSkin dress(PlayerSkin skin) {
		if (!isEnabled()) {
			return skin;
		}
		if (design.index() == OWN) {
			Identifier picture = own.texture();
			if (picture == null) {
				return skin;
			}
			ClientAsset.Texture texture = new ClientAsset.ResourceTexture(picture, picture);
			return new PlayerSkin(skin.body(), texture, elytra.on() ? texture : skin.elytra(), skin.model(), skin.secure());
		}
		int index = (design.index() + shift) % FILES.length;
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
