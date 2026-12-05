# StatusHD

A small Android utility for selecting photos or videos, saving a byte-for-byte copy locally, and sharing the original selected media through Android's share sheet.

## Build APK

1. Open the **Actions** tab in this repository.
2. Select **Build StatusHD APK**.
3. Tap **Run workflow** (or wait for a push-triggered build).
4. Open the completed run and download the `StatusHD-debug-apk` artifact.
5. Extract the ZIP to get `app-debug.apk`.

## Important limitation

StatusHD does not re-encode or upscale the selected file. WhatsApp may still compress media when it is uploaded as a Status. Use WhatsApp's HD option if it is offered; this app cannot force WhatsApp to retain original quality.
