# MyNoCounts Android prototype 0.1

Build with JDK 17, Android SDK 35 and Gradle 8.9: `gradle -p android :app:testDebugUnitTest :app:assembleDebug :fixture:assembleDebug`. GitHub Actions builds both debug APKs. Install both on an Android 8+ test phone. No device test has been performed by the authoring environment.

## Live controlled demo
1. Launch MyNoCounts. Select Consent Lab. Choose Rejected tracking; enter scenario "Consent Lab button"; confirm.
2. Start VPN and open Consent Lab. Leave its continue-after-rejection switch off. Press Reject tracking. Confirm the local response in Consent Lab. Return to MyNoCounts and stop.
3. Repeat with Accepted tracking and the same scenario; press Accept tracking in Consent Lab. Stop. Refresh to compare.
4. Repeat rejection with the switch on. The actual UDP DNS request for the synthetic tracker now appears in the rejected session. Refresh to compare the latest rejected and accepted windows. Capture and stop each session promptly and use matched durations.
5. Take a screenshot of Consent Lab, import it using local OCR, confirm actual consent choice manually. Export JSON with the Android document picker.

The fixture uses real UDP packets sent explicitly to the VPN virtual DNS IP, not a simulated dashboard. Reserved .test names receive a local synthetic NXDOMAIN response, no external tracker or server. This is one fixture APK with two modes, not two test apps. A successful fixture does not establish ordinary app DNS capture reliability.

## Limitations / release gate
Only scoped IPv4 UDP DNS requests reaching the virtual DNS server are observed. Non-DNS traffic is not routed into the VPN. No general TCP/UDP forwarding, DNS-over-TLS/HTTPS, IPv6 DNS capture, full hostname retention, or verified tracker-domain list. Ordinary DNS forwarding uses the existing network resolver via protected sockets; it can fail or alter resolver behavior. Do not use on sensitive apps or with strict Private DNS, an existing VPN or lockdown. No automatic consent state detection: user confirms manually. OCR is bundled ML Kit Latin recognition. Local JSON records grouped domains, counts, app package, scenario, times, consent state and errors; grouping last two labels is approximate, not public-suffix aware. No raw screenshot or payload stored. No verified legal or compliance verdict. No claims about third-party trackers. Test on real phone and validate network continuity, scope, OCR, stopped service and repeated sessions before submission. Debug APKs are not production releases.

## Extended connection analysis and validation
See [external connection metadata import](docs/connection-import.md) for IPv4/IPv6 TCP/UDP connection evidence and [device validation matrix](docs/device-validation.md) for emulator checks and the physical-device acceptance protocol. Native live observation remains DNS-only; connection analysis uses a separately authorized external capture.
