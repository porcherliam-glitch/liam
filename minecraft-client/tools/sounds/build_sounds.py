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

# Heavier ones
def moving_noise(t, start, end, speed, width=0.5):
    """Wind whose pitch glides: three bands that fade into each other."""
    pitch = end + (start - end) * np.exp(-t / speed)
    total = np.zeros_like(t)
    for center in (600, 1200, 2400, 4800, 9000):
        total += noise(t, center * 0.7, min(center * 1.4, 20000)) * np.exp(-(np.log2(pitch / center) / width) ** 2)
    return total


t = time(0.5)
slash = moving_noise(t, 900, 9000, 0.10) * np.sin(np.pi * np.clip(t / 0.16, 0, 1)) ** 1.5 * 1.4 + partials(t, 3150, ((1, 0.25, 0.10), (1.52, 0.2, 0.08), (2.27, 0.14, 0.06))) * (t > 0.05)
t = time(0.9)
clang = partials(t, 1180, ((1, 0.8, 0.22), (1.49, 0.7, 0.18), (2.31, 0.6, 0.14), (3.17, 0.45, 0.10), (4.63, 0.35, 0.07), (6.11, 0.2, 0.05))) + noise(t, 2500, 12000) * decay(t, 0.012, 0.0004) * 0.9
t = time(0.55)
zap = np.tanh(3 * np.sin(2 * np.pi * np.cumsum(140 + 900 * np.exp(-t / 0.05) + 260 * np.sign(np.sin(2 * np.pi * 47 * t)) * np.exp(-t / 0.12)) / RATE)) * decay(t, 0.10, 0.001) * 0.7 + noise(t, 3000, 14000) * (RNG.random(len(t)) > 0.86) * decay(t, 0.10, 0.001) * 1.6
t = time(0.6)
ice = noise(t, 2600, 13000) * decay(t, 0.012, 0.0004) * 0.9
for start, pitch in ((0.0, 2900), (0.018, 3900), (0.031, 5200), (0.060, 4400), (0.092, 6100), (0.140, 5400), (0.200, 6900)):
    ice += notes(0.6, (start, lambda s, pitch=pitch: 0.42 * partials(s, pitch, ((1, 1, 0.030), (1.37, 0.6, 0.022), (1.93, 0.4, 0.016)))))
t = time(0.8)
heavy = np.tanh(3.2 * sweep(t, 150, 38, 0.045)) * decay(t, 0.20, 0.001) + noise(t, 120, 1400) * decay(t, 0.050, 0.0008) * 1.3 + noise(t, 2000, 9000) * decay(t, 0.008, 0.0004) * 0.8
t = time(0.9)
sub = np.tanh(1.5 * sweep(t, 165, 44, 0.055)) * decay(t, 0.34, 0.002)
t = time(0.35)
snare = noise(t, 1300, 11000) * decay(t, 0.055, 0.0006) + 0.8 * sweep(t, 330, 185, 0.018) * decay(t, 0.05, 0.0006)
marker = notes(0.16, *[(start, lambda s: partials(s, 2650, ((1, 1, 0.008), (1.62, 0.6, 0.006))) + 0.25 * np.where(s < 0.003, np.sin(s * 9e4), 0)) for start in (0.0, 0.032)])
t = time(0.45)
synth = sum(np.tanh(2.0 * np.sin(2 * np.pi * f * t)) for f in (523.25, 659.25, 783.99, 987.77)) * 0.25 * decay(t, 0.11, 0.002)
t = time(0.45)
katana = moving_noise(t, 7000, 1500, 0.05) * decay(t, 0.05, 0.004) * 1.2 + partials(t, 4150, ((1, 0.5, 0.17), (1.34, 0.4, 0.13), (1.81, 0.25, 0.10)))
t = time(2.6)
gong = partials(t, 98, ((1, 0.9, 0.9), (1.52, 0.7, 0.8), (2.07, 0.8, 0.7), (2.71, 0.6, 0.55), (3.33, 0.5, 0.45), (4.19, 0.4, 0.35), (5.43, 0.3, 0.25), (7.1, 0.2, 0.15))) * (1 - 0.25 * np.cos(2 * np.pi * 3.1 * t)) + noise(t, 300, 3000) * decay(t, 0.03, 0.001) * 0.6
t = time(1.8)
boom = np.tanh(3.5 * sweep(t, 120, 30, 0.10)) * decay(t, 0.45, 0.001) + noise(t, 60, 900) * decay(t, 0.30, 0.002) * 1.5 + noise(t, 1000, 8000) * decay(t, 0.05, 0.0006) * 0.8
level = notes(1.5, *[(0.075 * i, lambda s, f=f: 0.30 * np.tanh(2.4 * np.sin(2 * np.pi * f * s)) * np.where(s < (0.07 if i < 5 else 9), 1, np.exp(-(s - 0.07) / 0.03)) * np.exp(-s / 0.28)) for i, f in enumerate((392, 523, 659, 784, 1047, 1568))])
t = time(1.6)
soul = sum(volume * np.sin(2 * np.pi * np.cumsum(f * (1 + 0.35 * t / 1.6) * (1 + 0.012 * np.sin(2 * np.pi * 5.5 * t))) / RATE) for f, volume in ((311, 0.5), (415, 0.4), (622, 0.35), (933, 0.18))) * np.sin(np.pi * np.clip(t / 1.5, 0, 1)) ** 1.2 + moving_noise(t, 700, 6000, 0.6) * np.sin(np.pi * np.clip(t / 1.5, 0, 1)) ** 2 * 0.45

SOUNDS = {
    'hit/slash': room(slash, 0.3, 0.12), 'hit/clang': room(clang, 0.4, 0.14), 'hit/zap': room(zap, 0.25, 0.10), 'hit/ice': room(ice, 0.35, 0.16), 'hit/heavy': room(heavy, 0.3, 0.10),
    'hit/sub': room(sub, 0.2, 0.05), 'hit/snare': room(snare, 0.25, 0.12), 'hit/marker': room(marker, 0.06, 0.03), 'hit/synth': room(synth, 0.4, 0.20), 'hit/katana': room(katana, 0.3, 0.14),
    'kills/gong': room(gong, 0.9, 0.18), 'kills/boom': room(boom, 0.8, 0.16), 'kills/level': room(level, 0.5, 0.18), 'kills/soul': room(soul, 1.0, 0.30),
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
