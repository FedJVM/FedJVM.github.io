import { KEYSTONE_ORIGIN, probeKeystone } from "./api.js";

const RECHECK_INTERVAL_MS = 5000;
const STATUS_SELECTOR = ".server-status";
const RUN_TUTORIAL_PATH = "/site/keystone/tutorials/run-keystone-locally/";

const MESSAGES = {
  checking: () => `Looking for a Keystone server at <code>${KEYSTONE_ORIGIN}</code>…`,
  online: () => `Connected to Keystone at <code>${KEYSTONE_ORIGIN}</code>. Every button below sends real requests to it.`,
  offline: () => `The project is not up at <code>${KEYSTONE_ORIGIN}</code>. The story still loads, but each step will be refused until you start Keystone: <code>cd keystone &amp;&amp; mvn spring-boot:run</code>. <a href="${RUN_TUTORIAL_PATH}">How to run it</a>.`,
};

const statusElement = document.querySelector(STATUS_SELECTOR);
if (statusElement) watchServer(statusElement);

function watchServer(element) {
  const text = element.querySelector(".server-status-text");
  const recheckButton = element.querySelector("button");
  let recheckTimer = null;

  const check = async ({ isQuiet = false } = {}) => {
    clearTimeout(recheckTimer);
    if (!isQuiet) show(element, text, "checking");
    const isOnline = await probeKeystone();
    show(element, text, isOnline ? "online" : "offline");
    recheckButton.hidden = isOnline;
    if (!isOnline) recheckTimer = setTimeout(() => check({ isQuiet: true }), RECHECK_INTERVAL_MS);
  };

  recheckButton.addEventListener("click", () => check());
  check();
}

function show(element, text, state) {
  element.dataset.state = state;
  text.innerHTML = MESSAGES[state]();
}
