import { back, reach, side, from, bar, box, disc, oval, bone, line, colors, LENGTH } from './body.mjs';

export const WIDTH = 340, HEIGHT = 286;
const GROUND = 270;
const p = (d, fill, more) => ({ d, fill, ...more });
const ring = (c, r, width, color, alpha) => ({ d: disc(c, r), fill: null, stroke: color, width, alpha });

const shadow = (x, w) => p(oval([x, GROUND + 3], w, 6), colors.shadow);

/** A barbell plate seen from the end of the bar. */
const plate = (c, r) => [
  p(disc(c, r), colors.plate),
  ring(c, r - r * 0.07, r * 0.13, colors.rim),
  ring(c, r * 0.6, 1.6, colors.rim, 0.6),
  p(disc(c, r * 0.28), colors.steel),
  p(disc(c, r * 0.12), colors.rim),
];
const ghostPlate = (c, r) => [ring(c, r - 2, 3.6, colors.steel, 0.8), p(disc(c, 4.5), colors.steel, { alpha: 0.8 })];

/** A dumbbell seen from its end. */
const bell = (c, r) => [p(disc(c, r), colors.plate), ring(c, r - 1.6, 3, colors.rim), p(disc(c, r * 0.34), colors.steel)];
const ghostBell = (c, r) => [ring(c, r - 1.5, 3, colors.steel, 0.75), p(disc(c, r * 0.3), colors.steel, { alpha: 0.75 })];

/** Puts the hip where the foot stands flat on the ground at [x]. */
const standing = (x, k, pose) => {
  const { thigh = 0, shin = 0 } = pose;
  const ankle = [x, GROUND - 20 * k];
  const knee = from(ankle, 180 + shin, LENGTH.shin * k);
  return side({ ...pose, thigh, shin, k, hip: from(knee, 180 + thigh, LENGTH.thigh * k) });
};

/** Weight stack with steel guide rails and subtle plate edges so dark blocks stay visible on dark backgrounds. */
const stack = (x, y, lit, count = 7) => [
  p(box(x - 14, y - 6, 3, count * 15 + 10, 1.5), colors.steel, { alpha: 0.55 }),
  p(box(x + 11, y - 6, 3, count * 15 + 10, 1.5), colors.steel, { alpha: 0.55 }),
  ...Array.from({ length: count }, (_, i) => {
    const py = y + i * 15, active = i < lit;
    return [
      p(box(x - 18, py, 36, 12.5, 3), active ? colors.rim : colors.plate, active ? {} : { stroke: colors.steel, width: 1.1, alpha: 0.95 }),
      p(disc([x, py + 6.2], 2), active ? colors.plate : colors.steel),
    ];
  }).flat(),
];

const pulley = c => [p(disc(c, 8.5), colors.plate), ring(c, 7.2, 2.4, colors.rim), p(disc(c, 2.5), colors.steel)];

const squat = () => {
  const k = 0.8, r = 28;
  const racked = (x, size, pose) => {
    const bare = standing(x, size, { ...pose, upper: 0, fore: 0 }).joints.shoulder;
    const barAt = [bare[0] - 8 * size, bare[1] - 10 * size];
    const [upper, fore] = reach(bare, barAt, LENGTH.upper * size, (LENGTH.fore + 6) * size, 1);
    return { ...standing(x, size, { ...pose, upper, fore, grip: { flip: true } }), barAt };
  };
  const up = racked(68, k * 0.9, { lean: 3, head: 2, ghost: colors.ghost });
  const low = racked(224, k, {
    lean: 33, bend: 2, head: 14, thigh: 94, shin: -28,
    far: { thigh: 90, shin: -26, upper: 4, fore: 155, legOff: [11 * k, -4 * k], armOff: [8 * k, -4 * k] },
    muscles: { quads: 1, lowerBack: 2 },
  });
  return [
    shadow(72, 46), shadow(216, 82),
    ...ghostPlate(up.barAt, r * 0.9), ...up.all,
    ...low.all, ...plate(low.barAt, r),
  ];
};

const deadlift = () => {
  const k = 0.8, r = 35;
  const top = standing(68, k * 0.9, { lean: 1, upper: 2, fore: 2, ghost: colors.ghost });
  const low = standing(212, k, {
    lean: 68, bend: 0, head: 48, thigh: 70, shin: -16, upper: -5, fore: -5,
    far: { thigh: 66, shin: -14, upper: -3, fore: -3, legOff: [11 * k, -4 * k], armOff: [10 * k, -4 * k] },
    muscles: { back: 1, lowerBack: 1, hams: 2 },
  });
  const barAt = [low.joints.hand[0], GROUND - r];
  return [
    shadow(72, 46), shadow(218, 92),
    ...top.all, ...ghostPlate(top.joints.hand, r * 0.9),
    ...low.all, ...plate(barAt, r),
  ];
};

const press = () => {
  const k = 0.595, r = 20;
  const rack = standing(78, k, { lean: -4, head: -6, upper: 0, fore: 0, ghost: colors.ghost }).joints.shoulder;
  const rackBar = [rack[0] + 13 * k, rack[1] - 3 * k];
  const [ru, rf] = reach(rack, rackBar, LENGTH.upper * k, (LENGTH.fore + 6) * k, -1);
  const low = standing(78, k, { lean: -4, head: -6, upper: ru, fore: rf, ghost: colors.ghost });
  const top = standing(222, k, {
    lean: 2, bend: 1, head: 4, upper: 176, fore: 180,
    far: { thigh: 4, shin: -2, upper: 172, fore: 178, legOff: [11 * k, -3.5 * k], armOff: [10 * k, -3 * k] },
    muscles: { shoulders: 1, triceps: 2, upperChest: 2 },
  });
  return [
    shadow(82, 44), shadow(226, 54),
    ...low.all, ...ghostPlate(rackBar, r),
    ...top.all, ...plate(top.joints.hand, r),
  ];
};

const curl = () => {
  const k = 0.76;
  const low = standing(80, k, { lean: 1, upper: 1, fore: 6, ghost: colors.ghost });
  const top = standing(212, k, {
    lean: 1, upper: 3, fore: 140,
    far: { thigh: 4, shin: -2, upper: 10, fore: 120, legOff: [11 * k, -4 * k], armOff: [11 * k, -4 * k] },
    muscles: { biceps: 1, forearms: 2 },
  });
  return [
    shadow(84, 44), shadow(218, 56),
    ...low.all, ...ghostBell(low.joints.hand, 14),
    ...top.behind, ...bell(top.joints.farHand, 14),
    ...top.body, ...top.arm, ...bell(top.joints.hand, 16),
  ];
};

const pushdown = () => {
  const k = 0.77, x = 294;
  const pose = { lean: 12, head: 5, thigh: 8, shin: -8 };
  const low = standing(148, k, {
    ...pose, upper: 2, fore: 10, grip: { flip: true },
    far: { thigh: 12, shin: -10, upper: 6, fore: 16, legOff: [11 * k, -4 * k], armOff: [10 * k, -4 * k] },
    muscles: { triceps: 1 },
  });
  const { elbow, hand, farHand } = low.joints;
  const wheel = [hand[0] + 40, 28], topWheel = [x, 28];
  const start = from(elbow, 114, (LENGTH.fore + 6) * k);
  const ropeSplit = [hand[0] + 7, hand[1] - 18];
  const ghostArm = side({ ...pose, hip: low.joints.hip, k, upper: 2, fore: 114, ghost: colors.ghost }).arm.slice(0, 1);
  return [
    shadow(156, 66),
    p(box(x - 5, 16, 10, 252, 4), colors.steel),
    p(box(x - 30, GROUND - 6, 60, 8, 4), colors.steel),
    p(box(wheel[0] - 4, 16, x - wheel[0] + 10, 8, 4), colors.steel),
    p(line([wheel, topWheel, [x, 156]]), null, { stroke: colors.steel, width: 2.2 }),
    ...stack(x, 156, 3),
    ...low.behind,
    p(line([ropeSplit, farHand]), null, { stroke: colors.far, width: 3.4 }),
    ...low.body,
    // Faint start forearm at chest height with ghost rope to pulley.
    p(line([wheel, start]), null, { stroke: colors.ghost, width: 2.2 }),
    ...ghostArm,
    p(disc(start, 6.2 * k), colors.ghost),
    // Active cable splitting into a triceps rope with stopper knobs.
    p(line([wheel, ropeSplit]), null, { stroke: colors.steel, width: 2.4 }),
    ...pulley(wheel),
    ...low.arm,
    p(line([ropeSplit, [hand[0] - 1, hand[1] + 9]]), null, { stroke: colors.steel, width: 4 }),
    p(disc([hand[0] - 1, hand[1] + 10.5], 4.2), colors.plate, { stroke: colors.rim, width: 1.5 }),
  ];
};

const raise = () => {
  const k = 0.72, x = 46, neck = [198, 66];
  const legs = [[5, 2], [5, 2]];
  // Lead with the elbow (upper 90, fore 76), stopping at shoulder height.
  const up = back({ neck, k, legs, arms: [[10, 6], [90, 76]], muscles: { shoulders: 1, traps: 2, oneArm: true } });
  const low = back({ neck, k, legs, arms: [[10, 6], [8, -14]], ghost: colors.ghost });
  const hand = up.joints.right.hand, startHand = low.joints.right.hand;
  const wheel = [x + 34, GROUND - 15];
  const ghostArm = low.all.slice(-3);
  return [
    shadow(196, 64),
    p(box(x - 5, 16, 10, 252, 4), colors.steel),
    p(box(x - 30, GROUND - 6, 60, 8, 4), colors.steel),
    p(box(x - 24, 16, 48, 8, 4), colors.steel),
    p(box(x, wheel[1] - 4, 34, 8, 4), colors.steel),
    p(line([[x, 152], [x, wheel[1]], wheel]), null, { stroke: colors.steel, width: 2.2 }),
    ...stack(x, 152, 2),
    p(line([wheel, startHand]), null, { stroke: colors.ghost, width: 2 }),
    p(line([wheel, hand]), null, { stroke: colors.steel, width: 2.4 }),
    ...pulley(wheel),
    ...ghostArm,
    ...up.all,
    // Steel D-handle gripped by the working fist.
    p(bar([hand[0] + 1, hand[1] - 8], [hand[0] + 1, hand[1] + 8], 4.8), colors.steel),
  ];
};

const pullup = () => {
  const k = 0.65, y = 38;
  const hang = (x, neckY, ghost) => {
    const neck = [x, neckY];
    const gripX = ghost ? 44 * k : 48 * k;
    const arms = [-1, 1].map(() => {
      const shoulder = [35 * k, neckY + 21 * k];
      return reach(shoulder, [gripX, y], LENGTH.upper * k, (LENGTH.fore + 6) * k, -1);
    });
    const legs = ghost ? [[2, 0, 0.92], [2, 0, 0.92]] : [[4, -2, 0.82], [4, -2, 0.82]];
    return back({ neck, k, legs, arms, hanging: true, ghost, muscles: { back: 1, biceps: 2 } });
  };
  const low = hang(86, 102, colors.ghost), top = hang(236, 50);
  const rod = p(box(14, y - 4, 312, 8, 4), colors.steel);
  // Overhand wrapped fingers gripping the bar cleanly in front of the rod.
  const grip = (h, ghost) => [
    p(box(h[0] - 7 * k, h[1] - 5.5 * k, 14 * k, 11.5 * k, 4.2 * k), ghost ? colors.ghost : colors.body),
    ...(ghost ? [] : [p(line([[h[0] - 2.6 * k, h[1] - 4 * k], [h[0] - 2.6 * k, h[1] + 4.5 * k]]), null, { stroke: colors.shade, width: 1.2 * k }),
      p(line([[h[0] + 2.6 * k, h[1] - 4 * k], [h[0] + 2.6 * k, h[1] + 4.5 * k]]), null, { stroke: colors.shade, width: 1.2 * k })]),
  ];
  const grips = [low, top].flatMap(({ joints }, i) => [joints.left.hand, joints.right.hand].flatMap(h => grip(h, !i)));
  return [
    p(box(16, y - 16, 9, 26, 4), colors.steel),
    p(box(315, y - 16, 9, 26, 4), colors.steel),
    ...low.all, ...top.all, rod, ...grips,
  ];
};

const incline = () => {
  const k = 0.83, hip = [152, 178], lean = -55;
  const pose = { hip, lean, head: -43, k, thigh: 84, shin: -4 };
  const top = side({
    ...pose, upper: 174, fore: 182,
    far: { thigh: 80, shin: -1, upper: 168, fore: 179, legOff: [14 * k, -4 * k], armOff: [13 * k, -5 * k] },
    muscles: { upperChest: 1, shoulders: 2, triceps: 2 },
  });
  // Start position: elbows lowered just below the bench plane, forearms vertical.
  const low = side({ ...pose, upper: 26, fore: 176, ghost: colors.ghost });
  const along = (t, off) => from(from(hip, 180 - lean, t * k), 270 - lean, off * k);
  const frame = [
    p(bar(along(92, 34), [64, GROUND], 8), colors.steel),
    p(bar([hip[0] + 10, hip[1] + 28 * k], [hip[0] + 10, GROUND], 9), colors.steel),
    p(box(48, GROUND - 5, 134, 8, 4), colors.steel),
    // Steel spine under pads so dark upholstery always reads on dark charcoal backgrounds.
    p(bar(along(-12, 35), along(144, 33), 7), colors.steel),
    p(bar([hip[0] - 10, hip[1] + 31 * k], [hip[0] + 44, hip[1] + 29 * k], 7), colors.steel),
  ];
  const pad = [
    p(bar(along(-14, 28), along(148, 25), 14), colors.pad),
    p(bar([hip[0] - 12, hip[1] + 24 * k], [hip[0] + 46, hip[1] + 22 * k], 13), colors.pad),
  ];
  const { hand, farHand } = top.joints;
  return [
    shadow(154, 122),
    ...frame, ...top.behind, ...pad,
    ...low.arm, ...ghostBell(low.joints.hand, 14),
    ...top.body, ...bell(farHand, 14), ...top.arm, ...bell(hand, 17),
  ];
};

const legcurl = () => {
  const k = 0.83, hip = [180, 164];
  const pose = { hip, lean: 88, head: 66, k, thigh: -86, upper: 26, fore: 42 };
  const top = side({
    ...pose, shin: 166, foot: -164, grip: { flip: true },
    far: { thigh: -84, shin: 160, foot: -160, upper: 22, fore: 38, legOff: [8 * k, -4 * k], armOff: [8 * k, -4 * k] },
    muscles: { hams: 1, calves: 2 },
  });
  const low = side({ ...pose, shin: -88, foot: 86, ghost: colors.ghost });
  const { knee, ankle, hand, farHand } = top.joints;
  const pivot = [knee[0] - 2, knee[1] + 5];
  const roll = from(ankle, 78, 12);
  const ghostRoll = from(low.joints.ankle, 180, 12);
  const padX = knee[0] + 10, padY = hip[1] + 16;
  return [
    shadow(180, 138),
    p(box(98, padY + 14, 9, GROUND - padY - 14, 4), colors.steel),
    p(box(244, padY + 14, 9, GROUND - padY - 14, 4), colors.steel),
    p(box(82, GROUND - 5, 192, 8, 4), colors.steel),
    // Front support bar and grip handles under the chest end of the bench.
    p(bar([248, padY + 18], [hand[0] - 4, hand[1]], 6.5), colors.steel),
    p(bar([farHand[0] - 6, farHand[1] + 2], [farHand[0] + 8, farHand[1] - 4], 5.5), colors.steel),
    // Faint extended start leg and roller position.
    p(bar(pivot, ghostRoll, 5.5), colors.ghost),
    p(disc(ghostRoll, 9.5), colors.ghost),
    ...low.body.slice(3, 5),
    ...top.behind,
    // Steel rail under the dark bench pad so it stays crisp on dark backgrounds.
    p(box(padX + 2, padY + 10, 166, 7, 3.5), colors.steel),
    p(box(padX, padY, 170, 14, 7), colors.pad),
    ...top.body,
    ...top.arm,
    p(bar([hand[0] - 7, hand[1] + 3], [hand[0] + 7, hand[1] - 3], 6), colors.steel),
    // Active pivot and ankle roller pad behind the Achilles.
    p(bar(pivot, roll, 6.5), colors.steel),
    ...pulley(pivot),
    p(disc(roll, 10.5), colors.plate),
    ring(roll, 9, 2.6, colors.rim),
  ];
};

export const figures = {
  back_squat: squat, deadlift, overhead_press: press, dumbbell_curl: curl, triceps_pushdown: pushdown,
  lateral_raise: raise, pull_up: pullup, incline_press: incline, leg_curl: legcurl,
};
