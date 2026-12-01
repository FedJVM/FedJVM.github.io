import { LitElement, css, html } from "/site/vendor/lit-core-3.2.1.min.js";
import { activity } from "../activity.js";
import { explainRule, humanizeRuleId } from "../rules-in-plain-english.js";
import { CAST } from "../story-state.js";
import { demoStyles } from "./demo-styles.js";

const VISIBLE_ENTRIES = 60;
const TONE_ICONS = { working: "…", ok: "✓", refused: "✕", info: "•" };

class KsActivityFeed extends LitElement {
  static properties = { entries: { state: true }, isShowingRequests: { state: true } };

  static styles = [demoStyles, css`
    :host { display: flex; flex-direction: column; min-height: 0; border: 1px solid var(--line); border-radius: 16px; background: var(--surface); }
    header { padding: 14px 16px 10px; border-bottom: 1px solid var(--line); }
    header h2 { margin: 0; font-size: 1.05rem; }
    header p { margin: 2px 0 8px; color: var(--muted); font-size: 0.85rem; }
    .list { flex: 1; min-height: 0; margin: 0; padding: 6px 0; overflow-y: auto; list-style: none; }
    .entry { display: grid; grid-template-columns: 28px minmax(0, 1fr); gap: 10px; padding: 10px 16px; border-bottom: 1px solid var(--line); font-size: 0.9rem; }
    .entry:last-child { border-bottom: 0; }
    .text { margin: 0; }
    .meta { display: flex; flex-wrap: wrap; align-items: center; gap: 6px; margin-top: 4px; color: var(--muted); font-size: 0.75rem; }
    .tone { display: inline-grid; place-items: center; width: 18px; height: 18px; border-radius: 50%; font-size: 0.7rem; font-weight: 700; }
    .tone-ok { background: var(--success-soft); color: var(--success); }
    .tone-refused { background: var(--danger-soft); color: var(--danger); }
    .tone-working { background: var(--warn-soft); color: var(--warn); }
    .tone-info { background: var(--blue-soft); color: var(--link); }
    .why { margin: 6px 0 0; padding: 6px 10px; border-radius: 8px; background: var(--danger-soft); font-size: 0.84rem; }
    .calls { display: grid; gap: 4px; margin: 8px 0 0; padding: 0; list-style: none; }
    .calls details { border-radius: 8px; background: var(--surface-raised); font: 0.75rem/1.45 var(--mono); }
    .calls summary { display: flex; flex-wrap: wrap; gap: 6px; padding: 5px 8px; cursor: pointer; overflow-wrap: anywhere; }
    .calls pre { margin: 0; padding: 6px 8px 8px; max-height: 220px; overflow: auto; white-space: pre-wrap; overflow-wrap: anywhere; }
    .status { font-weight: 700; }
    .status-ok { color: var(--success); }
    .status-bad { color: var(--danger); }
    .empty { padding: 18px 16px; color: var(--muted); font-size: 0.9rem; }
  `];

  constructor() {
    super();
    this.entries = activity.entries;
    this.isShowingRequests = false;
  }

  connectedCallback() {
    super.connectedCallback();
    this.unsubscribe = activity.subscribe((entries) => (this.entries = entries));
  }

  disconnectedCallback() {
    this.unsubscribe?.();
    super.disconnectedCallback();
  }

  render() {
    return html`
      <header>
        <h2>What just happened</h2>
        <p>Newest first. Every line is a real request to this Keystone server.</p>
        <label><input type="checkbox" .checked=${this.isShowingRequests} @change=${(event) => (this.isShowingRequests = event.target.checked)}> Show the HTTP requests</label>
      </header>
      ${this.entries.length ? html`<ol class="list" aria-live="polite">${this.entries.slice(0, VISIBLE_ENTRIES).map((entry) => this.renderEntry(entry))}</ol>`
        : html`<p class="empty">Nothing yet. Press a button in chapter 1 and the story will start here.</p>`}
    `;
  }

  renderEntry(entry) {
    const person = CAST[entry.actor] ?? CAST.keystone;
    return html`<li class="entry">
      <span class="avatar" style="--role-color:${person.color}" title=${person.name}>${person.initials}</span>
      <div>
        <p class="text">${entry.text}</p>
        ${entry.problem ? html`<p class="why"><strong>${humanizeRuleId(entry.problem.ruleId)}:</strong> ${explainRule(entry.problem.ruleId, entry.problem.message)}</p>` : ""}
        <div class="meta"><span class="tone tone-${entry.tone}">${TONE_ICONS[entry.tone]}</span>${person.name} · ${entry.at.toLocaleTimeString([], { hour12: false })}${entry.calls.length ? ` · ${entry.calls.length} request${entry.calls.length === 1 ? "" : "s"}` : ""}</div>
        ${this.isShowingRequests && entry.calls.length ? html`<ul class="calls">${entry.calls.map((call) => this.renderCall(call))}</ul>` : ""}
      </div>
    </li>`;
  }

  renderCall(call) {
    const isOk = call.status < 400;
    return html`<li><details>
      <summary><span class="status ${isOk ? "status-ok" : "status-bad"}">${call.status}</span><span>${call.method} ${call.path}</span><span style="color:var(--muted)">${call.elapsedMs} ms · ${call.credential}</span></summary>
      ${call.requestBody !== undefined ? html`<pre>Request body\n${abbreviate(call.requestBody)}</pre>` : ""}
      <pre>Response\n${abbreviate(call.responseBody)}</pre>
    </details></li>`;
  }
}

function abbreviate(value) {
  return JSON.stringify(value, (key, fieldValue) => (key === "contentBase64" ? `${String(fieldValue).slice(0, 16)}…` : fieldValue), 2);
}

customElements.define("ks-activity-feed", KsActivityFeed);
