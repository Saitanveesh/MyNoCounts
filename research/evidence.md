# Research evidence

## E1 — Morel et al. (PoPETs 2026)
[Publication](https://crysp.petsymposium.org/popets/2026/popets-2026-0068.php) · [Full text, Table 6](https://arxiv.org/html/2602.20222v1#S5.T6)

| Measure | Count | Denominator | Rate |
|---|---:|---:|---:|
| Downloaded apps implementing TCF | 576 | 4482 | 12.85% |
| AAID transmission after refusing all consent, passive stage | 364 | 550 | 66.2% |
| AAID transmission during banner interaction, active stage | 284 | 513 | 55.3% |

The studies use distinct analysis subsets. The two percentages are not a before-and-after reduction and should never be subtracted to infer an effect. The authors used emulator-based experiments and inspected AAID transmission; MyNoCounts proposes a more limited metadata-based observation on physical devices. Neither the study nor our proposal establishes Indian market prevalence.

## E2 — Paci, Pizzoli and Zannone (ARES 2023)
[A Comprehensive Study on Third-Party User Tracking in Mobile Applications](https://doi.org/10.1145/3600160.3605079)

The study covered 200 Android apps and their 200 iOS counterparts. Nearly half contacted third-party tracker domains despite withheld tracking consent. Domain contact and disclosure of personal data are different findings.

## E3 — India: DPDP Rules 2025
[Official MeitY notification](https://www.meity.gov.in/static/uploads/2025/11/53450e6e5dc0bfa85ebd78686cadad39.pdf)

Rule 1 establishes staged commencement: certain rules on publication, Rule 4 one year later, and specified remaining rules eighteen months later. This is regulatory context, not evidence of specific Indian applications violating the law.

## E4 — Existing solutions
- [Feroot native mobile consent audit](https://www.feroot.com/mobile-app-consent-audit/) — close enterprise competitor; vendor describes code-free consent testing.
- [TrackerControl](https://github.com/TrackerControl/tracker-control-android) — local monitoring and blocking.
- [PCAPdroid](https://github.com/emanuele-f/PCAPdroid) — no-root network observation.

The unmet need is a hypothesis about consumer accessibility and workflow, not a claim of exclusive novelty. User testing and a broader competitor review are required.
