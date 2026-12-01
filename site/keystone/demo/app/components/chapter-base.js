import { LitElement, html } from "/site/vendor/lit-core-3.2.1.min.js";
import { CAST, StoreConsumer, isChapterDone, store } from "../story-state.js";
import { explainLevel, explainRule, humanizeRuleId } from "../rules-in-plain-english.js";
import { demoStyles } from "./demo-styles.js";

export class ChapterElement extends StoreConsumer(LitElement) {
  static properties = { refusals: { state: true } };
  static styles = demoStyles;

  constructor() {
    super();
    this.refusals = {};
  }

  get busyAction() {
    return this.state.busyAction;
  }

  isBusy(actionKey) {
    return this.state.busyAction === actionKey;
  }

  get isAnythingBusy() {
    return Boolean(this.state.busyAction);
  }

  async run(actionKey, action) {
    this.refusals = { ...this.refusals, [actionKey]: null };
    store.update({ busyAction: actionKey });
    try {
      return await action();
    } catch (problem) {
      this.refusals = { ...this.refusals, [actionKey]: problem };
      return undefined;
    } finally {
      store.update({ busyAction: null });
    }
  }

  renderWho(role) {
    const person = CAST[role];
    return html`<span class="who" style="--role-color:${person.color}"><span class="avatar">${person.initials}</span>${person.name}</span>`;
  }

  renderBeat({ step, status, role, title, body, controls, result }) {
    return html`
      <section class="beat is-${status}" data-step=${step} aria-label=${`Step ${step}: ${title}`}>
        <div class="beat-head">${role ? this.renderWho(role) : ""}<h3>${title}</h3></div>
        ${body}
        ${status === "locked" ? "" : html`<div class="actions">${controls}</div>`}
        ${result ?? ""}
      </section>`;
  }

  renderButton(actionKey, label, action, { isDisabled = false, variant = "" } = {}) {
    if (this.isBusy(actionKey)) return html`<span class="working">Working…</span>`;
    return html`<button class=${variant} ?disabled=${isDisabled || this.isAnythingBusy} @click=${() => this.run(actionKey, action)}>${label}</button>`;
  }

  renderRefusal(actionKey) {
    const problem = this.refusals[actionKey];
    if (!problem) return "";
    return renderRefusalCard(problem);
  }

  beatStatus(isDone, isReady) {
    if (isDone) return "done";
    return isReady ? "current" : "locked";
  }

  renderNext(chapterId, nextChapterId, label) {
    if (!isChapterDone(chapterId)) return "";
    return html`<div class="next"><p>${label}</p>
      <button @click=${() => store.update({ activeChapter: nextChapterId })}>Next chapter →</button></div>`;
  }
}

export function renderRefusalCard({ ruleId, level, message, detail }) {
  const reason = detail ?? message;
  return html`<div class="refusal" role="status">
    <strong>Refused: ${humanizeRuleId(ruleId)}</strong>
    <p>${explainRule(ruleId, reason)}</p>
    <p class="technical">Rule <code>${ruleId ?? "unknown"}</code>${level ? html` · level <code>${level}</code> (${explainLevel(level)})` : ""} · server said: “${reason}”</p>
  </div>`;
}
