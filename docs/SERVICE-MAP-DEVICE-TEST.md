# Services map device test — 2 December 2026

## Follow-up: smaller realistic objects

Replaced the original vector-style objects with 16 generated transparent PNG product renders. Plumbing uses a polished chrome adjustable wrench; repair work uses a glossy blue industrial helmet. Other trades have matching realistic equipment/materials. Assets are bundled locally and Coil decodes them at display size.

Visible object sizes are now 28dp normal / 34dp selected, down from 58dp / 68dp containers. The invisible target remains 48dp. Marker frames and selected-label spacing were reduced accordingly. Both live and Preview Android builds passed. Preview was installed wirelessly, and screenshots confirmed the new smaller objects, transparent backgrounds, material reflections and no circular backplates. Tapping the small chrome wrench selected SparkPlumb Express; Plumbing filtering retained the correct two providers. Evidence: `.scratch/services-map-realistic-small.png` and `.scratch/services-map-chrome-plumbing.png`.

The interaction checks below describe the earlier, larger-object revision unless explicitly repeated above. The dense-map limitation is substantially reduced by the smaller objects; marker clustering remains a separate future capability.

Device: Samsung SM-A805F, connected through paired wireless ADB. Updated both Preview and live APKs with `install -r`; existing data retained.

## Passed on the device

- Open Services → Nearby and load OpenStreetMap tiles.
- Render standalone full-colour service objects with no circular service-pin backplates. Visually inspected blue plumbing hard hats, tools, moving boxes, mower and AC equipment.
- Tap the blue plumbing object: selected marker enlarges and its provider card changes to SparkPlumb Express.
- Plumbing category shows two sample providers and only plumbing marker objects.
- The 4.5+ rating filter narrows Plumbing to one provider; its marker remains selectable.
- Switch map → list → map, preserving results.
- Zoom in/out and recenter without losing the selected filter.
- Unmatched search returns zero results; Clear filters restores the 16 sample providers.
- Pan the map; controls and subsequent filtering remain usable.
- Live guest Services → Nearby shows zero providers and the recovery guidance, without leaking sample markers.

No bookings, payments, messages or location permissions were submitted by these checks. Preview's seeded location/providers were used for populated-map testing. No matching app-process crash entry appeared in the checked crash buffer; this does not certify untested journeys or absence of older/evicted crashes.

## Visual limitation

In the unfiltered view, geographically close service objects overlap and some fall behind the provider sheet. Category filtering and zoom separate them. Marker clustering/decluttering remains useful follow-up polish; no artificial marker coordinates were introduced.

The phone was returned to Preview's Plumbing map. Evidence is stored locally in ignored `.scratch/services-map-all.png`, `.scratch/services-map-plumbing.png`, `.scratch/services-map-live.png`, and the associated UI snapshots. The PowerShell helper's initial Unicode assertion problem was corrected before rerunning the interaction checks successfully.
