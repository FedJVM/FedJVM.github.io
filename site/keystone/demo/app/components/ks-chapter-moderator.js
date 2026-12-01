import { html } from "/site/vendor/lit-core-3.2.1.min.js";
import { ChapterElement } from "./chapter-base.js";
import { activity } from "../activity.js";
import { moderator, playerAccount } from "../keystone-operations.js";
import { explainRule, humanizeRuleId } from "../rules-in-plain-english.js";
import { store } from "../story-state.js";

const REPEATED_VIOLATIONS_CODE = "REPEATED_CONSTRAINT_VIOLATIONS";
const DECISIONS = {
  uphold: { label: "Uphold: Priya cheated", note: "Evidence reviewed in the FedJVM demo: repeated impossible moves.", outcome: "upheld" },
  overturn: { label: "Overturn: let Priya off", note: "Reviewed in the FedJVM demo and given the benefit of the doubt.", outcome: "overturned" },
};

class KsChapterModerator extends ChapterElement {
  static properties = {
    ...ChapterElement.properties,
    verdictCase: { state: true },
    profile: { state: true },
    history: { state: true },
  };

  render() {
    const portal = this.state.players.portal;
    const isReady = Boolean(portal?.quarantined);
    const decision = portal?.verdictDecision;
    return html`
      <p class="eyebrow">Chapter 6 of 6</p>
      <h2>The moderator decides</h2>
      <p class="story">The referee stopped the match, but it does not punish anyone on its own. <strong>Morgan</strong>, a Keystone moderator, opens the case file, reads the evidence, and decides. Priya can appeal while the case is open. Every step is written to a permanent audit trail.</p>
      ${isReady ? "" : html`<div class="locked-message">Finish chapter 5 so there is a case to review.</div>`}
      <div class="beats">
        ${this.renderBeat({
          step: 1,
          status: this.beatStatus(Boolean(this.verdictCase), isReady),
          role: "operator",
          title: "Open the case file",
          body: html`<p>Morgan lists the quarantined cases and opens Priya's.</p>`,
          controls: this.renderButton("case", this.verdictCase ? "Refresh the case" : "Open the case file", () => this.loadCase(), { isDisabled: !isReady, variant: this.verdictCase ? "secondary" : "" }),
          result: html`${this.renderRefusal("case")}${this.verdictCase ? this.renderCase(this.verdictCase) : ""}`,
        })}
        ${this.renderBeat({
          step: 2,
          status: this.beatStatus(Boolean(this.verdictCase?.isAppealRequested || decision), Boolean(this.verdictCase)),
          role: "portal",
          title: "Priya appeals (optional)",
          body: html`<p>Players see their own case, but not the full evidence or other players' data. Priya can ask for the decision to be looked at carefully.</p>`,
          controls: this.renderButton("appeal", "Priya appeals", () => this.appeal(), { isDisabled: !this.verdictCase || decision || this.verdictCase.isAppealRequested, variant: "secondary" }),
          result: this.renderRefusal("appeal"),
        })}
        ${this.renderBeat({
          step: 3,
          status: this.beatStatus(Boolean(decision), Boolean(this.verdictCase)),
          role: "operator",
          title: "Decide",
          body: html`<p>Upholding the verdict restricts Priya's account so it cannot join matches. Overturning it clears Priya. Either way the decision and its reason are recorded.</p>`,
          controls: decision ? "" : html`
            ${this.renderButton("uphold", DECISIONS.uphold.label, () => this.decide("uphold"), { isDisabled: !this.verdictCase, variant: "danger" })}
            ${this.renderButton("overturn", DECISIONS.overturn.label, () => this.decide("overturn"), { isDisabled: !this.verdictCase, variant: "secondary" })}`,
          result: html`${this.renderRefusal("uphold")}${this.renderRefusal("overturn")}${decision ? this.renderAftermath(decision) : ""}`,
        })}
      </div>
      ${decision ? this.renderFinale() : ""}
    `;
  }

  async loadCase() {
    const cases = await moderator.quarantines();
    const portal = this.state.players.portal;
    this.verdictCase = cases.find((candidate) => candidate.suspectId === portal.playerId && candidate.matchId === this.state.cheatMatchId)
      ?? cases.find((candidate) => candidate.suspectId === portal.playerId)
      ?? null;
    if (!this.verdictCase) activity.note("operator", "No open case for Priya was found. It may already have been decided.", "info");
  }

  async appeal() {
    await activity.perform("portal", "Priya appeals the verdict from Nebula Studio's website.", () => playerAccount.appeal("portal", this.verdictCase.verdictId));
    await this.loadCase();
  }

  async decide(decisionKey) {
    const decision = DECISIONS[decisionKey];
    const verdictId = this.verdictCase.verdictId;
    await activity.perform("operator", `Morgan decides to ${decisionKey} the verdict against Priya.`, async () => {
      this.verdictCase = await moderator.decide(verdictId, decisionKey, decision.note);
      this.profile = await playerAccount.profile("portal");
      const [verdictHistory, playerHistory] = await Promise.all([
        moderator.history("VERDICT", verdictId),
        moderator.history("PLAYER", this.state.players.portal.playerId),
      ]);
      this.history = [...verdictHistory, ...playerHistory].sort((first, second) => first.at.localeCompare(second.at));
    });
    store.updatePlayer("portal", { verdictDecision: decision.outcome });
  }

  renderCase(verdictCase) {
    return html`<div class="result">
      <p class="result-title">Case ${verdictCase.verdictId.slice(0, 18)}… · <span class="pill bad">${verdictCase.stage}</span>
        ${verdictCase.isAppealRequested ? html`<span class="pill warn">appeal requested</span>` : ""}</p>
      <ul class="files">${verdictCase.evidence.map((evidence) => html`<li>
        <span class="pill ${evidence.violationCode === REPEATED_VIOLATIONS_CODE ? "bad" : "warn"}">tick ${evidence.detectedAtTick}</span>
        <span><strong>${evidence.violationCode === REPEATED_VIOLATIONS_CODE ? "Too many strikes" : humanizeRuleId(evidence.violationCode)}</strong><br>
        <small style="color:var(--muted)">${evidence.violationCode === REPEATED_VIOLATIONS_CODE ? "The strike limit was reached, so the match was stopped." : explainRule(evidence.violationCode, evidence.detail)}</small></span>
        <span class="size">score ${evidence.anomalyScore.toFixed(2)}</span></li>`)}</ul>
      <details class="tech"><summary>Under the hood</summary><div>
        <p>This is a <code>VerdictCaseView</code>, the operator's projection of a <code>VerdictCase</code>. It contains the full evidence trail. Priya, asking through <code>GET /players/me/verdicts</code>, receives a <code>PlayerVerdictView</code> instead: the stage, the appeal flag and the review note, without evidence details.</p>
        <pre>${JSON.stringify(verdictCase.evidence.at(-1), null, 2)}</pre>
      </div></details>
    </div>`;
  }

  renderAftermath(decision) {
    const standing = this.profile?.standing ?? "…";
    return html`<div class="result">
      <p class="result-title">Outcome · <span class="pill ${decision === "upheld" ? "bad" : "good"}">verdict ${decision}</span> <span class="pill ${standing === "Active" ? "good" : "bad"}">Priya's account: ${standing}</span></p>
      ${decision === "upheld" ? html`<p>Priya's account is now restricted. See what happens if Priya tries to queue for another match:</p>
        ${this.renderButton("blocked-queue", "Priya tries to find a match", () => activity.perform("portal", "Priya, now restricted, tries to join another match.", () => playerAccount.tryToQueue("portal")), { variant: "secondary" })}
        ${this.renderRefusal("blocked-queue")}` : html`<p>Priya keeps an active account. The voided match still pays nobody, because a frozen match is never settled.</p>`}
      ${this.history?.length ? html`<p class="result-title" style="margin-top:14px">Audit trail</p>
        <ul class="files">${this.history.map((row) => html`<li><span class="pill">${row.resourceKind}</span>
          <span><strong>${row.intent}</strong> by <code>${row.actor}</code><br><small style="color:var(--muted)">${row.stateBefore} → ${row.stateAfter}</small></span>
          <span class="size">v${row.version}</span></li>`)}</ul>` : ""}
    </div>`;
  }

  renderFinale() {
    return html`<div class="next" style="display:block">
      <p style="font-size:1.1rem">That is the whole story.</p>
      <p style="font-weight:400;margin-top:6px">A studio set the rules, a partner website shared the game, two players on different sites met in one match, the server refused every impossible move, and a human made the final call with the evidence in front of them. Every one of those steps was a real request to this Keystone server.</p>
      <div class="actions"><a href="/tutorials/" style="font-weight:650">Do it yourself in the tutorials →</a><a href="/articles/the-server-is-the-referee/" style="font-weight:650">How the referee works →</a><a href="/api-reference/" style="font-weight:650">Browse the API →</a></div>
    </div>`;
  }
}

customElements.define("ks-chapter-moderator", KsChapterModerator);
