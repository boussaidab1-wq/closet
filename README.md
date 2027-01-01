# Closet

A morning outfit planner web app. Photograph each clothing item (the background is removed in the browser), set your workplace, and each morning it suggests a work outfit from clean clothes that suits the weather, with one more professional option. Wears are tracked so dirty items are skipped until laundry is done.

- Static site, no backend. All photos and data stay in your browser (IndexedDB); use Settings > Backup to save a copy.
- Weather: [Open-Meteo](https://open-meteo.com) (free, no key).
- Background removal: [@imgly/background-removal](https://github.com/imgly/background-removal-js), run in the browser.
- Home screen widget (Android): `closet-widget.apk`, source in `widget/`, built with `widget/build.sh`. Closet hands it the outfit through an `intent:` link on a tap, so the photos stay on the phone. The signing key is kept out of this repo; updates must be signed with the same key.
