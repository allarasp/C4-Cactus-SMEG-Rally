"use strict";

function reading(value, age, valid, max) {
  if (value == null || age == null) return "Unknown";
  if (valid !== true || !Number.isFinite(value) || !Number.isFinite(age) ||
      age < 0 || value < 0 || value > max) return "Invalid";
  return age > 2000 ? "Stale" : String(Math.round(value));
}

function frame(seconds, faults) {
  const wave = Math.sin(seconds / 4);
  return [
    ["Engine", "rpm", reading(2600 + 1300 * wave, 0, true, 6000)],
    ["Speed", "km/h", reading(72 + 28 * wave, faults ? 3000 : 0, true, 240)],
    ["Fluid A", "°C", reading(86 + 3 * wave, 0, !faults, 150)],
    ["Fluid B", "°C", reading(null, null, false, 180)]
  ];
}

if (typeof module !== "undefined") module.exports = {reading, frame};
