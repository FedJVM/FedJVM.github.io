const PLAIN_ENGLISH_BY_RULE = {
  MOVEMENT_SPEED_LIMIT: "Nobody can cover that distance in one sixty-fourth of a second. The rulebook caps speed, so the server ignored the jump and the player stayed where they were.",
  WEAPON_COOLDOWN: "The blaster needs a short pause between shots. Extra shots squeezed into that pause were thrown away.",
  AMMO_AVAILABLE: "The magazine was empty or still reloading, so there was nothing to fire.",
  REWIND_WINDOW: "The shot said it was aimed at a moment too far in the past. Keystone forgives network lag by rewinding time, but only by a quarter of a second.",
  SHOT_GEOMETRY: "The server re-traced the shot against where the target really stood at that moment, and it did not hit. Claiming a hit does not make it one.",
  SHOT_OCCLUDED: "There was a wall between the shooter and the target.",
  ACTOR_ELIMINATED: "That player has already been knocked out, so they cannot act any more.",
  INPUT_BUFFER_OVERFLOW: "Too many moves were sent at once. Each player may only queue a few at a time.",
  ROSTER_MEMBERSHIP: "Only players who are part of this match may act in it.",
  MATCH_STATE: "The match is not running any more, so moves are no longer accepted.",
  PARTNER_STATE: "Arcade Hub has applied but is still waiting for approval. Until a moderator activates it, it cannot change anything.",
  RULE_MODIFIER_RANGE: "Partner websites may only set gravity between 0.25× and 4×, the platform's outer limits. Anything outside that range is refused.",
  CSS_VARIABLE_FORMAT: "Colours must be plain values such as #00ccaa.",
  PROTECTED_SLOT: "Partners may restyle the game, but they cannot replace the parts that decide who wins.",
  OVERLAY_QUOTA: "The partner's custom artwork would be too large for its storage allowance.",
  PLAYER_STANDING: "This account is restricted, so it may not join matches until a moderator reinstates it.",
  TICKET_STATE: "That matchmaking ticket has already been used.",
  CLIENT_VERSION_RETIRED: "That version of the game has been retired. The player has to update first.",
  CLIENT_VERSION_UNAVAILABLE: "That version of the game is not live for this website.",
  ORIGIN_MISMATCH: "This pass only works on the partner website that issued it.",
  RELEASE_STATE: "The release is not at the right step for that action. Releases go staged, then signed, then live.",
  RELEASE_VERSION_MONOTONIC: "Each new release must have a higher version number than the last one.",
  VERDICT_STATE: "This case has already been decided.",
  CAPABILITY_MISSING: "This action needs credentials, and none were sent.",
  CREDENTIAL_INVALID: "The credentials sent were not valid.",
  CAPABILITY_SCOPE: "These credentials belong to someone else, so they cannot touch this resource.",
  RESOURCE_UNIQUE: "Something with this name already exists.",
  KEYSTONE_UNREACHABLE: "The project is not up at localhost. This page runs in your browser and talks to a Keystone server on your own machine; start it from the keystone folder with mvn spring-boot:run, wait until it has started, then press the button again.",
};

const LEVEL_IN_PLAIN_ENGLISH = {
  FIELD: "a single value was out of bounds",
  AGGREGATE: "values that must agree with each other did not",
  LIFECYCLE: "the resource was not at the right stage",
  AUTHORIZATION: "the caller was not allowed",
};

export function explainRule(ruleId, fallbackDetail) {
  return PLAIN_ENGLISH_BY_RULE[ruleId] ?? fallbackDetail ?? "The server refused this request.";
}

export function explainLevel(level) {
  return LEVEL_IN_PLAIN_ENGLISH[level] ?? "";
}

export function humanizeRuleId(ruleId) {
  if (!ruleId) return "Refused";
  const words = ruleId.toLowerCase().split("_");
  return words.map((word, index) => (index === 0 ? word[0].toUpperCase() + word.slice(1) : word)).join(" ");
}
