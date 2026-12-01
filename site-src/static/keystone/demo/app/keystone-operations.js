import { activity } from "./activity.js";
import { API_ROOT, call, credentials, keystoneFetch } from "./api.js";
import { store } from "./story-state.js";

export const PARTNER_ORIGIN = "https://arcade-hub.example";
export const REGION = "ap-south-1";
const MAJOR_MINOR = "2.4";
const TICKET_POLL_MS = 400;
const INTEGRITY_ALGORITHM = "SHA-384";
const PORTAL_PASSWORD = "correct-horse-battery";

const developerAuth = () => credentials.developer(store.state.developer.apiKey);
const partnerAuth = () => credentials.partner(store.state.partner.apiKey);
const operatorAuth = () => credentials.operator(store.state.operatorKey);
const playerAuth = (role) => credentials.player(store.state.players[role].token);
const releasePath = (bundleId) => `/games/${store.state.gameId}/releases/${bundleId}`;

export function createStudioAndRulebook() {
  return activity.perform("developer", "Nebula Studio signs up, registers its game Cyber Arena, and writes the rulebook the server will enforce.", async () => {
    const developer = await call("POST", "/developers", { body: { displayName: "Nebula Studio" } });
    store.update({ developer });
    const gameId = `cyber-arena-${store.state.runSuffix}`;
    await call("POST", "/games", { body: { gameId, title: "Cyber Arena" }, headers: developerAuth() });
    const draft = await call("POST", `/games/${gameId}/rulesets`, { body: {}, headers: developerAuth() });
    const ruleset = await call("POST", `/games/${gameId}/rulesets/${draft.rulesetId}/approve`, { headers: developerAuth() });
    store.update({ gameId, ruleset, nextPatch: 1 });
  });
}

export function shipNextRelease() {
  const version = `${MAJOR_MINOR}.${store.state.nextPatch}`;
  return activity.perform("developer", `Nebula Studio uploads version ${version}, signs it, and makes it live for every partner website.`, async () => {
    const staged = await call("POST", `/games/${store.state.gameId}/releases`, {
      body: { version, rulesetId: store.state.ruleset.rulesetId, assets: sampleAssets(version) },
      headers: developerAuth(),
    });
    store.update({ nextPatch: store.state.nextPatch + 1 });
    await refreshReleases();
    await call("POST", `${releasePath(staged.bundleId)}/sign`, { headers: developerAuth() });
    await refreshReleases();
    await call("POST", `${releasePath(staged.bundleId)}/go-live`, { headers: developerAuth() });
    await refreshReleases();
    return version;
  });
}

export async function refreshReleases() {
  const releases = await call("GET", `/games/${store.state.gameId}/releases`, { headers: developerAuth() });
  store.update({ releases });
}

export function liveVersion() {
  return store.state.releases.filter((release) => release.state === "FederatedLive").at(-1)?.version;
}

export function applyAsPartner() {
  return activity.perform("partner", "Arcade Hub applies to host the game on its own website, arcade-hub.example.", async () => {
    const partner = await call("POST", "/partners", {
      body: { partnerName: "Arcade Hub", origin: PARTNER_ORIGIN, webhookUri: `${PARTNER_ORIGIN}/webhooks/keystone` },
    });
    store.update({ partner });
    await refreshPartnerSettings();
  });
}

export function approvePartner() {
  return activity.perform("operator", "Morgan, the Keystone moderator, checks Arcade Hub's application and approves it.", async () => {
    await call("POST", `/operator/partners/${store.state.partner.tenantId}/activate`, { headers: operatorAuth() });
    await refreshPartnerSettings();
  });
}

export function brandPartnerSite({ primaryColor, gravityMultiplier }) {
  return activity.perform("partner", `Arcade Hub restyles the game in its own colour and sets gravity to ${gravityMultiplier}×.`, async () => {
    const partnerSettings = await call("PUT", `/partners/${store.state.partner.tenantId}/customization`, {
      body: {
        tier: "LITE",
        spriteOverrides: { CLAN_BANNER_SPRITE: `${PARTNER_ORIGIN}/assets/neon-banner.png` },
        cssVariables: { "--ui-primary": primaryColor, "--ui-surface": "#090a10" },
        gravityMultiplier,
        matchDurationSeconds: 300,
        estimatedOverlayBytes: 48000,
      },
      headers: partnerAuth(),
    });
    store.update({ partnerSettings });
  });
}

export async function refreshPartnerSettings() {
  const partnerSettings = await call("GET", `/partners/${store.state.partner.tenantId}`, { headers: partnerAuth() });
  store.update({ partnerSettings });
}

export async function listenForPartnerUpdates(signal) {
  const response = await keystoneFetch(`${API_ROOT}/partners/${store.state.partner.tenantId}/stream-updates`, { headers: partnerAuth(), signal });
  activity.note("partner", "Arcade Hub opens a live update line to Keystone. New releases will now arrive the moment they go live.", response.ok ? "ok" : "refused");
  const reader = response.body.pipeThrough(new TextDecoderStream()).getReader();
  let buffered = "";
  for (;;) {
    const { value, done } = await reader.read();
    if (done) return;
    buffered += value;
    const events = buffered.split("\n\n");
    buffered = events.pop();
    for (const rawEvent of events) {
      const data = rawEvent.split("\n").filter((line) => line.startsWith("data:")).map((line) => line.slice(5)).join("");
      if (!data) continue;
      const notice = JSON.parse(data);
      store.update({ partnerNotices: [notice, ...store.state.partnerNotices] });
      activity.note("partner", `Arcade Hub's live line rings: version ${notice.version} is ${describeNotice(notice.kind)}. No page reload needed.`, "ok");
      await refreshPartnerSettings();
    }
  }
}

function describeNotice(kind) {
  return kind === "WENT_LIVE" ? "now live" : "retired";
}

export function registerPriya() {
  return activity.perform("portal", "Priya creates a Keystone account on Nebula Studio's own website.", async () => {
    const session = await call("POST", "/players", { body: { displayName: "Priya", password: PORTAL_PASSWORD, region: REGION } });
    store.updatePlayer("portal", { playerId: session.playerId, token: session.sessionToken, clientVersion: liveVersion() });
  });
}

export function issueGuestPassForSam() {
  return activity.perform("partner", "Sam is already logged in on Arcade Hub. Arcade Hub asks Keystone for a guest pass so Sam can play without a second account.", async () => {
    const embed = await call("POST", "/federation/embed-sessions", {
      body: { externalUserId: `sam-${store.state.runSuffix}`, gameId: store.state.gameId, clientVersion: liveVersion(), region: REGION },
      headers: partnerAuth(),
    });
    store.updatePlayer("federated", {
      playerId: embed.session.playerId,
      token: embed.session.sessionToken,
      clientVersion: embed.verifiedClientVersion,
      boundOrigin: embed.session.boundOrigin,
    });
  });
}

export function downloadGame(role) {
  const isFederated = role === "federated";
  const text = isFederated
    ? "Sam's browser downloads the light version of the game, styled by Arcade Hub, and checks every file's fingerprint."
    : "Priya's browser downloads the full version of the game and checks every file's fingerprint.";
  return activity.perform(role, text, async () => {
    const query = isFederated ? `mode=LITE&tenant=${store.state.partner.tenantId}` : "mode=FULL";
    const manifest = await call("GET", `/games/${store.state.gameId}/manifest?${query}`);
    const files = [];
    for (const asset of manifest.assets) {
            const response = await keystoneFetch(asset.downloadUrl);
      const bytes = await response.arrayBuffer();
      const digest = await crypto.subtle.digest(INTEGRITY_ALGORITHM, bytes);
      const integrity = `sha384-${btoa(String.fromCharCode(...new Uint8Array(digest)))}`;
      files.push({ assetId: asset.assetId, slot: asset.slot, sizeBytes: asset.sizeBytes, isVerified: integrity === asset.integrity });
    }
    store.updatePlayer(role, { manifest, files, clientVersion: manifest.version });
  });
}

export function findMatchForBoth() {
  return activity.perform("keystone", "Priya and Sam both press Find match. Keystone pairs players of similar skill in the same region.", async () => {
    store.updatePlayer("portal", { matchId: null, ticket: null });
    store.updatePlayer("federated", { matchId: null, ticket: null });
    await Promise.all([queueUntilMatched("portal"), queueUntilMatched("federated")]);
  });
}

async function queueUntilMatched(role) {
  const player = store.state.players[role];
  let ticket = await call("POST", "/matchmaking/tickets", {
    body: { gameId: store.state.gameId, clientVersion: player.clientVersion },
    headers: playerAuth(role),
  });
  store.updatePlayer(role, { ticket, matchId: ticket.matchId ?? null });
  while (!ticket.matchId && ticket.state === "Queued") {
    await new Promise((resolve) => setTimeout(resolve, TICKET_POLL_MS));
    ticket = await call("GET", `/matchmaking/tickets/${ticket.ticketId}`, { headers: playerAuth(role), isQuiet: true });
    store.updatePlayer(role, { ticket, matchId: ticket.matchId ?? null });
  }
}

export async function fetchPlayerView(role, matchId) {
  const response = await keystoneFetch(`${API_ROOT}/matches/${matchId}/view`, { headers: playerAuth(role) });
  return response.ok ? response.json() : null;
}

export function submitIntent(role, matchId, frame) {
  return call("POST", `/matches/${matchId}/intents`, { body: frame, headers: playerAuth(role), isQuiet: true });
}

export function settleUp() {
  return activity.perform("keystone", "The match is over. Keystone pays out rewards once, and credits Arcade Hub a royalty for bringing Sam.", async () => {
    const [portalInventory, federatedInventory, royalties] = await Promise.all([
      call("GET", "/players/me/inventory", { headers: playerAuth("portal") }),
      call("GET", "/players/me/inventory", { headers: playerAuth("federated") }),
      call("GET", `/partners/${store.state.partner.tenantId}/royalties`, { headers: partnerAuth() }),
    ]);
    store.updatePlayer("portal", { inventory: portalInventory });
    store.updatePlayer("federated", { inventory: federatedInventory });
    return royalties;
  });
}

export const moderator = {
  quarantines: () => call("GET", "/operator/quarantines", { headers: operatorAuth() }),
  decide: (verdictId, decision, note) =>
    call("POST", `/operator/verdicts/${verdictId}/${decision}`, { body: { note }, headers: operatorAuth() }),
  history: (resourceKind, resourceId) =>
    call("GET", `/operator/transitions?resource=${resourceKind}&id=${encodeURIComponent(resourceId)}&limit=50`, { headers: operatorAuth() }),
};

export const playerAccount = {
  profile: (role) => call("GET", "/players/me", { headers: playerAuth(role) }),
  verdicts: (role) => call("GET", "/players/me/verdicts", { headers: playerAuth(role) }),
  appeal: (role, verdictId) => call("POST", `/players/me/verdicts/${verdictId}/appeal`, { headers: playerAuth(role) }),
  tryToQueue: (role) =>
    call("POST", "/matchmaking/tickets", {
      body: { gameId: store.state.gameId, clientVersion: store.state.players[role].clientVersion },
      headers: playerAuth(role),
    }),
};

function sampleAssets(version) {
  return [
    {
      assetId: "core-physics-loop",
      slot: "CORE_PHYSICS_ENGINE",
      tier: "LITE",
      contentBase64: btoa(`export const VERSION = '${version}'; export function step(dt) { return dt; }`),
      dependencies: [],
    },
    {
      assetId: "lite-hud-atlas",
      slot: "HUD_ICON_ATLAS",
      tier: "LITE",
      contentBase64: btoa(`export const HUD = ['crosshair', 'shield']; export const HUD_VERSION = '${version}';`),
      dependencies: ["core-physics-loop"],
    },
    {
      assetId: "full-cinematic-audio",
      slot: "LOBBY_AUDIO_LOOP",
      tier: "FULL",
      contentBase64: btoa(`export const AUDIO_BANK = new Uint8Array(4096); export const AUDIO_VERSION = '${version}';`),
      dependencies: ["core-physics-loop"],
    },
  ];
}
