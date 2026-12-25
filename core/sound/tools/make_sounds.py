# /// script
# requires-python = ">=3.12,<3.14"
# dependencies = ["numpy==2.3.5", "soundfile==0.13.1"]
# ///
"""Writes the gym sounds in src/main/res/raw.

They are synthesised here from decaying partials and filtered noise. None of them is a recording.

Run with: uv run core/sound/tools/make_sounds.py
"""

import io
import struct
import zlib
from pathlib import Path

import numpy as np
import soundfile

RATE = 48_000
PEAK = 10 ** (-3 / 20)
OUTPUT = Path(__file__).resolve().parents[1] / "src" / "main" / "res" / "raw"

# (frequency ratio, amplitude, share of the ring length) of a struck disc.
DISC = [
    (1.0, 1.0, 1.0),
    (1.73, 0.7, 0.8),
    (2.33, 0.55, 0.7),
    (3.91, 0.45, 0.5),
    (5.27, 0.3, 0.35),
    (7.1, 0.22, 0.25),
    (9.6, 0.12, 0.16),
]
BELL = [(1.0, 1.0, 1.0), (2.76, 0.3, 0.5), (5.4, 0.12, 0.25)]


class Take:
    """One rendering of a sound. Every take draws its own small variations from its seed."""

    def __init__(self, name):
        self.rng = np.random.default_rng(zlib.crc32(name.encode()))
        self.samples = np.zeros(RATE * 2)

    def vary(self, value, spread):
        return value * (1 + self.rng.uniform(-spread, spread))

    def add(self, start, wave):
        first = round(start * RATE)
        self.samples[first : first + len(wave)] += wave

    def ring(self, start, base, length, volume, partials=DISC):
        for ratio, amplitude, share in partials:
            frequency = self.vary(base * ratio, 0.006)
            level = self.vary(volume * amplitude, 0.15)
            decay = self.vary(length * share, 0.08)
            t = np.arange(round(decay * RATE)) / RATE
            envelope = np.minimum(t / 0.0015, 1) * 10 ** (-3 * t / decay)
            # A real disc is never perfectly round, so each mode is a close pair that beats.
            split = self.rng.uniform(0.0015, 0.005)
            pair = sum(
                weight * np.sin(2 * np.pi * frequency * (1 + offset) * t)
                for weight, offset in ((0.6, -split / 2), (0.4, split / 2))
                if frequency * (1 + offset) < RATE / 2
            )
            self.add(start, level * envelope * pair)

    def hit(self, start, frequency, length, volume, q=1.0):
        count = round(length * RATE)
        noise = self.rng.uniform(-1, 1, count) * (1 - np.arange(count) / count) ** 3
        noise *= np.minimum(np.arange(count) / (0.0005 * RATE), 1)
        self.add(start, volume * bandpass(noise, self.vary(frequency, 0.05), q))

    def thump(self, start, frequency, length, volume):
        t = np.arange(round(length * RATE)) / RATE
        # The pitch sags as the blow spends itself, which reads as mass rather than as a note.
        phase = 2 * np.pi * frequency * (t + 0.35 * 0.02 * (1 - np.exp(-t / 0.02)))
        envelope = np.minimum(t / 0.003, 1) * 10 ** (-3 * t / length)
        self.add(start, volume * envelope * np.sin(phase))

    def finish(self):
        """Normalises, drops the inaudible tail and fades both ends so nothing clicks."""
        samples = self.samples * (PEAK / np.abs(self.samples).max())
        audible = np.nonzero(np.abs(samples) > PEAK * 10 ** (-48 / 20))[0]
        samples = samples[: audible[-1] + 1]
        fade_in = round(0.0007 * RATE)
        fade_out = min(round(0.03 * RATE), len(samples) // 4)
        samples[:fade_in] *= np.linspace(0, 1, fade_in)
        samples[-fade_out:] *= np.linspace(1, 0, fade_out) ** 2
        # The codec smears a sharp attack backwards, so give it a little silence to smear into.
        return np.concatenate([np.zeros(round(0.003 * RATE)), samples, np.zeros(round(0.002 * RATE))])


def bandpass(signal, frequency, q):
    """The constant peak gain band-pass biquad from the Audio EQ Cookbook."""
    w = 2 * np.pi * frequency / RATE
    alpha = np.sin(w) / (2 * q)
    b0 = alpha / (1 + alpha)
    a1 = -2 * np.cos(w) / (1 + alpha)
    a2 = (1 - alpha) / (1 + alpha)
    out = np.zeros(len(signal))
    x1 = x2 = y1 = y2 = 0.0
    for i, x in enumerate(signal):
        y = b0 * (x - x2) - a1 * y1 - a2 * y2
        out[i] = y
        x2, x1, y2, y1 = x1, x, y1, y
    return out


def plate(take, kg):
    heft = (kg / 25) ** 0.5
    base = 620 - 330 * heft
    gap = take.vary(0.055, 0.15)
    take.hit(0, 2600 - 1200 * heft, 0.05, 0.9)
    take.ring(0, base, 0.35 + 0.55 * heft, 0.13)
    take.hit(gap, 1900, 0.03, 0.35)
    take.ring(gap, base * 1.04, 0.25 + 0.3 * heft, 0.05)
    if kg >= 15:
        take.thump(0, take.vary(78, 0.06), 0.16, 0.3)


def plate_off(take):
    take.hit(0, 3400, 0.09, 0.28, 0.6)
    take.ring(take.vary(0.05, 0.2), 535, 0.3, 0.06)


def dumbbell(take):
    # Rubber heads swallow the ring, so the knock is mostly noise and weight.
    take.hit(0, 310, 0.09, 1.1, 0.8)
    take.thump(0, take.vary(105, 0.08), 0.11, 0.25)
    take.ring(0, 700, 0.09, 0.05)
    take.hit(take.vary(0.07, 0.2), 520, 0.05, 0.4)


def pin(take):
    take.hit(0, 4200, 0.018, 0.7, 2)
    take.ring(0, 2100, 0.09, 0.06)
    settle = take.vary(0.07, 0.15)
    take.hit(settle, 1500, 0.03, 0.6)
    take.ring(settle, 940, 0.16, 0.07)


def chain(take):
    for link in range(6):
        start = link * 0.035 + take.rng.uniform(0, 0.012)
        take.hit(start, take.rng.uniform(3600, 5400), 0.02, take.vary(0.3, 0.35), 3)
        take.ring(start, take.rng.uniform(2400, 3300), 0.06, 0.025)


def rack(take):
    take.hit(0, 1100, 0.06, 1)
    take.thump(0, 68, 0.2, 0.22)
    take.ring(0, 205, 0.9, 0.12)
    second = take.vary(0.09, 0.12)
    take.hit(second, 1300, 0.05, 0.7)
    take.ring(second, 222, 0.7, 0.08)


def rest_over(take):
    for index, frequency in enumerate((392, 523, 659)):
        take.ring(index * 0.09, frequency, 0.7, 0.09, BELL)


# name -> (number of takes, renderer)
SOUNDS = {
    "plate_heavy": (3, lambda take: plate(take, 22)),
    "plate_medium": (3, lambda take: plate(take, 10)),
    "plate_light": (3, lambda take: plate(take, 2.5)),
    "plate_off": (3, plate_off),
    "dumbbell": (3, dumbbell),
    "pin": (3, pin),
    "chain": (3, chain),
    "rack": (2, rack),
    "rest_over": (1, rest_over),
}


def ogg_crc(page):
    crc = 0
    for byte in page:
        crc ^= byte << 24
        for _ in range(8):
            crc = ((crc << 1) ^ (0x04C11DB7 if crc & 0x80000000 else 0)) & 0xFFFFFFFF
    return crc


def with_fixed_serial(data):
    """The encoder picks a random stream serial; pin it so a rebuild gives the same bytes."""
    pages = bytearray(data)
    start = 0
    while start < len(pages):
        segments = pages[start + 26]
        end = start + 27 + segments + sum(pages[start + 27 : start + 27 + segments])
        pages[start + 14 : start + 18] = struct.pack("<I", 1)
        pages[start + 22 : start + 26] = bytes(4)
        pages[start + 22 : start + 26] = struct.pack("<I", ogg_crc(pages[start:end]))
        start = end
    return bytes(pages)


def centroid(samples):
    power = np.abs(np.fft.rfft(samples)) ** 2
    return float((np.fft.rfftfreq(len(samples), 1 / RATE) * power).sum() / power.sum())


def encode(samples):
    """Encodes to Ogg Vorbis, turning the take down if the codec overshoots the peak."""
    gain = 1.0
    while True:
        buffer = io.BytesIO()
        soundfile.write(buffer, samples * gain, RATE, format="OGG", subtype="VORBIS")
        data = with_fixed_serial(buffer.getvalue())
        decoded = soundfile.read(io.BytesIO(data))[0]
        peak = np.abs(decoded).max()
        if peak <= PEAK * 1.03:
            return data, decoded
        gain *= PEAK / peak


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    total = 0
    centroids = {}
    print(f"{'file':<20}{'ms':>6}{'dBFS':>7}{'ends':>9}{'Hz':>7}{'bytes':>8}")
    for sound, (takes, render) in SOUNDS.items():
        for number in range(1, takes + 1):
            name = f"{sound}_{number}"
            take = Take(name)
            render(take)
            data, decoded = encode(take.finish())
            edge = round(0.001 * RATE)
            ends = max(np.abs(decoded[: edge // 8]).max(), np.abs(decoded[-edge:]).max())
            peak = np.abs(decoded).max()
            assert np.isfinite(decoded).all() and peak < 1, name
            assert ends < 0.02, f"{name} does not start and end in silence"
            (OUTPUT / f"{name}.ogg").write_bytes(data)
            total += len(data)
            centroids.setdefault(sound, []).append(centroid(decoded))
            print(
                f"{name:<20}{len(decoded) / RATE * 1000:>6.0f}{20 * np.log10(peak):>7.2f}"
                f"{ends:>9.4f}{centroids[sound][-1]:>7.0f}{len(data):>8}"
            )
    assert max(centroids["plate_heavy"]) < min(centroids["plate_light"])
    print(f"total {total} bytes")


if __name__ == "__main__":
    main()
