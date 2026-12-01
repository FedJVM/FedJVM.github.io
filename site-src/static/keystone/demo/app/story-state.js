const listeners = new Set();

export const CAST = {
  developer: { name: "Nebula Studio", initials: "NS", role: "Game developer", color: "#7a4fc9" },
  partner: { name: "Arcade Hub", initials: "AH", role: "Partner website", color: "#0f8a7e" },
  portal: { name: "Priya", initials: "P", role: "Plays on Nebula's own site", color: "#2f6fb3" },
  federated: { name: "Sam", initials: "S", role: "Plays on Arcade Hub", color: "#d26100" },
  operator: { name: "Morgan", initials: "M", role: "Keystone moderator", color: "#b8336a" },
  keystone: { name: "Keystone", initials: "K", role: "The server", color: "#0e2a47" },
};

export const CHAPTERS = [
  { id: "studio", title: "A studio ships a game", cast: ["developer"] },
  { id: "partner", title: "A partner website joins", cast: ["partner", "operator"] },
  { id: "players", title: "Two players get ready", cast: ["portal", "federated"] },
  { id: "match", title: "Play the match", cast: ["portal", "federated"] },
  { id: "cheat", title: "Try to cheat", cast: ["portal"] },
  { id: "moderator", title: "The moderator decides", cast: ["operator", "portal"] },
];

const state = {
  operatorKey: "local-development-operator-key-change-me",
  runSuffix: Math.random().toString(36).slice(2, 7),
  developer: null,
  gameId: null,
  ruleset: null,
  releases: [],
  nextPatch: 1,
  partner: null,
  partnerSettings: null,
  partnerNotices: [],
  isPartnerLineOpen: false,
  players: { portal: null, federated: null },
  finishedMatch: null,
  cheatMatchId: null,
  activeChapter: "studio",
  busyAction: null,
};

export const store = {
  get state() {
    return state;
  },
  update(changes) {
    Object.assign(state, changes);
    listeners.forEach((listener) => listener(state));
  },
  updatePlayer(role, changes) {
    store.update({ players: { ...state.players, [role]: { ...state.players[role], ...changes } } });
  },
  subscribe(listener) {
    listeners.add(listener);
    return () => listeners.delete(listener);
  },
};

export function isChapterDone(chapterId) {
  switch (chapterId) {
    case "studio": return state.releases.some((release) => release.state === "FederatedLive");
    case "partner": return state.partnerSettings?.standing === "Active" && Boolean(state.partnerSettings.customization?.cssVariables?.["--ui-primary"]);
    case "players": return Boolean(state.players.portal?.matchId && state.players.federated?.matchId);
    case "match": return Boolean(state.finishedMatch);
    case "cheat": return Boolean(state.cheatMatchId && state.players.portal?.quarantined);
    case "moderator": return Boolean(state.players.portal?.verdictDecision);
    default: return false;
  }
}

export function isChapterOpen(chapterId) {
  const index = CHAPTERS.findIndex((chapter) => chapter.id === chapterId);
  return index === 0 || isChapterDone(CHAPTERS[index - 1].id) || isChapterDone(chapterId);
}

export const StoreConsumer = (Base) => class extends Base {
  connectedCallback() {
    super.connectedCallback();
    this.unsubscribeFromStore = store.subscribe(() => this.requestUpdate());
  }

  disconnectedCallback() {
    this.unsubscribeFromStore?.();
    super.disconnectedCallback();
  }

  get state() {
    return store.state;
  }
};
