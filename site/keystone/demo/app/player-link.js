import { ApiProblem, KEYSTONE_ORIGIN } from "./api.js";
import { fetchPlayerView, submitIntent } from "./keystone-operations.js";

const VIEW_POLL_MS = 110;
export const ENDED_STATES = ["Settled", "QuarantinedVoid"];

export class PlayerLink {
  constructor({ role, matchId, token, onView, onRejection, onTransportChange }) {
    Object.assign(this, { role, matchId, token, onView, onRejection, onTransportChange });
    this.view = null;
    this.viewReceivedAt = 0;
    this.socket = null;
    this.pollTimer = null;
    this.isClosed = false;
  }

  connect() {
    const socketOrigin = KEYSTONE_ORIGIN.replace(/^http/, "ws");
    const socket = new WebSocket(`${socketOrigin}/ws/arena/${this.matchId}?token=${encodeURIComponent(this.token)}`);
    let hasOpened = false;
    socket.onopen = () => {
      hasOpened = true;
      this.socket = socket;
      this.onTransportChange?.("socket");
    };
    socket.onmessage = (message) => this.receive(JSON.parse(message.data));
    socket.onclose = () => {
      this.socket = null;
      if (!this.isClosed && !hasOpened) {
        this.onTransportChange?.("polling");
        this.startPolling();
      }
    };
  }

  close() {
    this.isClosed = true;
    this.socket?.close();
    this.socket = null;
    clearInterval(this.pollTimer);
  }

  get isSocketOpen() {
    return this.socket?.readyState === WebSocket.OPEN;
  }

  get hasEnded() {
    return ENDED_STATES.includes(this.view?.state);
  }

  async refreshView() {
    const view = await fetchPlayerView(this.role, this.matchId);
    if (view) this.applyView(view);
    return view;
  }

  startPolling() {
    clearInterval(this.pollTimer);
    this.pollTimer = setInterval(async () => {
      if (this.hasEnded) {
        clearInterval(this.pollTimer);
        return;
      }
      await this.refreshView();
    }, VIEW_POLL_MS);
  }

  receive(message) {
    if (message.type === "view") this.applyView(message.payload);
    else if (message.type === "rejection") this.onRejection?.(message.payload);
  }

  applyView(view) {
    this.view = view;
    this.viewReceivedAt = performance.now();
    this.onView?.(view);
  }

  async send(frame) {
    if (this.isSocketOpen) {
      this.socket.send(JSON.stringify(frame));
      return;
    }
    try {
      await submitIntent(this.role, this.matchId, frame);
    } catch (problem) {
      if (problem instanceof ApiProblem) {
        this.onRejection?.({ ruleId: problem.ruleId, level: problem.level, detail: problem.message });
      }
    }
  }
}

export function canFire(view) {
  const self = view?.self;
  if (!self || view.state !== "ActiveSimulation" || self.healthPoints <= 0) return false;
  const isReloading = self.ammoInMagazine === 0 && view.serverTick < self.reloadReadyTick;
  return !isReloading && view.serverTick >= self.nextAllowedFireTick;
}

export function nearestOpponent(view) {
  const self = view?.self;
  if (!self) return null;
  const living = view.visibleOpponents.filter((opponent) => opponent.healthPoints > 0);
  return living.sort((first, second) => distanceBetween(self, first) - distanceBetween(self, second))[0] ?? null;
}

export function distanceBetween(first, second) {
  return Math.hypot(first.x - second.x, first.z - second.z);
}

export function moveFrame(view, dx, dz) {
  return baseFrame(view, { dx, dz });
}

export function shotFrame(view, target, { clientViewTick = view.serverTick, rayOverride = null } = {}) {
  const self = view.self;
  const ray = rayOverride ?? { x: target.x - self.x, y: target.y - self.y, z: target.z - self.z };
  return {
    ...baseFrame(view, {}),
    clientViewTick,
    aimYawDegrees: (Math.atan2(ray.z, ray.x) * 180) / Math.PI,
    firesWeapon: true,
    targetPlayerId: target.playerId,
    rayDirectionX: ray.x,
    rayDirectionY: ray.y,
    rayDirectionZ: ray.z,
  };
}

function baseFrame(view, { dx = 0, dz = 0 }) {
  return {
    clientViewTick: view.serverTick,
    dx,
    dy: 0,
    dz,
    aimYawDegrees: view.self.aimYawDegrees,
    aimPitchDegrees: 0,
    firesWeapon: false,
  };
}
