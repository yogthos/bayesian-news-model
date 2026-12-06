# Escalation calibration priors: live-track candidate (written before the replays below)

The question: does augur.calibrate's `:prior :neighbour` (thin bins borrow the calibration of the nearest bin seen at least `:populated` times) or `:bin-prior :center` (every bin stands for its centre, so the map is monotone at bin edges) calibrate the event model's escalation probabilities better than the legacy calibrator? Live track only: the ledger's base and the 2027-Q1 issue keep the legacy calibrator.

## Variants

1. `legacy`: `:prior :raw`, `:bin-prior :query` (the default; the baseline).
2. `center`: `:prior :raw`, `:bin-prior :center` (the correctness fix alone).
3. `neighbour-center`: `:prior :neighbour`, `:bin-prior :center`, `:populated` 10 (the shrink).

`:populated` 30 is not tried: the protest/active diagnosis (6 December 2026, below) found the harmful lenders had already seen 31-35 forecasts, so a higher threshold does not reach the cause.

## Decision rule

A variant is promoted to the live track only if, on the development run (v6-q) and then once on the confirmation run (v2-q) with nothing changed in between:

- overall Brier and log score are no worse than `legacy`'s (difference at most +0.5% of legacy's);
- thin-bin Brier and log score improve on `legacy`'s;
- no key ([channel stratum]) and no stratum is worse than `legacy` by more than 5% in Brier or in log score.

`center` is judged on the same rule but is a correctness fix: it may be adopted for the live track if it passes, whatever `neighbour-center` does.

## Protest/active diagnosis (6 December 2026, v6-q, `neighbour` on the legacy bin prior)

`[:protest :active]` has about 12 rows an origin, so nearly every bin is thin and borrows. The losses come from borrowing a multiplicative calibration ratio from a distant, low-probability bin: bin 0 (raw p up to 0.02, centre 0.01), where an observed rate near 0.1 is a ratio of 8 to 13, applied to raw p near 0.3. They concentrate in 2000-2003, while the table was young; the lenders had seen 31-35 forecasts. One origin borrowed a ratio of 0 and forecast 0.001 for a row that came true. A systematic weakness of ratio borrowing, not one episode and not the bin-edge defect.

## Results (6 December 2026; `jolt -A:tools -M -m bnm.calibration-replay <run>`, augur c6cd2e1)

Differences against `legacy`, relative; negative is better.

| run | variant | overall Brier / log | thin bins Brier / log | worst key or stratum |
|---|---|---|---|---|
| v6-q (development) | center | +0.00% / +0.02% | +0.21% / +0.06% | protest/active +0.29% / +0.05% |
| v6-q (development) | neighbour-center | -0.25% / -0.09% | -6.90% / -3.00% | **protest/active +12.0% / +14.1%** |
| v2-q (confirmation) | center | +0.00% / +0.00% | +0.28% / -0.39% | verbal-conflict/quiet +0.14% / +0.03% |
| v2-q (confirmation) | neighbour-center | -0.41% / -0.23% | -12.6% / -7.6% | none worse; protest/active -20.0% / -9.9% |

Decision, by the rule above:
- `neighbour-center` is **not promoted**. It fails on the development run (protest/active worse by more than 5% in both scores), though it passes on the confirmation run; the rule needs both. It stays on the live-calibration branch.
- `center` is **not adopted** under the rule: its thin-bin Brier is slightly worse on both runs (+0.2-0.3%). It changes scores by less than 0.3% anywhere, so the edge defect costs almost nothing in score; it remains available in augur as an option for anyone who needs the map monotone.
- Not tried after seeing these: any other `:populated`, a protest/active exception, or a different lender rule. A redesign (borrowing in log-odds rather than as a ratio, or only from adjacent bins) would be a new study with its own rule, written before its replays.
