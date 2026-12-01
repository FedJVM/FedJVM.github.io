import { canFire, distanceBetween, moveFrame, nearestOpponent, shotFrame } from "./player-link.js";

const THINK_INTERVAL_MS = 900;
const FIRE_CHANCE = 0.4;
const STROLL_UNITS = 6;
const PREFERRED_MIN_DISTANCE = 14;
const PREFERRED_MAX_DISTANCE = 36;
const ARENA_LIMIT_UNITS = 150;

export class Autopilot {
  constructor(link, { isFiringAllowed }) {
    this.link = link;
    this.isFiringAllowed = isFiringAllowed;
    this.timer = null;
    this.isThinking = false;
  }

  start() {
    this.stop();
    this.timer = setInterval(() => this.think(), THINK_INTERVAL_MS);
  }

  stop() {
    clearInterval(this.timer);
    this.timer = null;
  }

  async think() {
    if (this.isThinking) return;
    this.isThinking = true;
    try {
      const view = await this.link.refreshView();
      if (!view || view.state !== "ActiveSimulation" || view.self.healthPoints <= 0) return;
      const target = nearestOpponent(view);
      if (target && this.isFiringAllowed() && canFire(view) && Math.random() < FIRE_CHANCE) {
        await this.link.send(shotFrame(view, target));
        return;
      }
      const { dx, dz } = chooseStep(view.self, target);
      await this.link.send(moveFrame(view, dx, dz));
    } finally {
      this.isThinking = false;
    }
  }
}

function chooseStep(self, target) {
  if (!target) return randomStep(self);
  const distance = distanceBetween(self, target);
  const towardX = (target.x - self.x) / (distance || 1);
  const towardZ = (target.z - self.z) / (distance || 1);
  if (distance > PREFERRED_MAX_DISTANCE) return keepInside(self, towardX * STROLL_UNITS, towardZ * STROLL_UNITS);
  if (distance < PREFERRED_MIN_DISTANCE) return keepInside(self, -towardX * STROLL_UNITS, -towardZ * STROLL_UNITS);
  const side = Math.random() < 0.5 ? 1 : -1;
  return keepInside(self, -towardZ * STROLL_UNITS * side, towardX * STROLL_UNITS * side);
}

function randomStep(self) {
  const angle = Math.random() * Math.PI * 2;
  return keepInside(self, Math.cos(angle) * STROLL_UNITS, Math.sin(angle) * STROLL_UNITS);
}

function keepInside(self, dx, dz) {
  const clampedX = Math.max(-ARENA_LIMIT_UNITS, Math.min(ARENA_LIMIT_UNITS, self.x + dx)) - self.x;
  const clampedZ = Math.max(-ARENA_LIMIT_UNITS, Math.min(ARENA_LIMIT_UNITS, self.z + dz)) - self.z;
  return { dx: Math.round(clampedX * 10) / 10, dz: Math.round(clampedZ * 10) / 10 };
}
