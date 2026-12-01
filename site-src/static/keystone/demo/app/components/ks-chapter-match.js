import { html } from "/site/vendor/lit-core-3.2.1.min.js";
import { ChapterElement } from "./chapter-base.js";
import { findMatchForBoth, settleUp } from "../keystone-operations.js";
import { CAST, store } from "../story-state.js";
import "./ks-match-arena.js";

const SETTLEMENT_POLL_MS = 300;
const SETTLEMENT_POLL_ATTEMPTS = 12;

class KsChapterMatch extends ChapterElement {
  render() {
    const { players, finishedMatch } = this.state;
    const matchId = players.portal?.matchId;
    return html`
      <p class="eyebrow">Chapter 4 of 6</p>
      <h2>Play the match</h2>
      <p class="story">You are <strong>Priya</strong>. <strong>Sam</strong> is played by a small autopilot in this page. Knock Sam out with four hits. While you play, notice what your browser actually sends: not "I moved" or "I hit", only <strong>wishes</strong>. The server runs the real game 64 times a second and decides what happens.</p>
      ${finishedMatch ? this.renderResults(finishedMatch) : matchId ? html`
        <div style="margin-top:20px"><ks-match-arena .matchId=${matchId} mode="fair" @match-ended=${(event) => this.onMatchEnded(event.detail)}></ks-match-arena></div>
        <details class="tech"><summary>Under the hood</summary><div>
          <p>Each key press becomes a <code>RawIntentFrame</code> (movement deltas, aim, whether the weapon fires, the tick the player was looking at). It is lifted into a <code>ValidatedPlayerIntent</code>, queued, and applied by <code>AuthoritativeArenaGovernor</code> on the next tick of the <code>MatchClock</code>. Hits are checked by rewinding Sam's hitbox to the tick Priya saw (lag compensation, up to 16 ticks) and casting a ray against it.</p>
          <p>Each player receives a <code>PlayerMatchView</code>: their own full state, but opponents only within an 80-unit perception range. That is why Sam vanishes when far away: the data is never sent, so a wallhack has nothing to reveal.</p>
        </div></details>` : html`<div class="locked-message">Finish chapter 3 to get Priya and Sam into a match.</div>`}
      ${this.renderRefusal("settle")}
      ${this.renderNext("match", "cheat", "Fair play works. Now see what happens when Priya tries to cheat.")}
    `;
  }

  async onMatchEnded(view) {
    if (view.state !== "Settled") {
      store.update({ finishedMatch: { view, royalties: null } });
      return;
    }
    await this.run("settle", async () => {
      const royalties = await this.waitForSettlement(view.matchId);
      store.update({ finishedMatch: { view, royalties } });
    });
  }

  async waitForSettlement(matchId) {
    let royalties = null;
    for (let attempt = 0; attempt < SETTLEMENT_POLL_ATTEMPTS; attempt++) {
      royalties = await settleUp();
      if (royalties.entries.some((entry) => entry.matchId === matchId)) return royalties;
      await new Promise((resolve) => setTimeout(resolve, SETTLEMENT_POLL_MS));
    }
    return royalties;
  }

  renderResults({ view, royalties }) {
    const { portal, federated } = this.state.players;
    const nameOf = (playerId) => (playerId === portal.playerId ? CAST.portal : playerId === federated.playerId ? CAST.federated : { name: "Player" });
    const winner = view.outcome.find((placement) => placement.rank === 1);
    const royalty = royalties?.entries.find((entry) => entry.matchId === view.matchId);
    if (view.state !== "Settled") {
      return html`<div class="result" style="margin-top:20px"><p>This match was stopped by the referee. Start a fresh one to play fairly.</p>
        ${this.renderButton("replay", "Start a new match", async () => { store.update({ finishedMatch: null }); await findMatchForBoth(); })}</div>`;
    }
    return html`<div class="result" style="margin-top:20px">
      <p class="result-title">Final result</p>
      <h3 style="margin-bottom:12px">${nameOf(winner?.playerId).name} wins${winner?.eliminations ? " by knockout" : " on points"}.</h3>
      <dl class="facts">
        ${view.outcome.map((placement) => html`<div class="fact"><dt>#${placement.rank} ${nameOf(placement.playerId).name}</dt>
          <dd>+${placement.rewardUnits} coins<small>${placement.eliminations} knockout${placement.eliminations === 1 ? "" : "s"}, ${placement.remainingHealth} HP left</small></dd></div>`)}
        ${royalty ? html`<div class="fact"><dt>Arcade Hub</dt><dd>+${royalty.royaltyUnits} coins<small>${Math.round(royalties.royaltyRate * 100)}% royalty on ${royalty.rewardBaseUnits} earned by players it brought</small></dd></div>` : ""}
      </dl>
      <p style="margin-top:12px">Wallets now: Priya <strong>${portal.inventory?.currencyUnits ?? "…"}</strong> coins, Sam <strong>${federated.inventory?.currencyUnits ?? "…"}</strong> coins. Everyone started with 100.</p>
      <details class="tech"><summary>Under the hood</summary><div>
        <p>When one player is left, the match moves from <code>ActiveSimulation</code> to <code>Settled</code> and a <code>MatchSettledEvent</code> is published. <code>EconomyLedgerGovernor</code> credits each player exactly what the ruleset's <code>RewardPolicy</code> grants (50 for playing, 100 per knockout, 150 for winning) in one transaction, guarded by <code>MATCH_SETTLED_ONCE</code>, and credits the partner its royalty on the rewards of the players it brought.</p>
      </div></details>
    </div>`;
  }
}

customElements.define("ks-chapter-match", KsChapterMatch);
