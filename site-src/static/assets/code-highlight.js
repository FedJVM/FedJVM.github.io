const LANGUAGE_CLASS_PREFIX = "language-";
const LANGUAGE_ALIASES = { javascript: "js", shell: "bash", sh: "bash" };

const JAVA_KEYWORDS = new Set([
  "abstract", "case", "catch", "class", "default", "else", "enum", "extends", "final", "for", "if", "implements",
  "import", "instanceof", "interface", "new", "non-sealed", "package", "permits", "private", "protected", "public",
  "record", "return", "sealed", "static", "switch", "this", "throw", "throws", "try", "var", "void", "when", "while",
  "yield", "true", "false", "null"
]);
const JAVASCRIPT_KEYWORDS = new Set([
  "async", "await", "break", "case", "catch", "class", "const", "continue", "default", "else", "export", "extends",
  "false", "for", "from", "function", "if", "import", "let", "new", "null", "of", "return", "static", "switch", "this",
  "throw", "true", "try", "undefined", "while"
]);
const SHELL_COMMANDS = new Set(["curl", "mvn", "java", "jq", "export", "cd", "git", "echo", "./dev.sh", "brew", "sdk", "python3", "lsof"]);
const HTTP_METHODS = /^(GET|POST|PUT|DELETE|PATCH|HEAD|OPTIONS)$/;
const TOKEN_PATTERNS = {
  java: /(\/\/[^\n]*|\/\*[\s\S]*?\*\/)|("(?:[^"\\\n]|\\.)*")|(@[A-Za-z]\w*)|(\b\d[\d_]*(?:\.\d+)?[fFLd]?\b)|([A-Za-z_$][\w$-]*)/g,
  js: /(\/\/[^\n]*|\/\*[\s\S]*?\*\/)|("(?:[^"\\\n]|\\.)*"|'(?:[^'\\\n]|\\.)*'|`(?:[^`\\]|\\.)*`)|(\b\d+(?:\.\d+)?\b)|([A-Za-z_$][\w$]*)/g,
  json: /("(?:[^"\\\n]|\\.)*")(\s*:)?|(-?\b\d+(?:\.\d+)?(?:[eE][+-]?\d+)?\b)|\b(true|false|null)\b/g,
  bash: /(#[^\n]*)|("(?:[^"\\]|\\.)*"|'[^']*')|(\s--?[\w-]+)|(^|\n)(\s*[\w./-]+)/g,
  http: /^(GET|POST|PUT|DELETE|PATCH)( [^\n]+)|^(HTTP\/[\d.]+ \d+[^\n]*)|^([\w-]+)(:)|("(?:[^"\\\n]|\\.)*")/gm,
  yaml: /(#[^\n]*)|^(\s*[\w.-]+)(:)|("(?:[^"\\\n]|\\.)*")|(\$\{[^}]+\})/gm
};

highlightCodeBlocks();

function highlightCodeBlocks() {
  for (const block of document.querySelectorAll("pre > code[data-language], pre > code[class*='language-']")) {
    const language = languageOf(block);
    if (!TOKEN_PATTERNS[language]) continue;
    block.innerHTML = highlightSource(block.textContent, language);
  }
}

function languageOf(block) {
  const languageClass = [...block.classList].find((name) => name.startsWith(LANGUAGE_CLASS_PREFIX));
  const declared = block.dataset.language ?? languageClass?.slice(LANGUAGE_CLASS_PREFIX.length);
  return LANGUAGE_ALIASES[declared] ?? declared;
}

function highlightSource(source, language) {
  const pattern = new RegExp(TOKEN_PATTERNS[language].source, TOKEN_PATTERNS[language].flags);
  let markup = "";
  let cursor = 0;
  for (let match = pattern.exec(source); match; match = pattern.exec(source)) {
    if (match[0] === "") {
      pattern.lastIndex++;
      continue;
    }
    markup += escapeHtml(source.slice(cursor, match.index));
    markup += classifyToken(match, language);
    cursor = match.index + match[0].length;
  }
  return markup + escapeHtml(source.slice(cursor));
}

function classifyToken(match, language) {
  switch (language) {
    case "java": return classifyJava(match);
    case "js": return classifyJavaScript(match);
    case "json": return classifyJson(match);
    case "bash": return classifyShell(match);
    case "http": return classifyHttp(match);
    case "yaml": return classifyYaml(match);
    default: return escapeHtml(match[0]);
  }
}

function classifyJava([token, comment, string, annotation, number, word]) {
  if (comment) return span("code-comment", token);
  if (string) return span("code-string", token);
  if (annotation) return span("code-annotation", token);
  if (number) return span("code-number", token);
  if (JAVA_KEYWORDS.has(word)) return span("code-keyword", token);
  if (/^[A-Z][a-z]\w*$/.test(word) || /^[A-Z]\w*[a-z]\w*$/.test(word)) return span("code-type", token);
  return escapeHtml(token);
}

function classifyJavaScript([token, comment, string, number, word]) {
  if (comment) return span("code-comment", token);
  if (string) return span("code-string", token);
  if (number) return span("code-number", token);
  if (JAVASCRIPT_KEYWORDS.has(word)) return span("code-keyword", token);
  return escapeHtml(token);
}

function classifyJson([token, string, colon, number, literal]) {
  if (string && colon) return span("code-key", string) + escapeHtml(colon);
  if (string) return span("code-string", token);
  if (number) return span("code-number", token);
  if (literal) return span("code-keyword", token);
  return escapeHtml(token);
}

function classifyShell([token, comment, string, flag, lineStart, command]) {
  if (comment) return span("code-comment", token);
  if (string) return span("code-string", token);
  if (flag) return span("code-annotation", token);
  if (command !== undefined) {
    const name = command.trim();
    return escapeHtml(lineStart) + (SHELL_COMMANDS.has(name) ? command.replace(name, span("code-keyword", name)) : escapeHtml(command));
  }
  return escapeHtml(token);
}

function classifyHttp([token, method, target, statusLine, header, colon, string]) {
  if (method && HTTP_METHODS.test(method)) return span("code-method", method) + escapeHtml(target);
  if (statusLine) return span("code-keyword", statusLine);
  if (header) return span("code-key", header) + escapeHtml(colon);
  if (string) return span("code-string", token);
  return escapeHtml(token);
}

function classifyYaml([token, comment, key, colon, string, placeholder]) {
  if (comment) return span("code-comment", token);
  if (key) return span("code-key", key) + escapeHtml(colon);
  if (string) return span("code-string", token);
  if (placeholder) return span("code-annotation", token);
  return escapeHtml(token);
}

function span(className, text) {
  return `<span class="${className}">${escapeHtml(text)}</span>`;
}

function escapeHtml(text) {
  return text.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}
