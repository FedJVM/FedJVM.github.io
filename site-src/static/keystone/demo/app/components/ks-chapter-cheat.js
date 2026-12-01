import { html } from "/site/vendor/lit-core-3.2.1.min.js";
import { ChapterElement } from "./chapter-base.js";
import { activity } from "../activity.js";
import { findMatchForBoth } from "../keystone-operations.js";
import { humanizeRuleId } from "../rules-in-plain-english.js";
import { store } from "../story-state.js";
import "./ks-match-arena.js";

class KsChapterCheat extends ChapterElement {
  static properties = { ...ChapterElement.properties, strikes: { state: true } };

  constructor() {
    super();
    this.strikes = [];
  }

  render() {
    const { cheatMatchId, players } = this.state;
    const isQuarantined = Boolean(players.portal?.quarantined);
    return html`
      <p class="eyebrow">Chapter 5 of 6</p>
      <h2>Try to cheat</h2>
      <p class="story">A cheating program can make a browser send anything it likes. So let Priya try. Each button below sends a request that a hacked game might send. Watch the server refuse each one with a precise reason, and keep count: every refusal is recorded as <strong>evidence</strong>. After five, the referee stops the match.</p>
      ${cheatMatchId ? html`
        <div style="margin-top:20px"><ks-match-arena .matchId=${cheatMatchId} mode="cheat"
          @intent-rejected=${(event) => this.onStrike(event.detail)}
          @match-ended=${(event) => this.onMatchEnded(event.detail)}></ks-match-arena></div>
        ${this.renderStrikes(isQuarantined)}` : html`
        <div class="actions" style="margin-top:20px">
          ${this.renderButton("cheat-match", "Start a new match for Priya and Sam", () => this.startCheatMatch(), { isDisabled: !players.portal?.token })}
        </div>${this.renderRefusal("cheat-match")}`}
      ${this.renderNext("cheat", "moderator", "The match is frozen. A human moderator now reviews the evidence.")}
    `;
  }

  async startCheatMatch() {
    this.strikes = [];
    store.updatePlayer("portal", { quarantined: false });
    await findMatchForBoth();
    store.update({ cheatMatchId: store.state.players.portal.matchId });
  }

  onStrike(rejection) {
    this.strikes = [...this.strikes, rejection];
    activity.note("keystone", `The referee refuses Priya's move: ${humanizeRuleId(rejection.ruleId).toLowerCase()}. Strike ${this.strikes.length} is filed as evidence.`, "refused");
  }

  onMatchEnded(view) {
    if (view.state !== "QuarantinedVoid") return;
    store.updatePlayer("portal", { quarantined: true });
    activity.note("keystone", "Too many strikes. The referee stops the match, voids it so nobody is paid, and opens a case for a moderator.", "refused");
  }

  renderStrikes(isQuarantined) {
    return html`<div class="result">
      <p class="result-title">Evidence so far · ${this.strikes.length} strike${this.strikes.length === 1 ? "" : "s"}</p>
      ${this.strikes.length ? html`<ul class="files">${this.strikes.map((strike, index) => html`<li><span class="pill bad">#${index + 1}</span>${humanizeRuleId(strike.ruleId)}<span class="size">${strike.level}</span></li>`)}</ul>`
        : html`<p>No strikes yet. Pick a cheat above.</p>`}
      ${isQuarantined ? html`<div class="note">The match is now <strong>QuarantinedVoid</strong>: frozen, unpaid, and kept as evidence. Priya's case is waiting for a moderator.</div>` : ""}
      <details class="tech"><summary>Under the hood</summary><div>
        <p>Rejections at the <code>FIELD</code> and <code>AGGREGATE</code> levels are published on the rejections topic. <code>AntiCheatGovernor</code> counts them per player per match, attaches each as <code>CheatEvidence</code> with an anomaly score, and when the count reaches <code>rejections-before-quarantine</code> it opens a <code>VerdictCase</code> in the <code>Quarantined</code> stage and asks the arena to move the match to <code>QuarantinedVoid</code>. Permission and lifecycle refusals do not count as cheating.</p>
      </div></details>
    </div>`;
  }
}

customElements.define("ks-chapter-cheat", KsChapterCheat);
