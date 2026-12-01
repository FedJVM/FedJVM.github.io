import { html } from "/site/vendor/lit-core-3.2.1.min.js";
import { ChapterElement } from "./chapter-base.js";
import { downloadGame, findMatchForBoth, issueGuestPassForSam, registerPriya } from "../keystone-operations.js";

class KsChapterPlayers extends ChapterElement {
  render() {
    const { portal, federated } = this.state.players;
    const hasBothAccounts = Boolean(portal?.token && federated?.token);
    const hasBothDownloads = Boolean(portal?.files && federated?.files);
    const isMatched = Boolean(portal?.matchId && federated?.matchId);
    return html`
      <p class="eyebrow">Chapter 3 of 6</p>
      <h2>Two players get ready</h2>
      <p class="story"><strong>Priya</strong> plays on Nebula Studio's own website. <strong>Sam</strong> is a member of Arcade Hub and plays there. They never visit the same website, yet Keystone will put them in the same match, under the same rules.</p>
      <div class="beats">
        ${this.renderBeat({
          step: 1,
          status: this.beatStatus(Boolean(portal?.token), true),
          role: "portal",
          title: "Priya creates an account",
          body: html`<p>Priya signs up with a name and a password. Keystone answers with a session token, a kind of wristband that proves who Priya is on every request.</p>`,
          controls: portal?.token ? "" : this.renderButton("priya", "Sign Priya up", registerPriya),
          result: this.renderRefusal("priya"),
        })}
        ${this.renderBeat({
          step: 2,
          status: this.beatStatus(Boolean(federated?.token), Boolean(portal?.token)),
          role: "federated",
          title: "Sam gets a guest pass from Arcade Hub",
          body: html`<p>Sam is already logged in on Arcade Hub, so there is no second sign-up. Arcade Hub vouches for Sam and Keystone issues a <strong>guest pass</strong> that only works on Arcade Hub's own website.</p>`,
          controls: federated?.token ? "" : this.renderButton("sam", "Issue Sam's guest pass", issueGuestPassForSam, { isDisabled: !portal?.token }),
          result: html`${this.renderRefusal("sam")}${federated?.boundOrigin ? html`<div class="note">Sam's pass is bound to <code>${federated.boundOrigin}</code>. If someone copied it to another website, Keystone would refuse it there (<code>ORIGIN_MISMATCH</code>).</div>` : ""}`,
        })}
        ${this.renderBeat({
          step: 3,
          status: this.beatStatus(hasBothDownloads, hasBothAccounts),
          role: null,
          title: "Both download the game",
          body: html`<p>Priya gets the full version. Sam gets the light version in Arcade Hub's colours. Each browser checks every file against the fingerprint Keystone published, so a tampered file would be caught before it runs.</p>`,
          controls: hasBothDownloads ? "" : this.renderButton("download", "Download and check the files", () => Promise.all([downloadGame("portal"), downloadGame("federated")]), { isDisabled: !hasBothAccounts }),
          result: html`${this.renderRefusal("download")}${hasBothDownloads ? html`<div class="result" style="display:grid;gap:14px;grid-template-columns:repeat(auto-fit,minmax(240px,1fr))">
            ${this.renderDownload("portal", portal)}${this.renderDownload("federated", federated)}
          </div>` : ""}`,
        })}
        ${this.renderBeat({
          step: 4,
          status: this.beatStatus(isMatched, hasBothDownloads),
          role: null,
          title: "Find a match",
          body: html`<p>Both press <strong>Find match</strong>. Each gets a ticket in the queue; Keystone pairs tickets for the same game, version and region with similar skill ratings.</p>`,
          controls: isMatched ? "" : this.renderButton("queue", "Find a match for both", findMatchForBoth, { isDisabled: !hasBothDownloads }),
          result: html`${this.renderRefusal("queue")}${isMatched ? html`<div class="note success">Matched! Priya and Sam are both in match <code>${portal.matchId.slice(0, 20)}…</code>.</div>` : ""}`,
        })}
      </div>
      ${this.renderNext("players", "match", "The match is about to start. You will play as Priya.")}
    `;
  }

  renderDownload(role, player) {
    const verifiedCount = player.files.filter((file) => file.isVerified).length;
    return html`<div>
      <p class="result-title">${this.renderWho(role)} · ${player.manifest.tier} v${player.manifest.version}</p>
      <ul class="files">${player.files.map((file) => html`<li>
        <span class="pill ${file.isVerified ? "good" : "bad"}">${file.isVerified ? "✓ genuine" : "✗ tampered"}</span>${file.assetId}<span class="size">${file.sizeBytes} B</span></li>`)}</ul>
      <p style="margin-top:8px;font-size:0.85rem;color:var(--muted)">${verifiedCount} of ${player.files.length} fingerprints match.${player.manifest.theme ? " Arcade Hub's theme is included." : ""}</p>
    </div>`;
  }
}

customElements.define("ks-chapter-players", KsChapterPlayers);
