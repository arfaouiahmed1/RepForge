// A posable lifter. Parts are paths in one flat list, so the same list becomes an SVG and an Android
// vector. Lengths are in body units: a standing lifter is about 350 of them tall.

export const colors = {
  body: '#F6DFD0', shade: '#DDBBA6', hair: '#2B1A14', prime: '#F0512A', primehi: '#FFD5C6', second: '#FF9B7D',
  shorts: '#D3F75C', shortslow: '#AECF3E', shoe: '#FFFFFF', sole: '#F0512A', far: '#C39D88', ghost: '#3F7462',
  steel: '#5E9482', pad: '#062E21', plate: '#04231A', rim: '#D3F75C', shadow: '#44000000',
};

const rad = degrees => degrees * Math.PI / 180;
const r1 = v => Math.round(v * 10) / 10;
const f = v => r1(v).toString();
const unit = (dx, dy) => {
  const n = Math.hypot(dx, dy) || 1;
  return [dx / n, dy / n];
};

/** The point [length] away in the direction [angle]: 0 is down, 90 is forward, 180 is up. */
export const from = ([x, y], angle, length) => [x + Math.sin(rad(angle)) * length, y + Math.cos(rad(angle)) * length];
const mix = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t];

const spline = (p, prefix = 'M') => {
  let d = prefix ? `${prefix}${f(p[0][0])} ${f(p[0][1])}` : '';
  for (let i = 0; i < p.length - 1; i++) {
    const a = p[i - 1] || p[i], b = p[i], c = p[i + 1], e = p[i + 2] || c;
    d += 'C' + [b[0] + (c[0] - a[0]) / 6, b[1] + (c[1] - a[1]) / 6, c[0] - (e[0] - b[0]) / 6, c[1] - (e[1] - b[1]) / 6, c[0], c[1]]
      .map(f).join(' ');
  }
  return d;
};

// Semicircular two-cubic cap joining [p0] to [p1] along outgoing unit tangent [tx, ty].
const cap = (p0, p1, [tx, ty], round) => {
  const mx = (p0[0] + p1[0]) / 2, my = (p0[1] + p1[1]) / 2;
  const vx = p0[0] - mx, vy = p0[1] - my, w = Math.hypot(vx, vy);
  if (round <= 0 || w < 0.25) return `L${f(p1[0])} ${f(p1[1])}`;
  const d = w * round, k = 0.5523;
  const ax = mx + tx * d, ay = my + ty * d;
  return 'C' + [p0[0] + tx * d * k, p0[1] + ty * d * k, ax + vx * k, ay + vy * k, ax, ay].map(f).join(' ')
    + 'C' + [ax - vx * k, ay - vy * k, p1[0] + tx * d * k, p1[1] + ty * d * k, p1[0], p1[1]].map(f).join(' ');
};

/** A closed outline around [x, y, left, right] with smooth rounded caps; left is the front of a hanging limb. */
export const limb = (points, capStart = 1, capEnd = 1) => {
  const left = [], right = [];
  points.forEach(([x, y, l, r], i) => {
    const a = points[i - 1] || points[i], b = points[i + 1] || points[i];
    const [dx, dy] = unit(b[0] - a[0], b[1] - a[1]);
    left.push([x + dy * l, y - dx * l]);
    right.unshift([x - dy * r, y + dx * r]);
  });
  const n = points.length - 1;
  const tEnd = unit(points[n][0] - points[n - 1][0], points[n][1] - points[n - 1][1]);
  const tStart = unit(points[0][0] - points[1][0], points[0][1] - points[1][1]);
  return spline(left, 'M') + cap(left[n], right[0], tEnd, capEnd) + spline(right, '') + cap(right[n], left[0], tStart, capStart) + 'Z';
};

/** [profile] is [share of the way, left, right]. */
export const bone = (a, b, profile, capStart = 1, capEnd = 1) =>
  limb(profile.map(([t, l, r]) => [...mix(a, b, t), l, r]), capStart, capEnd);
export const line = points => spline(points, 'M');

/** Smooth closed polygon through [points] with Catmull-Rom wrapping around the loop. */
const closed = points => {
  const n = points.length;
  let d = `M${f(points[0][0])} ${f(points[0][1])}`;
  for (let i = 0; i < n; i++) {
    const a = points[(i - 1 + n) % n], b = points[i], c = points[(i + 1) % n], e = points[(i + 2) % n];
    d += 'C' + [b[0] + (c[0] - a[0]) / 6, b[1] + (c[1] - a[1]) / 6, c[0] - (e[0] - b[0]) / 6, c[1] - (e[1] - b[1]) / 6, c[0], c[1]]
      .map(f).join(' ');
  }
  return d + 'Z';
};

// Round the radius first so the two semicircular arcs share the exact chord 2R.
export const disc = ([x, y], r) => {
  const R = r1(r), D = r1(2 * R);
  return `M${f(x - R)} ${f(y)}a${R} ${R} 0 1 0 ${D} 0a${R} ${R} 0 1 0 ${-D} 0Z`;
};

export const oval = ([x, y], rx, ry) => {
  const RX = r1(rx), RY = r1(ry), DX = r1(2 * RX);
  return `M${f(x - RX)} ${f(y)}a${RX} ${RY} 0 1 0 ${DX} 0a${RX} ${RY} 0 1 0 ${-DX} 0Z`;
};

export const box = (x, y, w, h, r = 0) => {
  const X = r1(x), Y = r1(y), W = r1(w), H = r1(h), R = r1(Math.min(r, W / 2, H / 2));
  const hw = r1(W - 2 * R), vh = r1(H - 2 * R);
  if (R <= 0) return `M${X} ${Y}h${W}v${H}h${-W}Z`;
  return `M${r1(X + R)} ${Y}h${hw}a${R} ${R} 0 0 1 ${R} ${R}v${vh}a${R} ${R} 0 0 1 ${-R} ${R}h${-hw}a${R} ${R} 0 0 1 ${-R} ${-R}v${-vh}a${R} ${R} 0 0 1 ${R} ${-R}Z`;
};

export const bar = (a, b, w) => bone(a, b, [[0, w / 2, w / 2], [1, w / 2, w / 2]], 0.5, 0.5);

/** Moves, turns, optionally flips and scales a path of M, L, C and Z. */
export const place = (d, { at, pivot, turn = 0, scale = 1, flip = false }) => {
  const c = Math.cos(rad(turn)) * scale, s = Math.sin(rad(turn)) * scale;
  return d.replace(/(-?[\d.]+)[ ,]+(-?[\d.]+)/g, (_, x, y) => {
    const dx = (x - pivot[0]) * (flip ? -1 : 1), dy = y - pivot[1];
    return `${f(at[0] + dx * c - dy * s)} ${f(at[1] + dx * s + dy * c)}`;
  });
};

// The head of the bench press, lying on its back. Turned by 90 degrees it looks forward.
const HEAD = {
  pivot: [116, 179],
  skin: 'M118 168C113 167.5 110.5 164 110 160C110 155 107.5 151.5 104 151.6C101.6 151.7 100.8 153.6 99.6 154.4C99 151.8 96.8 151 95.6 152.8C94.8 150.4 92.6 150 91.4 151.6C91.2 150 90.4 148 88.6 146.2C86.6 145 84.6 147.2 82.4 149.8C80.6 151 79.4 149.6 77 149.4C66 150.4 59.4 160 60.4 171.6C61.6 183 72 189 85 188C96 187.6 104 189 114 190Z',
  hair: 'M76.6 149.4C65.6 150.6 58.6 160 59.6 172C60.8 183.4 71 189.4 86 188C89.4 184.4 87.4 180.6 84 178.6C80 176 80.6 170.6 82 166.6C78 164.4 75.6 156.6 76.6 149.4Z',
  jaw: 'M88.6 176C94 178.4 103 172.6 109.4 162.4C111 166 113 168 118 168L116 190L90 188Z',
  ear: 'M82.4 168.6C85.2 165.6 89.4 167.2 88.8 171.2C88.2 175.2 84.4 177 82.8 174.2Z',
  face: 'M84.6 155C86 156 86.4 157.6 86.2 159M95.6 153C95.2 154.6 95.4 155.6 95.8 156.6',
};

const SHOE = {
  pivot: [307, 250],
  upper: 'M299 247C305 250 311 249 315 246C319 254 330 257 338 262C342 265 342 270 338 270L300 270C296 266 296 254 299 247Z',
  sole: 'M297 264L340 264C341 267 340 270 337 270L300 270C298 270 297 267 297 264Z',
};

// Closed fist in side view: wrist at (0, -8), grip center at (0, 0), curled fingers on +x.
const FIST = {
  pivot: [0, 0],
  skin: 'M-5.8 -8C-7.6 -4.5 -8.2 1.5 -6.5 6C-5 8.8 -1 9.5 3.8 8.8C7.6 8.2 9.4 5 8.8 1.2C8.4 -1.4 7.8 -4.4 5.4 -7.8C2.4 -9 -3.2 -9 -5.8 -8Z',
  shade: 'M1.2 -4.8C4.4 -4.5 6.4 -2 6.2 1.2C6 4.4 3.4 6.2 -0.2 5.8C2.2 4.6 3.5 2.5 3.4 0C3.3 -2.2 2.4 -3.8 1.2 -4.8Z',
  crease: 'M1.2 -1.2C3.6 -1 5.4 -0.4 7.4 0.4M0.6 2.6C3 2.8 5 3.2 6.8 3.8',
};

// Joint-centered athletic profiles matching the proportions of figure_bench_press.xml.
const THIGH = [[0, 19.5, 20.5], [0.16, 22, 21], [0.42, 21.5, 18], [0.7, 17, 14.5], [0.9, 12.5, 12], [1, 11.5, 11.5]];
const SHIN = [[0, 11.5, 11.5], [0.14, 11, 14], [0.3, 10, 16.5], [0.5, 9, 14], [0.74, 7.5, 9], [0.92, 6.8, 7.2], [1, 6.8, 6.8]];
const UPPER = [[0, 17, 17], [0.16, 17.5, 17.5], [0.44, 15.5, 15.5], [0.74, 12.5, 12.5], [0.92, 11, 11], [1, 10.5, 10.5]];
const FORE = [[0, 10.5, 10.5], [0.2, 12.5, 11.5], [0.48, 10.5, 10], [0.78, 7.5, 7.5], [1, 6.4, 6.4]];
const TORSO = [[0, 17.5, 22.5], [0.16, 17.5, 19.5], [0.38, 17.5, 14.5], [0.58, 22.5, 17.5], [0.78, 29.5, 21.5], [0.92, 23, 19.5], [1, 14, 14.5]];
export const LENGTH = { torso: 108, thigh: 86, shin: 80, upper: 61, fore: 55 };

const scaleProfile = (profile, k, slim = 1) => profile.map(([t, l, r]) => [t, l * k * slim, r * k * slim]);

/** Curved stroke along a bone; [pts] is [[t, offset], ...] where positive offset is front/left. */
const boneStroke = (a, b, pts, k) => {
  const [dx, dy] = unit(b[0] - a[0], b[1] - a[1]);
  return line(pts.map(([t, off]) => {
    const p = mix(a, b, t);
    return [p[0] + dy * off * k, p[1] - dx * off * k];
  }));
};

/** Continuous athletic shorts wrapping waistband, glutes and upper thigh with no skin gap at the seat. */
const sideShorts = (hip, knee, spine, k) => {
  const wPt = spine(0.19);
  const uS = unit(spine(0.25)[0] - spine(0.13)[0], spine(0.25)[1] - spine(0.13)[1]);
  const nSF = [-uS[1], uS[0]], nSB = [uS[1], -uS[0]];
  const uT = unit(knee[0] - hip[0], knee[1] - hip[1]);
  const nTF = [uT[1], -uT[0]], nTB = [-uT[1], uT[0]];

  const wb = [wPt[0] + nSB[0] * 21.2 * k, wPt[1] + nSB[1] * 21.2 * k];
  const wf = [wPt[0] + nSF[0] * 19.5 * k, wPt[1] + nSF[1] * 19.5 * k];
  const hem = mix(hip, knee, 0.41), mid = mix(hip, knee, 0.2);
  const hf = [hem[0] + nTF[0] * 22.8 * k, hem[1] + nTF[1] * 22.8 * k];
  const hb = [hem[0] + nTB[0] * 20.5 * k, hem[1] + nTB[1] * 20.5 * k];
  const mf = [mid[0] + nTF[0] * 23.5 * k, mid[1] + nTF[1] * 23.5 * k];

  // Glute contour follows the outer bisector of spine-back and thigh-back so deep squats stay covered.
  const g1Dir = unit(nSB[0] * 0.72 + nTB[0] * 0.28, nSB[1] * 0.72 + nTB[1] * 0.28);
  const gmDir = unit(nSB[0] + nTB[0], nSB[1] + nTB[1]);
  const g2Dir = unit(nSB[0] * 0.28 + nTB[0] * 0.72, nSB[1] * 0.28 + nTB[1] * 0.72);
  const g1 = [hip[0] + uS[0] * 6 * k + g1Dir[0] * 24.5 * k, hip[1] + uS[1] * 6 * k + g1Dir[1] * 24.5 * k];
  const gm = [hip[0] + gmDir[0] * 26 * k, hip[1] + gmDir[1] * 26 * k];
  const g2 = [hip[0] + uT[0] * 10 * k + g2Dir[0] * 24 * k, hip[1] + uT[1] * 10 * k + g2Dir[1] * 24 * k];
  const hemMid = [hem[0] + uT[0] * 2.2 * k + nTF[0] * 1 * k, hem[1] + uT[1] * 2.2 * k + nTF[1] * 1 * k];

  // When the hip bends deeply, the front waist tucks behind the thigh; keep the crease clean instead of crossing.
  const wfAlongThigh = (wf[0] - hip[0]) * uT[0] + (wf[1] - hip[1]) * uT[1];
  const wfAboveThigh = (wf[0] - hip[0]) * nTF[0] + (wf[1] - hip[1]) * nTF[1];
  const frontPts = wfAlongThigh > 12 * k && wfAboveThigh < 22 * k
    ? [[(hf[0] + wb[0]) * 0.45 + nTF[0] * 6 * k + uS[0] * 3 * k, (hf[1] + wb[1]) * 0.45 + nTF[1] * 6 * k + uS[1] * 3 * k]]
    : [mf, wf];

  const shape = closed([wb, g1, gm, g2, hb, hemMid, hf, ...frontPts]);

  // Curved underside/glute shade band clipped inside the shorts.
  const shade = closed([
    [wb[0] + nSB[0] * 3 * k, wb[1] + nSB[1] * 3 * k],
    [g1[0] + g1Dir[0] * 3 * k, g1[1] + g1Dir[1] * 3 * k],
    [gm[0] + gmDir[0] * 3 * k, gm[1] + gmDir[1] * 3 * k],
    [g2[0] + g2Dir[0] * 3 * k, g2[1] + g2Dir[1] * 3 * k],
    [hb[0] + nTB[0] * 3 * k, hb[1] + nTB[1] * 3 * k],
    [hb[0] - nTB[0] * 7.5 * k, hb[1] - nTB[1] * 7.5 * k],
    [g2[0] - g2Dir[0] * 9.5 * k, g2[1] - g2Dir[1] * 9.5 * k],
    [gm[0] - gmDir[0] * 10.5 * k, gm[1] - gmDir[1] * 10.5 * k],
    [g1[0] - g1Dir[0] * 8.5 * k, g1[1] - g1Dir[1] * 8.5 * k],
    [wb[0] - nSB[0] * 6 * k, wb[1] - nSB[1] * 6 * k],
  ]);
  return { shape, shade };
};

/**
 * A lifter seen from the side, facing right. Angles as in [from]; [bend] arches the back. The result has
 * the joints, so equipment can meet the hands, and one list of parts per layer.
 */
export function side({
  hip, lean = 0, bend = 0, head = 0, thigh, shin, upper, fore, foot = 0, grip = {}, k = 1, muscles = {}, far = {}, ghost,
}) {
  const L = Object.fromEntries(Object.entries(LENGTH).map(([name, v]) => [name, v * k]));
  const sized = (profile, slim = 1) => scaleProfile(profile, k, slim);
  const shoulder = from(hip, 180 - lean, L.torso);
  const knee = from(hip, thigh, L.thigh), ankle = from(knee, shin, L.shin);
  const elbow = from(shoulder, upper, L.upper), hand = from(elbow, fore, L.fore + 6 * k);
  const parts = [];
  const add = (d, fill, more) => parts.push({ d, fill, ...more });
  const paint = name => ghost ?? colors[name];

  const spine = t => {
    const p = mix(hip, shoulder, t), off = Math.sin(Math.PI * Math.min(1, Math.max(0, t))) * bend * k;
    return from(p, 270 - lean, off);
  };
  const spineStroke = pts => line(pts.map(([t, frontOff]) => {
    const p = spine(t), u = unit(spine(Math.min(1, t + 0.05))[0] - spine(Math.max(0, t - 0.05))[0], spine(Math.min(1, t + 0.05))[1] - spine(Math.max(0, t - 0.05))[1]);
    return [p[0] - u[1] * frontOff * k, p[1] + u[0] * frontOff * k];
  }));

  const torso = limb(sized(TORSO).map(([t, l, r]) => [...spine(t), r, l]), 0.9, 0.8);
  const leg = (h, kn, an, tone, slim = 1, footTurn = foot) => {
    add(bone(kn, an, sized(SHIN, slim)), tone.body);
    add(place(SHOE.upper, { at: an, pivot: SHOE.pivot, turn: footTurn, scale: k * slim }), tone.shoe);
    if (tone.sole) add(place(SHOE.sole, { at: an, pivot: SHOE.pivot, turn: footTurn, scale: k * slim }), tone.sole);
    add(bone(h, kn, sized(THIGH, slim)), tone.body);
  };
  const drawFist = (at, angle, tone, flip = false, slim = 1) => {
    const set = { at, pivot: FIST.pivot, turn: -angle, scale: k * slim, flip };
    add(place(FIST.skin, set), tone);
    if (!ghost && tone === colors.body) {
      add(place(FIST.shade, set), colors.shade);
      add(place(FIST.crease, set), null, { stroke: colors.shade, width: 1.4 * k });
    }
  };
  const muscle = (a, b, profile, shape, fill, hi) => {
    const clip = bone(a, b, sized(profile));
    add(bone(a, b, sized(shape), 0, 0), fill, { clip });
    if (hi) add(boneStroke(a, b, hi, k), colors.primehi, { clip, stroke: colors.primehi, fill: null, width: 2.8 * k, alpha: 0.55 });
  };
  const tone = name => (muscles[name] === 1 ? colors.prime : colors.second);

  // Far limbs: recessed in depth and stance angle so they read as the second leg and arm, not a shadow copy.
  const flat = ghost ?? colors.far;
  const farLegOff = far.legOff ?? (ghost ? [4 * k, -2 * k] : [11 * k, -4 * k]);
  const farArmOff = far.armOff ?? (ghost ? [5 * k, -2 * k] : [10 * k, -4 * k]);
  const farHip = [hip[0] + farLegOff[0], hip[1] + farLegOff[1]];
  const farThigh = far.thigh ?? thigh + (ghost ? 0 : 4);
  const farShin = far.shin ?? shin + (ghost ? 0 : -2);
  const farKnee = from(farHip, farThigh, L.thigh * 0.98);
  const farAnkle = from(farKnee, farShin, L.shin * 0.98);
  const farShoulder = [shoulder[0] + farArmOff[0], shoulder[1] + farArmOff[1]];
  const farUpper = far.upper ?? upper + (ghost ? 0 : 4);
  const farFore = far.fore ?? fore + (ghost ? 0 : 2);
  const farElbow = from(farShoulder, farUpper, L.upper * 0.98);
  const farHand = from(farElbow, farFore, (L.fore + 6 * k) * 0.98);

  if (!ghost || far.showLeg) {
    leg(farHip, farKnee, farAnkle, { body: flat, shoe: flat }, 0.93, far.foot ?? foot);
    if (!ghost && !far.hideShorts) {
      add(bone(farHip, farKnee, sized([[0, 19.5, 19.5], [0.22, 22, 20], [0.42, 21.5, 19]], 0.94), 0.7, 0.2), colors.shortslow);
    }
  }
  if (!ghost || far.showArm) {
    add(bone(farShoulder, farElbow, sized(UPPER, 0.93)), flat);
    add(bone(farElbow, farHand, sized(FORE, 0.93)), flat);
    drawFist(farHand, farFore, flat, far.flip ?? grip.flip, 0.93);
  }
  const behind = parts.splice(0);

  // Head and seamless athletic neck bridge into upper traps.
  const headAt = from(from(shoulder, 180 - lean, 5 * k), 90 - lean, 3 * k);
  const neckBase = spine(0.84);
  add(bone(neckBase, headAt, sized([[0, 12.5, 13.5], [0.55, 10.5, 11.5], [1, 9, 9.5]]), 0.7, 0.6), paint('body'));
  const set = { at: headAt, pivot: HEAD.pivot, turn: 90 + head, scale: k * 0.95 };
  add(place(HEAD.skin, set), paint('body'));
  add(place(HEAD.hair, set), ghost ?? colors.hair);
  if (!ghost) {
    add(place(HEAD.jaw, set), colors.shade);
    add(place(HEAD.ear, set), colors.shade);
    add(place(HEAD.face, set), null, { stroke: colors.hair, width: k });
  }

  // Near leg, tapered calf shade and leg muscles.
  leg(hip, knee, ankle, { body: paint('body'), shoe: paint('shoe'), sole: ghost ? null : colors.sole });
  if (!ghost) {
    // Tapered crescent shadow on the calf, matching figure_bench_press.xml.
    muscle(knee, ankle, SHIN, [[0.1, -9, 9], [0.28, -7, 17], [0.52, -6, 14.5], [0.78, -7, 7]], colors.shade);
    if (muscles.quads) {
      muscle(hip, knee, THIGH,
        [[0.22, 16, -16], [0.42, 24, 2], [0.64, 21, 1], [0.84, 16, -6], [0.95, 11, -11]],
        tone('quads'),
        muscles.quads === 1 ? [[0.44, 14], [0.62, 13.5], [0.8, 10]] : null);
    } else {
      add(boneStroke(hip, knee, [[0.76, 13.5], [0.88, 11.5], [0.96, 8]], k), null, { stroke: colors.shade, width: 2.2 * k });
    }
    if (muscles.hams) {
      muscle(hip, knee, THIGH,
        [[0.2, -16, 16], [0.4, -2, 22], [0.64, -1, 19], [0.84, -6, 14], [0.95, -10, 10]],
        tone('hams'),
        muscles.hams === 1 ? [[0.42, -11.5], [0.62, -10.5], [0.8, -8]] : null);
    }
    if (muscles.calves) {
      muscle(knee, ankle, SHIN,
        [[0.08, -9, 9], [0.28, 1, 18.5], [0.48, -1, 16.5], [0.68, -7.5, 10.5], [0.82, -8, 8]],
        tone('calves'),
        muscles.calves === 1 ? [[0.24, -11], [0.4, -10.5], [0.56, -8]] : null);
    }
  }

  // Torso, back/underside volume shade and tapered torso muscles.
  add(torso, paint('body'));
  if (!ghost) {
    const clip = torso;
    const on = (points, fill, more) => add(limb(points.map(([t, l, r]) => [...spine(t), r * k, l * k]), 0, 0), fill, { clip, ...more });
    on([[-0.06, -9, 28], [0.22, -6, 25], [0.52, -8, 24], [0.8, -10, 26], [1.04, -10, 20]], colors.shade);
    if (muscles.back && muscles.lowerBack) {
      on([[0.04, -16, 16], [0.2, -4, 24], [0.46, -2, 23], [0.72, 1, 26], [0.92, -10, 22], [0.99, -15, 15]], tone('back'));
      if (muscles.back === 1) add(spineStroke([[0.22, -12], [0.48, -10.5], [0.74, -13]]), null, { clip, stroke: colors.primehi, width: 2.8 * k, alpha: 0.55 });
    } else {
      if (muscles.back) {
        on([[0.32, -14, 14], [0.5, -2, 22], [0.74, 1, 25], [0.92, -9, 22], [0.99, -15, 15]], tone('back'));
        if (muscles.back === 1) add(spineStroke([[0.46, -11], [0.66, -12.5], [0.84, -13]]), null, { clip, stroke: colors.primehi, width: 2.8 * k, alpha: 0.55 });
      }
      if (muscles.lowerBack) {
        on([[0.04, -15, 15], [0.18, -4, 24], [0.34, -5, 22], [0.52, -13, 13]], tone('lowerBack'));
      }
    }
    if (muscles.upperChest) {
      on([[0.64, 22, -22], [0.76, 32, -2], [0.88, 30, 1], [0.98, 18, -12], [1.02, 14, -14]], tone('upperChest'));
      if (muscles.upperChest === 1) add(spineStroke([[0.74, 22], [0.84, 21.5], [0.93, 16]]), null, { clip, stroke: colors.primehi, width: 2.8 * k, alpha: 0.55 });
    } else if (muscles.chest) {
      on([[0.56, 20, -20], [0.7, 32, -2], [0.86, 31, 2], [0.98, 18, -12], [1.02, 14, -14]], tone('chest'));
      if (muscles.chest === 1) add(spineStroke([[0.66, 21], [0.78, 22.5], [0.9, 17]]), null, { clip, stroke: colors.primehi, width: 2.8 * k, alpha: 0.55 });
    }
    if (muscles.abs) on([[0.12, 16, -16], [0.32, 21, -7], [0.5, 22, -8], [0.6, 17, -17]], tone('abs'));
    // Subtle rib/oblique ticks matching figure_bench_press.xml.
    if (!muscles.abs) {
      add(spineStroke([[0.44, 10], [0.47, 5]]), null, { clip, stroke: colors.shade, width: 2 * k });
      add(spineStroke([[0.53, 11], [0.56, 6]]), null, { clip, stroke: colors.shade, width: 2 * k });
    }
  }

  // Shorts: single continuous form-fitting shape; omitted on ghost so the start silhouette stays sleek.
  if (!ghost) {
    const sh = sideShorts(hip, knee, spine, k);
    add(sh.shape, colors.shorts);
    add(sh.shade, colors.shortslow, { clip: sh.shape });
  }
  const body = parts.splice(0);

  // Near arm and closed fist.
  add(bone(elbow, hand, sized(FORE)), paint('body'));
  if (!ghost) {
    if (muscles.forearms) {
      muscle(elbow, hand, FORE,
        [[0.02, 9, -9], [0.18, 13.5, 7], [0.4, 11, 5], [0.68, 7, -4], [0.8, 5, -5]],
        tone('forearms'),
        muscles.forearms === 1 ? [[0.18, 7.5], [0.38, 6.5], [0.56, 4.5]] : null);
    } else {
      muscle(elbow, hand, FORE, [[0.04, -9, 9], [0.28, -3, 13], [0.62, -4, 9.5], [0.88, -6, 6]], colors.shade);
    }
  }
  add(bone(shoulder, elbow, sized(UPPER)), paint('body'));
  if (!ghost) {
    if (muscles.biceps) {
      muscle(shoulder, elbow, UPPER,
        [[0.22, 11, -11], [0.44, 19, 1], [0.66, 17, -1], [0.88, 10, -10]],
        tone('biceps'),
        muscles.biceps === 1 ? [[0.4, 11.5], [0.56, 11], [0.72, 8.5]] : null);
    }
    if (muscles.triceps) {
      muscle(shoulder, elbow, UPPER,
        [[0.2, -11, 11], [0.42, 0, 19], [0.66, -1, 17], [0.88, -9, 9]],
        tone('triceps'),
        muscles.triceps === 1 ? [[0.38, -11.5], [0.54, -11], [0.72, -8.5]] : null);
    }
    if (muscles.shoulders) {
      muscle(shoulder, elbow, UPPER,
        [[-0.24, 14, 14], [0, 20, 20], [0.18, 19, 18], [0.34, 10, 9], [0.46, 0, 0]],
        tone('shoulders'),
        muscles.shoulders === 1 ? [[-0.02, 10], [0.12, 11], [0.26, 8]] : null);
    }
  }
  drawFist(hand, fore, paint('body'), grip.flip, 1);
  const arm = parts.splice(0);
  return { behind, body, arm, joints: { hip, shoulder, elbow, hand, farHand, knee, ankle }, all: [...behind, ...body, ...arm] };
}

/** The two angles that bring a hand at the end of [a] and [b] to a point; [way] picks the side the elbow goes. */
export const reach = (start, target, a, b, way = 1) => {
  const dx = target[0] - start[0], dy = target[1] - start[1];
  const far = Math.min(a + b - 0.01, Math.hypot(dx, dy)), aim = Math.atan2(dx, dy);
  const open = Math.acos((a * a + far * far - b * b) / (2 * a * far)) * way;
  const elbow = [start[0] + Math.sin(aim + open) * a, start[1] + Math.cos(aim + open) * a];
  return [(aim + open) * 180 / Math.PI, Math.atan2(target[0] - elbow[0], target[1] - elbow[1]) * 180 / Math.PI];
};

const BACK_THIGH = [[0, 16.5, 16.5], [0.18, 18.5, 18.5], [0.46, 17, 17], [0.76, 13, 13], [1, 11, 11]];
const BACK_SHIN = [[0, 11, 11], [0.16, 12.5, 12.5], [0.32, 14.5, 14.5], [0.54, 11.5, 11.5], [0.8, 7.2, 7.2], [1, 6.4, 6.4]];

/** Mirrors half an outline, given from top down as [across, down], into one smooth closed silhouette. */
const mirrored = (at, half, k) => {
  const pts = half.map(([x, y]) => [at[0] + x * k, at[1] + y * k]);
  const rev = half.slice(1, -1).reverse().map(([x, y]) => [at[0] - x * k, at[1] + y * k]);
  return closed([...pts, ...rev]);
};

// Back-view closed fist gripping a bar/handle, centered at (0, 0).
const BACK_FIST = {
  pivot: [0, 0],
  skin: 'M-7 -6.8C-8.5 -3.5 -8.5 3.5 -7 6.8C-4 8.2 4 8.2 7 6.8C8.5 3.5 8.5 -3.5 7 -6.8C4 -8.2 -4 -8.2 -7 -6.8Z',
  knuckles: 'M-3.5 -5.2L-3.5 4.8M0 -5.6L0 5M3.5 -5.2L3.5 4.8',
};

/**
 * A lifter seen from behind. [neck] is where the neck meets the shoulders. [arms] and [legs] hold a left and a
 * right pair of angles, measured outwards from straight down.
 */
export function back({ neck, arms, legs, k = 1, muscles = {}, hanging = false, ghost }) {
  const L = Object.fromEntries(Object.entries(LENGTH).map(([name, v]) => [name, v * k]));
  const sized = profile => scaleProfile(profile, k);
  const parts = [], paint = name => ghost ?? colors[name];
  const add = (d, fill, more) => parts.push({ d, fill, ...more });
  const tone = name => (muscles[name] === 1 ? colors.prime : colors.second);
  const at = (x, y) => [neck[0] + x * k, neck[1] + y * k];
  const joints = {};

  // Broad-shouldered V-taper torso matching the side-view athletic build.
  const torso = mirrored(neck, [
    [0, -14], [10.5, -12], [12.5, -2], [22, 4], [35, 11], [41, 22], [38, 42], [32, 66], [26, 88], [29, 106], [30.5, 118], [16, 126], [0, 127],
  ], k);

  [-1, 1].forEach((way, i) => {
    const hip = at(way * 15, 114), [thigh, shin, share = 1] = legs[i];
    const knee = from(hip, way * thigh, L.thigh), ankle = from(knee, way * shin, L.shin * share);
    // Clean heel-view sneaker (hanging shows the tilted sole from behind).
    const shoePts = hanging
      ? [[0, -2], [7, 0], [8.5, 9], [7.5, 18], [0, 20]]
      : [[0, -3], [7.2, 0], [8.8, 9], [9.2, 16], [0, 17]];
    add(mirrored(ankle, shoePts, k), paint('shoe'));
    if (!ghost) {
      add(box(ankle[0] - (hanging ? 8.2 : 9.4) * k, ankle[1] + (hanging ? 13 : 13.5) * k, (hanging ? 16.4 : 18.8) * k, (hanging ? 7 : 4.2) * k, 2.2 * k), colors.sole);
    }
    add(bone(knee, ankle, sized(BACK_SHIN)), paint('body'));
    if (!ghost) {
      // Tapered calf muscle shadow (gastrocnemius diamond).
      add(bone(knee, ankle, sized([[0.12, 0, 0], [0.3, 4.5, 4.5], [0.5, 3, 3], [0.68, 0, 0]]), 0, 0), colors.shade);
    }
    add(bone(hip, knee, sized(BACK_THIGH)), paint('body'));
    joints[way < 0 ? 'left' : 'right'] = { ankle, hip, knee };
  });

  add(torso, paint('body'));
  if (!ghost) {
    const clip = torso;
    const pair = (points, fill, more) => [-1, 1].forEach(way => add(closed(points.map(([x, y]) => at(way * x, y))), fill, { clip, ...more }));
    if (muscles.back) {
      // Sweeping organic lats tapering smoothly into waist and underarms.
      pair([[6, 52], [18, 34], [34, 24], [43, 32], [38, 60], [25, 82], [11, 94], [5, 76]], tone('back'));
      if (muscles.back === 1) {
        [-1, 1].forEach(way => add(line([[33, 36], [29, 54], [20, 72]].map(([x, y]) => at(way * x, y))), null, { clip, stroke: colors.primehi, width: 2.8 * k, alpha: 0.55 }));
      }
    }
    if (muscles.traps) {
      // Smooth upper-back / traps diamond with curved edges.
      add(mirrored(neck, [[0, -10], [11, -2], [26, 8], [32, 16], [19, 30], [9, 46], [0, 58]], k), tone('traps'), { clip });
    } else {
      add(mirrored(neck, [[0, -6], [11, 4], [21, 16], [13, 30], [5, 34], [0, 26]], k), colors.shade, { clip });
    }
    add(line([at(0, 14), at(0, 56), at(0, 92)]), null, { stroke: colors.shade, width: 2 * k });
  }

  // Cohesive athletic shorts (sleek waist, glutes and two contoured mid-thigh cuffs); omitted on ghost.
  if (!ghost) {
    const legCuffs = [-1, 1].map((way, i) => {
      const { hip, knee } = joints[way < 0 ? 'left' : 'right'];
      return bone(hip, knee, sized([[0, 18.2, 18.2], [0.22, 19.5, 19.5], [0.42, 18.2, 18.2]]), 0.7, 0.25);
    });
    const pelvis = mirrored(neck, [[0, 96], [26.8, 97], [29.8, 106], [31.5, 118], [28, 128], [13, 130], [0, 126]], k);
    legCuffs.forEach(d => add(d, colors.shorts));
    add(pelvis, colors.shorts);
    // Subtle under-glute shade curve and cuff depth, no flat wedge.
    add(mirrored(neck, [[0, 121], [14, 125], [27, 122], [30, 128], [14, 131], [0, 127]], k), colors.shortslow, { clip: pelvis });
    [-1, 1].forEach((way, i) => {
      const { hip, knee } = joints[way < 0 ? 'left' : 'right'];
      add(bone(hip, knee, sized([[0.28, -16, 20], [0.36, -12, 20], [0.44, -16, 20]]), 0, 0), colors.shortslow, { clip: legCuffs[i] });
    });
  }

  // Head from behind: sculpted cranium, tucked oval ears, tapered short athletic hairline.
  [-1, 1].forEach(way => add(oval(at(way * 16.5, -35), 3.4 * k, 5.2 * k), ghost ?? colors.shade));
  add(mirrored(neck, [[0, -58], [11.5, -55], [17, -44], [16.5, -31], [13.5, -20], [10.5, -11], [12.5, 2], [0, 6]], k), paint('body'));
  add(mirrored(neck, [[0, -59.5], [12.5, -56], [17.8, -44], [17, -31], [13.5, -22], [7, -18], [0, -17]], k), ghost ?? colors.hair);

  // Arms from behind.
  [-1, 1].forEach((way, i) => {
    const shoulder = at(way * 35, 21), [upper, fore] = arms[i];
    const elbow = from(shoulder, way * upper, L.upper), hand = from(elbow, way * fore, L.fore + 6 * k);
    const part = (a, b, profile, shape, fill, hi) => {
      const clip = bone(a, b, sized(profile));
      add(bone(a, b, sized(shape), 0, 0), fill, { clip });
      if (hi) add(boneStroke(a, b, hi, k), null, { clip, stroke: colors.primehi, width: 2.8 * k, alpha: 0.55 });
    };
    add(bone(elbow, hand, sized(FORE)), paint('body'));
    add(bone(shoulder, elbow, sized(UPPER)), paint('body'));
    if (!ghost) {
      const lit = muscles.shoulders === 1 && way < 0 && muscles.oneArm ? null : muscles.shoulders;
      if (muscles.biceps) {
        // Inner-edge bicep peek visible from behind when arms are pulled down.
        const shape = way > 0
          ? [[0.24, -12, 12], [0.46, -2, 18], [0.7, -4, 16], [0.88, -10, 10]]
          : [[0.24, 12, -12], [0.46, 18, -2], [0.7, 16, -4], [0.88, 10, -10]];
        part(shoulder, elbow, UPPER, shape, tone('biceps'));
      }
      if (muscles.forearms) part(elbow, hand, FORE, [[0.06, 8, 8], [0.28, 12, 12], [0.64, 3, 3]], tone('forearms'));
      if (lit) {
        part(shoulder, elbow, UPPER,
          [[-0.24, 15, 15], [0, 20, 20], [0.18, 19, 19], [0.36, 9, 9], [0.48, 0, 0]],
          tone('shoulders'),
          muscles.shoulders === 1 ? (way > 0 ? [[-0.02, 9], [0.14, 11], [0.28, 7.5]] : [[-0.02, -9], [0.14, -11], [0.28, -7.5]]) : null);
      }
    }
    const fSet = { at: hand, pivot: BACK_FIST.pivot, turn: -way * fore, scale: k };
    add(place(BACK_FIST.skin, fSet), paint('body'));
    if (!ghost) add(place(BACK_FIST.knuckles, fSet), null, { stroke: colors.shade, width: 1.4 * k });
    joints[way < 0 ? 'left' : 'right'].hand = hand;
    joints[way < 0 ? 'left' : 'right'].shoulder = shoulder;
    joints[way < 0 ? 'left' : 'right'].elbow = elbow;
  });
  return { all: parts, joints };
}
