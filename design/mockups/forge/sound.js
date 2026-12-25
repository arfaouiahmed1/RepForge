// Metal sounds built from inharmonic partials, the way a struck disc rings. Stand-ins for the
// recorded samples the app will ship; heavier plates ring lower and longer.
const Sound = (() => {
  let ctx, bus;
  const start = () => {
    if (!ctx) {
      ctx = new (window.AudioContext || window.webkitAudioContext)();
      bus = ctx.createDynamicsCompressor(); bus.connect(ctx.destination);
    }
    if (ctx.state === 'suspended') ctx.resume();
    return ctx.currentTime + .005;
  };
  const ring = (t, base, len, vol, partials) => partials.forEach(([ratio, amp, decay]) => {
    const o = ctx.createOscillator(), g = ctx.createGain();
    o.frequency.value = base * ratio * (1 + (Math.random() - .5) * .012);
    g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(vol * amp, t + .0015);
    g.gain.exponentialRampToValueAtTime(.0001, t + len * decay);
    o.connect(g).connect(bus); o.start(t); o.stop(t + len * decay + .02);
  });
  const hit = (t, freq, len, vol, q = 1) => {
    const n = ctx.sampleRate * len | 0, b = ctx.createBuffer(1, n, ctx.sampleRate), d = b.getChannelData(0);
    for (let i = 0; i < n; i++) d[i] = (Math.random() * 2 - 1) * (1 - i / n) ** 3;
    const s = ctx.createBufferSource(), f = ctx.createBiquadFilter(), g = ctx.createGain();
    s.buffer = b; f.type = 'bandpass'; f.frequency.value = freq; f.Q.value = q; g.gain.value = vol;
    s.connect(f).connect(g).connect(bus); s.start(t);
  };
  const DISC = [[1, 1, 1], [1.73, .7, .8], [2.33, .55, .7], [3.91, .45, .5], [5.27, .3, .35], [7.1, .22, .25], [9.6, .12, .16]];
  return {
    plate(kg) { const t = start(), h = Math.sqrt(kg / 25), f = 620 - 330 * h; hit(t, 2600 - 1200 * h, .05, .9); ring(t, f, .35 + .55 * h, .13, DISC); hit(t + .055, 1900, .03, .35); ring(t + .055, f * 1.04, .25 + .3 * h, .05, DISC); },
    off(kg) { const t = start(), h = Math.sqrt(kg / 25); hit(t, 3400, .09, .28, .6); ring(t + .05, 700 - 330 * h, .3, .06, DISC); },
    dumbbell(kg) { const t = start(), h = Math.min(1, kg / 50); hit(t, 420 - 180 * h, .09, 1.1, .8); ring(t, 880 - 300 * h, .16, .07, DISC); hit(t + .07, 520, .05, .4); },
    pin() { const t = start(); hit(t, 4200, .018, .7, 2); ring(t, 2100, .09, .06, DISC); hit(t + .07, 1500, .03, .6); ring(t + .07, 940, .16, .07, DISC); },
    chain() { const t = start(); for (let i = 0; i < 6; i++) { hit(t + i * .035, 3600 + Math.random() * 1800, .02, .3, 3); ring(t + i * .035, 2400 + Math.random() * 900, .06, .025, DISC); } },
    rack() { const t = start(); hit(t, 1100, .06, 1); ring(t, 205, 1.1, .12, DISC); hit(t + .09, 1300, .05, .7); ring(t + .09, 222, .9, .08, DISC); },
    done() { const t = start(); [392, 523, 659].forEach((f, i) => ring(t + i * .09, f, .7, .09, [[1, 1, 1], [2.76, .3, .5], [5.4, .12, .25]])); },
  };
})();
