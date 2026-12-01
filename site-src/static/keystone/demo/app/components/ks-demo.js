import { LitElement, css, html } from "/site/vendor/lit-core-3.2.1.min.js";
import { activity } from "../activity.js";
import {
  applyAsPartner, approvePartner, brandPartnerSite, createStudioAndRulebook, downloadGame, findMatchForBoth,
  issueGuestPassForSam, listenForPartnerUpdates, registerPriya, shipNextRelease,
} from "../keystone-operations.js";
import { CHAPTERS, StoreConsumer, isChapterDone, isChapterOpen, store } from "../story-state.js";
import { demoStyles } from "./demo-styles.js";
import { renderRefusalCard } from "./chapter-base.js";
import "./ks-activity-feed.js";
import "./ks-chapter-studio.js";
import "./ks-chapter-partner.js";
import "./ks-chapter-players.js";
import "./ks-chapter-match.js";
import "./ks-chapter-cheat.js";
import "./ks-chapter-moderator.js";

const SKIP_AHEAD_STEPS = [
  createStudioAndRulebook,
  shipNextRelease,
  applyAsPartner,
  approvePartner,
  () => brandPartnerSite({ primaryColor: "#00b39b", gravityMultiplier: 0.9 }),
  registerPriya,
  issueGuestPassForSam,
  () => Promise.all([downloadGame("portal"), downloadGame("federated")]),
  findMatchForBoth,
];
const CHAPTER_ELEMENTS = {
  studio: html`<ks-chapter-studio></ks-chapter-studio>`,
  partner: html`<ks-chapter-partner></ks-chapter-partner>`,
  players: html`<ks-chapter-players></ks-chapter-players>`,
  match: html`<ks-chapter-match></ks-chapter-match>`,
  cheat: html`<ks-chapter-cheat></ks-chapter-cheat>`,
  moderator: html`<ks-chapter-moderator></ks-chapter-moderator>`,
};

class KsDemo extends StoreConsumer(LitElement) {
  static properties = { skipFailure: { state: true } };

  static styles = [demoStyles, css`
    .shell { display: grid; grid-template-columns: 230px minmax(0, 1fr) 360px; gap: 24px; align-items: start; }
    .chapters { position: sticky; top: 84px; display: grid; gap: 6px; }
    .chapters h2 { margin: 0 0 6px; color: var(--muted); font: 650 0.75rem var(--mono); letter-spacing: 0.08em; text-transform: uppercase; }
    .chapter-link { display: grid; grid-template-columns: 28px minmax(0, 1fr); gap: 10px; align-items: center; width: 100%; padding: 9px 10px; border-radius: 12px; background: transparent; color: var(--text); box-shadow: none; text-align: left; font-weight: 600; font-size: 0.92rem; }
    .chapter-link:hover:not(:disabled) { background: var(--surface-raised); }
    .chapter-link[aria-current="step"] { background: var(--surface); box-shadow: inset 0 0 0 1.5px var(--java-orange); }
    .chapter-link:disabled { opacity: 0.45; }
    .chapter-number { display: grid; place-items: center; width: 28px; height: 28px; border-radius: 50%; background: var(--surface-raised); color: var(--muted); font: 700 0.8rem var(--mono); }
    .chapter-link.is-done .chapter-number { background: var(--success-soft); color: var(--success); }
    .chapter-link[aria-current="step"] .chapter-number { background: var(--java-orange); color: #fff; }
    .chapter-tools { display: grid; gap: 8px; margin-top: 14px; padding-top: 14px; border-top: 1px solid var(--line); }
    .chapter-tools p { margin: 0; color: var(--muted); font-size: 0.82rem; }
    .stage { min-width: 0; padding: clamp(18px, 3vw, 30px); border: 1px solid var(--line); border-radius: 18px; background: color-mix(in srgb, var(--surface) 60%, var(--bg)); }
    ks-activity-feed { position: sticky; top: 84px; max-height: calc(100dvh - 110px); }
    @media (max-width: 1240px) {
      .shell { grid-template-columns: 220px minmax(0, 1fr); }
      ks-activity-feed { grid-column: 1 / -1; position: static; max-height: 560px; }
    }
    @media (max-width: 820px) {
      .shell { grid-template-columns: minmax(0, 1fr); }
      .chapters { position: static; grid-auto-flow: column; grid-auto-columns: minmax(170px, 1fr); overflow-x: auto; padding-bottom: 6px; }
      .chapters h2, .chapter-tools { display: none; }
    }
  `];

  updated() {
    if (this.state.partnerSettings?.standing === "Active" && !this.hasOpenedPartnerLine) this.openPartnerLine();
  }

  async openPartnerLine() {
    this.hasOpenedPartnerLine = true;
    store.update({ isPartnerLineOpen: true });
    try {
      await listenForPartnerUpdates();
    } catch {
      activity.note("partner", "Arcade Hub's live update line dropped.", "refused");
    } finally {
      store.update({ isPartnerLineOpen: false });
    }
  }

  render() {
    const { activeChapter } = this.state;
    return html`<div class="shell">
      <nav class="chapters" aria-label="Chapters">
        <h2>Chapters</h2>
        ${CHAPTERS.map((chapter, index) => html`<button class="chapter-link ${isChapterDone(chapter.id) ? "is-done" : ""}"
          aria-current=${activeChapter === chapter.id ? "step" : "false"} ?disabled=${!isChapterOpen(chapter.id)}
          @click=${() => this.openChapter(chapter.id)}>
          <span class="chapter-number">${isChapterDone(chapter.id) ? "✓" : index + 1}</span><span>${chapter.title}</span></button>`)}
        <div class="chapter-tools">
          <p>In a hurry? Let the demo do chapters 1 to 3 for you and jump straight into the match.</p>
          <button class="secondary" ?disabled=${Boolean(this.state.busyAction) || isChapterDone("players")} @click=${() => this.skipAhead()}>Skip to the match</button>
          ${this.skipFailure ? renderRefusalCard(this.skipFailure) : ""}
        </div>
      </nav>
      <section class="stage" aria-live="polite">${CHAPTER_ELEMENTS[activeChapter]}</section>
      <ks-activity-feed></ks-activity-feed>
    </div>`;
  }

  openChapter(chapterId) {
    store.update({ activeChapter: chapterId });
    this.scrollIntoView({ behavior: "smooth", block: "start" });
  }

  async skipAhead() {
    this.skipFailure = null;
    store.update({ busyAction: "skip" });
    activity.note("keystone", "Skipping ahead: running chapters 1 to 3 automatically.", "info");
    try {
      for (const step of this.remainingSkipSteps()) await step();
      store.update({ activeChapter: "match" });
    } catch (problem) {
      this.skipFailure = problem;
    } finally {
      store.update({ busyAction: null });
    }
  }

  remainingSkipSteps() {
    const { ruleset, releases, partner, partnerSettings, players } = this.state;
    const isDone = [
      Boolean(ruleset),
      releases.some((release) => release.state === "FederatedLive"),
      Boolean(partner),
      partnerSettings?.standing === "Active",
      Boolean(partnerSettings?.customization?.cssVariables?.["--ui-primary"]),
      Boolean(players.portal?.token),
      Boolean(players.federated?.token),
      Boolean(players.portal?.files && players.federated?.files),
      Boolean(players.portal?.matchId && players.federated?.matchId),
    ];
    return SKIP_AHEAD_STEPS.filter((step, index) => !isDone[index]);
  }
}

customElements.define("ks-demo", KsDemo);
