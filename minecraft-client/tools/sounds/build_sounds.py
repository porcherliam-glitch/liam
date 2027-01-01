"""Makes all sounds of the NOVA Client out of sine waves and noise. Nothing is recorded or copied.

Needs: pip install numpy scipy soundfile
Usage: python build_sounds.py <folder assets/novaclient>
"""
import json
import pathlib
import sys

import numpy as np
import soundfile
from scipy.signal import butter, fftconvolve, sosfilt

RATE = 44100
RNG = np.random.default_rng(42)


def time(seconds):
    return np.arange(int(RATE * seconds)) / RATE


def decay(t, seconds, attack=0.002):
    return np.minimum(t / attack, 1) * np.exp(-t / seconds)


def sweep(t, start, end, speed):
    """A tone that glides from one pitch to another."""
    pitch = end + (start - end) * np.exp(-t / speed)
    return np.sin(2 * np.pi * np.cumsum(pitch) / RATE)


def partials(t, base, parts):
    """Several tones on top of each other: (factor, volume, length)."""
    return sum(volume * np.sin(2 * np.pi * base * factor * t) * decay(t, length) for factor, volume, length in parts)


def noise(t, low, high):
    return sosfilt(butter(2, [low, high], 'bandpass', fs=RATE, output='sos'), RNG.normal(size=len(t)))


def room(signal, seconds=0.35, amount=0.16):
    """A small bright room around the sound."""
    t = time(seconds)
    echo = noise(t, 700, 9000) * np.exp(-t / (seconds / 5))
    echo /= np.sqrt((echo ** 2).sum())
    wet = fftconvolve(np.concatenate([signal, np.zeros(len(t))]), echo)[:len(signal) + len(t)]
    return np.concatenate([signal, np.zeros(len(t))]) + amount * wet


def notes(seconds, *tones):
    """Plays (start, function of the time since the start) after each other."""
    t = time(seconds)
    result = np.zeros_like(t)
    for start, tone in tones:
        since = t - start
        result += np.where(since >= 0, tone(np.maximum(since, 0)), 0)
    return result


def soft_bell(frequency, length=0.22, volume=1.0):
    return lambda t: volume * partials(t, frequency, ((1, 1, length), (2, 0.28, length * 0.55), (3.01, 0.10, length * 0.3)))


t = time(0.12)
click = noise(t, 2200, 9000) * decay(t, 0.006, 0.0005) * 0.7 + partials(t, 1900, ((1, 1, 0.012), (1.6, 0.5, 0.008)))
t = time(0.9)
bell = partials(t, 880, ((1, 1, 0.30), (2.0, 0.55, 0.22), (2.76, 0.45, 0.16), (5.40, 0.30, 0.08), (8.93, 0.14, 0.04)))
t = time(0.6)
glass = partials(t, 2350, ((1, 0.9, 0.12), (1.47, 0.6, 0.09), (2.09, 0.5, 0.07), (2.83, 0.35, 0.05))) + noise(t, 3500, 12000) * decay(t, 0.035, 0.001) * 0.35
for start, pitch in ((0.03, 3300), (0.055, 4100), (0.085, 3700), (0.13, 4700)):
    glass += notes(0.6, (start, lambda s, pitch=pitch: 0.28 * partials(s, pitch, ((1, 1, 0.04), (1.6, 0.5, 0.03)))))
t = time(0.25)
bubble = sweep(t, 320, 1150, 0.055) * decay(t, 0.045, 0.006) + 0.15 * sweep(t, 640, 2300, 0.055) * decay(t, 0.03, 0.006)
t = time(0.3)
laser = np.tanh(2.2 * sweep(t, 2600, 260, 0.045)) * decay(t, 0.07, 0.002) + 0.3 * sweep(t, 5200, 520, 0.04) * decay(t, 0.04)
coin = notes(0.6, (0, lambda s: np.tanh(2 * np.sin(2 * np.pi * 988 * s)) * np.where(s < 0.07, 0.5, 0)), (0.07, lambda s: np.tanh(2 * np.sin(2 * np.pi * 1319 * s)) * 0.55 * np.exp(-s / 0.13)))
t = time(0.45)
bass = np.tanh(1.8 * sweep(t, 210, 48, 0.035)) * decay(t, 0.13, 0.002) + noise(t, 1500, 6000) * decay(t, 0.005, 0.0005) * 0.5
t = time(0.3)
punch = np.tanh(2.5 * sweep(t, 190, 62, 0.028)) * decay(t, 0.055, 0.001) + noise(t, 250, 2600) * decay(t, 0.022, 0.0008) * 1.1
t = time(0.6)
pling = np.sin(2 * np.pi * 1568 * t + 1.6 * np.sin(2 * np.pi * 3136 * t) * np.exp(-t / 0.05)) * decay(t, 0.16) + 0.25 * np.sin(2 * np.pi * 3136 * t) * decay(t, 0.09)
crystal = notes(0.9, *[(0.028 * i, soft_bell(f, 0.20, 0.55)) for i, f in enumerate((2093, 2637, 3136, 4186))])
kill = notes(1.2, *[(0.065 * i, soft_bell(f, 0.34, 0.55)) for i, f in enumerate((523, 659, 784, 1047, 1319))],
             (0.0, lambda s: 0.9 * sweep(s, 180, 52, 0.05) * decay(s, 0.16)))

SOUNDS = {
    'hit/click': room(click, 0.1, 0.05), 'hit/bell': room(bell), 'hit/glass': room(glass), 'hit/bubble': room(bubble, 0.2, 0.08), 'hit/laser': room(laser, 0.2, 0.10),
    'hit/coin': room(coin, 0.2, 0.08), 'hit/bass': room(bass, 0.15, 0.06), 'hit/punch': room(punch, 0.12, 0.06), 'hit/pling': room(pling), 'hit/crystal': room(crystal),
    'kill': room(kill, 0.6, 0.22),
    'menu/on': room(notes(0.30, (0, soft_bell(784, 0.055, 0.8)), (0.055, soft_bell(1175, 0.085, 0.9))), 0.2, 0.10),
    'menu/off': room(notes(0.30, (0, soft_bell(784, 0.055, 0.8)), (0.055, soft_bell(523, 0.085, 0.9))), 0.2, 0.10),
    'menu/open': room(notes(0.55, *[(0.045 * i, soft_bell(f, 0.13, 0.5)) for i, f in enumerate((523, 784, 1047))]) + 0.10 * noise(time(0.55), 900, 5000) * np.sin(np.pi * np.clip(time(0.55) / 0.28, 0, 1)) ** 2, 0.35, 0.18),
    'menu/close': room(notes(0.45, *[(0.040 * i, soft_bell(f, 0.10, 0.5)) for i, f in enumerate((1047, 784, 523))]), 0.3, 0.14),
    'menu/click': room(partials(time(0.10), 1250, ((1, 1, 0.014), (2.1, 0.35, 0.008))), 0.08, 0.05),
    'menu/select': room(partials(time(0.20), 940, ((1, 1, 0.030), (1.5, 0.45, 0.024))), 0.15, 0.08),
    'menu/tick': partials(time(0.05), 2300, ((1, 1, 0.005), (1.7, 0.3, 0.003))),
}

if __name__ == '__main__':
    root = pathlib.Path(sys.argv[1])
    for name, signal in SOUNDS.items():
        path = root / 'sounds' / (name + '.ogg')
        path.parent.mkdir(parents=True, exist_ok=True)
        # All about equally loud, and without a click at the end
        signal = signal / np.abs(signal).max() * (0.45 if name.startswith('menu') else 0.80)
        fade = min(len(signal), 600)
        signal[-fade:] *= np.linspace(1, 0, fade)
        soundfile.write(path, signal.astype(np.float32), RATE, format='OGG', subtype='VORBIS')
    events = {name.replace('/', '.'): {'sounds': ['novaclient:' + name]} for name in SOUNDS}
    (root / 'sounds.json').write_text(json.dumps(events, indent=2) + '\n')
    print(len(SOUNDS), 'sounds')
