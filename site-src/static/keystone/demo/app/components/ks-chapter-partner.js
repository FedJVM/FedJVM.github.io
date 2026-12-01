import { html } from "/site/vendor/lit-core-3.2.1.min.js";
import { ChapterElement } from "./chapter-base.js";
import { PARTNER_ORIGIN, applyAsPartner, approvePartner, brandPartnerSite, shipNextRelease } from "../keystone-operations.js";

const DEFAULT_PRIMARY_COLOR = "#00b39b";
const DEFAULT_GRAVITY = 0.9;
const GRAVITY_SLIDER_MIN = 0.25;
const GRAVITY_SLIDER_MAX = 4.5;

class KsChapterPartner extends ChapterElement {
  static properties = {
    ...ChapterElement.properties,
    primaryColor: { state: true },
    gravityMultiplier: { state: true },
  };

  constructor() {
    super();
    this.primaryColor = DEFAULT_PRIMARY_COLOR;
    this.gravityMultiplier = DEFAULT_GRAVITY;
  }

  render() {
    const { partner, partnerSettings, partnerNotices } = this.state;
    const standing = partnerSettings?.standing;
    const isActive = standing === "Active";
    const appliedColor = partnerSettings?.customization?.cssVariables?.["--ui-primary"];
    return html`
      <p class="eyebrow">Chapter 2 of 6</p>
      <h2>A partner website joins</h2>
      <p class="story"><strong>Arcade Hub</strong> runs a gaming community at <code>arcade-hub.example</code>. It would like to offer Cyber Arena to its members, in its own colours, without sending them anywhere else. Keystone calls a website like this a <strong>partner</strong>. Partners can restyle the game, but only within limits the studio set.</p>
      <div class="beats">
        ${this.renderBeat({
          step: 1,
          status: this.beatStatus(Boolean(partner), true),
          role: "partner",
          title: "Apply to become a partner",
          body: html`<p>Arcade Hub registers its web address. Keystone gives it a secret key and puts the application on hold until a moderator looks at it.</p>`,
          controls: partner ? "" : this.renderButton("apply", "Send the application", applyAsPartner),
          result: html`${this.renderRefusal("apply")}${partner ? html`<div class="result">
            <p class="result-title">Application · <span class="pill ${isActive ? "good" : "warn"}">${standing}</span></p>
            ${isActive ? "" : html`<p>While the application is <strong>Pending</strong>, Arcade Hub cannot change anything. Try it: the server will say no.</p>
              ${this.renderButton("early-brand", "Try to restyle the game anyway", () => brandPartnerSite({ primaryColor: this.primaryColor, gravityMultiplier: this.gravityMultiplier }), { variant: "secondary" })}
              ${this.renderRefusal("early-brand")}`}
            <details class="tech"><summary>Under the hood</summary><div>
              <p>Arcade Hub is now tenant <code>${partner.tenantId}</code>. The API key is shown exactly once; Keystone stores only its fingerprint. The origin must be an <code>https</code> host with no path or wildcard (<code>PARTNER_ORIGIN_FORMAT</code>) and the webhook address must not point at a private network (<code>EXTERNAL_URI_SAFETY</code>).</p>
            </div></details>
          </div>` : ""}`,
        })}
        ${this.renderBeat({
          step: 2,
          status: this.beatStatus(isActive, Boolean(partner)),
          role: "operator",
          title: "The moderator approves it",
          body: html`<p>Morgan, a Keystone moderator, approves the application. Arcade Hub immediately opens a live update line, so it hears about new releases the moment they happen.</p>`,
          controls: isActive ? "" : this.renderButton("approve", "Approve Arcade Hub", approvePartner, { isDisabled: !partner }),
          result: this.renderRefusal("approve"),
        })}
        ${this.renderBeat({
          step: 3,
          status: this.beatStatus(Boolean(appliedColor), isActive),
          role: "partner",
          title: "Restyle the game",
          body: html`<p>Pick Arcade Hub's colour and a gravity setting. Keystone accepts anything inside the platform's outer limits of <strong>0.25×</strong> to <strong>4×</strong>; drag past 4 to see the server refuse. When a match starts, the value is squeezed into the studio's own range of 0.5× to 2×, so the studio always has the last word.</p>`,
          controls: html`
            <label>Colour <input type="color" .value=${this.primaryColor} @input=${(event) => (this.primaryColor = event.target.value)}></label>
            <label>Gravity <input type="range" min=${GRAVITY_SLIDER_MIN} max=${GRAVITY_SLIDER_MAX} step="0.05" .value=${String(this.gravityMultiplier)} @input=${(event) => (this.gravityMultiplier = Number(event.target.value))}> <strong>${this.gravityMultiplier.toFixed(2)}×</strong></label>
            ${this.renderButton("brand", "Apply the style", () => brandPartnerSite({ primaryColor: this.primaryColor, gravityMultiplier: this.gravityMultiplier }), { isDisabled: !isActive })}`,
          result: html`${this.renderRefusal("brand")}${appliedColor ? this.renderPartnerPreview(partnerSettings) : ""}`,
        })}
        ${this.renderBeat({
          step: 4,
          status: this.beatStatus(partnerNotices.length > 0, Boolean(appliedColor)),
          role: "developer",
          title: "The studio ships an update",
          body: html`<p>Nebula Studio releases a patch. Watch Arcade Hub's live line: the news arrives on its own, with no page reload and no one checking for updates.</p>`,
          controls: this.renderButton("patch", "Ship the next version", shipNextRelease, { isDisabled: !appliedColor, variant: partnerNotices.length ? "secondary" : "" }),
          result: html`${this.renderRefusal("patch")}${this.renderLiveLine(partnerNotices)}`,
        })}
      </div>
      ${this.renderNext("partner", "players", "Arcade Hub is ready. Time to meet the players.")}
    `;
  }

  renderPartnerPreview(partnerSettings) {
    const customization = partnerSettings.customization;
    const color = customization.cssVariables["--ui-primary"];
    return html`<div class="result">
      <p class="result-title">How Arcade Hub now looks</p>
      <div style="border:1px solid var(--line);border-radius:12px;overflow:hidden;background:#090a10;color:#e8f0f7;max-width:440px">
        <div style="display:flex;gap:6px;align-items:center;padding:8px 10px;background:#1b1f2a;font:12px var(--mono);color:#9fb0c0">
          <span style="width:9px;height:9px;border-radius:50%;background:#ff5f57"></span><span style="width:9px;height:9px;border-radius:50%;background:#febc2e"></span><span style="width:9px;height:9px;border-radius:50%;background:#28c840"></span>
          <span style="margin-left:8px">${PARTNER_ORIGIN}/play</span></div>
        <div style="padding:16px">
          <div style="font:700 18px var(--sans);color:${color}">ARCADE HUB × CYBER ARENA</div>
          <div style="margin:10px 0;height:70px;border-radius:8px;background:linear-gradient(135deg, ${color}55, transparent),repeating-linear-gradient(90deg,#ffffff10 0 1px,transparent 1px 20px)"></div>
          <span style="display:inline-block;padding:6px 14px;border-radius:999px;background:${color};color:#090a10;font:700 13px var(--sans)">PLAY NOW</span>
          <span style="margin-left:10px;font:12px var(--sans);color:#9fb0c0">gravity ${customization.gravityMultiplier}×</span>
        </div>
      </div>
      <details class="tech"><summary>Under the hood</summary><div>
        <p>The change is a <code>TenantCustomizationSpec</code>. Colours must be plain CSS values (<code>CSS_VARIABLE_FORMAT</code>), gravity must sit inside the platform ceilings (<code>RULE_MODIFIER_RANGE</code>, checked by the <code>RuleModifiers</code> record) and is clamped into the ruleset's <code>PartnerTweakBounds</code> by <code>MatchRules.from</code> when a match is created, partners cannot replace authoritative slots such as the physics engine (<code>PROTECTED_SLOT</code>), and the artwork must fit a ${Math.round(customization.quotaBytes / 1024)} KB quota (<code>OVERLAY_QUOTA</code>).</p>
      </div></details>
    </div>`;
  }

  renderLiveLine(notices) {
    return html`<div class="result">
      <p class="result-title">Arcade Hub's live update line ${this.state.isPartnerLineOpen ? html`<span class="pill good">connected</span>` : html`<span class="pill">closed</span>`}</p>
      ${notices.length
        ? html`<ul class="files">${notices.slice(0, 4).map((notice) => html`<li><span class="pill good">new</span> Version <strong>${notice.version}</strong> is ${notice.kind === "WENT_LIVE" ? "live" : "retired"}<span class="size">${notice.lightweightBytes} B light update</span></li>`)}</ul>`
        : html`<p>Nothing yet. Releases that go live from now on will appear here instantly.</p>`}
      <details class="tech"><summary>Under the hood</summary><div>
        <p>The line is a server-sent events stream at <code>GET /api/v1/partners/{tenantId}/stream-updates</code>. Keystone also sends a signed webhook to Arcade Hub's server for each release; in this demo the address is fictional, so those deliveries fail and are retried with back-off.</p>
      </div></details>
    </div>`;
  }
}

customElements.define("ks-chapter-partner", KsChapterPartner);
