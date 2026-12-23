import fs from "node:fs/promises";
import http from "node:http";
import os from "node:os";
import path from "node:path";
import { after, before, describe, it } from "node:test";
import assert from "node:assert/strict";
import {
  createCache,
  createLibrary,
  extractDeckTitle,
  isSafeDeckName,
  loadConfig,
  readableFilename,
  stripBrandSuffix,
} from "./lib.js";
import { createApp } from "./server.js";

const TOKEN = "test-token-must-not-leak";

function listen(server) {
  return new Promise((resolve) => {
    server.listen(0, "127.0.0.1", () => {
      const { port } = server.address();
      resolve(port);
    });
  });
}

function close(server) {
  return new Promise((resolve, reject) => {
    server.close((error) => (error ? reject(error) : resolve()));
  });
}

async function request(port, pathName, options = {}) {
  const response = await fetch(`http://127.0.0.1:${port}${pathName}`, options);
  const text = await response.text();
  return { response, text };
}

describe("title helpers", () => {
  it("prefers the cover title over the HTML title", () => {
    const html = `<html><head><title>Introduction to Vibe Coding — Digital Cookie</title></head>
      <body><h1 class="cover-headline">Introduction to Vibe Coding</h1></body></html>`;
    assert.equal(
      extractDeckTitle(html, "introduction-to-vibe-coding.html"),
      "Introduction to Vibe Coding"
    );
  });

  it("strips a Digital Cookie suffix from a title fallback", () => {
    assert.equal(
      extractDeckTitle(
        "<html><head><title>Introduction to Vibe Coding — Digital Cookie</title></head></html>",
        "deck.html"
      ),
      "Introduction to Vibe Coding"
    );
    assert.equal(
      extractDeckTitle(
        "<html><head><title>Introduction to Vibe Coding | Digital Cookie</title></head></html>",
        "deck.html"
      ),
      "Introduction to Vibe Coding"
    );
    assert.equal(stripBrandSuffix("Notes — Digital Cookie"), "Notes");
  });

  it("falls back to a readable file name", () => {
    assert.equal(extractDeckTitle("<html></html>", "whats-next-for-ai.html"), "Whats Next For Ai");
    assert.equal(readableFilename("introduction-to-vibe-coding.html"), "Introduction To Vibe Coding");
  });

  it("rejects unsafe deck names", () => {
    assert.equal(isSafeDeckName("introduction-to-vibe-coding.html"), true);
    assert.equal(isSafeDeckName("../secret.html"), false);
    assert.equal(isSafeDeckName("notes.md"), false);
  });

  it("defaults to local decks and does not require a token", () => {
    const config = loadConfig({});
    assert.equal(config.source, "local");
    assert.equal(config.token, "");
    assert.match(config.decksDir, /decks$/);
  });
});

describe("cache", () => {
  it("expires entries after the ttl", () => {
    let now = 1_000;
    const cache = createCache(100, () => now);
    cache.set("a", 1);
    assert.equal(cache.get("a"), 1);
    now = 1_100;
    assert.equal(cache.get("a"), undefined);
  });
});

describe("local site", () => {
  let app;
  let appPort;
  let decksDir;

  before(async () => {
    decksDir = await fs.mkdtemp(path.join(os.tmpdir(), "dc-decks-"));
    await fs.writeFile(
      path.join(decksDir, "introduction-to-vibe-coding.html"),
      `<!DOCTYPE html><html><head><title>Introduction to Vibe Coding — Digital Cookie</title></head>
      <body><section class="slide-cover" data-title="Introduction to Vibe Coding"><h1 class="cover-headline">Introduction to Vibe Coding</h1></section></body></html>`
    );
    await fs.writeFile(
      path.join(decksDir, "cover-only.html"),
      `<!DOCTYPE html><html><body><h1 class="cover-headline">Cover Only Deck</h1><p>Slides</p></body></html>`
    );
    await fs.writeFile(path.join(decksDir, "README.md"), "not a deck");
    await fs.writeFile(path.join(decksDir, "..secret.html"), "nope");

    const config = loadConfig({
      DECKS_DIR: decksDir,
      PORT: "0",
    });
    const library = createLibrary(config);
    app = http.createServer(createApp(config, library));
    appPort = await listen(app);
  });

  after(async () => {
    await close(app);
    await fs.rm(decksDir, { recursive: true, force: true });
  });

  it("lists local html decks without a GitHub token", async () => {
    const { response, text } = await request(appPort, "/");
    assert.equal(response.status, 200);
    assert.match(response.headers.get("content-type"), /text\/html/);
    assert.match(text, /Digital Cookie Decks/);
    assert.match(text, />Introduction to Vibe Coding</);
    assert.doesNotMatch(text, /Introduction to Vibe Coding — Digital Cookie/);
    assert.match(text, /Cover Only Deck/);
    assert.match(text, /href="\/decks\/introduction-to-vibe-coding.html"/);
    assert.doesNotMatch(text, /README/);
    assert.doesNotMatch(text, /secret/);
  });

  it("serves a local deck as html slides, not source", async () => {
    const { response, text } = await request(appPort, "/decks/introduction-to-vibe-coding.html");
    assert.equal(response.status, 200);
    assert.equal(response.headers.get("content-type"), "text/html; charset=utf-8");
    assert.match(text, /<!DOCTYPE html>/);
    assert.match(text, /<h1 class="cover-headline">Introduction to Vibe Coding<\/h1>/);
    assert.doesNotMatch(text, /&lt;h1/);
  });

  it("returns 404 for unknown, unlisted, or unsafe paths", async () => {
    const missing = await request(appPort, "/decks/nope.html");
    const readme = await request(appPort, "/decks/README.md");
    const traversal = await request(appPort, "/decks/..%2FREADME.md");
    const sneaky = await request(appPort, "/decks/..secret.html");
    assert.equal(missing.response.status, 404);
    assert.equal(readme.response.status, 404);
    assert.equal(traversal.response.status, 404);
    assert.equal(sneaky.response.status, 404);
  });
});

describe("optional github site", () => {
  let github;
  let app;
  let githubPort;
  let appPort;
  let githubHits = 0;
  const decks = {
    "introduction-to-vibe-coding.html": `<!DOCTYPE html><html><head><title>Introduction to Vibe Coding — Digital Cookie</title></head>
      <body><section class="slide-cover" data-title="Introduction to Vibe Coding"><h1 class="cover-headline">Introduction to Vibe Coding</h1></section></body></html>`,
    "cover-only.html": `<!DOCTYPE html><html><body><h1 class="cover-headline">Cover Only Deck</h1><p>Slides</p></body></html>`,
  };

  before(async () => {
    github = http.createServer((req, res) => {
      githubHits += 1;
      const auth = req.headers.authorization || "";
      if (auth !== `Bearer ${TOKEN}`) {
        res.writeHead(401, { "Content-Type": "application/json" });
        res.end(JSON.stringify({ message: "bad credentials" }));
        return;
      }

      const url = new URL(req.url, "http://github.local");
      if (url.pathname === "/repos/systemdigitalcookie-hash/digital-cookie-library/contents/decks") {
        const listing = [
          { name: "README.md", type: "file" },
          ...Object.keys(decks).map((name) => ({ name, type: "file" })),
        ];
        res.writeHead(200, { "Content-Type": "application/json" });
        res.end(JSON.stringify(listing));
        return;
      }

      const fileMatch = url.pathname.match(
        /^\/repos\/systemdigitalcookie-hash\/digital-cookie-library\/contents\/decks\/([^/]+)$/
      );
      if (fileMatch) {
        const name = decodeURIComponent(fileMatch[1]);
        if (!decks[name]) {
          res.writeHead(404, { "Content-Type": "application/json" });
          res.end(JSON.stringify({ message: "Not Found" }));
          return;
        }
        res.writeHead(200, { "Content-Type": "application/vnd.github.raw" });
        res.end(decks[name]);
        return;
      }

      res.writeHead(404);
      res.end("missing");
    });

    githubPort = await listen(github);

    const config = loadConfig({
      DECK_SOURCE: "github",
      GITHUB_TOKEN: TOKEN,
      GITHUB_API_BASE: `http://127.0.0.1:${githubPort}`,
      CACHE_TTL_MS: "60000",
      PORT: "0",
    });
    const library = createLibrary(config);
    app = http.createServer(createApp(config, library));
    appPort = await listen(app);
  });

  after(async () => {
    await close(app);
    await close(github);
  });

  it("lists github decks with cover titles", async () => {
    const { response, text } = await request(appPort, "/");
    assert.equal(response.status, 200);
    assert.match(text, />Introduction to Vibe Coding</);
    assert.match(text, /Cover Only Deck/);
    assert.doesNotMatch(text, /README/);
    assert.doesNotMatch(text, new RegExp(TOKEN));
  });

  it("does not expose the GitHub token", async () => {
    const home = await request(appPort, "/");
    const deck = await request(appPort, "/decks/cover-only.html");
    const missing = await request(appPort, "/decks/missing.html");
    for (const page of [home, deck, missing]) {
      assert.doesNotMatch(page.text, new RegExp(TOKEN));
      assert.doesNotMatch(JSON.stringify([...page.response.headers]), /test-token/);
    }
  });

  it("caches GitHub reads", async () => {
    const beforeHits = githubHits;
    await request(appPort, "/");
    await request(appPort, "/decks/introduction-to-vibe-coding.html");
    assert.equal(githubHits, beforeHits);
  });
});
