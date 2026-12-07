# The market layer (bead bnm-cfx; design, not yet built)

Asked by the user on 2 December 2026: track stock-market data where it is
available, which tends to be real time, as a layer of the model for market
predictions. Principle 14 applies: the layer is fed every trading day and
keeps learning from what it is fed.

## What exists

- **market_crash**, a lattice kind. It reads markets only monthly
  (data/derived/global-monthly.tsv) at quarter and year nodes.
- **The trader's tests** (docs/TRADING.md): monthly and weekly US, and the
  22-market Ken French panel. They found that the drawdown hazard is
  calibrated (AUC about 0.70) but does not beat trend rules as a timing
  signal.
- **The reaction layer** in readings (docs/OPERATIONS.md): FRED's daily
  S&P 500, its gap to the 200-day average, its volatility ratio and its
  drawdown. It is a report line, not a model node.

So no daily state enters the lattice. A market that falls 15% in three
weeks reaches the quarter node a month later, and as a monthly average.

## Sources (decided 2 December 2026)

| feed | what | cadence | licence |
|---|---|---|---|
| FRED daily | SP500, NASDAQCOM, DJIA, NIKKEI225, VIXCLS, DGS10, DGS2, T10Y3M, BAA10Y, DTWEXBGS, DCOILBRENTEU | each trading day, about one day's lag | **not open** (corrected 7 December 2026, docs/INPUT-LICENCES.md): FRED's terms forbid storing, caching or archiving any FRED content; SP500 and NASDAQCOM need S&P's and Nasdaq's pre-approval, BAA10Y carries Moody's notice, VIXCLS is CBOE's. Blocked until each series has a licensed or open source |
| FRED: Nasdaq China, China A shares and Hong Kong (93 series) | headline, total and net return, size and sector indices; Golden Dragon; OECD China share prices (monthly) | each trading day, about one day's lag | Nasdaq's copyright on FRED; fetched unattended (data/raw/fetch-2026-12-02/market-daily/fred-china) |
| FRED: Nasdaq country indices, 40 countries (80 series) | price (NASDAQNQ<ISO2>) and total return (…T), daily from 2001-03-30 (CO, PE, MA from 2004) | each trading day, about one day's lag | Nasdaq's copyright on FRED; fetched unattended (data/raw/fetch-2026-12-02/market-daily/fred-world). Not on FRED: VN PK LK BD AR RO RU SA AE QA KW EG NG KE |
| Stooq end of day (skipped) | about 40 national equity indices | each trading day | chosen by the user on 2 December, then skipped the same day: its download link now answers scripts with a JavaScript proof-of-work browser check, and a feed that needs a hand download breaks principle 14 |

Each feed gets a docs/FEEDS.md row and a refresh phase. Downloads follow
the project's rules: a dated directory with a SOURCE.txt, read with
`python3 -I`.

The long daily histories needed for training (Stooq's indices back to
their start, FRED's back to 1950s where it has them) are a one-off
download that needs the user's yes: name, source and size are listed
first.

So the layer starts on FRED's daily series: the US (S&P 500, Nasdaq, Dow), Japan (Nikkei 225, from 1949), China and Hong Kong (Nasdaq's indices from 2001, A shares from 2018), and 40 more countries from Nasdaq's country indices (from 2001), with VIX, rates, spreads, the dollar and oil. Other markets are added only when a source can be fetched in batch without a person (rule: a feed must refresh unattended). Nasdaq's index family on FRED follows one naming scheme (NASDAQNQ<country><suffix>), so other countries can be probed the same way. Long US daily history comes from Ken French's daily market returns (from 1926), already fetched.

## Design

1. **A daily node per market** on the lattice's place tree. Its state is
   the log level against its own past (principle 6, within, not level):
   - trend: the gap to the 200-day average;
   - volatility: 21-day against one-year;
   - drawdown from the 52-week high;
   - breadth: the share of markets in the region below their 200-day average.

   Each state is learned by a Bayesian dynamic model, updated each trading
   day. Nothing is refit for new data.
2. **Passed up** (principle 3). The daily state, as at each month's last
   trading day, becomes a gauge group for market_crash's quarter node. Its
   strain (the drawdown and volatility gap) goes to the country's
   financial nodes. The quarter node keeps its own learning, and the group
   is weighed against the node without it (principle 5).
3. **What it forecasts.** For each market, every day, the probability of
   a 10% and a 20% fall within 21 and 63 trading days. These are scored
   by the same proper scores as the other kinds and beside the trader's
   baselines: buy and hold, the 200-day rule, volatility management.
4. **Point in time.** A day's close is known after the close in that
   market's time zone. An origin reads only closes known by then, which
   matters for cross-market reads: Tokyo closes before New York opens.

## Before any build

1. The user's yes on the history download (name, source, size).
2. A registration in docs/CALIBRATION.md:
   - the markets;
   - the states;
   - the development years (rolling, grouped and gapped, principle 13);
   - what counts as a gain for the quarter node.
3. Test-first construction. The forward ledger only takes the layer after
   a registered result and the user's adoption.
