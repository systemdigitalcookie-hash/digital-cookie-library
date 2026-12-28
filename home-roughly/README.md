# Home, Roughly

A pixel art life story about leaving a job, buying an old motorhome, and what happens on the road: work, friends, night creatures, love, children, a small photo channel that grows, and seven countries to drive around. Android, fully offline.

- `app/src/main/assets/www/` is the game. Open `index.html` in a browser to play it without Android.
  - `data.js`: towns, goods, decor, passengers, postcards and text
  - `story.js`: people, conversations, the main questline, pets and upgrades
  - `art.js`, `decor.js`, `places.js`: every sprite, landscape, shop and icon, drawn in code
  - `map.js`: the travel map and route picker
  - `life.js`: walking around town, and cooking, sleeping, TV and music in the van
  - `gigs.js`: walking inside shops, part-time shifts, mini-games and street surprises
  - `world.js`: needs, daily wants, townsfolk routines and ambient life
  - `episodes.js`: one-time stories with choices that change the towns
  - `street.js`: the mailbox (story), road sign, noticeboard and favors in the street
  - `days.js`: the game's calendar, living costs, phone calls and roadside events
  - `heart.js`: the office opening, night creatures, romance, marriage and children
  - `cozy.js`: seasons, weather, the garden, foraging, fishing, gifts and festivals
  - `book.js`: the people book, the overnight stall, the morning ledger and tool upgrades
  - `audio.js`: the soundtrack and sound effects, original and synthesised live, with no samples
  - `lands.js`: the format for a country, and how it joins the game
  - `land_xx.js`, `talk_xx.js`: one pair per country (`us`, `jp`, `hk`, `vn`, `my`, `sg`, `id`): towns, art, people, mysteries, quests, music and conversations
  - `scenes.js`: conversations told like a visual novel, and the mysteries
  - `phone.js`: the phone: photo channel, people, story, mysteries, glossary, trophies, music and settings
  - `sea.js`, `ferry.js`: the world map, crossings, and the ferry you can walk around
  - `atlas.js`, `cmaps.js`: real coastlines for the world map and each country
  - `cards.js`: Postmarks, the trading cards: packs, binder, prices and the match game
  - `laptop.js`, `vanshop.js`: remote work and games on the laptop, and selling from the van
  - `city.js`: the engine for one-of-a-kind shops, sights and the Guidebook
  - `city_my.js`, `city_sg.js`, `city_jp.js`, `city_hk.js`, `city_vn.js`, `city_id.js`, `city_us.js`, `talk_kl.js`: the rebuilt cities of Malaysia, Singapore, Japan, Hong Kong, Vietnam, Indonesia and the USA
  - `play1.js` to `play8.js`: their mini games, one idea each
  - `guide.js`: the tutorial, tips and "Show me" pointers
  - `game.js`: travel, decorating, trading, saving and screens
- `app/src/main/java/` is a small wrapper that shows the game on Android.

## Build the APK

Needs JDK 17 or later, Gradle 8.7 or later and the Android SDK (platform 34), with `ANDROID_HOME` set.

```bash
gradle assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. `debug.keystore` is a throwaway test key kept here so new builds install over old ones without losing your save. Make a private key before publishing to a store.

The font is Jersey 20, under the SIL Open Font License.
