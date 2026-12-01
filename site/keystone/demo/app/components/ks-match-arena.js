import { LitElement, css, html } from "/site/vendor/lit-core-3.2.1.min.js";
import { activity } from "../activity.js";
import { Autopilot } from "../autopilot.js";
import { ENDED_STATES, PlayerLink, canFire, moveFrame, nearestOpponent, shotFrame } from "../player-link.js";
import { CAST, store } from "../story-state.js";
import { demoStyles } from "./demo-styles.js";
import { renderRefusalCard } from "./chapter-base.js";
import "./ks-arena-canvas.js";

const STEP_UNITS = 8;
const MOVE_REPEAT_MS = 100;
const ARENA_LIMIT_UNITS = 190;
const TICKS_AFTER_MOVE_BEFORE_FIRING = 2;
const TELEPORT_UNITS = 950;
const RAPID_FIRE_SHOTS = 6;
const STALE_SHOT_TICKS = 120;
const TICKS_PER_SECOND = 64;
const KEY_DIRECTIONS = {
  ArrowLeft: [-1, 0], KeyA: [-1, 0],
  ArrowRight: [1, 0], KeyD: [1, 0],
  ArrowUp: [0, -1], KeyW: [0, -1],
  ArrowDown: [0, 1], KeyS: [0, 1],
};
const FIRE_KEYS = new Set(["Space", "KeyF"]);

class KsMatchArena extends LitElement {
  static properties = {
    matchId: {},
    mode: {},
    isSamFiring: { state: true },
    priyaView: { state: true },
    priyaTransport: { state: true },
    samTransport: { state: true },
    lastIntent: { state: true },
    lastRejection: { state: true },
    hint: { state: true },
  };

  static styles = [demoStyles, css`
    .layout { display: grid; grid-template-columns: minmax(0, 1fr); gap: 14px; }
    .hud { display: flex; flex-wrap: wrap; gap: 8px 18px; align-items: center; padding: 10px 14px; border-radius: 12px; background: var(--surface); border: 1px solid var(--line); font-size: 0.9rem; }
    .hud strong { font-variant-numeric: tabular-nums; }
    .controls { display: flex; flex-wrap: wrap; gap: 16px; align-items: center; }
    .pad { display: grid; grid-template-columns: repeat(3, 42px); grid-template-rows: repeat(2, 38px); gap: 4px; }
    .pad button { justify-content: center; padding: 0; border-radius: 10px; background: var(--surface-raised); color: var(--text); box-shadow: none; font-size: 1rem; }
    .pad .up { grid-column: 2; grid-row: 1; }
    .pad .left { grid-column: 1; grid-row: 2; }
    .pad .down { grid-column: 2; grid-row: 2; }
    .pad .right { grid-column: 3; grid-row: 2; }
    .fire { padding: 12px 26px; font-size: 1.05rem; }
    .stage-focus { border-radius: 16px; outline: none; }
    .stage-focus:focus-visible { box-shadow: 0 0 0 3px var(--java-orange); }
    .cheats { display: grid; gap: 10px; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); }
    .cheat { padding: 12px 14px; border: 1px solid var(--line); border-radius: 12px; background: var(--surface); }
    .cheat p { margin: 6px 0 10px; font-size: 0.88rem; color: var(--muted); }
    .hint { color: var(--muted); font-size: 0.88rem; }
    pre.intent { margin: 6px 0 0; padding: 10px; overflow-x: auto; border-radius: 8px; background: var(--surface-raised); font: 0.76rem/1.5 var(--mono); }
  `];

  constructor() {
    super();
    this.mode = "fair";
    this.isSamFiring = true;
    this.heldDirections = new Set();
    this.lastMoveTick = -Infinity;
    this.handleKeyDown = (event) => this.onKeyDown(event);
    this.handleKeyUp = (event) => this.onKeyUp(event);
  }

  disconnectedCallback() {
    this.teardown();
    super.disconnectedCallback();
  }

  willUpdate(changed) {
    if (changed.has("mode")) this.isSamFiring = this.mode !== "cheat";
    if (changed.has("matchId") && this.matchId) this.setupMatch();
  }

  get people() {
    const { portal, federated } = store.state.players;
    return { [portal?.playerId]: CAST.portal, [federated?.playerId]: CAST.federated };
  }

  setupMatch() {
    this.teardown();
    const { portal, federated } = store.state.players;
    this.priyaView = null;
    this.lastRejection = null;
    this.hasReportedEnd = false;
    this.priyaLink = new PlayerLink({
      role: "portal",
      matchId: this.matchId,
      token: portal.token,
      onView: (view) => this.onPriyaView(view),
      onRejection: (rejection) => this.onPriyaRejection(rejection),
      onTransportChange: (transport) => this.onPriyaTransport(transport),
    });
    this.samLink = new PlayerLink({
      role: "federated",
      matchId: this.matchId,
      token: federated.token,
      onTransportChange: (transport) => this.onSamTransport(transport),
    });
    this.priyaLink.connect();
    this.samLink.connect();
    this.autopilot = new Autopilot(this.samLink, { isFiringAllowed: () => this.isSamFiring });
    this.autopilot.start();
  }

  teardown() {
    clearInterval(this.moveTimer);
    this.autopilot?.stop();
    this.priyaLink?.close();
    this.samLink?.close();
  }

  onPriyaTransport(transport) {
    this.priyaTransport = transport;
    if (transport === "socket") activity.note("portal", "Priya's browser opens a live connection. From now on the server sends Priya a fresh picture of the match 64 times a second.", "ok");
  }

  onSamTransport(transport) {
    this.samTransport = transport;
    if (transport === "polling") {
      activity.note("federated", "Sam's live connection is refused: Sam's guest pass only works on arcade-hub.example, and this page is not that website. The demo falls back to ordinary requests for Sam, a few times a second.", "refused");
    }
  }

  onPriyaView(view) {
    this.priyaView = view;
    if (ENDED_STATES.includes(view.state) && !this.hasReportedEnd) {
      this.hasReportedEnd = true;
      this.autopilot?.stop();
      clearInterval(this.moveTimer);
      this.dispatchEvent(new CustomEvent("match-ended", { detail: view, bubbles: true, composed: true }));
    }
  }

  onPriyaRejection(rejection) {
    this.lastRejection = rejection;
    this.dispatchEvent(new CustomEvent("intent-rejected", { detail: rejection, bubbles: true, composed: true }));
  }

  render() {
    const view = this.priyaView;
    return html`<div class="layout">
      <div class="stage-focus" tabindex="0" @keydown=${this.handleKeyDown} @keyup=${this.handleKeyUp} @blur=${() => this.stopMoving()} aria-label="Arena. Use the arrow keys or WASD to move and Space to fire.">
        <ks-arena-canvas .view=${view} .people=${this.people} caption=${this.describeClock(view)}></ks-arena-canvas>
      </div>
      ${this.renderHud(view)}
      ${this.mode === "cheat" ? this.renderCheats(view) : this.renderControls(view)}
      ${this.lastRejection ? renderRefusalCard(this.lastRejection) : ""}
      ${this.lastIntent ? html`<details class="tech"><summary>What Priya's browser just sent</summary><div>
        <p>The browser never says "I moved" or "I hit Sam". It only sends a wish, called an <strong>intent</strong>. The server checks it against the rulebook on the next tick and decides what really happens.</p>
        <pre class="intent">${JSON.stringify(this.lastIntent, null, 2)}</pre></div></details>` : ""}
    </div>`;
  }

  describeClock(view) {
    if (!view || ENDED_STATES.includes(view.state)) return view ? `tick ${view.serverTick}` : "";
    const secondsLeft = Math.max(0, Math.round((view.endsAtTick - view.serverTick) / TICKS_PER_SECOND));
    return `tick ${view.serverTick} · ${Math.floor(secondsLeft / 60)}:${String(secondsLeft % 60).padStart(2, "0")} left`;
  }

  renderHud(view) {
    const self = view?.self;
    const sam = view?.visibleOpponents.find((opponent) => opponent.playerId === store.state.players.federated?.playerId);
    if (view && ENDED_STATES.includes(view.state)) return html`<div class="hud"><span>Match state: <strong>${view.state}</strong> at tick ${view.serverTick}</span></div>`;
    if (!self) return html`<div class="hud"><span class="working">Joining the match…</span></div>`;
    const isReloading = self.ammoInMagazine === 0 && view.serverTick < self.reloadReadyTick;
    return html`<div class="hud" aria-live="polite">
      <span>Priya <strong>${self.healthPoints}</strong> HP</span>
      <span>Ammo <strong>${isReloading ? "reloading…" : `${self.ammoInMagazine}`}</strong></span>
      <span>Sam ${sam ? html`<strong>${sam.healthPoints}</strong> HP` : html`<em>out of sight</em>`}</span>
      <span>Priya's link: <strong>${this.priyaTransport === "socket" ? "live socket" : this.priyaTransport ?? "…"}</strong></span>
      <span>Sam's link: <strong>${this.samTransport === "polling" ? "plain requests" : this.samTransport === "socket" ? "live socket" : "…"}</strong></span>
    </div>`;
  }

  renderControls(view) {
    const isActive = view?.state === "ActiveSimulation" && view.self?.healthPoints > 0;
    return html`<div class="controls">
      <div class="pad" role="group" aria-label="Move Priya">
        ${this.renderPadButton("up", "▲", 0, -1, isActive)}${this.renderPadButton("left", "◀", -1, 0, isActive)}
        ${this.renderPadButton("down", "▼", 0, 1, isActive)}${this.renderPadButton("right", "▶", 1, 0, isActive)}
      </div>
      <button class="fire" ?disabled=${!isActive} @click=${() => this.fire()}>Fire at Sam</button>
      <label><input type="checkbox" .checked=${this.isSamFiring} @change=${(event) => (this.isSamFiring = event.target.checked)}> Sam fights back</label>
      <span class="hint">${this.hint ?? "Click the arena, then use the arrow keys (or WASD) and Space. Aiming is automatic."}</span>
    </div>`;
  }

  renderPadButton(className, label, directionX, directionZ, isActive) {
    return html`<button class=${className} aria-label=${`Move ${className}`} ?disabled=${!isActive}
      @pointerdown=${() => this.startMoving(`pad-${className}`, directionX, directionZ)}
      @pointerup=${() => this.stopMoving(`pad-${className}`)} @pointerleave=${() => this.stopMoving(`pad-${className}`)}>${label}</button>`;
  }

  renderCheats(view) {
    const isActive = view?.state === "ActiveSimulation";
    return html`<div class="cheats">
      <div class="cheat"><strong>Teleport</strong><p>Jump ${TELEPORT_UNITS} units in one go, far beyond the speed limit.</p>
        <button class="danger" ?disabled=${!isActive} @click=${() => this.cheatTeleport()}>Teleport</button></div>
      <div class="cheat"><strong>Shoot from the past</strong><p>Claim the shot was aimed ${STALE_SHOT_TICKS} ticks (about 2 seconds) ago, when Sam stood somewhere else.</p>
        <button class="danger" ?disabled=${!isActive} @click=${() => this.cheatStaleShot()}>Send an old shot</button></div>
      <div class="cheat"><strong>Fake a hit</strong><p>Aim the opposite way but tell the server "I hit Sam".</p>
        <button class="danger" ?disabled=${!isActive} @click=${() => this.cheatFakeHit()}>Claim a hit</button></div>
      <div class="cheat"><strong>Rapid fire</strong><p>Send ${RAPID_FIRE_SHOTS} shots at the same instant, ignoring the pause between shots.</p>
        <button class="danger" ?disabled=${!isActive} @click=${() => this.cheatRapidFire()}>Fire ${RAPID_FIRE_SHOTS} at once</button></div>
    </div>`;
  }

  onKeyDown(event) {
    if (event.repeat) return;
    const direction = KEY_DIRECTIONS[event.code];
    if (direction) {
      event.preventDefault();
      this.startMoving(event.code, ...direction);
    } else if (FIRE_KEYS.has(event.code) && this.mode !== "cheat") {
      event.preventDefault();
      this.fire();
    }
  }

  onKeyUp(event) {
    if (KEY_DIRECTIONS[event.code]) this.stopMoving(event.code);
  }

  startMoving(source, directionX, directionZ) {
    if (this.mode === "cheat") return;
    this.heldDirections.add(JSON.stringify([source, directionX, directionZ]));
    this.stepOnce();
    clearInterval(this.moveTimer);
    this.moveTimer = setInterval(() => this.stepOnce(), MOVE_REPEAT_MS);
  }

  stopMoving(source) {
    if (source === undefined) this.heldDirections.clear();
    else this.heldDirections = new Set([...this.heldDirections].filter((entry) => JSON.parse(entry)[0] !== source));
    if (!this.heldDirections.size) clearInterval(this.moveTimer);
  }

  stepOnce() {
    const view = this.priyaView;
    if (!view?.self || view.state !== "ActiveSimulation" || view.self.healthPoints <= 0 || !this.heldDirections.size) return;
    let directionX = 0;
    let directionZ = 0;
    for (const entry of this.heldDirections) {
      const [, x, z] = JSON.parse(entry);
      directionX += x;
      directionZ += z;
    }
    const length = Math.hypot(directionX, directionZ) || 1;
    const dx = clampStep(view.self.x, (directionX / length) * STEP_UNITS);
    const dz = clampStep(view.self.z, (directionZ / length) * STEP_UNITS);
    this.lastMoveTick = view.serverTick;
    this.sendForPriya(moveFrame(view, dx, dz));
  }

  fire() {
    const view = this.priyaView;
    const target = nearestOpponent(view);
    if (!target) {
      this.hint = "Sam is out of sight. Move closer until Sam appears inside the dashed circle.";
      return;
    }
    if (!canFire(view)) {
      this.hint = "The blaster is cooling down or reloading. The browser waits rather than send a shot the server would refuse.";
      return;
    }
    if (view.serverTick < this.lastMoveTick + TICKS_AFTER_MOVE_BEFORE_FIRING) {
      this.hint = "Steady… waiting for the server to confirm Priya's last step before shooting.";
      return;
    }
    this.hint = null;
    this.sendForPriya(shotFrame(view, target));
  }

  cheatTeleport() {
    this.sendForPriya(moveFrame(this.priyaView, TELEPORT_UNITS, 0));
  }

  cheatRapidFire() {
    const view = this.priyaView;
    const target = this.cheatTarget(view);
    for (let shot = 0; shot < RAPID_FIRE_SHOTS; shot++) this.sendForPriya(shotFrame(view, target));
  }

  cheatStaleShot() {
    const view = this.priyaView;
    this.sendForPriya(shotFrame(view, this.cheatTarget(view), { clientViewTick: Math.max(0, view.serverTick - STALE_SHOT_TICKS) }));
  }

  cheatFakeHit() {
    const view = this.priyaView;
    const target = this.cheatTarget(view);
    const awayFromTarget = { x: view.self.x - target.x || -1, y: 0, z: view.self.z - target.z };
    this.sendForPriya(shotFrame(view, target, { rayOverride: awayFromTarget }));
  }

  cheatTarget(view) {
    const visible = nearestOpponent(view);
    if (visible) return visible;
    const self = view.self;
    return { playerId: store.state.players.federated.playerId, x: self.x + 10, y: self.y, z: self.z };
  }

  sendForPriya(frame) {
    this.lastIntent = frame;
    this.lastRejection = null;
    this.priyaLink?.send(frame);
  }
}

function clampStep(position, step) {
  return Math.round((Math.max(-ARENA_LIMIT_UNITS, Math.min(ARENA_LIMIT_UNITS, position + step)) - position) * 10) / 10;
}

customElements.define("ks-match-arena", KsMatchArena);
