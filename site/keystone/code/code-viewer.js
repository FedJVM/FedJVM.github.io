const DEFAULT_FILE_PATH = "src/main/java/com/keystone/KeystoneApplication.java";
const LANGUAGE_BY_EXTENSION = { java: "java", yml: "yaml", yaml: "yaml", sh: "bash", json: "json", js: "js" };
const COPY_FEEDBACK_DURATION_MS = 1600;
const TREE_INDENT_STEP = 1;
const NARROW_LAYOUT_QUERY = window.matchMedia("(max-width: 820px)");
const PAGE_TITLE = document.title;

const viewerElement = document.querySelector(".code-viewer");
if (viewerElement) startViewer(viewerElement);

async function startViewer(root) {
  const elements = findElements(root);
  let bundle;
  try {
    bundle = await loadBundle(root.dataset.bundle);
  } catch {
    elements.summary.textContent = "The source files could not be loaded. Reload the page to try again.";
    return;
  }
  await documentReady();
  const viewer = { root, elements, bundle, filesByPath: new Map(bundle.files.map((file) => [file.path, file])) };
  elements.tree.append(...renderFolderChildren(buildTree(bundle.files), 0));
  elements.summary.textContent = summarizeFiles(bundle.files);
  connectControls(viewer);
  showFile(viewer, requestedFilePath(viewer));
}

function findElements(root) {
  return {
    sidebar: root.querySelector(".code-sidebar"),
    summary: root.querySelector(".code-sidebar-summary"),
    filter: root.querySelector(".code-filter"),
    tree: root.querySelector(".code-tree"),
    treeEmpty: root.querySelector(".code-tree-empty"),
    sidebarToggle: root.querySelector(".code-sidebar-toggle"),
    path: root.querySelector(".code-path"),
    meta: root.querySelector(".code-file-meta"),
    copy: root.querySelector(".code-copy"),
    github: root.querySelector(".code-on-github"),
    scroll: root.querySelector(".code-scroll"),
    gutter: root.querySelector(".code-gutter"),
    code: root.querySelector(".code-text code"),
  };
}

async function loadBundle(url) {
  const response = await fetch(url);
  if (!response.ok) throw new Error(`Loading ${url} failed with ${response.status}`);
  return response.json();
}

function documentReady() {
  if (document.readyState !== "loading") return Promise.resolve();
  return new Promise((resolve) => document.addEventListener("DOMContentLoaded", resolve, { once: true }));
}

function connectControls(viewer) {
  const { elements } = viewer;
  window.addEventListener("hashchange", () => showFile(viewer, requestedFilePath(viewer)));
  elements.tree.addEventListener("click", (event) => toggleFolder(event.target.closest(".code-folder-toggle")));
  elements.filter.addEventListener("input", () => filterTree(elements, elements.filter.value));
  elements.copy.addEventListener("click", () => copyCurrentFile(viewer));
  elements.sidebarToggle.addEventListener("click", () => setSidebarOpen(viewer, !isSidebarOpen(viewer)));
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && isSidebarOpen(viewer)) setSidebarOpen(viewer, false);
  });
}

function buildTree(files) {
  const root = createFolder("", "");
  for (const file of files) {
    const segments = file.path.split("/");
    const fileName = segments.pop();
    let folder = root;
    for (const segment of segments) {
      const folderPath = folder.path ? `${folder.path}/${segment}` : segment;
      if (!folder.folders.has(segment)) folder.folders.set(segment, createFolder(segment, folderPath));
      folder = folder.folders.get(segment);
    }
    folder.files.push({ name: fileName, path: file.path });
  }
  return root;
}

function createFolder(name, path) {
  return { name, path, folders: new Map(), files: [] };
}

function mergeSingleChildFolders(folder) {
  let merged = folder;
  while (merged.files.length === 0 && merged.folders.size === 1) {
    const [onlyChild] = merged.folders.values();
    merged = { ...onlyChild, name: `${merged.name}/${onlyChild.name}` };
  }
  return merged;
}

function renderFolderChildren(folder, depth) {
  const subfolders = [...folder.folders.values()]
    .map(mergeSingleChildFolders)
    .sort((first, second) => first.name.localeCompare(second.name));
  const files = [...folder.files].sort((first, second) => first.name.localeCompare(second.name));
  return [
    ...subfolders.map((subfolder) => renderFolder(subfolder, depth)),
    ...files.map((file) => renderFile(file, depth)),
  ];
}

function renderFolder(folder, depth) {
  const item = document.createElement("li");
  item.className = "code-folder";
  const toggle = document.createElement("button");
  toggle.type = "button";
  toggle.className = "code-folder-toggle";
  toggle.setAttribute("aria-expanded", String(depth === 0));
  toggle.style.setProperty("--depth", depth);
  toggle.textContent = folder.name;
  toggle.title = folder.path;
  const children = document.createElement("ul");
  children.append(...renderFolderChildren(folder, depth + TREE_INDENT_STEP));
  item.append(toggle, children);
  return item;
}

function renderFile(file, depth) {
  const item = document.createElement("li");
  const link = document.createElement("a");
  link.className = "code-file";
  link.href = `#${encodeURI(file.path)}`;
  link.dataset.path = file.path;
  link.style.setProperty("--depth", depth);
  link.textContent = file.name;
  link.title = file.path;
  item.append(link);
  return item;
}

function toggleFolder(toggle) {
  if (!toggle) return;
  toggle.setAttribute("aria-expanded", String(toggle.getAttribute("aria-expanded") !== "true"));
}

function summarizeFiles(files) {
  const lineCount = files.reduce((total, file) => total + linesOf(file.content).length, 0);
  return `${files.length} files · ${lineCount.toLocaleString()} lines`;
}

function requestedFilePath(viewer) {
  const requested = decodeURIComponent(location.hash.slice(1));
  if (requested) return requested;
  return viewer.filesByPath.has(DEFAULT_FILE_PATH) ? DEFAULT_FILE_PATH : viewer.bundle.files[0]?.path;
}

function showFile(viewer, path) {
  const { elements } = viewer;
  const file = viewer.filesByPath.get(path);
  if (!file) {
    showMissingFile(elements, path);
    return;
  }
  const lines = linesOf(file.content);
  elements.code.innerHTML = highlight(lines.join("\n"), languageOf(path));
  elements.gutter.textContent = lines.map((_line, index) => index + 1).join("\n");
  elements.meta.textContent = `${lines.length} ${lines.length === 1 ? "line" : "lines"}`;
  elements.github.href = viewer.bundle.browseUrl + encodeURI(path);
  elements.copy.disabled = false;
  renderPath(elements.path, path);
  elements.scroll.scrollTo(0, 0);
  markCurrentFile(elements.tree, path);
  document.title = `${path.split("/").pop()} · ${PAGE_TITLE}`;
  viewer.currentFile = file;
  setSidebarOpen(viewer, false);
}

function showMissingFile(elements, path) {
  elements.code.textContent = `There is no file called ${path} in Keystone. Pick one from the list.`;
  elements.gutter.textContent = "";
  elements.meta.textContent = "";
  elements.copy.disabled = true;
  renderPath(elements.path, "");
  markCurrentFile(elements.tree, null);
}

function linesOf(content) {
  return content.replace(/\r?\n$/, "").split(/\r?\n/);
}

function languageOf(path) {
  const extension = path.split(".").pop().toLowerCase();
  return LANGUAGE_BY_EXTENSION[extension];
}

function highlight(source, language) {
  if (language && typeof globalThis.highlightSource === "function") return globalThis.highlightSource(source, language);
  return escapeHtml(source);
}

function escapeHtml(text) {
  return text.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}

function renderPath(pathList, path) {
  const segments = path ? path.split("/") : [];
  pathList.replaceChildren(...segments.map((segment, index) => {
    const item = document.createElement("li");
    item.textContent = segment;
    if (index === segments.length - 1) item.setAttribute("aria-current", "page");
    return item;
  }));
  pathList.scrollLeft = pathList.scrollWidth;
}

function markCurrentFile(tree, path) {
  tree.querySelector(".code-file[aria-current]")?.removeAttribute("aria-current");
  if (!path) return;
  const link = [...tree.querySelectorAll(".code-file")].find((candidate) => candidate.dataset.path === path);
  if (!link) return;
  link.setAttribute("aria-current", "page");
  expandAncestors(link);
  revealInsideScroller(link, link.closest(".code-tree-scroll"));
}

function revealInsideScroller(element, scroller) {
  const elementBox = element.getBoundingClientRect();
  const scrollerBox = scroller.getBoundingClientRect();
  if (elementBox.top < scrollerBox.top) scroller.scrollTop -= scrollerBox.top - elementBox.top;
  else if (elementBox.bottom > scrollerBox.bottom) scroller.scrollTop += elementBox.bottom - scrollerBox.bottom;
}

function expandAncestors(element) {
  for (let folder = element.closest(".code-folder"); folder; folder = folder.parentElement.closest(".code-folder")) {
    folder.querySelector(":scope > .code-folder-toggle").setAttribute("aria-expanded", "true");
  }
}

function filterTree(elements, query) {
  const normalizedQuery = query.trim().toLowerCase();
  elements.tree.classList.toggle("is-filtering", normalizedQuery !== "");
  const hasMatches = showMatchingItems(elements.tree, normalizedQuery);
  elements.treeEmpty.hidden = hasMatches;
}

function showMatchingItems(list, query) {
  let hasVisibleItem = false;
  for (const item of list.children) {
    const childList = item.querySelector(":scope > ul");
    const isVisible = childList
      ? showMatchingItems(childList, query)
      : item.querySelector(".code-file").dataset.path.toLowerCase().includes(query);
    item.hidden = !isVisible;
    hasVisibleItem ||= isVisible;
  }
  return hasVisibleItem;
}

async function copyCurrentFile(viewer) {
  const { copy } = viewer.elements;
  if (!viewer.currentFile) return;
  try {
    await navigator.clipboard.writeText(viewer.currentFile.content);
    copy.textContent = "Copied";
  } catch {
    copy.textContent = "Copy failed";
  }
  setTimeout(() => { copy.textContent = "Copy"; }, COPY_FEEDBACK_DURATION_MS);
}

function isSidebarOpen(viewer) {
  return viewer.root.classList.contains("is-sidebar-open");
}

function setSidebarOpen(viewer, isOpen) {
  const shouldOpen = isOpen && NARROW_LAYOUT_QUERY.matches;
  viewer.root.classList.toggle("is-sidebar-open", shouldOpen);
  viewer.elements.sidebarToggle.setAttribute("aria-expanded", String(shouldOpen));
  if (shouldOpen) viewer.elements.filter.focus();
}
