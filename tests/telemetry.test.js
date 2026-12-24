const assert = require("node:assert/strict");
const test = require("node:test");
const {reading, frame} = require("../prototype/telemetry");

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
    ["2600", "Stale", "Invalid", "Unknown"]);
});

test("fluid channels retain separate validity without assigning identities", () => {
  const pair = frame(0, false).slice(2);
  assert.deepEqual(pair.map(([label, , value]) => [label, value]),
    [["Fluid A", "86"], ["Fluid B", "Unknown"]]);
});
