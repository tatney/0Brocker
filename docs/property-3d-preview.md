# Property interior tour

House details offer an on-demand illustrative furnished interior. The viewer starts in the living room and provides bedroom, wardrobe, kitchen, bathroom, and roof-free whole-home views. Room selection and Next room use immediate camera changes. Drag to orbit, pinch to zoom, reset, and optional rotation are supported. Reduced-motion preferences disable automatic rotation; hidden documents stop rotating.

The canvas fills the available mobile viewport behind overlay room controls. Android provides a native Back to property button and system Back dismissal; browser navigation provides a Back button. Android uses a WebView without file access, content access, or a native JavaScript bridge. Desktop and iOS currently show an availability notice.

The model and furnishings are illustrative, not an accurate representation of a listing. Real tours require owner-supplied models and a future model-upload workflow. Internet and WebGL are required; pinned Three.js 0.180.0 modules load from jsDelivr. Errors display retry guidance.

Edit webApp/src/webMain/resources/property-preview.html, then run node scripts/sync-property-preview.mjs to update Android's embedded document. The Android copy hides the browser Back button in favor of the native dismissal button.

The existing geographic map retains filtering, price pins, pan/zoom, and list mode. Initial camera positioning uses an available listing coordinate. Listings without coordinates remain available in list view.


Owner-supplied panoramas and GLB models now use a separate real-media viewer. See docs/owner-virtual-tours.md for formats, upload controls, privacy, rollout, and platform support. The illustrative interior demo is never substituted when uploaded media fails to load.
