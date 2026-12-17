# Device validation matrix

CI emulator smoke: install and launch both APKs; check the fixture does not send a request without the scoped VPN. This is not the live capture acceptance gate. The physical Android device is not connected to the development environment.

Physical acceptance protocol (record device model, Android release, date, APK commit and evidence):
- Install both APKs, launch and inspect UI; screenshot consent and import OCR locally.
- Select Consent Lab. Authorize VPN with consent and scenario label. Run accepted / rejected matched sessions with fixture switch off, then rejected with switch on. Verify local response and observed query counts against fixture ground truth; export JSON.
- Confirm unrelated app excluded; stop/revoke VPN and verify notification and normal connectivity; test 120-second timeout. Repeat 3 times. Check errors, battery and latency. Test with ordinary DNS and Private DNS; report limitations, never disable security settings just to force a pass.
- Broader connection import: capture one consenting test app using PCAPdroid with TLS decryption off; export fresh complete CSV for both choices, import selected package and confirm totals against source. Check other-app rows ignored, missing evidence and malformed file handled.
- No physical pass, measured performance, full-native-flow forwarding or submission-ready release claim without results.

Emulator validation files are uploaded by CI. Debug APKs are available from the build artifact, not yet a public release.
