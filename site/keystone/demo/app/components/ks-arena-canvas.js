import { LitElement, css, html } from "/site/vendor/lit-core-3.2.1.min.js";

const PIXELS_PER_UNIT = 5;
const GRID_SPACING_UNITS = 20;
const ARENA_HALF_SIZE_UNITS = 200;
const PERCEPTION_RANGE_UNITS = 80;
const PLAYER_RADIUS_PIXELS = 13;
const HEALTH_BAR_WIDTH_PIXELS = 38;
const MAX_HEALTH_POINTS = 100;
const TRACER_LIFETIME_MS = 260;
const FLOOR_TOP_COLOR = "#0f2740";
const FLOOR_BOTTOM_COLOR = "#081627";
const GRID_COLOR = "rgba(130, 187, 234, 0.10)";
const BOUNDARY_COLOR = "rgba(248, 152, 32, 0.55)";
const VISION_COLOR = "rgba(130, 187, 234, 0.35)";
const TRACER_COLOR = "#ffd166";
const ELIMINATED_COLOR = "#5b6b7c";

class KsArenaCanvas extends LitElement {
  static properties = {
    view: { attribute: false },
    people: { attribute: false },
    caption: {},
  };

  static styles = css`
    :host { display: block; }
    .stage { position: relative; overflow: hidden; border-radius: 14px; border: 1px solid var(--line); background: #081627; box-shadow: 0 20px 40px -30px rgb(0 0 0 / 0.8); }
    canvas { display: block; width: 100%; aspect-ratio: 16 / 10; }
    .caption { position: absolute; left: 12px; bottom: 10px; padding: 3px 10px; border-radius: 999px; background: rgb(0 0 0 / 0.45); color: #cfe0ef; font: 600 12px var(--mono); }
    .overlay { position: absolute; inset: 0; display: grid; place-items: center; padding: 20px; color: #e5edf5; text-align: center; font: 600 17px var(--sans); background: rgb(6 16 28 / 0.55); }
  `;

  constructor() {
    super();
    this.tracers = [];
    this.knownHitKeys = new Set();
  }

  firstUpdated() {
    this.canvas = this.renderRoot.querySelector("canvas");
    this.resizeObserver = new ResizeObserver(() => this.draw());
    this.resizeObserver.observe(this.canvas);
  }

  disconnectedCallback() {
    this.resizeObserver?.disconnect();
    cancelAnimationFrame(this.frameRequest);
    super.disconnectedCallback();
  }

  render() {
    return html`<div class="stage" role="img" aria-label=${this.describeScene()}>
      <canvas></canvas>
      <span class="caption">${this.caption ?? ""}</span>
      ${this.renderOverlay()}
    </div>`;
  }

  renderOverlay() {
    if (!this.view) return html`<div class="overlay">Connecting to the match…</div>`;
    if (this.view.state === "Settled") return html`<div class="overlay">Match over. The server has settled the result.</div>`;
    if (this.view.state === "QuarantinedVoid") return html`<div class="overlay">Match stopped by the referee and frozen as evidence.</div>`;
    return "";
  }

  describeScene() {
    const self = this.view?.self;
    if (!self) return "The arena is loading";
    const others = this.view.visibleOpponents.map((opponent) => `${this.nameOf(opponent.playerId)} with ${opponent.healthPoints} health`);
    return `You have ${self.healthPoints} health. Visible: ${others.join(", ") || "nobody"}.`;
  }

  updated() {
    this.collectTracers();
    this.draw();
  }

  nameOf(playerId) {
    return this.people?.[playerId]?.name ?? "Player";
  }

  collectTracers() {
    const hits = this.view?.recentHits ?? [];
    for (const hit of hits) {
      const key = `${this.view.serverTick}-${hit.attackerId}-${hit.targetId}`;
      const recentKey = `${hit.attackerId}-${hit.targetId}-${Math.floor(this.view.serverTick / 8)}`;
      if (this.knownHitKeys.has(recentKey)) continue;
      this.knownHitKeys.add(recentKey);
      this.tracers.push({ key, attackerId: hit.attackerId, targetId: hit.targetId, createdAt: performance.now() });
    }
    if (this.tracers.length) this.scheduleFrame();
  }

  scheduleFrame() {
    cancelAnimationFrame(this.frameRequest);
    this.frameRequest = requestAnimationFrame(() => this.draw());
  }

  draw() {
    if (!this.canvas) return;
    const pixelRatio = window.devicePixelRatio || 1;
    const width = this.canvas.clientWidth;
    const height = this.canvas.clientHeight;
    if (!width || !height) return;
    this.canvas.width = Math.round(width * pixelRatio);
    this.canvas.height = Math.round(height * pixelRatio);
    const context = this.canvas.getContext("2d");
    context.setTransform(pixelRatio, 0, 0, pixelRatio, 0, 0);
    this.drawFloor(context, width, height);
    const self = this.view?.self;
    if (!self) return;
    const toScreen = (x, z) => [width / 2 + (x - self.x) * PIXELS_PER_UNIT, height / 2 + (z - self.z) * PIXELS_PER_UNIT];
    this.drawGrid(context, width, height, self);
    this.drawBoundary(context, toScreen);
    this.drawVision(context, width, height);
    const positions = new Map([[self.playerId, self], ...this.view.visibleOpponents.map((opponent) => [opponent.playerId, opponent])]);
    this.drawTracers(context, positions, toScreen);
    for (const opponent of this.view.visibleOpponents) this.drawPlayer(context, opponent, toScreen(opponent.x, opponent.z), false);
    this.drawPlayer(context, self, toScreen(self.x, self.z), true);
  }

  drawFloor(context, width, height) {
    const gradient = context.createLinearGradient(0, 0, 0, height);
    gradient.addColorStop(0, FLOOR_TOP_COLOR);
    gradient.addColorStop(1, FLOOR_BOTTOM_COLOR);
    context.fillStyle = gradient;
    context.fillRect(0, 0, width, height);
  }

  drawGrid(context, width, height, self) {
    const spacing = GRID_SPACING_UNITS * PIXELS_PER_UNIT;
    const offsetX = (((width / 2 - self.x * PIXELS_PER_UNIT) % spacing) + spacing) % spacing;
    const offsetY = (((height / 2 - self.z * PIXELS_PER_UNIT) % spacing) + spacing) % spacing;
    context.strokeStyle = GRID_COLOR;
    context.lineWidth = 1;
    context.beginPath();
    for (let x = offsetX; x < width; x += spacing) {
      context.moveTo(x, 0);
      context.lineTo(x, height);
    }
    for (let y = offsetY; y < height; y += spacing) {
      context.moveTo(0, y);
      context.lineTo(width, y);
    }
    context.stroke();
  }

  drawBoundary(context, toScreen) {
    const [left, top] = toScreen(-ARENA_HALF_SIZE_UNITS, -ARENA_HALF_SIZE_UNITS);
    const [right, bottom] = toScreen(ARENA_HALF_SIZE_UNITS, ARENA_HALF_SIZE_UNITS);
    context.strokeStyle = BOUNDARY_COLOR;
    context.lineWidth = 2;
    context.strokeRect(left, top, right - left, bottom - top);
  }

  drawVision(context, width, height) {
    context.strokeStyle = VISION_COLOR;
    context.setLineDash([6, 6]);
    context.lineWidth = 1.5;
    context.beginPath();
    context.arc(width / 2, height / 2, PERCEPTION_RANGE_UNITS * PIXELS_PER_UNIT, 0, Math.PI * 2);
    context.stroke();
    context.setLineDash([]);
  }

  drawTracers(context, positions, toScreen) {
    const now = performance.now();
    this.tracers = this.tracers.filter((tracer) => now - tracer.createdAt < TRACER_LIFETIME_MS);
    for (const tracer of this.tracers) {
      const attacker = positions.get(tracer.attackerId);
      const target = positions.get(tracer.targetId);
      if (!attacker || !target) continue;
      const fade = 1 - (now - tracer.createdAt) / TRACER_LIFETIME_MS;
      context.strokeStyle = TRACER_COLOR;
      context.globalAlpha = fade;
      context.lineWidth = 3;
      context.beginPath();
      context.moveTo(...toScreen(attacker.x, attacker.z));
      context.lineTo(...toScreen(target.x, target.z));
      context.stroke();
      context.globalAlpha = 1;
    }
    if (this.tracers.length) this.scheduleFrame();
  }

  drawPlayer(context, player, [screenX, screenY], isSelf) {
    const person = this.people?.[player.playerId];
    const isEliminated = player.healthPoints <= 0;
    const color = isEliminated ? ELIMINATED_COLOR : person?.color ?? "#8899aa";
    if (isSelf && !isEliminated) {
      context.fillStyle = "rgba(255, 255, 255, 0.12)";
      context.beginPath();
      context.arc(screenX, screenY, PLAYER_RADIUS_PIXELS + 7, 0, Math.PI * 2);
      context.fill();
    }
    context.fillStyle = color;
    context.strokeStyle = "#ffffff";
    context.lineWidth = 2;
    context.beginPath();
    context.arc(screenX, screenY, PLAYER_RADIUS_PIXELS, 0, Math.PI * 2);
    context.fill();
    context.stroke();
    context.fillStyle = "#ffffff";
    context.font = "700 12px system-ui, sans-serif";
    context.textAlign = "center";
    context.textBaseline = "middle";
    context.fillText(isEliminated ? "✕" : person?.initials ?? "?", screenX, screenY + 0.5);
    this.drawHealthBar(context, screenX, screenY - PLAYER_RADIUS_PIXELS - 12, player.healthPoints);
    context.fillStyle = "#dbe7f2";
    context.font = "600 12px system-ui, sans-serif";
    context.textBaseline = "top";
    context.fillText(isSelf ? `${person?.name ?? "You"} (you)` : person?.name ?? "Opponent", screenX, screenY + PLAYER_RADIUS_PIXELS + 6);
    context.textAlign = "start";
    context.textBaseline = "alphabetic";
  }

  drawHealthBar(context, centerX, top, healthPoints) {
    const left = centerX - HEALTH_BAR_WIDTH_PIXELS / 2;
    context.fillStyle = "rgba(255, 255, 255, 0.18)";
    context.fillRect(left, top, HEALTH_BAR_WIDTH_PIXELS, 5);
    context.fillStyle = healthPoints > 50 ? "#4ade80" : healthPoints > 25 ? "#fbbf24" : "#f87171";
    context.fillRect(left, top, (HEALTH_BAR_WIDTH_PIXELS * Math.max(0, healthPoints)) / MAX_HEALTH_POINTS, 5);
  }
}

customElements.define("ks-arena-canvas", KsArenaCanvas);
