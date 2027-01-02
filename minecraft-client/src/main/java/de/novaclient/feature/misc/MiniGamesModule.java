package de.novaclient.feature.misc;

import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.ui.games.GamesScreen;
import net.minecraft.client.Minecraft;

/** Opens the small games. */
public final class MiniGamesModule extends OneShotModule {
	public MiniGamesModule() {
		super("mini_games", "Minispiele", Category.MISC,
				"Zehn faire Spiele ohne Einsatz: Snake, Memory, Reaktion, Höher/Tiefer, Gerade/Ungerade, Papier, Pferderennen, Angeln, Pfeile, Rüstung.");
		action("open", "Spiele öffnen", () -> Minecraft.getInstance().setScreen(new GamesScreen()));
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		client.setScreen(new GamesScreen());
		return false;
	}
}
