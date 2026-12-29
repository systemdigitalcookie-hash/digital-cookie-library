# Skills

Skill folders go here. Each skill is its own folder with a SKILL.md file.

## Shared rules for every project

These rules apply to every project, whether the work is done by staff or by their AI.

### Private by default

1. **Before deploying, write down what is public and what is private.** List which pages, API routes and stored files are public and which need sign-in.
2. **Enforce sign-in on the server by default.** Every private route and file must refuse signed-out requests from the first deploy. Never rely on a password being set later.
3. **Test it.** Try each private route and file with a signed-out request and, if the app has roles, with a user who has no access. Both must be refused.

> Note: this rule will move into the Cloudflare skill once that skill exists.
