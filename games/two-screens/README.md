# Two Screens

A tiny Android test: can one game use the inside and the outside screen of a foldable at the same time?

Highest card wins. One player's cards are on the inside screen, the other's on the outside one, and
neither shows the other's. The inside screen also says what works: whether the outside screen is
offered, whether it is on, whether touch on it arrives, and how long a tap takes to be drawn on the
other screen. If the phone refuses the outside screen, the game runs on two halves of the inside one.

It uses Jetpack WindowManager's `presentContentOnWindowArea` (Android 14 and later, where the phone offers it),
and a `Presentation` where the outside screen is listed as a second display instead.

Build: `gradle testDebugUnitTest assembleDebug`. `app/debug.keystore` is a throwaway test key, kept
here so that a new build installs over the old one.
