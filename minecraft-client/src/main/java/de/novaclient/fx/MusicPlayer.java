package de.novaclient.fx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import de.novaclient.NovaClient;
import net.fabricmc.fabric.api.client.sound.v1.FabricSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

/** Plays songs (.ogg) out of a folder and knows the lines of their texts (.lrc with the same name). */
public final class MusicPlayer {
	private static final Pattern TIME = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]");

	/** The game asks the sound for its data, which comes from the file instead of the resources. */
	private static final class Song extends AbstractSoundInstance implements FabricSoundInstance {
		private final Path file;

		private Song(Path file, float volume) {
			super(NovaClient.id("music"), SoundSource.MASTER, SoundInstance.createUnseededRandom());
			this.file = file;
			this.volume = volume;
			this.relative = true;
			this.attenuation = Attenuation.NONE;
		}

		@Override
		public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary loader, Identifier id, boolean repeat) {
			try {
				return CompletableFuture.completedFuture(new JOrbisAudioStream(Files.newInputStream(file)));
			} catch (IOException exception) {
				return CompletableFuture.failedFuture(exception);
			}
		}
	}

	private static List<Path> songs = List.of();
	private static int index;
	private static Song playing;
	private static long started;
	private static Map<Float, String> lines = new TreeMap<>();

	private MusicPlayer() {
	}

	public static Path folder() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("config/novaclient/music");
	}

	/** Looks for songs. Returns how many there are. */
	public static int scan() {
		try {
			Files.createDirectories(folder());
			try (Stream<Path> files = Files.list(folder())) {
				songs = files.filter(file -> file.toString().toLowerCase(Locale.ROOT).endsWith(".ogg")).sorted().toList();
			}
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not read the music folder", exception);
			songs = List.of();
		}
		return songs.size();
	}

	/** @param step 0 for the same song again, 1 for the next one, -1 for the one before */
	public static boolean play(int step, float volume) {
		stop();
		if (scan() == 0) {
			return false;
		}
		index = Math.floorMod(index + step, songs.size());
		Path file = songs.get(index);
		lines = readLines(file);
		playing = new Song(file, volume);
		started = System.nanoTime();
		Minecraft.getInstance().getSoundManager().play(playing);
		return true;
	}

	public static void stop() {
		if (playing != null) {
			Minecraft.getInstance().getSoundManager().stop(playing);
			playing = null;
		}
	}

	public static boolean isPlaying() {
		return playing != null;
	}

	/** True if the song came to its end. */
	public static boolean isOver() {
		return playing != null && seconds() > 2 && !Minecraft.getInstance().getSoundManager().isActive(playing);
	}

	public static float seconds() {
		return playing == null ? 0 : (System.nanoTime() - started) / 1.0E9F;
	}

	public static String title() {
		if (playing == null) {
			return "";
		}
		String name = playing.file.getFileName().toString();
		return name.substring(0, name.length() - 4);
	}

	/** The line of the text that belongs to this moment, or an empty text. */
	public static String line() {
		String now = "";
		for (Map.Entry<Float, String> entry : lines.entrySet()) {
			if (entry.getKey() > seconds()) {
				break;
			}
			now = entry.getValue();
		}
		return playing == null ? "" : now;
	}

	/** Seconds since the current line began. */
	public static float lineAge() {
		float begin = 0;
		for (float time : lines.keySet()) {
			if (time > seconds()) {
				break;
			}
			begin = time;
		}
		return seconds() - begin;
	}

	/** Reads lines like "[01:23.45] Text". */
	public static Map<Float, String> parse(List<String> file) {
		Map<Float, String> result = new TreeMap<>();
		for (String line : file) {
			Matcher matcher = TIME.matcher(line);
			List<Float> times = new ArrayList<>();
			int end = 0;
			while (matcher.find()) {
				times.add(Integer.parseInt(matcher.group(1)) * 60 + Float.parseFloat(matcher.group(2)));
				end = matcher.end();
			}
			for (float time : times) {
				result.put(time, line.substring(end).trim());
			}
		}
		return result;
	}

	private static Map<Float, String> readLines(Path song) {
		String name = song.getFileName().toString();
		Path text = song.resolveSibling(name.substring(0, name.length() - 4) + ".lrc");
		if (!Files.exists(text)) {
			return Map.of();
		}
		try {
			return parse(Files.readAllLines(text));
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not read the text of a song", exception);
			return Map.of();
		}
	}
}
