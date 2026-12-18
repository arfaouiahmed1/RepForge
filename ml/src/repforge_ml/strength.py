"""Estimated one-rep max from a submaximal set.

These formulas are the baseline any learned progression model has to beat. Both lose accuracy
above roughly ten reps, so callers should not trust estimates from long sets.
"""

import math

MAX_RELIABLE_REPS = 10


def epley(load: float, reps: int) -> float:
    """Epley (1985): load * (1 + reps / 30). A single rep returns the load itself."""
    _validate(load, reps)
    return float(load) if reps == 1 else load * (1 + reps / 30)


def brzycki(load: float, reps: int) -> float:
    """Brzycki (1993): load * 36 / (37 - reps). Undefined from 37 reps on."""
    _validate(load, reps)
    if reps >= 37:
        raise ValueError("Brzycki is undefined for 37 or more reps")
    return load * 36 / (37 - reps)


def _validate(load: float, reps: int) -> None:
    if isinstance(reps, bool) or not isinstance(reps, int):
        raise ValueError(f"reps must be a whole number, got {reps!r}")
    if not math.isfinite(load) or load <= 0:
        raise ValueError(f"load must be a positive finite number, got {load}")
    if reps < 1:
        raise ValueError(f"reps must be at least 1, got {reps}")
