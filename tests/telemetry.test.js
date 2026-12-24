const assert = require("node:assert/strict");
const test = require("node:test");
const {reading, frame, fluidReadings, simulatedCache} = require("../prototype/telemetry");

test("zero and freshness boundary", () => {
  assert.equal(reading(0, 2000, true, 10), "0");
  assert.equal(reading(10, 2001, true, 10), "Stale");
  assert.equal(reading(1, null, true, 10), "Unknown");
});

test("reject malformed or invalid samples", () => {
  for (const n of [-1, 11, NaN, Infinity, "3"])
    assert.equal(reading(n, 0, true, 10), "Invalid");
  assert.equal(reading(5, -1, true, 10), "Invalid");
});

test("simulation and fault mode", () => {
  assert.notDeepEqual(frame(0), frame(2));
  assert.deepEqual(frame(0, true).map(row => row[2]),
    ["2600", "Stale", "Invalid", "86"]);
});

test("fluid order, signed values, flags and padding", () => {
  const bytes = Uint8Array.of(9, 255, 216, 1, 99, 0, 214, 1, 33).subarray(1);
  assert.deepEqual(fluidReadings(bytes, 0), ["-40", "214"]);
  assert.deepEqual(fluidReadings(bytes, 2001), ["Stale", "Stale"]);
  bytes[6] = 2;
  assert.deepEqual(fluidReadings(bytes, 0), ["-40", "Invalid"]);
  assert.deepEqual(frame(0).slice(2).map(row => row[0]), ["Oil", "Coolant"]);
  assert.throws(() => fluidReadings(bytes.slice(1), 0), TypeError);
});

test("all simulated bytes including invalid sentinel", () => {
  const expected = raw => raw === 255 ? "Invalid" : String(raw - 40);
  for (let i = 0; i < 256; ++i)
    assert.deepEqual(fluidReadings(simulatedCache(i, 255-i), 0), [expected(i), expected(255-i)]);
  assert.throws(() => simulatedCache(-1, 0), RangeError);
  assert.equal(reading(null, 0, false, 214), "Unknown");
});
