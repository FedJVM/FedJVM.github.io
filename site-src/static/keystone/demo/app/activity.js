const MAX_ENTRIES = 120;
const listeners = new Set();
let entries = [];
let currentEntry = null;
let nextEntryId = 1;

export const activity = {
  get entries() {
    return entries;
  },
  subscribe(listener) {
    listeners.add(listener);
    return () => listeners.delete(listener);
  },
  note(actor, text, tone = "info") {
    const entry = createEntry(actor, text, tone);
    publish();
    return entry;
  },
  attachCall(call) {
    if (!currentEntry) return;
    currentEntry.calls = [...currentEntry.calls, call];
    publish();
  },
  async perform(actor, text, action) {
    const entry = createEntry(actor, text, "working");
    const previousEntry = currentEntry;
    currentEntry = entry;
    publish();
    try {
      const result = await action();
      entry.tone = "ok";
      return result;
    } catch (problem) {
      entry.tone = "refused";
      entry.problem = problem;
      throw problem;
    } finally {
      currentEntry = previousEntry;
      publish();
    }
  },
};

function createEntry(actor, text, tone) {
  const entry = { id: nextEntryId++, actor, text, tone, calls: [], at: new Date(), problem: null };
  entries = [entry, ...entries].slice(0, MAX_ENTRIES);
  return entry;
}

function publish() {
  entries = [...entries];
  listeners.forEach((listener) => listener(entries));
}
