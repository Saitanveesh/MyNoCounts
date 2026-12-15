# Technical design

## Proposed MVP
Android (Kotlin), foreground services, local OCR, deterministic comparison and a local evidence store. Target physical Android phone: iQOO 16 where available. No NPU acceleration is claimed.

### Observation
The user explicitly authorizes a VPN session and selects a target app. VpnService.Builder.addAllowedApplication scopes traffic. A TUN interface alone does not forward traffic; a tested userspace forwarding mechanism with protected outbound sockets is necessary. Validate TCP/UDP, IPv4/IPv6 and DNS behaviour, connection continuity and capture coverage. Check third-party component licenses before incorporation; do not copy a pre-existing competition project. If a flow is not supported, report coverage loss rather than treating it as no traffic.

References: [VPN guide](https://developer.android.com/develop/connectivity/vpn), [VpnService](https://developer.android.com/reference/android/net/VpnService).

### Consent interpretation
Use user-selected screenshots or explicit MediaProjection permission for narrowly scoped capture. Use bundled [ML Kit Text Recognition](https://developers.google.com/ml-kit/vision/text-recognition/v2/android) and a local purpose-category parser. OCR is the ML component; rules are not represented as a trained AI model. User confirms state and categories; unsupported languages, inaccessible screens or unclear choices remain unknown. No automated clicks or bypass of secure windows. [MediaProjection guide](https://developer.android.com/media/grow/media-projection).

### Differential analysis
Record session ID, app package/version, consent state, timestamp, duration, network type, destination when visible, classification source/version, transport, flow counts, and attribution confidence. Compare equivalent actions across repeated sessions. Keep known tracking-related domains, essential/unknown endpoints separate. DNS encryption, ECH, shared hosts and direct IP connections may make classification impossible. No TLS interception. Baseline observation may be influenced by startup or caching; count unique destinations and connection events separately.

### Findings
- Observed: directly recorded metadata.
- Possible inconsistency: repeated tracking-related activity after rejection, supported by confirmed state.
- Not observed: nothing identified within stated coverage and test window.
- Insufficient evidence: missing state, destination or capture coverage.

Never infer a legal violation solely from domain category.

### Security and privacy
Capture metadata only; do not retain packet payloads, credentials or unrelated apps' traffic. Local app-private storage, user-controlled deletion/export, redacted reports, no telemetry. SHA-256 manifest and optional Android Keystore signature indicate post-capture changes, not completeness or truth. Avoid remote VPN servers. Explain existing VPN conflicts and offer stop control. Controlled fixtures use synthetic IDs and a team-owned endpoint.

## Implementation gate
First verify reliable capture and forwarding on the actual device. If infeasible within the prototype window, build local comparison using an explicitly imported authorized metadata trace and label integration as incomplete. No app code has been implemented in this repository at concept stage.
