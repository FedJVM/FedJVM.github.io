const THEME_STORAGE_KEY = "fedjvm-theme";
const COPY_FEEDBACK_DURATION_MS = 1600;
const MAX_SEARCH_RESULTS = 8;
const SEARCH_SCORE = { title: 10, keywords: 4, context: 3, text: 2 };
const PAGE_RESULT_BONUS = 3;
const VISIBLE_EMAIL_CHARACTERS = 2;
const EMAIL_MASK = "•••";

applySavedTheme();
document.addEventListener("DOMContentLoaded", () => {
  bindThemeButton();
  bindSiteSearch();
  addCopyButtons();
  highlightCurrentTocEntry();
  bindAuthorEmailButtons();
});

function readSavedTheme() {
  try {
    return localStorage.getItem(THEME_STORAGE_KEY);
  } catch {
    return null;
  }
}

function saveTheme(theme) {
  try {
    localStorage.setItem(THEME_STORAGE_KEY, theme);
  } catch {
    return;
  }
}

function applySavedTheme() {
  const savedTheme = readSavedTheme();
  if (savedTheme) document.documentElement.dataset.theme = savedTheme;
}

function bindThemeButton() {
  const themeButton = document.querySelector(".theme-button");
  if (!themeButton) return;
  themeButton.addEventListener("click", () => {
    const prefersDark = matchMedia("(prefers-color-scheme: dark)").matches;
    const currentTheme = document.documentElement.dataset.theme ?? (prefersDark ? "dark" : "light");
    const nextTheme = currentTheme === "dark" ? "light" : "dark";
    document.documentElement.dataset.theme = nextTheme;
    saveTheme(nextTheme);
  });
}

function addCopyButtons() {
  for (const codeBlock of document.querySelectorAll(".prose pre")) {
    const copyButton = document.createElement("button");
    copyButton.type = "button";
    copyButton.className = "copy-button";
    copyButton.textContent = "Copy";
    copyButton.setAttribute("aria-label", "Copy code to clipboard");
    copyButton.addEventListener("click", () => copyCodeBlock(codeBlock, copyButton));
    const codeFrame = document.createElement("div");
    codeFrame.className = "code-frame";
    codeBlock.replaceWith(codeFrame);
    codeFrame.append(codeBlock, copyButton);
  }
}

async function copyCodeBlock(codeBlock, copyButton) {
  const code = codeBlock.querySelector("code")?.innerText ?? codeBlock.innerText;
  try {
    await navigator.clipboard.writeText(code);
    copyButton.textContent = "Copied";
  } catch {
    copyButton.textContent = "Press Ctrl+C";
  }
  setTimeout(() => { copyButton.textContent = "Copy"; }, COPY_FEEDBACK_DURATION_MS);
}

function highlightCurrentTocEntry() {
  const tocLinks = [...document.querySelectorAll(".toc a")];
  if (tocLinks.length === 0 || !("IntersectionObserver" in window)) return;
  const linkForHeading = new Map(tocLinks.map((link) => [decodeURIComponent(link.hash.slice(1)), link]));
  const observer = new IntersectionObserver((entries) => {
    const visibleEntry = entries.find((entry) => entry.isIntersecting);
    if (!visibleEntry) return;
    for (const link of tocLinks) link.classList.remove("is-active");
    linkForHeading.get(visibleEntry.target.id)?.classList.add("is-active");
  }, { rootMargin: "0px 0px -70% 0px" });
  for (const headingId of linkForHeading.keys()) {
    const heading = document.getElementById(headingId);
    if (heading) observer.observe(heading);
  }
}

function bindSiteSearch() {
  const dialog = document.querySelector(".search-dialog");
  const openButton = document.querySelector(".search-button");
  const indexLink = document.querySelector('link[rel="search-index"]');
  if (!dialog || !openButton || !indexLink || typeof dialog.showModal !== "function") return;
  const input = dialog.querySelector(".search-input");
  const resultList = dialog.querySelector(".search-results");
  const search = { entries: null, selectedIndex: -1 };

  openButton.addEventListener("click", () => openSearch(dialog, input, search, indexLink.href));
  for (const extraButton of document.querySelectorAll("[data-open-search]")) {
    extraButton.addEventListener("click", () => openSearch(dialog, input, search, indexLink.href));
  }
  document.addEventListener("keydown", (event) => {
    if (dialog.open || !isSearchShortcut(event)) return;
    event.preventDefault();
    openSearch(dialog, input, search, indexLink.href);
  });
  dialog.addEventListener("click", (event) => { if (event.target === dialog) dialog.close(); });
  input.addEventListener("input", () => renderSearchResults(resultList, search, input.value));
  input.addEventListener("keydown", (event) => moveSearchSelection(event, resultList, search));
}

function isSearchShortcut(event) {
  const isTyping = event.target.closest("input, textarea, [contenteditable='true']");
  if (isTyping) return false;
  const isSlash = event.key === "/" && !event.metaKey && !event.ctrlKey && !event.altKey;
  const isCommandK = event.key.toLowerCase() === "k" && (event.metaKey || event.ctrlKey);
  return isSlash || isCommandK;
}

async function openSearch(dialog, input, search, indexUrl) {
  dialog.showModal();
  input.select();
  if (search.entries) return;
  try {
    const response = await fetch(indexUrl);
    search.entries = await response.json();
  } catch {
    search.entries = [];
  }
  if (input.value) input.dispatchEvent(new Event("input"));
}

function renderSearchResults(resultList, search, query) {
  search.selectedIndex = -1;
  const queryWords = query.toLowerCase().split(/\s+/).filter(Boolean);
  if (queryWords.length === 0 || !search.entries) {
    resultList.replaceChildren();
    return;
  }
  const matches = rankSearchEntries(search.entries, queryWords).slice(0, MAX_SEARCH_RESULTS);
  if (matches.length === 0) {
    const emptyItem = document.createElement("li");
    emptyItem.className = "search-empty";
    emptyItem.textContent = `No results for “${query.trim()}”.`;
    resultList.replaceChildren(emptyItem);
    return;
  }
  resultList.replaceChildren(...matches.map(createSearchResultItem));
}

function rankSearchEntries(entries, queryWords) {
  return entries
    .map((entry) => ({ entry, score: scoreSearchEntry(entry, queryWords) }))
    .filter((match) => match.score > 0)
    .sort((first, second) => second.score - first.score)
    .map((match) => match.entry);
}

function scoreSearchEntry(entry, queryWords) {
  let total = 0;
  for (const word of queryWords) {
    const wordScore = Object.entries(SEARCH_SCORE)
      .reduce((sum, [field, weight]) => sum + ((entry[field] || "").toLowerCase().includes(word) ? weight : 0), 0);
    if (wordScore === 0) return 0;
    total += wordScore;
  }
  return entry.url.includes("#") ? total : total + PAGE_RESULT_BONUS;
}

function createSearchResultItem(entry) {
  const item = document.createElement("li");
  item.className = "search-result";
  item.setAttribute("role", "option");
  const link = document.createElement("a");
  link.href = entry.url;
  link.append(createTextSpan("search-result-context", entry.context), createTextSpan("search-result-title", entry.title));
  if (entry.text) link.append(createTextSpan("search-result-text", entry.text));
  link.addEventListener("click", () => link.closest("dialog")?.close());
  item.append(link);
  return item;
}

function createTextSpan(className, text) {
  const span = document.createElement("span");
  span.className = className;
  span.textContent = text;
  return span;
}

function moveSearchSelection(event, resultList, search) {
  const results = [...resultList.querySelectorAll(".search-result")];
  if (results.length === 0) return;
  if (event.key === "Enter") {
    event.preventDefault();
    results[Math.max(search.selectedIndex, 0)].querySelector("a").click();
    return;
  }
  const step = { ArrowDown: 1, ArrowUp: -1 }[event.key];
  if (!step) return;
  event.preventDefault();
  search.selectedIndex = (search.selectedIndex + step + results.length) % results.length;
  results.forEach((result, index) => result.setAttribute("aria-selected", String(index === search.selectedIndex)));
  results[search.selectedIndex].scrollIntoView({ block: "nearest" });
}

function bindAuthorEmailButtons() {
  for (const emailButton of document.querySelectorAll(".author-email")) {
    const { emailUser, emailDomain } = emailButton.dataset;
    const emailText = emailButton.querySelector(".author-email-text");
    if (emailText) emailText.textContent = maskEmail(emailUser, emailDomain);
    emailButton.addEventListener("click", () => { window.location.href = `mailto:${emailUser}@${emailDomain}`; });
  }
}

function maskEmail(user, domain) {
  const topLevelStart = domain.lastIndexOf(".");
  const domainName = topLevelStart > 0 ? domain.slice(0, topLevelStart) : domain;
  const topLevel = topLevelStart > 0 ? domain.slice(topLevelStart) : "";
  return `${user.slice(0, VISIBLE_EMAIL_CHARACTERS)}${EMAIL_MASK}@${domainName.slice(0, VISIBLE_EMAIL_CHARACTERS)}${EMAIL_MASK}${topLevel}`;
}
