# Principles every addition keeps

What the project has learned to work, written down so new mechanisms
(stocks and flows, delays, archetypes; docs/STOCK-FLOW.md) add fidelity
without losing it. A design that fails one of these is not merged. The
mechanical ones are smoke checks (bnm.lattice-smoke).

1. **On the lattice.** Every quantity lives at a node: a place (country,
   subregion, region, world), a time scale (quarter, year, half-decade)
   and a dimension (an event kind, a sector, a stock). docs/LATTICE.md,
   docs/WORLD-MODEL.md.

2. **Learned, not set.** Parameters (coefficients, delays, adjustment
   times, table points, elasticities) are learned by Bayesian dynamic
   models from what was known at each origin, pooled up the place tree
   where data are thin. Nothing is tuned by hand to a history the model
   is then scored on. Smoke: no read or learning from after the origin.

3. **Models feed models.** A node passes its state down (lagged), its
   strain up, its resolved errors across, and a coarser forecast down as
   the offset a finer one departs from, with its uncertainty
   (docs/DOWNSCALE.md). Each read is from before t and recorded.

4. **Contradictions.** A node's imbalances are pairs of opposed aspects
   (credit against wages, coverage against desired coverage, debt service
   against income, observed against expected progress, a place against
   its parent); their gaps accumulate as strain, which resolves at a leap
   (an onset) where theory says it does, and the leading one is recorded
   as the principal contradiction. A negative relation is a signal, its
   sign stated as a prior and checked on the design years. docs/ANATOMY.md.

5. **Selection pressure.** Nothing enters a forecast by assertion. Model
   averaging weighs each group of inputs by how it forecasts; a new input
   is weighed as the node with it against the node without it (nested),
   and a link or source is checked against a placebo (the same input from
   another country or period). An input whose gain its placebo matches is
   the period's or the place's, not the mechanism's.

6. **Within, not level.** What one node passes another should be what
   changed at the place (an onset known, a state against its own past, a
   stock against its target), not a level that carries the place's lasting
   risk the receiver already sees.

7. **Known when known.** Every source enters with its publication lag:
   onsets after their known-lag, annual data a year late, input-output
   tables three years late. Excursions and baselines discount for the
   lag.

8. **Accounting closes.** A stock changes only by its flows; each flow
   leaves one stock and enters another (or a stated outside); units
   agree. Extreme inputs give sane outputs (Barlas 1996).

9. **Test first, register first.** Code is written test-first; the
   engine is checked against reference trajectories where they exist
   (World3-03, Earth4All). Designs are chosen on the design years
   (to 2002); a trial's tests are registered in docs/PHASE-CHANGES.md
   before any test year is scored, and results are reported as they
   fall, losses included.

10. **Bugs before conclusions.** A mechanism that does nothing or costs is
    first suspected of a bug: trace each read, check it is live, compare a
    case that must match exactly (a kind with no parent against the world
    without links), and diagnose on the design years before redesigning.

11. **Space is A5 cells.** Every located quantity (a mine, a field, a
    plant, a gridded value, an event's coordinates) is keyed by its
    equal-area A5 cell (dodeca, resolution 6, about 8,300 km², coarser
    and finer by parent and children); a cell across a border is one
    entry per country. Countries, provinces and regions are aggregations
    of cells, never the storage. Which unit inference reads (cells or
    provinces) is decided by trials: the 2026 pilot, with only event
    coordinates to go on, found cells lost to provinces (docs/RESEARCH.md);
    it is rerun once cells carry what is in them.

12. **Coupled systems, not streams.** The financial economy (markets and
    the flow of money), the real economy (resources, food, energy,
    manufacturing) and politics are subsystems whose outputs are each
    other's inputs, every period. Finance is a layer over the real economy
    that decides where labour and resources go; who controls it (state
    banks, financial institutions, oligarchs) decides what money is
    allocated to, and so the shape of the real economy; the real economy
    shapes politics; politics decides who controls production and
    finance. A model of one is incomplete without its channels to the
    others: each module declares what it reads and what it emits, with
    known years, and the coupling is a graph, not ad hoc links
    (docs/COUPLED-SYSTEMS.md, epic bnm-4hv).

13. **Development results are rolling, grouped and gapped; claims are
    forward.** From 11 November 2026 the years to 2022 (2023-24 too, read
    by every lattice trial since 36) are development data: a result on
    them is a development result, never a test. A development result is
    scored with bnm.dev-folds: rolling origin, each test year scored on
    a model trained only on rows whose origins are at least a gap before
    it, the gap at least the label window (plus the outcome's known-lag);
    a year's rows scored together, and a training row whose label touches
    a global episode (bnm.dev-folds/global-episodes) that a scored row's
    label touches dropped, so one global event never sits on both sides.
    It reports the drop from naive random folds to these (on the base,
    with a place's past rate as the fit, +0.002 to +0.042 Brier per row,
    every kind: naive folds always flatter), and, as a standard
    diagnostic, the last 20% of origins by time held out with the same
    gap, labelled development, not validation. A random 80/20 split of
    rows is not used: neighbouring years share outcomes through
    overlapping windows and episodes that span countries and years, so a
    random split scores rows whose outcomes the training rows already
    hold. A claim of a result is made only by the forward ledger
    (registered/ledger/, docs/PHASE-CHANGES.md): a dated, frozen forecast
    meeting its outcome.

14. **Fed as data arrive.** Training ends; the model does not. In
    production it is fed each source's new releases as they come out and
    learns from them (Bayesian updating continues; nothing is refit from
    scratch for new data). So every source is a feed with a known
    publisher cadence, a release lag, a fetch command and a place in the
    rebuild (docs/FEEDS.md); a source without one does not enter
    production (`python3 -I scripts/check-feeds.py`). Moving files are
    refetched and read through their lags; numbered editions are added as
    vintages, so an origin reads only the edition it had; a refresh is a
    routine with a backup, a hash report and checks, not a research event.
    A design that works only on a frozen download, or a step done by hand
    that the next refresh will skip, is a gap to close.
