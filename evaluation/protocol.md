# Evaluation protocol

## Controlled experiments
Use two team-owned fixture apps with the same visible consent options and synthetic network events. Fixture A stops the synthetic tracking event after rejection; fixture B deliberately continues. Both retain essential traffic. A third negative control uses an unknown destination, which should not trigger a definitive alert. Compare with team-controlled endpoint logs. No actual personal identifiers.

Run at least five repetitions per app and consent state (proposed minimum, not completed). Reset fixture state before each trial; keep actions, duration, connectivity and app version fixed. Randomize order when practical. Record failures and incomplete captures rather than discarding them. Repeat after changing consent within one installation as a separate experiment.

| Metric | Definition |
|---|---|
| False alert rate | Flagged negative-control sessions / negative-control sessions |
| Miss rate | Unflagged known inconsistent sessions / known inconsistent sessions |
| Unknown rate | Unclassifiable sessions / total sessions |
| Consent extraction | Correct user-confirmed category/state versus fixture labels; also record pre-confirmation OCR accuracy |
| Visibility | Captured expected connection events / expected events, using fixture logs with explicit matching |
| Repeatability | Agreement of result category across matched trials |
| Latency | Time from session completion to report, median and p95 |
| Device cost | Battery, memory and network throughput compared with no-capture baseline |

Report counts, denominators and device/OS versions. Unknowns must be reported separately and cannot inflate accuracy. No benchmark values or acceptance claims exist at Round 1.

## Live demonstration
Judge picks a consent state on each fixture; the phone displays actual local observations and compares matched sessions. Show the controlled server's synthetic ground truth separately. Show an uncertainty case. Airplane mode can demonstrate report processing, but live network observations need connectivity. Do not present simulated observations as real.

## Future user validation
With informed permission, evaluate whether non-specialists can interpret reports and distinguish possible inconsistencies from proven disclosure. Any third-party app testing should avoid real credentials, unauthorized access and public allegations.
