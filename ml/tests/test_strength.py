import pytest

from repforge_ml.strength import brzycki, epley


def test_single_rep_is_the_load():
    assert epley(100, 1) == 100
    assert brzycki(100, 1) == 100


def test_known_values():
    assert epley(100, 10) == pytest.approx(133.33, abs=0.01)
    assert brzycki(100, 10) == pytest.approx(133.33, abs=0.01)
    assert epley(80, 5) == pytest.approx(93.33, abs=0.01)


def test_more_reps_at_same_load_means_stronger():
    assert epley(100, 8) > epley(100, 5)
    assert brzycki(100, 8) > brzycki(100, 5)


@pytest.mark.parametrize(("load", "reps"), [(0, 5), (-20, 5), (100, 0)])
def test_rejects_impossible_sets(load, reps):
    with pytest.raises(ValueError):
        epley(load, reps)
    with pytest.raises(ValueError):
        brzycki(load, reps)


def test_brzycki_undefined_past_36_reps():
    with pytest.raises(ValueError):
        brzycki(40, 37)
