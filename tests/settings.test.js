const assert = require("node:assert/strict");
const test = require("node:test");
const {loadPreference, savePreference, scenario, reminder} = require("../prototype/settings");

test("only the reminder survives a cycle, and it can be removed", () => {
  const data = new Map();
  const storage = () => ({
    getItem: key => data.get(key),
    setItem: (key, value) => data.set(key, value),
    removeItem: key => data.delete(key)
  });
  assert.equal(loadPreference(storage), "none");
  assert.ok(savePreference(storage, "off"));
  const state = scenario("off", "cycle");
  assert.equal(state, "unknown");
  assert.equal(loadPreference(storage), "off");
  assert.equal(scenario(state, "sample"), "enabled");
  assert.ok(savePreference(storage, "none"));
  assert.equal(data.size, 0);
});

test("manual choice takes precedence and fault or unknown inhibits simulation", () => {
  const off = scenario("enabled", "manual");
  assert.equal(off, "off");
  assert.match(reminder(off, "enabled"), /Different/);
  assert.equal(scenario(off, "manual"), "enabled");
  for (const state of ["unknown", scenario(off, "fault")]) {
    assert.equal(scenario(state, "manual"), state);
    assert.doesNotMatch(reminder(state, "off"), /Matches/);
  }
  assert.match(reminder("fault", "none"), /Fault/);
});

test("storage errors and invalid data never create a preference", () => {
  const blocked = () => { throw new Error("denied"); };
  assert.equal(loadPreference(blocked), "none");
  assert.equal(savePreference(blocked, "off"), false);
  assert.equal(loadPreference(() => ({getItem: () => "bad"})), "none");
  assert.equal(savePreference(() => ({}), "bad"), false);
});
