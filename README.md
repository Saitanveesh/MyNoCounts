<div align="center">

# MyNoCounts

**Does your privacy choice change what an app actually does?**

Independent mobile privacy auditing · Team Acrom  
iQOO Builders Cup 2026 | Open Innovation | Round 1 concept

</div>

## The problem

A person rejects advertising and tracking in an app. The screen acknowledges the choice, but the person cannot easily examine whether the app's subsequent network behaviour changes. Permission dashboards show resource access, consent managers record choices, and network monitors show connections. Connecting these observations to the user's specific decision remains difficult for ordinary users.

## Evidence

![Published research on Android consent enforcement](assets/consent-evidence.svg)

A 2026 study by Morel et al. screened 4,482 downloadable Android apps, identifying 576 that implemented the Transparency and Consent Framework (TCF). In the relevant traffic-analysis subsets, 364 of 550 transmitted the Android Advertising ID (AAID) after all consent choices were refused, and 284 of 513 transmitted it during banner interaction before choices were confirmed. [Paper, Table 6](https://arxiv.org/html/2602.20222v1#S5.T6). These are published research measurements, not MyNoCounts results or estimates for India.

A separate study of 400 Android and iOS apps found that nearly half contacted third-party tracker domains despite withheld tracking consent. [Paci et al., ARES 2023](https://doi.org/10.1145/3600160.3605079).

India's DPDP Rules, 2025 introduce a phased data protection framework, strengthening the relevance of practical privacy transparency. [Official notification](https://www.meity.gov.in/static/uploads/2025/11/53450e6e5dc0bfa85ebd78686cadad39.pdf). This proposal is not a legal compliance certification.

## The solution

MyNoCounts is a proposed Android application that lets people run a guided comparison of app network behaviour before a consent decision, after rejection, and after acceptance where practical. It combines local machine-learning-based text recognition with user-confirmed consent categories, a user-authorized local VPN monitor and reproducible comparison of observable network metadata.

![Proposed system architecture](assets/architecture.svg)

| Step | What the user does | What the phone does |
|---|---|---|
| 1 | Select an app and authorize a test | Starts a scoped network observation session |
| 2 | Review its consent screen | Local OCR extracts text; user confirms the choice and purpose |
| 3 | Reject or accept tracking | Records the selected state and observation window |
| 4 | Repeat equivalent actions under another state | Compares observed destinations, timing and connection counts |
| 5 | Review the findings | Displays supporting evidence, unknowns and an exportable local report |

No root, remote inspection service or interception of encrypted content is required for the proposed core. Internet access is needed for apps that communicate over the network; the analysis itself is intended to run locally.

## What makes it different

| Existing approach | Main function |
|---|---|
| Android Privacy Dashboard | Permission access history |
| [TrackerControl](https://github.com/TrackerControl/tracker-control-android) | Monitor and block tracking |
| [PCAPdroid](https://github.com/emanuele-f/PCAPdroid) | Network monitoring and packet capture |
| [Feroot DXComply](https://www.feroot.com/mobile-app-consent-audit/) | Enterprise consent audits, including native mobile apps |
| MyNoCounts (proposed) | Guided personal consent experiments, local analysis, understandable evidence and explicit uncertainty |

Consent auditing already exists. Our proposed contribution is a consumer-side, phone-native workflow, not the invention of tracking detection or consent auditing. We will evaluate whether it reduces the expertise needed to run and interpret a controlled comparison.

## Why the smartphone is essential

- Android's VPN interface provides scoped, user-authorized network observation.
- On-device OCR interprets consent screens without sending them to a remote model.
- Local storage holds confirmed choices, time-stamped observations and reports.
- The comparison runs on the same device as the app under observation.

## Prototype and live demonstration

Two team-controlled test apps will present comparable consent screens. One will stop contacting a designated synthetic tracking endpoint after rejection; the other will continue. The judge can choose the consent state and watch the resulting live observations. Server-side synthetic event logs provide ground truth. No actual advertising identifiers or private user data will be collected.

| Day | Deliverable |
|---|---|
| 16 Dec | Android shell; scoped capture and forwarding feasibility gate |
| 17 Dec | Consent capture/OCR and explicit user confirmation |
| 18 Dec | Session comparison and unknown-destination handling |
| 19 Dec | Controlled test apps, reports and validation |
| 20 Dec | Device performance tests and live demonstration |

Primary engineering risk: reliable VPN forwarding and destination attribution on the target phone. If live capture cannot be made reliable, use a clearly labelled local import of authorized capture metadata for the prototype and do not claim live integration.

## Success criteria

Proposed evaluation: false-alert rate, missed-inconsistency rate, consent extraction accuracy, destination visibility, audit repeatability, processing latency and battery overhead. No performance measurements have been collected yet.

## Boundaries

A tracker-domain connection is not proof of personal-data disclosure, tracking purpose or a legal violation. Encrypted DNS, TLS, shared infrastructure, caching and server-side processing limit visibility. No observed activity does not establish compliance. The report distinguishes observations, possible inconsistencies and insufficient evidence. No third-party payload decryption, covert monitoring or automated accusations.

## Further reading

- [Research evidence and source interpretation](research/evidence.md)
- [Source data for the graph](data/published-findings.csv)
- [Technical design and feasibility](docs/technical-design.md)
- [Evaluation and demonstration protocol](evaluation/protocol.md)
- [Project state and scope](docs/STATE.md)

**Round 2 development:** [Android prototype source and device demo instructions](android/README.md). Native application, limited DNS observation service, consent OCR, paired-session comparison and controlled fixture are implemented in source. APK build and physical-device validation are separate gates; full traffic observation and third-party tracker classification are not implemented. The original Round 1 research figures above are not product measurements.
