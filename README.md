# Digital Cookie library

Private library of Digital Cookie skills and slide decks, plus a small public site for sharing the decks.

- `skills/` holds skill folders.
- `skills/shorts-video-edit/SKILL.md` is the Shorts video editing workflow (v3).
- `decks/` holds slide decks as HTML files.
- `decks/introduction-to-vibe-coding.html` is the Introduction to Vibe Coding deck.

The website lists every `.html` file in the local `decks/` folder next to `server.js`. Add a new HTML file there, commit it, and it appears after the next deploy. There is no upload or admin UI.

## Run locally

```bash
npm start
```

Then open `http://localhost:3000`. No GitHub token is required for the default local mode.

```bash
npm test
```

## Environment variables

| Name | Required | Default | Purpose |
| --- | --- | --- | --- |
| `PORT` | no | `3000` | HTTP port. Railway sets this automatically. |
| `DECK_SOURCE` | no | `local` | `local` reads `decks/` from this service. Set to `github` to read decks from the GitHub API instead. |
| `DECKS_DIR` | no | `decks/` next to `server.js` | Local folder to read when `DECK_SOURCE` is `local`. |
| `GITHUB_TOKEN` | only if `DECK_SOURCE=github` | | Server-side token that can read this private repo. Never expose it to the browser. |
| `GITHUB_OWNER` | no | `systemdigitalcookie-hash` | GitHub owner, used only in GitHub mode. |
| `GITHUB_REPO` | no | `digital-cookie-library` | GitHub repository name, used only in GitHub mode. |
| `GITHUB_REF` | no | `main` | Branch to read decks from in GitHub mode. |
| `CACHE_TTL_MS` | no | `120000` | In-memory cache lifetime for GitHub mode. |
| `GITHUB_API_BASE` | no | `https://api.github.com` | Override only for tests. |

GitHub mode is optional. Use it only when `DECK_SOURCE=github` and `GITHUB_TOKEN` is set. A fine-grained token with **Contents: Read**, or a classic token with `repo` scope, is enough.

## Railway

Deploy this repo as one Node service by uploading or connecting the repo, including `decks/` and `skills/`. Railway detects `package.json` and runs `npm start`.

No environment variables are required for the default local mode.

Deck pages are public to anyone with the link. There is no password or login.
