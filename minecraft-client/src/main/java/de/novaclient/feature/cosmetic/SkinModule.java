package de.novaclient.feature.cosmetic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;

import com.mojang.blaze3d.platform.NativeImage;
import de.novaclient.NovaClient;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/** Another skin on your screen. */
public final class SkinModule extends Module {
	private static final String[] FILES = {"steve", "alex", "ari", "efe", "kai", "makena", "noor", "sunny", "zuri"};

	private final boolean protect;
	private final ModeSetting skin;
	private final BoolSetting slim;
	private final BoolSetting self;
	private final ModeSetting hidden;
	private final BoolSetting friends;
	private final BoolSetting capes;
	private final BoolSetting shuffle;
	private Identifier own;
	private long changed;

	/** @param protect hides the skins of other players */
	public SkinModule(boolean protect) {
		super(protect ? "skin_protect" : "skin_changer", protect ? "SkinProtect" : "Skin Changer", protect ? Category.RENDER : Category.COSMETICS,
				protect ? "Zeigt bei allen Spielern einen Standard-Skin, auf Wunsch jedem seinen eigenen von neun." : "Neun Skins zur Auswahl oder deine eigene Skin-Datei, auch in HD (nur für dich sichtbar).");
		this.protect = protect;
		skin = protect ? null : mode("skin", "Skin", "Steve", "Alex", "Ari", "Efe", "Kai", "Makena", "Noor", "Sunny", "Zuri", "Eigene Datei");
		slim = protect ? null : bool("slim", "Schmale Arme", false);
		shuffle = protect ? null : bool("shuffle", "Jede Minute ein anderer", false);
		self = protect ? bool("self", "Auch bei dir", false) : null;
		hidden = protect ? mode("hidden", "Skin für alle", "Jeder bekommt seinen eigenen von neun", "Steve", "Alex", "Ari", "Efe", "Kai", "Makena", "Noor", "Sunny", "Zuri") : null;
		friends = protect ? bool("friends", "Freunde behalten ihren Skin", true) : null;
		capes = protect ? bool("capes", "Auch Umhänge ausblenden", false) : null;
		if (!protect) {
			action("open", "Ordner für skin.png öffnen", () -> {
				try {
					Files.createDirectories(file().getParent());
				} catch (IOException exception) {
					NovaClient.LOGGER.warn("Could not create the folder", exception);
				}
				Util.getPlatform().openPath(file().getParent());
			});
			action("reload", "skin.png neu laden", this::load);
		}
	}

	private static Path file() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("config/novaclient/skin.png");
	}

	private void load() {
		own = null;
		try (var stream = Files.newInputStream(file())) {
			var image = NativeImage.read(stream);
			if (image.getWidth() % 64 != 0 || image.getHeight() != image.getWidth()) {
				image.close();
				Toasts.error(name(), "Die Datei muss 64 x 64 Bildpunkte groß sein, oder 128 x 128 und mehr für HD");
				return;
			}
			Identifier id = NovaClient.id("own_skin");
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "NOVA skin", image));
			own = id;
			Toasts.success(name(), "Skin geladen");
		} catch (IOException exception) {
			Toasts.error(name(), "Lege skin.png in den Ordner config/novaclient");
		}
	}

	@Override
	public void onTick(Minecraft client) {
		if (protect) {
			return;
		}
		if (skin.index() == FILES.length && client.player.tickCount % 60 == 0) {
			try {
				// A changed file is shown at once, handy while you draw a skin.
				long time = Files.exists(file()) ? Files.getLastModifiedTime(file()).toMillis() : 0;
				if (time != 0 && time != changed) {
					changed = time;
					load();
				}
			} catch (IOException exception) {
				NovaClient.LOGGER.warn("Could not look at the skin", exception);
			}
		}
		if (shuffle.on() && client.player.tickCount % (20 * 60) == 0) {
			skin.set(skin.options().get(ThreadLocalRandom.current().nextInt(FILES.length)));
		}
	}

	public PlayerSkin dress(AbstractClientPlayer player, PlayerSkin original, boolean you) {
		if (!isEnabled() || protect && you && !self.on() || !protect && !you || protect && !you && friends.on() && Targets.isFriend(player)) {
			return original;
		}
		boolean narrow = !protect && slim.on();
		Identifier path;
		if (!protect && skin.index() == FILES.length) {
			if (own == null) {
				return original;
			}
			path = own;
		} else {
			path = Identifier.withDefaultNamespace("textures/entity/player/" + (narrow ? "slim/" : "wide/") + FILES[!protect ? skin.index() : hidden.index() == 0 ? Math.floorMod(player.getUUID().hashCode(), FILES.length) : hidden.index() - 1] + ".png");
		}
		boolean bare = protect && capes.on();
		return new PlayerSkin(new ClientAsset.ResourceTexture(path, path), bare ? null : original.cape(), bare ? null : original.elytra(), narrow ? PlayerModelType.SLIM : PlayerModelType.WIDE, original.secure());
	}
}
