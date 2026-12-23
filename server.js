import http from "node:http";
import { pathToFileURL } from "node:url";
import {
  createLibrary,
  loadConfig,
  renderHomePage,
  renderNotFound,
} from "./lib.js";

function send(res, status, body, headers = {}) {
  const payload = Buffer.isBuffer(body) ? body : Buffer.from(String(body), "utf8");
  res.writeHead(status, {
    "Content-Length": payload.length,
    "X-Content-Type-Options": "nosniff",
    ...headers,
  });
  res.end(payload);
}

function sendHtml(res, status, html, cacheSeconds) {
  send(res, status, html, {
    "Content-Type": "text/html; charset=utf-8",
    "Cache-Control": `public, max-age=${cacheSeconds}`,
  });
}

export function createApp(config = loadConfig(), library = createLibrary(config)) {
  const cacheSeconds = Math.max(1, Math.round(config.cacheTtlMs / 1000));

  return async function handle(req, res) {
    try {
      const url = new URL(req.url || "/", "http://localhost");
      const method = req.method || "GET";

      if (method !== "GET" && method !== "HEAD") {
        send(res, 405, "Method not allowed", {
          "Content-Type": "text/plain; charset=utf-8",
          Allow: "GET, HEAD",
        });
        return;
      }

      if (url.pathname === "/health") {
        send(res, 200, "ok", { "Content-Type": "text/plain; charset=utf-8" });
        return;
      }

      if (url.pathname === "/") {
        try {
          const decks = await library.listDecks();
          const html = renderHomePage({ decks });
          if (method === "HEAD") {
            sendHtml(res, 200, "", cacheSeconds);
            return;
          }
          sendHtml(res, 200, html, cacheSeconds);
        } catch (error) {
          const html = renderHomePage({
            error: "Decks could not be loaded right now.",
          });
          sendHtml(res, error.status === 500 ? 500 : 502, html, 0);
        }
        return;
      }

      const deckMatch = url.pathname.match(/^\/decks\/([^/]+)$/);
      if (deckMatch) {
        const filename = decodeURIComponent(deckMatch[1]);
        try {
          const html = await library.getDeckHtml(filename);
          if (method === "HEAD") {
            sendHtml(res, 200, "", cacheSeconds);
            return;
          }
          sendHtml(res, 200, html, cacheSeconds);
        } catch (error) {
          const status = error.status === 404 ? 404 : 502;
          sendHtml(res, status, renderNotFound(), 0);
        }
        return;
      }

      sendHtml(res, 404, renderNotFound(), 0);
    } catch {
      send(res, 500, "Server error", { "Content-Type": "text/plain; charset=utf-8" });
    }
  };
}

export function startServer(config = loadConfig()) {
  const library = createLibrary(config);
  const server = http.createServer(createApp(config, library));
  server.listen(config.port, "0.0.0.0", () => {
    console.log(`Digital Cookie Decks listening on ${config.port}`);
  });
  return server;
}

const isDirectRun = process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href;
if (isDirectRun) {
  startServer();
}
