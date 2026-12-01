const MAX_PATH_LENGTH = 80;

for (const pathElement of document.querySelectorAll("[data-requested-path]")) {
  const requestedPath = decodeURIComponent(location.pathname + location.search);
  pathElement.textContent = requestedPath.length > MAX_PATH_LENGTH ? `${requestedPath.slice(0, MAX_PATH_LENGTH)}…` : requestedPath;
}
