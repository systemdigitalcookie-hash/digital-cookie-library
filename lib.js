import fs from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

const DEFAULT_OWNER = "systemdigitalcookie-hash";
const DEFAULT_REPO = "digital-cookie-library";
const DEFAULT_REF = "main";
const DEFAULT_CACHE_TTL_MS = 120_000;
const DEFAULT_API_BASE = "https://api.github.com";
const ROOT_DIR = path.dirname(fileURLToPath(import.meta.url));

const HTML_NAME = /^[A-Za-z0-9][A-Za-z0-9._-]*\.html$/i;

export function loadConfig(env = process.env) {
  const ttl = Number(env.CACHE_TTL_MS);
  const requestedSource = String(env.DECK_SOURCE || "").trim().toLowerCase();
  const source = requestedSource === "github" ? "github" : "local";
  return {
    source,
    token: env.GITHUB_TOKEN || "",
    owner: env.GITHUB_OWNER || DEFAULT_OWNER,
    repo: env.GITHUB_REPO || DEFAULT_REPO,
    ref: env.GITHUB_REF || DEFAULT_REF,
    apiBase: (env.GITHUB_API_BASE || DEFAULT_API_BASE).replace(/\/$/, ""),
    cacheTtlMs: Number.isFinite(ttl) && ttl > 0 ? ttl : DEFAULT_CACHE_TTL_MS,
    port: Number(env.PORT) || 3000,
    decksDir: env.DECKS_DIR || path.join(ROOT_DIR, "decks"),
  };
}

export function isSafeDeckName(name) {
  return typeof name === "string" && HTML_NAME.test(name);
}

export function readableFilename(filename) {
  const base = String(filename || "")
    .replace(/\.html$/i, "")
    .replace(/[-_]+/g, " ")
    .trim();
  if (!base) return "Untitled deck";
  return base.replace(/\b\w/g, (ch) => ch.toUpperCase());
}

function decodeEntities(text) {
  return String(text)
    .replace(/&nbsp;/gi, " ")
    .replace(/&amp;/gi, "&")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/&quot;/gi, '"')
    .replace(/&#39;/gi, "'")
    .replace(/&#x27;/gi, "'");
}

function stripTags(text) {
  return decodeEntities(String(text).replace(/<[^>]+>/g, " ")).replace(/\s+/g, " ").trim();
}

function firstMatch(html, patterns) {
  for (const pattern of patterns) {
    const match = html.match(pattern);
    if (match && match[1]) {
      const value = stripTags(match[1]);
      if (value) return value;
    }
  }
  return "";
}

export function stripBrandSuffix(title) {
  return String(title || "")
    .replace(/\s+[—–|-]\s+Digital Cookie\s*$/i, "")
    .trim();
}

export function extractDeckTitle(html, filename) {
  const source = String(html || "");
  const cover = firstMatch(source, [
    /<h1[^>]*class=["'][^"']*cover-headline[^"']*["'][^>]*>([\s\S]*?)<\/h1>/i,
    /<(?:section|div)[^>]*slide-cover[^>]*data-title=["']([^"']+)["'][^>]*>/i,
    /data-title=["']([^"']+)["'][^>]*(?:slide-cover|cover)/i,
    /<h1[^>]*>([\s\S]*?)<\/h1>/i,
  ]);
  if (cover) return cover;

  const title = firstMatch(source, [/<title[^>]*>([\s\S]*?)<\/title>/i]);
  if (title) return stripBrandSuffix(title) || title;

  return readableFilename(filename);
}

export function escapeHtml(text) {
  return String(text)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

export function createCache(ttlMs, now = () => Date.now()) {
  const store = new Map();

  return {
    get(key) {
      const entry = store.get(key);
      if (!entry) return undefined;
      if (now() - entry.at >= ttlMs) {
        store.delete(key);
        return undefined;
      }
      return entry.value;
    },
    set(key, value) {
      store.set(key, { at: now(), value });
      return value;
    },
    clear() {
      store.clear();
    },
  };
}

function notFound(message = "Deck not found") {
  const error = new Error(message);
  error.status = 404;
  return error;
}

async function githubFetch(config, pathName, { raw = false } = {}) {
  if (!config.token) {
    const error = new Error("GITHUB_TOKEN is not set");
    error.status = 500;
    throw error;
  }

  const url = `${config.apiBase}${pathName}`;
  const headers = {
    Accept: raw ? "application/vnd.github.raw" : "application/vnd.github+json",
    Authorization: `Bearer ${config.token}`,
    "User-Agent": "digital-cookie-decks",
    "X-GitHub-Api-Version": "2022-11-28",
  };

  const response = await fetch(url, { headers });
  if (!response.ok) {
    const error = new Error(`GitHub request failed (${response.status})`);
    error.status = response.status === 404 ? 404 : 502;
    throw error;
  }

  if (raw) return response.text();
  return response.json();
}

function contentsPath(config, repoPath) {
  const encoded = repoPath
    .split("/")
    .map((part) => encodeURIComponent(part))
    .join("/");
  return `/repos/${encodeURIComponent(config.owner)}/${encodeURIComponent(config.repo)}/contents/${encoded}?ref=${encodeURIComponent(config.ref)}`;
}

function resolveDeckPath(decksDir, filename) {
  const root = path.resolve(decksDir);
  const resolved = path.resolve(root, filename);
  const relative = path.relative(root, resolved);
  if (!relative || relative.startsWith("..") || path.isAbsolute(relative)) {
    throw notFound();
  }
  return resolved;
}

async function listLocalDeckFiles(decksDir) {
  let entries;
  try {
    entries = await fs.readdir(decksDir, { withFileTypes: true });
  } catch (error) {
    if (error && error.code === "ENOENT") return [];
    throw error;
  }

  return entries
    .filter((entry) => entry.isFile() && isSafeDeckName(entry.name))
    .map((entry) => entry.name)
    .sort((a, b) => a.localeCompare(b));
}

async function readLocalDeck(decksDir, filename) {
  const filePath = resolveDeckPath(decksDir, filename);
  try {
    return await fs.readFile(filePath, "utf8");
  } catch (error) {
    if (error && (error.code === "ENOENT" || error.code === "EISDIR")) {
      throw notFound();
    }
    throw error;
  }
}

export function createLibrary(config, cache = createCache(config.cacheTtlMs)) {
  const useGithub = config.source === "github";

  async function listDeckFiles() {
    if (!useGithub) {
      return listLocalDeckFiles(config.decksDir);
    }

    const cached = cache.get("deck-files");
    if (cached) return cached;

    const listing = await githubFetch(config, contentsPath(config, "decks"));
    const files = (Array.isArray(listing) ? listing : [])
      .filter((item) => item && item.type === "file" && isSafeDeckName(item.name))
      .map((item) => item.name)
      .sort((a, b) => a.localeCompare(b));

    return cache.set("deck-files", files);
  }

  async function getDeckHtml(filename) {
    if (!isSafeDeckName(filename)) {
      throw notFound();
    }

    const files = await listDeckFiles();
    if (!files.includes(filename)) {
      throw notFound();
    }

    if (!useGithub) {
      return readLocalDeck(config.decksDir, filename);
    }

    const cacheKey = `deck:${filename}`;
    const cached = cache.get(cacheKey);
    if (cached) return cached;

    const html = await githubFetch(config, contentsPath(config, `decks/${filename}`), { raw: true });
    return cache.set(cacheKey, html);
  }

  async function listDecks() {
    if (useGithub) {
      const cached = cache.get("decks");
      if (cached) return cached;
    }

    const files = await listDeckFiles();
    const decks = [];
    for (const filename of files) {
      const html = await getDeckHtml(filename);
      decks.push({
        filename,
        title: extractDeckTitle(html, filename),
        href: `/decks/${encodeURIComponent(filename)}`,
      });
    }

    decks.sort((a, b) => a.title.localeCompare(b.title) || a.filename.localeCompare(b.filename));
    if (useGithub) return cache.set("decks", decks);
    return decks;
  }

  return { listDecks, getDeckHtml, listDeckFiles, cache };
}

export function renderHomePage({ decks = [], error = "" } = {}) {
  const items = decks
    .map(
      (deck) =>
        `<li><a href="${escapeHtml(deck.href)}">${escapeHtml(deck.title)}</a></li>`
    )
    .join("\n        ");

  const body = error
    ? `<p class="empty">${escapeHtml(error)}</p>`
    : decks.length
      ? `<ul>\n        ${items}\n      </ul>`
      : `<p class="empty">No decks yet.</p>`;

  return `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Digital Cookie Decks</title>
  <style>
    :root { color-scheme: light; }
    * { box-sizing: border-box; }
    html, body {
      margin: 0;
      background: #fff;
      color: #1a1a1a;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
      line-height: 1.4;
    }
    main {
      max-width: 40rem;
      margin: 0 auto;
      padding: 1.25rem 1rem 2rem;
    }
    h1 {
      margin: 0 0 0.85rem;
      font-size: 1.25rem;
      font-weight: 650;
    }
    ul {
      list-style: none;
      margin: 0;
      padding: 0;
      border-top: 1px solid #e6e6e6;
    }
    li { border-bottom: 1px solid #e6e6e6; }
    a {
      display: block;
      padding: 0.7rem 0.1rem;
      color: #1a1a1a;
      text-decoration: none;
    }
    a:hover, a:focus { text-decoration: underline; }
    .empty { margin: 0; color: #555; }
  </style>
</head>
<body>
  <main>
    <h1>Digital Cookie Decks</h1>
    ${body}
  </main>
</body>
</html>
`;
}

export function renderNotFound() {
  return `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Not found — Digital Cookie Decks</title>
  <style>
    :root { color-scheme: light; }
    body { margin: 0; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; background: #fff; color: #1a1a1a; }
    main { max-width: 40rem; margin: 0 auto; padding: 1.25rem 1rem; }
    a { color: #1a1a1a; }
  </style>
</head>
<body>
  <main>
    <p>Deck not found. <a href="/">Back to decks</a></p>
  </main>
</body>
</html>
`;
}
