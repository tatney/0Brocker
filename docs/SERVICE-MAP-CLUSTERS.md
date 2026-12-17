# Services map clustering — 3 December 2026

Nearby service objects now group into numbered clusters within a 52dp screen-space radius. Tapping a cluster zooms two levels around its projected center. At maximum zoom, a scrollable provider-name picker handles shared coordinates. The selected provider stays separate and draws after other markers. Property pins retain their existing behavior; provider coordinates and search results are unchanged.

Clustering uses stable provider-ID ordering and recomputes with the camera and filtered pins. Four new regression tests cover grouping, selected-provider visibility, zoom separation, input-order stability, unchanged coordinates, property pins and empty results.

Validation:

- Shared JVM suite: 141 tests, 140 passed, one skipped, no failures or errors.
- Preview and regular Android debug builds passed; APKs exported under `apk/`.
- Updated Preview and regular app installed wirelessly on Samsung SM-A805F with data retained. Interaction checks below used Preview; the regular app's populated map remains unverified.
- A broad Preview search showed numbered clusters. Tapping one expanded the map while retaining all 16 sample results; selecting the expanded plumbing marker changed the card to SparkPlumb Express.
- List/map switching retained results. Clear filters restored the search-first empty map. Searching `plumber` returned two selectable plumbing markers.
- Screenshots: `.scratch/services-clusters.png`, `.scratch/services-cluster-expanded.png`, `.scratch/services-clusters-plumbing.png`.

The maximum-zoom picker has not been exercised on the phone because the existing fixtures do not share exact coordinates. This work does not verify populated production catalogues or booking flows. The existing provider sheet can still cover markers in the lower map area.
