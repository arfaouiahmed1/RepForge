import { back, reach, side, from, limb, bar, box, disc, line, bone, colors, LENGTH } from './body.mjs';

export const WIDTH = 340, HEIGHT = 286;
const GROUND = 270;
const p = (d, fill, more) => ({ d, fill, ...more });
const ring = (c, r, width, color, alpha) => ({ d: disc(c, r), fill: null, stroke: color, width, alpha });

const shadow = (x, w) => p(`M${x - w} ${GROUND + 3}a${w} 6 0 1 0 ${2 * w} 0a${w} 6 0 1 0 ${-2 * w} 0Z`, colors.shadow);
/** A plate seen from the end of the bar. */
const plate = (c, r) => [p(disc(c, r), colors.plate), ring(c, r - r * 0.07, r * 0.13, colors.rim), ring(c, r * 0.6, 1.6, colors.rim, 0.6), p(disc(c, r * 0.28), colors.steel), p(disc(c, r * 0.12), colors.rim)];
const ghostPlate = (c, r) => [ring(c, r - 2, 4, colors.steel), p(disc(c, 5), colors.steel)];
/** A dumbbell seen from its end. */
const bell = (c, r) => [p(disc(c, r), colors.plate), ring(c, r - 1.6, 3, colors.rim), p(disc(c, r * 0.35), colors.steel)];

/** Puts the hip where the foot stands on the ground at [x]. */
const standing = (x, k, pose) => {
  const { thigh = 0, shin = 0 } = pose;
  const lift = 20 * k;
  const ankle = [x, GROUND - lift];
  const knee = from(ankle, 180 + shin, LENGTH.shin * k);
  return side({ ...pose, thigh, shin, k, hip: from(knee, 180 + thigh, LENGTH.thigh * k) });
};

const squat = () => {
  const k = 0.78, r = 29;
  const racked = (x, size, pose) => {
    const bare = standing(x, size, { ...pose, upper: 0, fore: 0 }).joints.shoulder;
    const bar = [bare[0] - 15 * size, bare[1] - 1 * size];
    const [upper, fore] = reach(bare, bar, LENGTH.upper * size, (LENGTH.fore + 6) * size, 1);
    return { ...standing(x, size, { ...pose, upper, fore }), bar };
  };
  const up = racked(66, k * 0.94, { lean: 4, ghost: colors.ghost });
  const low = racked(222, k, { lean: 36, bend: 3, head: 10, thigh: 96, shin: -30, muscles: { quads: 1, lowerBack: 2 } });
  return [shadow(70, 50), shadow(214, 84), ...ghostPlate(up.bar, r * 0.94), ...up.all, ...low.all, ...plate(low.bar, r)];
};

const deadlift = () => {
  const k = 0.78, r = 36;
  const top = standing(74, k * 0.94, { lean: 2, upper: 2, fore: 2, ghost: colors.ghost });
  const low = standing(226, k, { lean: 58, bend: 3, head: 30, thigh: 58, shin: -16, upper: 3, fore: 3, muscles: { back: 1, lowerBack: 1, hams: 2 } });
  return [shadow(78, 50), shadow(224, 90), ...top.all, ...ghostPlate(top.joints.hand, r * 0.94), ...low.all, ...plate(low.joints.hand, r)];
};

const press = () => {
  const k = 0.585, r = 23;
  const low = standing(76, k, { lean: -4, upper: 28, fore: 172, ghost: colors.ghost });
  const top = standing(222, k, { lean: 1, upper: 172, fore: 178, muscles: { shoulders: 1, triceps: 2, chest: 2 } });
  return [shadow(80, 46), shadow(226, 56), ...low.all, ...ghostPlate(low.joints.hand, r), ...top.all, ...plate(top.joints.hand, r)];
};

const curl = () => {
  const k = 0.74;
  const low = standing(84, k, { lean: 1, upper: 0, fore: 8, ghost: colors.ghost });
  const top = standing(214, k, { lean: 1, upper: 6, fore: 138, far: { upper: 0, fore: 8 }, muscles: { biceps: 1, forearms: 2 } });
  return [shadow(88, 46), shadow(220, 56), ...low.all, ...ghostPlate(low.joints.hand, 15), ...top.behind, ...bell(top.joints.farHand, 14), ...top.body, ...top.arm, ...bell(top.joints.hand, 16)];
};

const stack = (x, y, lit, count = 7) => Array.from({ length: count }, (_, i) => p(box(x - 18, y + i * 15, 36, 12.5, 3), i < lit ? colors.rim : colors.plate));

const pushdown = () => {
  const k = 0.76, x = 296;
  const pose = { lean: 13, head: 4, thigh: 10, shin: -10 };
  const low = standing(150, k, { ...pose, upper: 4, fore: 20, muscles: { triceps: 1 } });
  const { elbow, hand } = low.joints, wheel = [hand[0] + 46, 30];
  const start = from(elbow, 118, (LENGTH.fore + 6) * k);
  return [shadow(158, 66), p(box(x - 5, 14, 10, 254, 4), colors.steel), p(box(x - 30, GROUND - 6, 60, 8, 4), colors.steel),
    p(box(wheel[0] - 4, 16, x - wheel[0] + 9, 8, 4), colors.steel), ...stack(x, 158, 3),
    ...low.behind, ...low.body, p(bar(wheel, start, 2), colors.ghost), p(bone(elbow, start, [[0, 6.5, 6.5], [0.25, 7.5, 7.5], [0.9, 4.5, 4.5], [1, 6, 6]]), colors.ghost),
    p(bar(wheel, hand, 2.4), colors.steel), p(disc(wheel, 9), colors.plate), ring(wheel, 7.5, 2.4, colors.rim),
    ...low.arm, p(bar([hand[0] - 9, hand[1] + 5], [hand[0] + 11, hand[1] - 4], 7), colors.steel)];
};

const raise = () => {
  const k = 0.71, x = 48, neck = [200, 66];
  const legs = [[5, 2], [5, 2]];
  const up = back({ neck, k, legs, arms: [[10, 6], [84, 92]], muscles: { shoulders: 1, traps: 2, oneArm: true } });
  const low = back({ neck, k, legs, arms: [[10, 6], [6, -16]], ghost: colors.ghost });
  const hand = up.joints.right.hand, wheel = [x + 34, GROUND - 14];
  const arm = low.all.slice(-3);
  return [shadow(196, 62), p(box(x - 5, 14, 10, 254, 4), colors.steel), p(box(x - 30, GROUND - 6, 60, 8, 4), colors.steel), p(box(x - 26, 14, 52, 8, 4), colors.steel),
    p(box(x, wheel[1] - 4, 34, 8, 4), colors.steel), ...stack(x, 150, 2),
    p(bar(wheel, hand, 2.4), colors.steel), p(disc(wheel, 9), colors.plate), ring(wheel, 7.5, 2.4, colors.rim),
    ...arm, ...up.all, p(bar([hand[0], hand[1] - 9], [hand[0] + 1, hand[1] + 9], 6), colors.steel)];
};

const pullup = () => {
  const k = 0.66, y = 30;
  const hang = (x, neckY, ghost) => {
    const neck = [x, neckY];
    const arms = [-1, 1].map(way => {
      const shoulder = [34 * k, neckY + 22 * k];
      return reach(shoulder, [56 * k, y], LENGTH.upper * k, (LENGTH.fore + 6) * k, -1);
    });
    return back({ neck, k, legs: [[2, 0, 0.62], [2, 0, 0.62]], arms, ghost, muscles: { back: 1, biceps: 2 } });
  };
  const low = hang(86, 93, colors.ghost), top = hang(238, 45);
  const rod = p(box(14, y - 4, 312, 8, 4), colors.steel);
  const grips = [low, top].flatMap(({ joints }, i) => [joints.left.hand, joints.right.hand].map(h => p(box(h[0] - 7 * k, h[1] - 7 * k, 14 * k, 15 * k, 5), i ? colors.body : colors.ghost)));
  return [p(box(16, y - 16, 9, 24, 4), colors.steel), p(box(315, y - 16, 9, 24, 4), colors.steel), ...low.all, ...top.all, rod, ...grips];
};

const incline = () => {
  const k = 0.84, hip = [150, 184], lean = -50;
  const pose = { hip, lean, head: -40, k, thigh: 88, shin: -2 };
  const top = side({ ...pose, upper: 172, fore: 184, muscles: { chest: 1, shoulders: 2, triceps: 2 } });
  const low = side({ ...pose, upper: 62, fore: 176, ghost: colors.ghost });
  const along = (t, off) => from(from(hip, 180 - lean, t * k), 270 - lean, off * k);
  const pad = [p(bar(along(-14, 31), along(150, 27), 15), colors.pad), p(bar([hip[0] - 14, hip[1] + 27 * k], [hip[0] + 44, hip[1] + 25 * k], 14), colors.pad)];
  const { shoulder, hand, farHand } = top.joints;
  return [shadow(150, 118), p(bar(along(90, 34), [66, GROUND], 8), colors.steel), p(bar([hip[0] + 6, hip[1] + 28], [hip[0] + 6, GROUND], 9), colors.steel),
    p(box(48, GROUND - 5, 128, 8, 4), colors.steel), ...top.behind, ...pad, ...low.arm, ring(low.joints.hand, 14, 4, colors.steel), ...top.body,
    ...bell([farHand[0], farHand[1]], 14), ...top.arm, ...bell(hand, 17)];
};

const legcurl = () => {
  const k = 0.84, hip = [176, 164];
  const pose = { hip, lean: 88, head: 62, k, thigh: -86, upper: 20, fore: 40 };
  const top = side({ ...pose, shin: 168, foot: 160, muscles: { hams: 1, calves: 2 } });
  const low = side({ ...pose, shin: -88, foot: 82, ghost: colors.ghost });
  const { knee, ankle, hand } = top.joints;
  const roll = from(ankle, 90, 12), pivot = [knee[0] + 2, knee[1] + 6];
  return [shadow(180, 140), p(box(96, 200, 9, 70, 4), colors.steel), p(box(236, 200, 9, 70, 4), colors.steel), p(box(80, GROUND - 5, 190, 8, 4), colors.steel),
    ...low.all.slice(0, 6), ...top.behind, ...top.body, p(box(knee[0] + 10, hip[1] + 18, 176, 15, 7), colors.pad), ...top.arm,
    p(bar(pivot, roll, 7), colors.steel), p(disc(pivot, 9), colors.plate), ring(pivot, 7.5, 2.4, colors.rim), p(disc(roll, 11), colors.plate), ring(roll, 9.5, 2.6, colors.rim)];
};

export const figures = {
  back_squat: squat, deadlift, overhead_press: press, dumbbell_curl: curl, triceps_pushdown: pushdown,
  lateral_raise: raise, pull_up: pullup, incline_press: incline, leg_curl: legcurl,
};
