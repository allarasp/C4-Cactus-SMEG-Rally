"use strict";

function reading(value, age, valid, max, min = 0) {
  if (value == null || age == null) return "Unknown";
  if (valid !== true || !Number.isFinite(value) || !Number.isFinite(age) ||
      age < 0 || value < min || value > max) return "Invalid";
  return age > 2000 ? "Stale" : String(Math.round(value));
}

// Reference in-memory representation, never a bus or D-Bus wire format.
function fluidReadings(cache, age) {
  if (!(cache instanceof Uint8Array) || cache.length !== 8)
    throw new TypeError("Expected eight cache bytes");
  const view = new DataView(cache.buffer, cache.byteOffset, 8);
  return [0, 4].map(offset => reading(view.getInt16(offset), age,
    view.getUint8(offset + 2) === 1, 214, -40));
}

function simulatedCache(oil, coolant) {
  const view = new DataView(new ArrayBuffer(8));
  [oil, coolant].forEach((raw, index) => {
    if (!Number.isInteger(raw) || raw < 0 || raw > 255) throw new RangeError("Expected byte");
    view.setInt16(index * 4, raw - 40);
    view.setUint8(index * 4 + 2, Number(raw !== 255));
  });
  return new Uint8Array(view.buffer);
}

function frame(seconds, faults) {
  const wave = Math.sin(seconds / 4);
  const cache = simulatedCache(faults ? 255 : Math.round(134 + 5 * wave),
    Math.round(126 + 3 * wave));
  const [oil, coolant] = fluidReadings(cache, 0);
  return [
    ["Engine", "rpm", reading(2600 + 1300 * wave, 0, true, 6000)],
    ["Speed", "km/h", reading(72 + 28 * wave, faults ? 3000 : 0, true, 240)],
    ["Oil", "°C", oil],
    ["Coolant", "°C", coolant]
  ];
}

if (typeof module !== "undefined") module.exports = {reading, frame, fluidReadings, simulatedCache};
