"use strict";

// Only a reminder is retained. The scenario has no vehicle or transport adapter.
const preferenceKey = "rally.startStop.reminder.v1";
const choices = ["none", "enabled", "off"];

function loadPreference(storage) {
  try {
    const value = storage().getItem(preferenceKey);
    return choices.includes(value) ? value : "none";
  } catch {
    return "none";
  }
}

function savePreference(storage, value) {
  if (!choices.includes(value)) return false;
  try {
    if (value === "none") storage().removeItem(preferenceKey);
    else storage().setItem(preferenceKey, value);
    return true;
  } catch {
    return false;
  }
}

function scenario(state, event) {
  switch (event) {
    case "cycle": return "unknown";
    case "fault": return "fault";
    case "sample": return "enabled";
    case "manual":
      if (state === "enabled") return "off";
      if (state === "off") return "enabled";
      return state;
    default: throw new Error("Unknown simulation event");
  }
}

function reminder(state, preference) {
  if (state === "fault") return "Fault reported · status unavailable";
  if (state === "unknown") return "Waiting for a simulated status";
  if (preference === "none") return "No reminder set";
  return state === preference ? "Matches preference" : "Different from preference · manual choice retained";
}

if (typeof module !== "undefined") {
  module.exports = {loadPreference, savePreference, scenario, reminder};
} else {
  const storage = () => window.localStorage;
  const settings = document.querySelector("#settings");
  const select = settings.querySelector("select");
  const manual = settings.querySelector("[data-event=manual]");
  let state = "unknown";
  select.value = loadPreference(storage);

  function update() {
    const labels = {enabled: "Enabled", off: "ECO OFF", unknown: "Unknown", fault: "Fault"};
    settings.querySelector("output").textContent = labels[state] + " · " + reminder(state, select.value);
    manual.disabled = !["enabled", "off"].includes(state);
    manual.textContent = state === "off" ? "Simulate reactivation" : "Simulate ECO OFF";
  }
  select.onchange = () => {
    settings.querySelector("small").textContent = savePreference(storage, select.value)
      ? "Preference updated in this browser" : "Storage unavailable · this page only";
    update();
  };
  settings.querySelectorAll("button").forEach(button => {
    button.onclick = () => {
      state = scenario(state, button.dataset.event);
      update();
    };
  });
  update();
}
