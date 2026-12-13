# Closet

A morning outfit planner web app. Photograph each clothing item (the background is removed in the browser), set your workplace, and each morning it suggests a work outfit from clean clothes that suits the weather, with one more professional option. Wears are tracked so dirty items are skipped until laundry is done.

- Static site, no backend. All photos and data stay in your browser (IndexedDB); use Settings > Backup to save a copy.
- Weather: [Open-Meteo](https://open-meteo.com) (free, no key).
- Background removal: [@imgly/background-removal](https://github.com/imgly/background-removal-js), run in the browser.
