import { html } from "/site/vendor/lit-core-3.2.1.min.js";
import { ChapterElement } from "./chapter-base.js";
import { createStudioAndRulebook, shipNextRelease } from "../keystone-operations.js";

const RELEASE_STAGES = [
  ["Staged", "Uploaded"],
  ["Published", "Signed"],
  ["FederatedLive", "Live everywhere"],
];
const TICKS_PER_SECOND = 64;

class KsChapterStudio extends ChapterElement {
  render() {
    const { ruleset, releases } = this.state;
    const latestRelease = releases.at(-1);
    return html`
      <p class="eyebrow">Chapter 1 of 6</p>
      <h2>A studio ships a game</h2>
      <p class="story"><strong>Nebula Studio</strong> has made an online arena game called <strong>Cyber Arena</strong>. Before anyone can play it, the studio must do two things: tell Keystone the rules of the game, and hand over the game's files. From then on, <strong>the server, not the players' browsers, decides what is allowed</strong>.</p>
      <div class="beats">
        ${this.renderBeat({
          step: 1,
          status: this.beatStatus(Boolean(ruleset), true),
          role: "developer",
          title: "Sign up and write the rulebook",
          body: html`<p>The studio creates an account, registers the game and approves a rulebook. Every number in it, from top speed to damage per hit, is checked by the server in every match.</p>`,
          controls: ruleset ? "" : this.renderButton("studio", "Create the studio and its rulebook", createStudioAndRulebook),
          result: html`${this.renderRefusal("studio")}${ruleset ? this.renderRulebook(ruleset) : ""}`,
        })}
        ${this.renderBeat({
          step: 2,
          status: this.beatStatus(releases.some((release) => release.state === "FederatedLive"), Boolean(ruleset)),
          role: "developer",
          title: "Ship version 2.4.1",
          body: html`<p>The studio uploads three files. Keystone fingerprints each one, so any copy that is changed on the way to a player is caught. The release then goes through three steps: <strong>uploaded</strong>, <strong>signed</strong> by the studio, and <strong>live</strong> for every partner website.</p>`,
          controls: releases.length ? "" : this.renderButton("ship", "Upload, sign and go live", shipNextRelease, { isDisabled: !ruleset }),
          result: html`${this.renderRefusal("ship")}${latestRelease ? this.renderRelease(latestRelease) : ""}`,
        })}
      </div>
      ${this.renderNext("studio", "partner", "The game is live. Next, a partner website wants to offer it to its own visitors.")}
    `;
  }

  renderRulebook({ rulesetId, stage, limits }) {
    const unitsPerSecond = Math.round(limits.maxUnitsPerMs * 1000);
    const hitsToWin = Math.ceil(limits.maxHealthPoints / limits.hitDamagePoints);
    return html`<div class="result">
      <p class="result-title">The rulebook · <span class="pill good">${stage}</span></p>
      <dl class="facts">
        <div class="fact"><dt>Top speed</dt><dd>${unitsPerSecond} units/s<small>${limits.maxUnitsPerMs} per millisecond</small></dd></div>
        <div class="fact"><dt>Health</dt><dd>${limits.maxHealthPoints} points<small>${limits.hitDamagePoints} damage per hit, so ${hitsToWin} hits</small></dd></div>
        <div class="fact"><dt>Pause between shots</dt><dd>${limits.weaponCooldownTicks} ticks<small>${Math.round((limits.weaponCooldownTicks / TICKS_PER_SECOND) * 1000)} ms at ${limits.tickRateHz} ticks/s</small></dd></div>
        <div class="fact"><dt>Magazine</dt><dd>${limits.ammoCapacity} shots<small>${(limits.reloadTicks / TICKS_PER_SECOND).toFixed(1)} s to reload</small></dd></div>
        <div class="fact"><dt>Can see</dt><dd>${limits.perceptionRangeUnits} units<small>opponents further away are hidden</small></dd></div>
        <div class="fact"><dt>Rewards</dt><dd>${limits.participationReward} / ${limits.eliminationReward} / ${limits.winnerBonus}<small>playing / knockout / winning</small></dd></div>
      </dl>
      <details class="tech"><summary>Under the hood</summary><div>
        <p>This is ruleset <code>${rulesetId}</code>, a <code>GameRuleset.Approved</code> record. Each limit is validated when the record is built (rule <code>RULESET_LIMIT_RANGE</code>) and the limits must agree with each other (<code>RULESET_CONSISTENCY</code>). Once a release uses it, it becomes <code>Bound</code> and can never change.</p>
        <pre>${JSON.stringify(limits, null, 2)}</pre>
      </div></details>
    </div>`;
  }

  renderRelease(release) {
    const reachedIndex = RELEASE_STAGES.findIndex(([state]) => state === release.state);
    return html`<div class="result">
      <p class="result-title">Version ${release.version}</p>
      <ol class="pipeline">
        ${RELEASE_STAGES.map(([, label], index) => html`<li class=${index <= reachedIndex ? "is-reached" : ""}>${index <= reachedIndex ? "✓" : ""} ${label}</li>`)}
      </ol>
      <dl class="facts" style="margin-top:12px">
        <div class="fact"><dt>Full version</dt><dd>${release.fullAssetCount} files<small>for Nebula's own website</small></dd></div>
        <div class="fact"><dt>Light version</dt><dd>${release.liteAssetCount} files<small>${release.liteBytes} bytes, for partner sites</small></dd></div>
      </dl>
      <details class="tech"><summary>Under the hood</summary><div>
        <p>The release is a <code>GameBundleResource</code> moving through <code>Staged → Published → FederatedLive</code>. Each file gets a SHA-256 digest and a <code>sha384-…</code> subresource integrity hash. The light set must be a dependency-complete subset of the full set and fit the 2 MB budget (rules <code>LITE_SUBSET</code>, <code>DEPENDENCY_COMPLETE</code>, <code>LITE_BUDGET</code>).</p>
        <p>Signature: <code>${release.releaseSignature ?? "pending"}</code></p>
      </div></details>
    </div>`;
  }
}

customElements.define("ks-chapter-studio", KsChapterStudio);
