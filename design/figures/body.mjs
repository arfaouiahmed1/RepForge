// A posable lifter. Parts are paths in one flat list, so the same list becomes an SVG and an Android
// vector. Lengths are in body units: a standing lifter is about 350 of them tall.

export const colors = {
  body: '#F6DFD0', shade: '#DDBBA6', hair: '#2B1A14', prime: '#F0512A', primehi: '#FFD5C6', second: '#FF9B7D',
  shorts: '#D3F75C', shortslow: '#AECF3E', shoe: '#FFFFFF', sole: '#F0512A', far: '#C39D88', ghost: '#3F7462',
  steel: '#5E9482', pad: '#062E21', plate: '#04231A', rim: '#D3F75C', shadow: '#44000000',
};

const rad = degrees => degrees * Math.PI / 180;
const f = v => (Math.round(v * 10) / 10).toString();

/** The point [length] away in the direction [angle]: 0 is down, 90 is forward, 180 is up. */
export const from = ([x, y], angle, length) => [x + Math.sin(rad(angle)) * length, y + Math.cos(rad(angle)) * length];
const mix = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t];

const spline = (p, first) => {
  let d = `${first ? 'M' : 'L'}${f(p[0][0])} ${f(p[0][1])}`;
  for (let i = 0; i < p.length - 1; i++) {
    const a = p[i - 1] || p[i], b = p[i], c = p[i + 1], e = p[i + 2] || c;
    d += 'C' + [b[0] + (c[0] - a[0]) / 6, b[1] + (c[1] - a[1]) / 6, c[0] - (e[0] - b[0]) / 6, c[1] - (e[1] - b[1]) / 6, c[0], c[1]]
      .map(f).join(' ');
  }
  return d;
};

/** A closed outline around the points [x, y, left, right]; left is the front of a limb that hangs down. */
export const limb = points => {
  const left = [], right = [];
  points.forEach(([x, y, l, r], i) => {
    const a = points[i - 1] || points[i], b = points[i + 1] || points[i];
    const dx = b[0] - a[0], dy = b[1] - a[1], n = Math.hypot(dx, dy) || 1;
    left.push([x + dy / n * l, y - dx / n * l]);
    right.unshift([x - dy / n * r, y + dx / n * r]);
  });
  return spline(left, true) + spline(right, false) + 'Z';
};

/** [profile] is [share of the way, left, right]. */
export const bone = (a, b, profile) => limb(profile.map(([t, l, r]) => [...mix(a, b, t), l, r]));
export const line = points => spline(points, true);
export const disc = ([x, y], r) => `M${f(x - r)} ${f(y)}a${f(r)} ${f(r)} 0 1 0 ${f(2 * r)} 0a${f(r)} ${f(r)} 0 1 0 ${f(-2 * r)} 0Z`;
export const box = (x, y, w, h, r = 0) =>
  `M${f(x + r)} ${f(y)}h${f(w - 2 * r)}a${r} ${r} 0 0 1 ${r} ${r}v${f(h - 2 * r)}a${r} ${r} 0 0 1 ${-r} ${r}h${f(2 * r - w)}a${r} ${r} 0 0 1 ${-r} ${-r}v${f(2 * r - h)}a${r} ${r} 0 0 1 ${r} ${-r}Z`;
export const bar = (a, b, w) => bone(a, b, [[0, w / 2, w / 2], [1, w / 2, w / 2]]);

/** Moves, turns and scales a path of M, L, C and Z, which is all that the heads and shoes need. */
export const place = (d, { at, pivot, turn = 0, scale = 1 }) => {
  const c = Math.cos(rad(turn)) * scale, s = Math.sin(rad(turn)) * scale;
  return d.replace(/(-?[\d.]+)[ ,]+(-?[\d.]+)/g, (_, x, y) => {
    const dx = x - pivot[0], dy = y - pivot[1];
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

const THIGH = [[-0.06, 17, 20], [0.1, 20, 21], [0.35, 21, 18], [0.65, 17, 14.5], [0.88, 12.5, 12], [1, 12, 11.5], [1.08, 8, 8]];
const SHIN = [[-0.06, 9, 9], [0.06, 12, 11], [0.26, 11, 16], [0.45, 9.5, 14.5], [0.7, 7.5, 9], [0.92, 6.5, 7.5], [1.02, 7, 7.5]];
const UPPER = [[-0.2, 7, 7], [-0.06, 14.5, 14], [0.14, 16.5, 16], [0.42, 13.5, 14], [0.72, 11, 11.5], [0.95, 9.5, 10], [1.08, 6.5, 7]];
const FORE = [[-0.08, 7, 7], [0.06, 10, 10], [0.24, 11.5, 11], [0.55, 8.5, 8.5], [0.9, 6, 6], [1, 6, 6]];
const TORSO = [[-0.1, 13, 17], [0.03, 17, 23], [0.2, 17.5, 19.5], [0.42, 18.5, 15], [0.62, 23, 18], [0.8, 26, 20.5], [0.93, 21, 19], [1.05, 12, 13]];
export const LENGTH = { torso: 104, thigh: 86, shin: 80, upper: 60, fore: 54 };

const wider = (profile, by) => profile.map(([t, l, r]) => [t, l + by, r + by]);

/** The stretch of a profile between two shares, with the ends measured in between. */
const cut = (profile, a, b) => {
  const at = t => {
    const i = Math.max(1, profile.findIndex(p => p[0] >= t));
    const [p, q] = [profile[i - 1], profile[i]], k = (t - p[0]) / (q[0] - p[0]);
    return [t, p[1] + (q[1] - p[1]) * k, p[2] + (q[2] - p[2]) * k];
  };
  return [at(a), ...profile.filter(([t]) => t > a + 0.02 && t < b - 0.02), at(b)];
};

/**
 * A lifter seen from the side, facing right. Angles as in [from]; [bend] arches the back. The result has
 * the joints, so equipment can meet the hands, and one list of parts per layer.
 */
export function side({ hip, lean = 0, bend = 0, head = 0, thigh, shin, upper, fore, foot = 0, k = 1, muscles = {}, far = {}, ghost }) {
  const L = Object.fromEntries(Object.entries(LENGTH).map(([name, v]) => [name, v * k]));
  const sized = profile => profile.map(([t, l, r]) => [t, l * k, r * k]);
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
  const torso = limb(sized(TORSO).map(([t, l, r]) => [...spine(t), r, l]));
  const leg = (h, kn, an, tone) => {
    add(bone(kn, an, sized(SHIN)), tone.body);
    add(place(SHOE.upper, { at: an, pivot: SHOE.pivot, turn: foot, scale: k }), tone.shoe);
    if (tone.sole) add(place(SHOE.sole, { at: an, pivot: SHOE.pivot, turn: foot, scale: k }), tone.sole);
    add(bone(h, kn, sized(THIGH)), tone.body);
  };
  const muscle = (a, b, profile, shape, fill, hi) => {
    const clip = bone(a, b, sized(profile));
    add(bone(a, b, sized(shape)), fill, { clip });
    if (hi) add(bone(a, b, sized(hi)), colors.primehi, { clip, alpha: 0.55 });
  };
  const tone = name => (muscles[name] === 1 ? colors.prime : colors.second);

  // Far limbs: a little off, in one flat colour.
  const flat = ghost ?? colors.far;
  const off = ([x, y]) => [x + 9 * k, y - 4 * k];
  const farTone = { body: flat, shoe: flat };
  const farThigh = far.thigh ?? thigh, farShin = far.shin ?? shin;
  const farHip = off(hip), farKnee = from(farHip, farThigh, L.thigh), farAnkle = from(farKnee, farShin, L.shin);
  leg(farHip, farKnee, farAnkle, farTone);
  const farShoulder = off(shoulder), farElbow = from(farShoulder, far.upper ?? upper, L.upper);
  const farHand = from(farElbow, far.fore ?? fore, L.fore + 6 * k);
  add(bone(farShoulder, farElbow, sized(UPPER)), flat);
  add(bone(farElbow, farHand, sized(FORE)), flat);
  add(disc(farHand, 8 * k), flat);
  const behind = parts.splice(0);

  // Head and neck.
  const neck = from(from(shoulder, lean, 5 * k), 90 - lean, 3 * k);
  const turn = 90 + head;
  const set = { at: from(neck, 180 - lean, 5 * k), pivot: HEAD.pivot, turn, scale: k * 1.02 };
  add(place(HEAD.skin, set), paint('body'));
  add(place(HEAD.hair, set), ghost ?? colors.hair);
  if (!ghost) {
    add(place(HEAD.jaw, set), colors.shade);
    add(place(HEAD.ear, set), colors.shade);
    add(place(HEAD.face, set), null, { stroke: colors.hair, width: k });
  }

  leg(hip, knee, ankle, { body: paint('body'), shoe: paint('shoe'), sole: ghost ? null : colors.sole });
  if (!ghost) {
    // The calf in shadow.
    muscle(knee, ankle, SHIN, [[0.1, -2, 9], [0.3, -5, 17], [0.55, -3, 14], [0.8, -2, 5]], colors.shade);
    if (muscles.quads) muscle(hip, knee, THIGH, [[0.2, 22, 2], [0.45, 24, 5], [0.7, 20, 2], [0.93, 14, -7]], tone('quads'), [[0.5, 14, -11.5], [0.65, 13.5, -10.5], [0.8, 11, -9]]);
    if (muscles.hams) muscle(hip, knee, THIGH, [[0.2, -3, 24], [0.45, 0, 22], [0.7, -3, 18], [0.96, -7, 13]], tone('hams'), [[0.5, -10, 12.5], [0.65, -8.5, 11], [0.8, -7, 9.5]]);
    if (muscles.calves) muscle(knee, ankle, SHIN, [[0.06, -4, 12], [0.28, 0, 18], [0.52, -4, 16]], tone('calves'));
  }
  add(torso, paint('body'));
  if (!ghost) {
    const clip = torso, on = (points, fill, more) =>
      add(limb(points.map(([t, l, r]) => [...spine(t), r * k, l * k])), fill, { clip, ...more });
    // Torso shapes are given as front and back, along the spine.
    on([[0, -6, 26], [0.3, -4, 24], [0.6, -8, 24], [0.9, -9, 24]], colors.shade);
    if (muscles.back) on([[0.34, -7, 17], [0.5, -2, 22], [0.72, 1, 24], [0.92, -6, 22]], tone('back'), {});
    if (muscles.lowerBack) on([[0.08, -8, 24], [0.25, -4, 24], [0.48, -7, 20]], tone('lowerBack'));
    if (muscles.chest) {
      on([[0.56, 26, -14], [0.68, 30, -1], [0.84, 30, 3], [0.98, 22, -4]], tone('chest'));
      on([[0.68, 21, -18.5], [0.78, 23, -20], [0.88, 20, -17.5]], colors.primehi, { alpha: 0.55 });
    }
    if (muscles.abs) on([[0.12, 20, -8], [0.35, 22, -8], [0.55, 24, -12]], tone('abs'));
  }

  // Shorts: the hip and the upper half of the thigh.
  const shorts = [bone(hip, knee, wider(cut(sized(THIGH), -0.05, 0.5), 1.6 * k)), limb(cut(sized(TORSO), -0.09, 0.16).map(([t, l, r]) => [...spine(t), r + 1.2 * k, l + 1.2 * k]))];
  shorts.forEach(d => add(d, paint('shorts')));
  if (!ghost) {
    add(bone(hip, knee, [[0.38, 22 * k, -20 * k], [0.45, 22 * k, 2 * k], [0.5, 21 * k, 18.4 * k]]), colors.shortslow, { clip: shorts[0] });
  }
  const body = parts.splice(0);

  // The near arm goes over everything but what it holds.
  add(bone(elbow, hand, sized(FORE)), paint('body'));
  if (!ghost) {
    if (muscles.forearms) muscle(elbow, hand, FORE, [[0.04, 6, 11], [0.25, 8, 13], [0.6, 2, 8]], tone('forearms'));
    else muscle(elbow, hand, FORE, [[0.02, -3, 12], [0.3, -3, 12], [0.7, -1, 9]], colors.shade);
  }
  add(bone(shoulder, elbow, sized(UPPER)), paint('body'));
  if (!ghost) {
    if (muscles.biceps) muscle(shoulder, elbow, UPPER, [[0.2, 12, -3], [0.45, 18, 2], [0.7, 16, 0], [0.92, 11, -6]], tone('biceps'), [[0.42, 10, -7.5], [0.55, 9.8, -7], [0.7, 8, -5.5]]);
    if (muscles.triceps) muscle(shoulder, elbow, UPPER, [[0.18, -3, 14], [0.42, 2, 18], [0.7, 0, 16], [0.92, -6, 11]], tone('triceps'), [[0.42, -7.5, 10.5], [0.55, -7, 10], [0.7, -5.5, 8.5]]);
    if (muscles.shoulders) muscle(shoulder, elbow, UPPER, [[-0.2, 9, 9], [-0.04, 18, 18], [0.18, 19, 19], [0.36, 9, 9], [0.48, 1, 1]], tone('shoulders'), [[-0.02, 8.5, -6], [0.1, 10.5, -8], [0.24, 9, -6.5]]);
  }
  add(disc(hand, 8.5 * k), paint('body'));
  if (!ghost) add(limb([[hand[0] - 3 * k, hand[1] - 4 * k, 0.8, 0.8], [hand[0] + 3 * k, hand[1] - 4 * k, 0.8, 0.8]]), colors.shade);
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

const BACK_THIGH = [[-0.08, 15, 15], [0.08, 18, 18], [0.35, 17, 17], [0.7, 12.5, 12.5], [1, 10.5, 10.5], [1.06, 8, 8]];
const BACK_SHIN = [[-0.05, 9, 9], [0.08, 11, 11], [0.28, 13.5, 13.5], [0.5, 11, 11], [0.8, 7, 7], [1.02, 6, 6]];

/** Mirrors half an outline, given from the neck down as [across, down], into a closed one. */
const mirrored = (at, half, k) => {
  const right = half.map(([x, y]) => [at[0] + x * k, at[1] + y * k]);
  const left = half.map(([x, y]) => [at[0] - x * k, at[1] + y * k]).reverse();
  return spline(right, true) + spline(left, false) + 'Z';
};

/**
 * A lifter seen from behind. [neck] is where the neck meets the shoulders. [arms] and [legs] hold a left and a
 * right pair of angles, measured outwards from straight down.
 */
export function back({ neck, arms, legs, k = 1, muscles = {}, ghost }) {
  const L = Object.fromEntries(Object.entries(LENGTH).map(([name, v]) => [name, v * k]));
  const sized = profile => profile.map(([t, l, r]) => [t, l * k, r * k]);
  const parts = [], paint = name => ghost ?? colors[name];
  const add = (d, fill, more) => parts.push({ d, fill, ...more });
  const tone = name => (muscles[name] === 1 ? colors.prime : colors.second);
  const at = (x, y) => [neck[0] + x * k, neck[1] + y * k];
  const joints = {};

  const torso = mirrored(neck, [[10, -14], [11, -3], [19, 4], [33, 10], [40, 20], [39, 36], [36, 54], [28, 78], [26, 92], [29, 108], [31, 120], [20, 126]], k);
  [-1, 1].forEach((way, i) => {
    const hip = at(way * 15.5, 114), [thigh, shin, share = 1] = legs[i];
    const knee = from(hip, way * thigh, L.thigh), ankle = from(knee, way * shin, L.shin * share);
    add(limb([[ankle[0], ankle[1] - 4 * k, 7 * k, 7 * k], [ankle[0], ankle[1] + 6 * k, 9 * k, 9 * k], [ankle[0], ankle[1] + 18 * k, 9.5 * k, 9.5 * k]]), paint('shoe'));
    if (!ghost) add(box(ankle[0] - 10 * k, ankle[1] + 14 * k, 20 * k, 6 * k, 2), colors.sole);
    add(bone(knee, ankle, sized(BACK_SHIN)), paint('body'));
    if (!ghost) add(bone(knee, ankle, sized([[0.1, -3, 3.8], [0.3, -4.2, 5.4], [0.5, -3, 3.8]])), colors.shade);
    add(bone(hip, knee, sized(BACK_THIGH)), paint('body'));
    add(bone(hip, knee, wider(cut(sized(BACK_THIGH), -0.06, 0.46), 1.8 * k)), paint('shorts'));
    if (!ghost) add(bone(hip, knee, wider(cut(sized(BACK_THIGH), 0.4, 0.46), 1.8 * k)), colors.shortslow);
    joints[way < 0 ? 'left' : 'right'] = { ankle };
  });

  add(torso, paint('body'));
  if (!ghost) {
    const clip = torso;
    const pair = (points, fill, more) => [-1, 1].forEach(way => add(line(points.map(([x, y]) => at(way * x, y))) + 'Z', fill, { clip, ...more }));
    if (muscles.back) pair([[4, 58], [14, 44], [30, 34], [44, 30], [40, 60], [26, 82], [10, 98], [4, 84], [4, 58]], tone('back'));
    if (muscles.traps) pair([[0, -10], [12, 2], [32, 12], [18, 28], [7, 46], [0, 60], [0, -10]], tone('traps'));
    else pair([[2, 0], [10, 6], [20, 20], [14, 34], [6, 30], [2, 14], [2, 0]], colors.shade);
    if (muscles.back) pair([[31, 40], [28, 56], [18, 74]].flatMap((point, i, all) => (i < all.length - 1 ? [point] : [point, [20, 73], [30, 56], [31, 40]])), colors.primehi, { alpha: 0.5 });
    add(line([at(0, 18), at(0, 60), at(0, 100)]), null, { stroke: colors.shade, width: 2 * k });
  }
  add(mirrored(neck, [[25.5, 99], [28, 104], [31.4, 112], [32.6, 121], [22, 129], [4, 131]], k), paint('shorts'));

  // The head from behind: ears, neck, then hair over all of it.
  [-1, 1].forEach(way => add(disc(at(way * 19, -34), 4.6 * k), ghost ?? colors.shade));
  add(limb([[...at(0, -58), 6 * k, 6 * k], [...at(0, -52), 15 * k, 15 * k], [...at(0, -38), 19 * k, 19 * k], [...at(0, -24), 15.5 * k, 15.5 * k], [...at(0, -12), 11 * k, 11 * k], [...at(0, 2), 12 * k, 12 * k]]), paint('body'));
  add(limb([[...at(0, -61), 6 * k, 6 * k], [...at(0, -55), 16 * k, 16 * k], [...at(0, -40), 19.6 * k, 19.6 * k], [...at(0, -27), 16 * k, 16 * k], [...at(0, -20), 10 * k, 10 * k]]), ghost ?? colors.hair);

  [-1, 1].forEach((way, i) => {
    const shoulder = at(way * 34, 22), [upper, fore] = arms[i];
    const elbow = from(shoulder, way * upper, L.upper), hand = from(elbow, way * fore, L.fore + 6 * k);
    const part = (a, b, profile, shape, fill, more) => add(bone(a, b, sized(shape)), fill, { clip: bone(a, b, sized(profile)), ...more });
    add(bone(elbow, hand, sized(FORE)), paint('body'));
    add(bone(shoulder, elbow, sized(UPPER)), paint('body'));
    if (!ghost) {
      const lit = muscles.shoulders === 1 && way < 0 && muscles.oneArm ? null : muscles.shoulders;
      if (muscles.biceps) part(shoulder, elbow, UPPER, [[0.3, 4, 4], [0.55, 12, 12], [0.85, 5, 5]], tone('biceps'));
      if (muscles.forearms) part(elbow, hand, FORE, [[0.04, 7, 7], [0.25, 12, 12], [0.62, 3, 3]], tone('forearms'));
      if (lit) {
        part(shoulder, elbow, UPPER, [[-0.2, 10, 10], [-0.04, 18, 18], [0.2, 19, 19], [0.4, 9, 9], [0.54, 1, 1]], tone('shoulders'));
        part(shoulder, elbow, UPPER, way > 0 ? [[0, 7, -4.8], [0.14, 9.5, -7], [0.28, 7, -5]] : [[0, -4.8, 7], [0.14, -7, 9.5], [0.28, -5, 7]], colors.primehi, { alpha: 0.55 });
      }
    }
    add(disc(hand, 8.5 * k), paint('body'));
    joints[way < 0 ? 'left' : 'right'].hand = hand;
    joints[way < 0 ? 'left' : 'right'].shoulder = shoulder;
    joints[way < 0 ? 'left' : 'right'].elbow = elbow;
  });
  return { all: parts, joints };
}
