# Digital Cookie library

Private library of Digital Cookie skills and slide decks, plus a small public site for sharing the decks.

- `skills/` holds skill folders.
- `decks/` holds slide decks as HTML files.
- `decks/introduction-to-vibe-coding.html` is the Introduction to Vibe Coding deck.

The website lists every `.html` file in `decks/` on the `main` branch of this repo. Add a new HTML file there and it appears on the site after the cache refresh. There is no upload or admin UI.

## Run locally

```bash
export GITHUB_TOKEN=your_token_here
npm start
```

Then open `http://localhost:3000`.

```bash
npm test
```

## Environment variables

| Name | Required | Default | Purpose |
| --- | --- | --- | --- |
| `GITHUB_TOKEN` | yes | | Server-side token that can read this private repo. Never expose it to the browser. |
| `GITHUB_OWNER` | no | `systemdigitalcookie-hash` | GitHub owner of the library repo. |
| `GITHUB_REPO` | no | `digital-cookie-library` | GitHub repository name. |
| `GITHUB_REF` | no | `main` | Branch to read decks from. |
| `CACHE_TTL_MS` | no | `120000` | In-memory cache lifetime. Two minutes keeps the site cheap and shows a new deck within a few minutes. |
| `PORT` | no | `3000` | HTTP port. Railway sets this automatically. |
| `GITHUB_API_BASE` | no | `https://api.github.com` | Override only for tests. |

Use a fine-grained personal access token with **Contents: Read** on `digital-cookie-library`, or a classic token with `repo` scope.

## Railway

Deploy this repo as one Node service. Railway detects `package.json` and runs `npm start`.

Set `GITHUB_TOKEN` on the service. The other variables can stay at their defaults.

Deck pages are public to anyone with the link. There is no password or login.
