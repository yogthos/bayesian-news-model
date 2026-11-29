(ns bnm.lattice-banking
  "Banking crises on the lattice (docs/LATTICE.md, trial 36): nodes for each
  country, subregion, region and the world at three scales, learning from
  1870 on.

  - quarter: a crisis in quarters 2-4 (lead) and 5-8 (w2), two nodes, from
    the financial inputs of bnm.named (credit, debt service, asset prices, the curve,
    global credit and the VIX), in groups;
  - year: a crisis within two years, from the Macrohistory panel's stretches
    of fourteen stocks against each country's own decade, the displacement
    invariants (norm, breadth, resonance), the crisis process (world and own
    kernels) and the stabilizers, for its 18 countries, and from the
    catalogue's own history for every country;
  - half-decade: a crisis within five years, from the long stretches
    (credit, mortgages and house prices against twenty years, the credit
    gap), long displacement and resonance, and time since the country's
    and the world's last crises.

  The catalogue joins Reinhart-Rogoff (70 countries, 1800-2016), the
  Macrohistory crises (18, 1870-2020) and data/slow/events.tsv (from
  1974). An onset is known a year after its window closes; only onsets
  known by a node's origin enter its history inputs. Every gauge is
  standardized by the means and spreads of the origins before it, so
  nothing is scaled by the future.

    jolt -A:tools -M -m bnm.lattice-banking --out lattice-banking [--without contradiction,feedback] [--without-at quarter-lead:up+feedback] [--coupling 0] [--known r6-at]

  Writes data/runs/<out>/preds.tsv in bnm.onsets' format (the quarter
  nodes' country forecasts as kind banking_crisis, windows lead and w2,
  model lattice), forecasts.tsv (every node), and weights.tsv (each node's model
  averaging weights by year)."
  (:require [bnm.geo :as geo]
            [bnm.known :as kn]
            [bnm.stocks]
            [bnm.lattice :as lt]
            [bnm.macrohistory :as mh]
            [bnm.named :as nm]
            [bnm.onsets :as on]
            [bnm.paths]
            [bnm.releases :as rel]
            [bnm.signals :as sg]
            [bnm.contagion :as ct]
            [bnm.theory :as th]
            [bnm.slow-train :as st]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def kind "banking_crisis")

(def start (* 12 1870))

(def known-lag "Months after a window closes before its outcome is known." 12)

(def banking-known-lag
  "Months after its onset before a banking crisis is known (PIT 4,
  bnm-7yg.8.3.4): Laeven and Valencia date year-only onsets, published in
  the year after (data/slow/events.tsv's known month, onsets/release-known)."
  18)

(def scales
  "Each scale's cadence, and its window (origin + offset, + horizon] in
  months: the quarter's two windows are bnm.onsets' lead (quarters 2-4)
  and w2 (quarters 5-8), the counted cells of the acceptance test."
  [{:name :quarter-lead :per 3 :offset 3 :horizon 9 :discount 0.995}
   {:name :quarter-w2 :per 3 :offset 12 :horizon 12 :discount 0.995}
   {:name :year :per 12 :offset 0 :horizon 24 :discount 0.998}
   {:name :half-decade :per 60 :offset 0 :horizon 60 :discount 0.999}])

;; --- the catalogue -----------------------------------------------------------

(defn- read-rr
  "{iso #{onset years}} and the set of covered countries, Reinhart-Rogoff."
  []
  (with-open [r (io/reader "data/raw/slow/rr/onsets.csv")]
    (let [[_ & lines] (line-seq r)
          rows (for [l lines :let [[iso y _ b known] (str/split l #",")]] [iso (parse-long y) (= "1" b) (= "1" known)])]
      [(reduce (fn [acc [iso y b]] (if b (update acc iso (fnil conj #{}) y) acc)) {} rows)
       (set (for [[iso _ _ known] rows :when known] iso))])))

(def modern
  "The first month of the modern catalogue (data/slow/events.tsv): from
  then on its onsets alone are the labels, as for bnm.onsets, and the long
  catalogues supply only the years before."
  (* 12 1974))

(defn join-years
  "The onset years of two catalogues of one country, a year of the second
  dropped when the first has one within a year of it: the same crisis
  dated a year apart counts once."
  [first-years second-years]
  (into (set first-years)
        (remove (fn [y] (some #(<= (Math/abs (long (- % y))) 1) first-years)) second-years)))

(defn catalogue
  "{:onsets {unit sorted-set of months} :busy {unit sorted-set of months}
  :from {unit month} :through {unit month}}: onset months (an annual onset
  at the year's first month), the months a crisis is under way (the modern
  catalogue's spans), and how far each unit's catalogue reaches."
  [jst-rows]
  (let [[rr rr-units] (read-rr)
        sets (on/read-event-sets "data/slow/events.tsv")
        ev (get-in sets [:onsets kind])
        spans (get-in sets [:spans kind])
        cov-q (some (fn [[k q]] (when (= k kind) q)) (on/read-coverage "data/slow/coverage.tsv"))
        jst (reduce (fn [acc r] (if (= 1.0 (:crisisJST r)) (update acc (:iso r) (fnil conj #{}) (:year r)) acc)) {} jst-rows)
        jst-units (set (map :iso jst-rows))
        long-run (into {} (for [u (into (set (keys rr)) (keys jst))] [u (join-years (get rr u #{}) (get jst u #{}))]))
        early (fn [m] (update-vals m #(set (keep (fn [y] (when (< (* 12 y) modern) (* 12 y))) %))))
        months (merge-with into (early long-run) (update-vals ev #(set (map (fn [q] (* 3 q)) %))))
        busy (merge-with into (early long-run)
                         (update-vals spans #(set (mapcat (fn [q] (range (* 3 q) (+ 3 (* 3 q)))) %))))
        units (into (into rr-units jst-units) (keys ev))]
    {:onsets (into {} (for [u units] [u (into (sorted-set) (get months u))]))
     :busy (into {} (for [u units] [u (into (sorted-set) (get busy u))]))
     :from (into {} (for [u units] [u (cond (rr-units u) (* 12 1800) (jst-units u) (* 12 1870) :else modern)]))
     :through (into {} (for [u units] [u (max (* 3 (inc cov-q)) (if (rr-units u) (* 12 2017) 0) (if (jst-units u) (* 12 2021) 0))]))
     :known-lag banking-known-lag}))

;; bnm-suj: each crisis's span, onset to end (scripts/banking-spans.py)
(def spans-path "data/derived/banking-spans.tsv")

(defn read-spans
  "{iso [[from to] ...]} in months from a spans table (iso, from YYYY-MM,
  to YYYY-MM, source)."
  [path]
  (let [m (fn [s] (let [[y mo] (str/split s #"-")] (+ (* 12 (parse-long y)) (dec (parse-long mo)))))]
    (with-open [r (io/reader path)]
      (reduce (fn [acc line]
                (let [[iso a b] (str/split line #"\t")]
                  (update acc iso (fnil conj []) [(m a) (m b)])))
              {} (doall (remove str/blank? (line-seq r)))))))

(defn with-spans
  "The catalogue `cat` with each crisis busy from its start to its end
  (`read-spans`), for the units it covers: the years inside a crisis are
  not at risk of a new one (world-run --banking-spans, bnm-suj)."
  [cat spans]
  (update cat :busy
          (fn [busy]
            (reduce-kv (fn [b u ss]
                         (if (contains? b u)
                           (update b u into (mapcat (fn [[a z]] (range a (inc z))) ss))
                           b))
                       busy spans))))

(defn run-catalogue
  "The catalogue `cat` as a run reads it: :catalogue-through, its uncovered
  tail unknown (loop audit Test 7); :banking-spans, a `read-spans` map,
  each crisis busy to its end (bnm-suj)."
  [cat {:keys [catalogue-through banking-spans]}]
  (cond-> cat
    catalogue-through (assoc :unknown-past-through true)
    banking-spans (with-spans banking-spans)))

(defn possible-onset?
  "Whether the catalogue's rule could date an onset of `unit` in months
  (lo, hi] (bnm-96j, world-run --at-risk catalogue): a month on its :grid
  ([step phase]: annual catalogues date onsets in January, [12 0]) at
  least :refractory months after its last onset at or before lo (once in
  n years), and not :barred ({unit #{months}}: inflation's run rule)."
  [{:keys [onsets grid refractory barred]} unit lo hi]
  (let [[g ph] (or grid [1 0])
        last-o (first (rsubseq (get onsets unit (sorted-set)) <= lo))
        from (max (inc lo) (if (and refractory last-o) (+ last-o refractory) (inc lo)))
        first-m (+ from (mod (- ph from) g))
        bar (get barred unit #{})]
    (boolean (some #(not (contains? bar %)) (range first-m (inc hi) g)))))

(defn- onset-in?
  "Whether `unit` has an onset in months (lo, hi] as seen from origin t, or
  nil when its catalogue does not cover them or it is not at risk: a crisis
  under way in the year up to the origin, or before the window opens, is
  not a new one (bnm.onset/at-risk?); under a catalogue's rule (:grid,
  bnm-96j), nor is a window the rule cannot date an onset in
  (`possible-onset?`)."
  [{:keys [onsets busy from through grid] :as cat} unit t lo hi]
  (when (and (from unit) (<= (from unit) (inc lo)) (<= hi (through unit))
             (empty? (subseq (get busy unit (sorted-set)) >= (- t 11) <= lo))
             (or (nil? grid) (possible-onset? cat unit lo hi)))
    (boolean (seq (subseq (onsets unit) > lo <= hi)))))

(defn known-month
  "The month onset month `m` of `cat` is known: its :known-lag after it, or,
  for a catalogue published once a year (:release {:month r}, t150), month
  r of the year after the onset's."
  [cat m]
  (let [k (if-let [{r :month} (:release cat)]
            (+ r (* 12 (inc (quot m 12))))
            (+ m (get cat :known-lag known-lag)))]
    ;; :known-floor {year month} (bnm-7yg.8.3.6): no
    ;; earlier than the first edition holding the onset's year
    (if-let [f (get (:known-floor cat) (quot m 12))] (max k (long f)) k)))

(defn- floor-cut
  "The last month of the year before the first year of `cat`'s :known-floor
  whose edition is still to come at month t; nil when none is, or without
  a floor."
  [cat t]
  (when-let [ys (seq (for [[y f] (:known-floor cat) :when (> (long f) (long t))] y))]
    (dec (* 12 (long (apply min ys))))))

(defn published-through
  "The last onset month of `cat` published at month t: t less its
  :known-lag (0 when none); a catalogue published once a year in month r
  (:release; PIT 4, bnm-7yg.8.3.4) has published through December of the
  year before from month r, else through the December before that."
  [cat t]
  (let [t (long t)
        p (if-let [r (get-in cat [:release :month])]
            (if (>= (mod t 12) (long r)) (dec (* 12 (quot t 12))) (- (* 12 (quot t 12)) 13))
            (- t (long (get cat :known-lag 0))))]
    (if-let [c (floor-cut cat t)] (min p (long c)) p)))

(defn label-known-at
  "The month a window ending `hi` resolves: the release of hi's onsets for
  a catalogue published once a year (PIT 4, audit 9), else its :known-lag
  after (the lattice's `known-lag` when none); no earlier than the first
  edition holding hi's year (:known-floor)."
  [cat hi]
  (let [k (if (:release cat)
            (known-month cat hi)
            (+ (long hi) (long (get cat :known-lag known-lag))))]
    (if-let [f (get (:known-floor cat) (quot (long hi) 12))] (max (long k) (long f)) k)))

(defn known-onsets
  "`unit`'s onsets of `cat` known by month t, in order (`known-month` rises
  with the onset, so they are a prefix); under :as-of-onsets (bnm-7yg.8.3.6,
  `with-editions`) the onsets the catalogue's editions had listed by then."
  [cat unit t]
  (if-let [f (:as-of-onsets cat)]
    (f unit t)
    (take-while #(<= (known-month cat %) t) (get-in cat [:onsets unit] (sorted-set)))))

(def edition-dir "data/raw/vintages/laeven-valencia")

(defn- lv-edition
  "One Laeven-Valencia edition's systemic onsets ({iso #{years}}, borderline
  episodes out, as the catalogue leaves them out) from its onsets.tsv."
  [path]
  (with-open [r (io/reader path)]
    (reduce (fn [acc l] (let [[iso y notes] (str/split l #"\t" -1)]
                          (if (str/includes? (or notes "") "borderline") acc (update acc iso (fnil conj #{}) (parse-long y)))))
            {} (rest (line-seq r)))))

(defn banking-editions
  "The banking catalogue's editions, oldest first ([{:source :published
  :onsets {iso #{years}}}], bnm.known/catalogue-as-of), each dated by
  resources/bnm/releases.tsv (its approx column marks the unverified
  months): Laeven and Valencia's of 2008, 2010, 2012 and 2018
  (data/raw/vintages/laeven-valencia) and of 2026 (IMF WP/26/94,
  data/raw/slow/lv/lv2026.csv); Reinhart and Rogoff's; the Macrohistory
  panel's; the ESRB's."
  [jst-rows]
  (let [lv26 (with-open [r (io/reader "data/raw/slow/lv/lv2026.csv")]
               (reduce (fn [acc l] (let [[iso _ start _ b] (str/split l #",")]
                                     (if (= "1" b) acc (update acc iso (fnil conj #{}) (parse-long start)))))
                       {} (rest (line-seq r))))
        [rr _] (read-rr)
        jst (reduce (fn [acc r] (if (= 1.0 (:crisisJST r)) (update acc (:iso r) (fnil conj #{}) (:year r)) acc)) {} jst-rows)
        esrb (with-open [r (io/reader "data/slow/events.tsv")]
               (reduce (fn [acc l] (let [[k iso d desc] (str/split l #"\t")]
                                     (if (and (= k kind) (str/starts-with? desc "ESRB")) (update acc iso (fnil conj #{}) (parse-long (subs d 0 4))) acc)))
                       {} (line-seq r)))]
    (let [rels (kn/read-releases)
          at #(kn/release-month rels %1 %2)]
      (vec (sort-by :published
                    (concat (for [[d r] [["2008-wp08224" "WP/08/224"] ["2010-wp10146" "WP/10/146"] ["2012-wp12163" "WP/12/163"] ["2018-wp18206" "WP/18/206"]]]
                              {:source "lv" :published (at "lv" r) :onsets (lv-edition (str edition-dir "/" d "/onsets.tsv"))})
                            [{:source "lv" :published (at "lv" "WP/26/94") :onsets lv26}
                             {:source "rr" :published (at "rr" "This Time Is Different") :onsets rr}
                             {:source "jst" :published (at "jst" "first public") :onsets jst}
                             {:source "esrb" :published (at "esrb" "Occasional Paper 13") :onsets esrb}]))))))

(defn with-editions
  "`cat` with :as-of-onsets from its `editions` (bnm.known/catalogue-as-of),
  at its :known-lag; `allow-backcast`, each source's first edition counted
  as known at the lag."
  [cat editions allow-backcast]
  (assoc cat :as-of-onsets (kn/catalogue-as-of (:onsets cat) editions (get cat :known-lag known-lag)
                                               {:first-listed-as-known allow-backcast})))

(defn- history
  "The own-history inputs at origin t from onsets known by then (known-month):
  log years since the last, and the counts in the last 10 and 30 years; nil
  when the catalogue does not reach t less its publication lag (:through,
  loop audit Test 7, under the catalogue's :unknown-past-through, which a
  base that predates it leaves off): its uncovered tail is unknown, not calm."
  [{:keys [from through unknown-past-through] :as cat} unit t]
  (let [k (- t (get cat :known-lag known-lag))
        known (known-onsets cat unit t)
        last-m (last known)]
    (when (and (from unit) (<= (from unit) t)
               (or (not unknown-past-through) (nil? (get through unit)) (<= k (get through unit))))
      [(if last-m (Math/log (+ 1.0 (/ (- t last-m) 12.0))) (Math/log (+ 1.0 (/ (- t (from unit)) 12.0))))
       (double (count (filter #(> % (- t 120)) known)))
       (double (count (filter #(> % (- t 360)) known)))])))

;; --- gauges --------------------------------------------------------------------

(defn- standardizer
  "A function of [t raw-vector] giving the vector standardized by the
  means and spreads of the values at origins before t, capped at 5;
  `samples` are [t vector] pairs over all units. nil entries are 0.
  mode :stable (bnm-9fg, :gauge-std) keeps Welford's running mean and sum
  of squared deviations and reads a spread under 1e-9, or under 1e-8 of
  the level, as none (z 0): without it a gauge flat until t (world3 at 0
  before a kind's first known onset) has the 1e-12 variance floor for its
  spread and its first move lands on the cap at every place. An input is
  read once more than 20 of its values are seen (bnm.signals/running-z)."
  ([samples] (standardizer samples nil))
  ([samples mode]
   (when-not (contains? #{nil :stable} mode)
     (throw (ex-info "bnm.lattice-banking: :gauge-std takes :stable" {:gauge-std mode})))
   (sg/running-z samples {:count-by :values :min-exclusive 20 :stable (= :stable mode)})))

(def history-standardizer
  "bnm-11y, :lead-std :history: bnm.signals/history-standardizer."
  sg/history-standardizer)

(def leading-names
  "--banking-gauges (bnm-cpv, docs/LEADING.md \"Banking gauges\"): the
  year node's world gauges, bnm.named/leading's three US market gauges
  and the world's three-year credit change (bnm.named/world-credit)."
  [:baa12 :us-curve :vix12 :world-credit3])

(defn leading-priors-for
  "Each gauge's coefficient prior [mean variance] on its standardized
  value: :theory, fixed before any run (docs/LEADING.md); :flat, the
  node's default, mean 0 and variance 1."
  [mode]
  (case mode
    :theory {:world-credit3 [0.4 0.0625] :baa12 [0.3 0.0625] :us-curve [-0.2 0.0625] :vix12 [0.2 0.0625]}
    :flat (zipmap leading-names (repeat [0.0 1.0]))))

(defn leading-row
  "(fn [unit t]) giving `leading-names`' values at origin t: the first three
  of bnm.named/leading's `lead-f`, then world credit `wc` ({month value})."
  [lead-f wc]
  (fn [u t] (conj (subvec (vec (lead-f u t)) 0 3) (get wc t))))

(defn leading-wiring
  "The year node's names (its `n-own` columns, then the gauges), the
  gauges' group and their :named-prior under `mode`."
  [n-own mode]
  {:names (into (mapv #(keyword (str "banking-" %)) (range n-own)) leading-names)
   :group (vec (range n-own (+ n-own (count leading-names))))
   :named-prior (leading-priors-for mode)})

(def coverage-vars
  "--banking-coverage's series, loaded only under the option so the off
  path reads the database it always read."
  #{"trade/commodity_tot" "energy/fuel_exports_share" "trade/metal_exports_share"
    "debt/reserves_months" "debt/current_account_gdp" "finance/private_credit_gdp"})

(def coverage-decls
  "--banking-coverage (bnm-7bh step 1): the year node's signals for every
  country, declared (docs/SIGNALS.md), with theory's priors [mean variance],
  sd 0.25, fixed before any run (docs/CALIBRATION.md \"Banking coverage
  from declared signals\")."
  (let [p (fn [m] [m 0.0625])
        tot12 {:var "trade/commodity_tot" :read [:change 12] :stale 6}
        exporter [:div [:sum-or-zero {:var "energy/fuel_exports_share" :read [:value] :stale 30 :lag 24}
                                     {:var "trade/metal_exports_share" :read [:value] :stale 30 :lag 24}] 100.0]
        stretch {:window 10 :min 6 :cap 5.0 :eps 1e-9}
        credit (fn [rd] {:var "finance/private_credit_gdp" :read rd :stale 30})]
    [{:name :tot12 :expr tot12 :domain :coverage :sign -1 :prior (p -0.2)}
     {:name :tot12-x-exporter :expr [:mul tot12 exporter] :domain :coverage :sign -1 :prior (p -0.3)}
     {:name :tot-vol12 :expr {:var "trade/commodity_tot" :read [:volatility 12] :stale 6} :domain :coverage :sign 1 :prior (p 0.1)}
     {:name :reserves :expr {:var "debt/reserves_months" :read [:value] :stale 30} :domain :coverage :sign -1 :prior (p -0.2)}
     {:name :reserves12 :expr {:var "debt/reserves_months" :read [:change 12] :stale 30} :domain :coverage :sign -1 :prior (p -0.2)}
     {:name :ca-stretch :expr {:var "debt/current_account_gdp" :read [:stretch stretch] :stale 30} :domain :coverage :sign -1 :prior (p -0.2)}
     {:name :pcredit-stretch :expr (credit [:stretch (assoc stretch :floor-frac 0.02)]) :domain :coverage :sign 1 :prior (p 0.3)}
     {:name :pcredit-turn :expr (credit [:turn (assoc stretch :floor-frac 0.02 :threshold 1.0)]) :domain :coverage :sign 1 :prior (p 0.3)}
     {:name :pcredit3 :expr (credit [:change 36]) :domain :coverage :sign 1 :prior (p 0.2)}]))

(defn coverage-wiring
  "The year node's names, the coverage group's indices and its priors by
  name, after `n-own` columns of its own."
  [n-own]
  (let [{:keys [names named-prior]} (sg/assemble {} coverage-decls)]
    {:names (into (mapv #(keyword (str "banking-" %)) (range n-own)) names)
     :group (vec (range n-own (+ n-own (count names))))
     :named-prior named-prior}))

(defn with-coverage
  "The year row `own` followed by the coverage signals `cov` reads."
  [own cov]
  (fn [u t] (into (vec (own u t)) (cov u t))))

(def quarter-groups
  "The financial inputs of bnm.named in groups (indices among them), and
  the OECD's house prices to incomes and to rents against their own ten
  years."
  {:credit [0 1 2 3] :assets [4 5 6 7 8 9 10] :curve [11] :global [12 13 14 15 16 17] :house-valuation [18 19]})

(defn- quarter-stretch
  "x at quarter q against the 40 quarters before (at least 20), or nil;
  the spread floored at 2% of the level, capped at 5."
  [qs q]
  (sg/stretch qs q {:window 40 :min 20 :floor-frac 0.02 :eps 1e-9 :cap 5.0}))

(def year-specific (mapv first mh/dimensions))
(def year-invariants [:norm :breadth :max-displacement :resonance :norm-long :flow-norm :stock-x-flow :world-norm :world-crises])
(def year-process [:world-k1 :world-k3 :world-k10 :world-k30 :own-k3 :own-k10 :own-k30])
(def year-stabilizers [:real-rate :loans-to-deposits :peg :public-debt-level])

(def year-groups
  (let [a (count year-specific) b (count year-invariants) c (count year-process) d (count year-stabilizers)]
    {:stretches (vec (range 0 a))
     :invariants (vec (range a (+ a b)))
     :process (vec (range (+ a b) (+ a b c)))
     :stabilizers (vec (range (+ a b c) (+ a b c d)))
     :history (vec (range (+ a b c d) (+ a b c d 3)))
     :booms (vec (range (+ a b c d 3) (+ a b c d 5)))
     ;; the extended dimensions, from 39
     :household (vec (range 39 41))
     :funding (vec (range 41 43))
     :valuation (vec (range 43 45))
     :fiscal [45]
     :production (vec (range 46 50))
     :credit-wide [50]
     :bank-equity [51 52 53]
     :sectoral [54 55]
     :profitability [56 57]
     :inequality [58 59 60]
     :debt [61 62 63]
     :distress [64 65]
     :external [66 67]}))


(def theory-inputs
  "--theory-offset (bnm-ris): the year row's columns the theory reads,
  [name index]: the credit stretch and the three-year credit growth (the
  plain logit that ranks JST's countries at 0.70 within years on the
  node's own rows, CALIBRATION 'Against a reference that knows only that
  crises cluster')."
  [[:credit (first (:stretches year-groups))] [:boom-credit3 (first (:booms year-groups))]])

(def theory-world-inputs
  "--theory-world (bnm-5lr): the year row's columns the theory reads as
  their mean over the countries at the origin, the world's: banks'
  loans-to-deposits against their own ten years. It rose into 2007 and
  fell through the 2010s, the calm a level from lagged outcomes cannot
  read without chasing the last era (docs/studies/calm_liquidity.py;
  Jorda, Richter, Schularick and Taylor 2021: funding, not capital,
  precedes crises)."
  [[:world-loans-to-deposits (first (:funding year-groups))]])

(def theory-world-signals
  "--theory-world (bnm-5lr): declared signals (docs/SIGNALS.md) the theory
  reads as their world mean over the countries outside the Macrohistory
  panel, against its own past: foreign reserves in months of imports, the
  emerging markets' self-insurance after 1998 (Gourinchas and Obstfeld
  2012; Obstfeld, Shambaugh and Taylor 2010). Outside the panel the theory
  had nothing else, and those countries sat at the pooled rate
  (docs/studies/calm_em.py)."
  [[:world-reserves {:var "debt/reserves_months" :read [:value] :stale 30}]])

(defn world-level
  "(fn [origin]) -> the mean of `value-of` (fn [unit origin]) over `units`
  that have a value, standardized against the means at the earlier
  `origins` (at least `min-n` of them); nil otherwise."
  [value-of units origins min-n]
  (let [mean-at (memoize (fn [t] (let [vs (keep #(value-of % t) units)]
                                   (when (seq vs) (/ (reduce + vs) (double (count vs)))))))]
    (memoize
     (fn [t]
       (when-let [x (mean-at t)]
         (let [past (keep mean-at (filter #(< % t) origins))]
           (when (>= (count past) min-n)
             (let [m (/ (reduce + past) (double (count past)))
                   sd (Math/sqrt (/ (reduce + (map #(Math/pow (- % m) 2) past)) (double (count past))))]
               (when (pos? sd) (/ (- x m) sd))))))))))

(def recession-hold-max
  "--recession-hold: origins back the theory looks for a row that is not a
  recession year."
  2)

(defn recession-of
  "(fn [iso year]) -> whether real GDP fell that year (`growth`, {iso {year
  percent}}); unknown is not."
  [growth]
  (fn [u y] (boolean (some-> (get-in growth [u y]) neg?))))

(defn recession-at
  "(fn [unit origin]) -> whether the origin's rows read a recession year:
  `r` (`recession-of`) at the row year (`row-year-of` (fn [origin])), and
  under `mode` :rows the year before too, which the extended columns read."
  [r row-year-of mode]
  (fn [u t] (let [y (row-year-of t)] (boolean (or (r u y) (and (#{:rows :debt} mode) (r u (dec y))))))))

(defn held-origin
  "--recession-hold (bnm-5lr): the origin whose row the theory reads at t:
  t, or while `recession?` (fn [unit origin]) holds there, the origin a
  year before, at most `recession-hold-max` back. Credit that grows while
  output falls is distress or policy lending (2009, 2020's guaranteed
  loans), not the expansion's boom."
  [recession? u t]
  (loop [k 0]
    (let [t' (- t (* 12 k))]
      (if (and (< k recession-hold-max) (recession? u t')) (recur (inc k)) t'))))

(def recession-held-columns
  "--recession-hold rows (bnm-5lr): the year row's stocks over GDP, which
  a recession raises by shrinking GDP and by countercyclical borrowing
  (2020: France's corporate debt 193 -> 217, government 98 -> 115): the
  stretches, the booms, household credit, the IMF's debt and wide credit."
  (vec (sort (distinct (concat (:stretches year-groups) (:booms year-groups) (:household year-groups)
                               (:debt year-groups) (:credit-wide year-groups))))))

(defn held-columns-for
  "The year row's columns `--recession-hold` holds for every group: rows,
  the stocks over GDP (`recession-held-columns`); debt, the IMF debt
  group's alone (the Dec 2022 spike's group); true, none (the theory's row
  only)."
  [mode]
  (case mode :rows recession-held-columns :debt (:debt year-groups) nil))

(defn theory-held?
  "Whether `--recession-hold` holds the theory's row: true and rows."
  [mode]
  (boolean (#{true :rows} mode)))

(defn hold-columns
  "The year table `tb` ({[unit origin] row}) with, where `recession?`
  (fn [unit origin]) holds, the columns `idxs` taken from the origin a
  year before (`held-origin`), when that row exists."
  [tb recession? idxs]
  (into {} (for [[[u t :as k] row] tb
                 :let [t' (if (recession? u t) (held-origin recession? u t) t)
                       src (when (not= t' t) (get tb [u t']))]]
             [k (if (and row src) (reduce (fn [r i] (assoc r i (nth src i))) (vec row) idxs) row)])))

(defn theory-width
  "How many inputs `theory-row` gives: the own columns, the world means
  (--theory-world), the world levels (with a world table) and contagion."
  [{:keys [theory-world world-db contagion]}]
  (+ (count theory-inputs) (if theory-world (count theory-world-inputs) 0)
     (if world-db (count theory-world-signals) 0) (if contagion 1 0)))

(defn theory-row
  "(fn [place origin]) -> the theory's inputs: `own`'s columns of the
  place's standardized row (`z-of` (fn [place origin]), nil for none),
  then each of `world`'s columns as its mean over `countries` that have it
  at the origin (nil when none do), then each of `extra` (fns of the
  origin, `world-level`s)."
  ([z-of countries own world] (theory-row z-of countries own world nil))
  ([z-of countries own world extra] (theory-row z-of countries own world extra nil))
  ([z-of countries own world extra per-place]
   (let [world-at (memoize (fn [t] (vec (for [[_ i] world
                                              :let [vs (keep #(some-> (z-of % t) (nth i nil)) countries)]]
                                          (when (seq vs) (/ (reduce + vs) (double (count vs))))))))]
     (fn [u t]
       (when-let [z (z-of u t)]
         (-> (mapv #(nth z (second %)) own)
             (into (when (seq world) (world-at t)))
             (into (map #(% t) extra))
             ;; --theory-contagion: fns of the place and origin
             (into (map #(% u t) per-place))))))))

(defn- by-country-year
  "{iso {year value}} from rows, keeping non-nil values of (f row)."
  [rows iso-of year-of f]
  (reduce (fn [acc r] (if-let [v (f r)] (assoc-in acc [(iso-of r) (year-of r)] (double v)) acc)) {} rows))

(defn- stretch-at
  "x in `year` against the country's previous ten years (at least six), or
  nil. The spread is floored at 2% of the series' level and the stretch
  capped at 5: a source's imputed years held nearly flat would otherwise
  make any change look enormous. `win` [window min] (--long-baseline) in
  place of [10 6]."
  ([ys year] (stretch-at ys year nil))
  ([ys year [w n]]
   (sg/stretch ys year {:window (or w 10) :min (or n 6) :floor-frac 0.02 :eps 1e-9 :cap 5.0})))

(def jst-lag
  "Months after the end of its year by which every Macrohistory input the
  banking node reads without a dated alternative was published by its
  national source (bnm-9vm): market prices, rates and the CPI within a
  month; credit, mortgages, money and house price indices within a
  quarter; the annual national accounts (output, investment, the current
  account) by spring; banks' aggregate balance sheets (capital, loans to
  deposits, non-core funding) and the fiscal accounts within ten months;
  compensation of employees, for the wage share, last, by the autumn. So a
  row is read at the December a year after it, never sooner. JST's own
  releases (from 2016) compile these after the fact: the dating is the
  sources', not JST's (dating by JST's would leave the node without its
  gauges before 2016)."
  12)

(def bis-lag
  "Months after its quarter by which the BIS's credit statistics publish
  it: the quarterly release in the first half of March, June, September
  and December carries the quarter that ended five to six months before
  (ALFRED's vintages of its credit series, data/raw/alfred-bis, 2016-26:
  the fourth quarter in early June, the second in early December, the
  December 2018 release skipped). The long series were first published in
  2013, so before then this dates a backcast."
  6)

(defn read-year
  "The latest year whose December value, published `lag` months after it,
  is out at origin month t."
  [t lag]
  (quot (- t 11 lag) 12))

(defn q4-annual
  "{year value} of a quarterly series (bnm.stocks/series): each year's
  December quarter, so a year whose fourth quarter is not out has none."
  [{:keys [period value]}]
  (into {} (for [i (range (count period)) :let [p (long (nth period i))] :when (= 11 (mod p 12))]
             [(quot p 12) (double (nth value i))])))

(defn dated-stretch
  "stretch-at of household credit in year y: the BIS's (`bis`) from year
  `from` on where its own decade gives one, JST's (`jst`) before it and
  where the BIS's series is too short or missing; `win` as stretch-at's."
  ([jst bis from y] (dated-stretch jst bis from y nil))
  ([jst bis from y win]
   (or (when (and bis (>= y from)) (stretch-at bis y win)) (stretch-at jst y win))))

(defn- count10
  "Events in the ten years to `year`, or nil unless at least eight of them
  are covered: no data is not no events."
  [ys year]
  (let [xs (keep #(get ys %) (range (- year 9) (inc year)))]
    (when (>= (count xs) 8) (reduce + xs))))

(defn- change [ys year k]
  (when-let [a (get ys year)] (when-let [b (get ys (- year k))] (- a b))))

(defn currency-crises
  "The years of currency crises in `fx` ({year local currency per dollar}) by
  Laeven & Valencia's rule (2018): a depreciation against the dollar of 30%
  or more that is at least 10 points above the year before's, the first year
  of each five-year window. A year without the two before it is unknown, not
  calm."
  [fx]
  (let [dep (fn [y] (when-let [a (get fx y)] (when-let [b (get fx (dec y))] (when (pos? b) (- (/ a b) 1.0)))))]
    (loop [[y & ys] (sort (keys fx)) last-c nil out #{}]
      (if-not y
        out
        (let [d (dep y) d0 (dep (dec y))
              c? (and d d0 (>= d 0.3) (>= (- d d0) 0.1) (or (nil? last-c) (>= (- y last-c) 5)))]
          (recur ys (if c? y last-c) (if c? (conj out y) out)))))))

(defn- crises-in
  "Crises of `crises` (a set of years) in the n years to `year`, or nil
  unless all but one of them are covered by `covered` (years with data)."
  [crises covered year n]
  (let [ys (range (- year (dec n)) (inc year))]
    (when (>= (count (filter covered ys)) (dec n))
      (double (count (filter crises ys))))))

(defn- read-pwt
  "{column {iso {year value}}} from data/raw/slow/pwt/pwt110-full.csv
  (scripts/pwt-full.py)."
  []
  (with-open [r (io/reader "data/raw/slow/pwt/pwt110-full.csv")]
    (let [[h & ls] (line-seq r)
          cols (str/split h #",")
          rows (for [l ls] (zipmap cols (str/split l #"," -1)))
          num #(some-> % str/trim not-empty parse-double)]
      (into {} (for [c ["rgdpna" "rkna" "rtfpna" "labsh" "csh_i"]]
                 [c (by-country-year rows #(get % "countrycode") #(long (num (get % "year"))) #(num (get % c)))])))))

(defn read-annual
  "{var {iso {year value}}} from data/derived/lattice-annual.csv
  (scripts/lattice-data.py)."
  []
  (with-open [r (io/reader "data/derived/lattice-annual.csv")]
    (reduce (fn [acc l]
              (let [[iso y v x] (str/split l #",")]
                (assoc-in acc [v iso (parse-long y)] (parse-double x))))
            {} (rest (line-seq r)))))

(defn read-quarterly
  "{var {iso {q value}}} from data/derived/lattice-quarterly.csv."
  []
  (with-open [r (io/reader "data/derived/lattice-quarterly.csv")]
    (reduce (fn [acc l]
              (let [[iso q v x] (str/split l #",")]
                (assoc-in acc [v iso (parse-long q)] (parse-double x))))
            {} (rest (line-seq r)))))

(def extended-names
  "The year node's dimensions beyond bnm.macrohistory's: from the
  Macrohistory panel's unused columns, household and business credit,
  the loan-to-deposit ratio and non-core funding, the rent and dividend
  yields and the fiscal balance; from the Penn World Table for every
  country, TFP and capital per output over three years and the labour and
  investment shares; from WDI for every country, private credit. Each
  stock against the country's own decade."
  [:household-credit :business-credit :loans-to-deposits :noncore :rent-yield :dividend-yield :fiscal-balance
   :tfp3 :capital-output3 :labour-share :investment-share :credit-wide
   ;; the downloaded sources (scripts/lattice-data.py, data/raw/slow/DOWNLOADS-2026-10-21.md):
   ;; bank against nonfinancial equity and bank crashes (Baron, Verner &
   ;; Xiong); unproductive credit (Mueller & Verner); the profit rate
   ;; (Extended PWT); income and wealth shares (WID); household, corporate
   ;; and public debt (IMF); financial distress (Romer & Romer)
   :bank-return3 :nonfin-return3 :bank-crashes10 :unproductive-credit :unproductive-credit3
   :profit-rate :profit-rate3 :top10-income :bottom50-income :top1-wealth
   :household-debt :corporate-debt :public-debt-wide :distress :distress3
   ;; currency crises by Laeven & Valencia's rule from WDI's exchange rates
   ;; (every year, where LV 2018 ends in 2017): small crises feeding large
   ;; ones, and the twin crises' path (docs/ANATOMY.md)
   :currency-crises3 :currency-crises10])

(def extended-sources
  "The source of each `extended-names` dimension held only as one later
  file (resources/bnm/releases.tsv (first public)), masked before it was public under
  --backcast exclude; PWT, credit and exchange rates are dated otherwise."
  (merge (zipmap [:household-credit :business-credit :loans-to-deposits :noncore :rent-yield :dividend-yield :fiscal-balance] (repeat "jst"))
         (zipmap [:bank-return3 :nonfin-return3 :bank-crashes10] (repeat "bvx"))
         (zipmap [:unproductive-credit :unproductive-credit3] (repeat "mv"))
         (zipmap [:profit-rate :profit-rate3] (repeat "epwt"))
         (zipmap [:top10-income :bottom50-income :top1-wealth] (repeat "wid"))
         (zipmap [:household-debt :corporate-debt :public-debt-wide] (repeat "gdd"))
         (zipmap [:distress :distress3] (repeat "romer"))))

(defn by-data-year
  "{year value} of series `v` of unit `u` in `db`, each year's last
  observation (a quarterly series' fourth), every period when `t` is nil,
  else only those published by month t (bnm-7yg.8.3.6)."
  [db u v t]
  (if-let [{:keys [period value available]} (db [u v])]
    (reduce (fn [acc i] (if (or (nil? t) (<= (aget ^longs available i) (long t)))
                          (assoc acc (quot (long (aget ^longs period i)) 12) (aget ^doubles value i))
                          acc))
            {} (range (alength ^longs period)))
    {}))

(defn credit-by-year
  "Credit to the private sector by data year for unit `u`: the BIS's where
  it has ten years or more, else WDI's, both as published by month `t`
  (every period when nil, as before bnm-7yg.8.3.6)."
  [db u t]
  (let [bis (by-data-year db u "finance/credit_gdp" t)]
    (if (>= (count bis) 10) bis (by-data-year db u "finance/private_credit_gdp" t))))

(defn- fx-of-unit
  "{:v {:crises :covered}} of unit `u`'s exchange rate as published by `t`,
  {:v nil} without one."
  [db u t]
  (let [ys (update-vals (by-data-year db u "finance/fx_per_usd" t) #(Math/exp %))]
    {:v (when (seq ys) {:crises (currency-crises ys) :covered (set (keys ys))})}))

(defn extended-table
  "{[iso year] [values in extended-names order]} for every country-year.
  Row y is read at December of y + 1, everything as published by then
  (docs/AVAILABILITY.md): the Penn World Table no later than the latest
  year published for the country (opts :releases, bnm.known's, by default
  resources/bnm/releases.tsv; bnm-56c.23), labour's share, the capital
  stock and TFP unknown before PWT 8.0 first published them, or with
  :pwt-vintages from its editions; the Extended PWT's profit rate no later
  than PWT's read year (PIT 3); credit and exchange rates as published
  (`credit-by-year`). :stretch [window min] (--long-baseline), the level
  stretches' window."
  ([jst-rows pwt db units annual] (extended-table jst-rows pwt db units annual {}))
  ([jst-rows pwt db units annual {:keys [releases dated-hh stretch pwt-vintages backcast]}]
  (let [;; --long-baseline: every level stretch against `stretch` [window min]
        sa (fn [ys y] (when y (stretch-at ys y stretch)))
        origin (fn [y] (+ 11 (* 12 (inc y))))
        releases (or releases (kn/read-releases))
        ;; PWT's read year for row y and the country, and whether a column was out by then
        py (fn [u y] (kn/read-year releases "pwt" u (origin y) (dec y)))
        ;; the Extended PWT no later than the PWT it is built from (PIT 3)
        ey py
        out? (fn [col y] (some-> (rel/introduced releases "pwt" col) (<= (origin y))))
        div (fn [a b] (when (and a b (not (zero? (double b)))) (/ (double a) (double b))))
        lg (fn [x] (when (and x (pos? x)) (Math/log x)))
        jst (fn [f] (by-country-year jst-rows :iso :year f))
        hh (jst #(div (:thh %) (:gdp %)))
        biz (jst #(div (:tbus %) (:gdp %)))
        ltd (jst :ltd) noncore (jst :noncore) rent (jst :housing_rent_yd) dp (jst :eq_dp)
        fiscal (jst #(when (and (:revenue %) (:expenditure %)) (div (- (:revenue %) (:expenditure %)) (:gdp %))))
        tfp0 (update-vals (pwt "rtfpna") #(update-vals % lg))
        ko-of (fn [ks qs] (into {} (for [[y k] ks :let [q (get qs y)] :when (and q (pos? k) (pos? q))] [y (Math/log (/ k q))])))
        ko0 (into {} (for [[c ys] (pwt "rkna")] [c (ko-of ys (get-in pwt ["rgdpna" c]))]))
        ;; :pwt-vintages {column store} (bnm-7yg.8.3.6):
        ;; each column of row y from the newest PWT edition published by the
        ;; row's origin holding the country, capital and output from one
        ;; edition; the read year that edition's last, no later than y - 1
        ;; before the oldest held edition, the release table over the file's
        ;; values, a backcast (none under :backcast :exclude)
        pv pwt-vintages
        edition? (fn [col y] (when-let [st (get pv col)] (kn/held-by? st (origin y))))
        ed (fn [col u y] (kn/as-of (get pv col) u (origin y)))
        ser (fn [col u y] (cond (edition? col y) (or (:series (ed col u y)) {})
                                (and (get pv col) (= :exclude backcast)) {}
                                :else (get-in pwt [col u])))
        tfp (fn [u y] (if (edition? "rtfpna" y) (update-vals (ser "rtfpna" u y) lg) (when-not (and pv (= :exclude backcast)) (tfp0 u))))
        ko (fn [u y] (if (edition? "rkna" y)
                       (let [k (ed "rkna" u y)
                             q (some #(when (= (:vintage %) (:vintage k)) (get-in % [:rows u])) (get pv "rgdpna"))]
                         (ko-of (:series k) q))
                       (when-not (and pv (= :exclude backcast)) (ko0 u))))
        pyc (fn [col u y] (if (edition? col y)
                            (when-let [ys (seq (keys (ser col u y)))] (min (dec y) (long (apply max ys))))
                            (py u y)))
        ;; credit to the private sector by the year the data describe (its
        ;; publication comes before the origin that reads it, the year
        ;; after): the BIS's where it has the country (longer, and through
        ;; the euro members' WDI gap), else WDI's; both as published by the
        ;; row's origin (`credit-by-year`)
        credit (memoize (fn [u y] (credit-by-year db u (origin y))))
        fx (memoize (fn [u y] (:v (fx-of-unit db u (origin y)))))
        a (fn [v] (get annual v {}))
        sum3 (fn [ys y] (let [xs (keep #(get ys %) [(- y 2) (dec y) y])] (when (= 3 (count xs)) (reduce + xs))))
        years (range 1870 2027)]
    (into {} (for [u (into (set units) (map :iso jst-rows)) y years]
               [[u y] [(if dated-hh (dated-stretch (hh u) (get-in dated-hh [:series u]) (:from dated-hh) y stretch) (sa (hh u) y))
                       (sa (biz u) y) (sa (ltd u) y) (sa (noncore u) y)
                       (sa (rent u) y) (sa (dp u) y) (sa (fiscal u) y)
                       ;; the national accounts' and distribution sources a further year
                       ;; back: they are published one to three years late
                       (when (out? "rtfpna" y) (change (tfp u y) (pyc "rtfpna" u y) 3))
                       (when (out? "rkna" y) (change (ko u y) (pyc "rkna" u y) 3))
                       (when (out? "labsh" y) (sa (ser "labsh" u y) (pyc "labsh" u y)))
                       (sa (ser "csh_i" u y) (pyc "csh_i" u y))
                       (sa (credit u y) y)
                       (sum3 (get-in annual ["bvx_bank_ret" u]) y) (sum3 (get-in annual ["bvx_nonfin_ret" u]) y)
                       (count10 (get-in annual ["bvx_bank_crash" u]) y)
                       (sa (get-in annual ["mv_unproductive" u]) (dec y)) (change (get-in annual ["mv_unproductive" u]) (dec y) 3)
                       (sa (get-in annual ["epwt_profit_rate" u]) (ey u y)) (change (get-in annual ["epwt_profit_rate" u]) (ey u y) 3)
                       (sa (get-in annual ["wid_top10" u]) (dec y)) (sa (get-in annual ["wid_bottom50" u]) (dec y))
                       (sa (get-in annual ["wid_top1_wealth" u]) (dec y))
                       (sa (get-in annual ["gdd_household" u]) (dec y)) (sa (get-in annual ["gdd_corporate" u]) (dec y))
                       (sa (get-in annual ["gdd_government" u]) (dec y))
                       (get-in annual ["romer_distress" u y]) (change (get-in annual ["romer_distress" u]) y 3)
                       (when-let [{:keys [crises covered]} (fx u y)] (crises-in crises covered y 3))
                       (when-let [{:keys [crises covered]} (fx u y)] (crises-in crises covered y 10))]])))))

(def half-groups {:long-stretch [0 1 2 3] :long-displacement [4 5] :memory [6 7 8 9 10]})

(def ^:private world-invariants #{:world-norm :world-crises})
(def ^:private world-process #{:world-k1 :world-k3 :world-k10 :world-k30})

(def ^:private world-of
  "{year {:invariant {...} :process {...}}}: the Macrohistory panel's world
  quantities, the same for every country, for the countries outside it."
  (memoize (fn [jst]
             (into {} (for [[[_ y] r] jst]
                        [y {:invariant (select-keys (:invariant r) world-invariants)
                            :process (select-keys (:process r) world-process)}])))))

(defn- row-year
  "The Macrohistory row read at origin t: the year before's, or under
  --dated-credit the latest published by then (`jst-lag`; the BIS's
  values, at `bis-lag`, are out sooner)."
  [t dated-credit]
  (if dated-credit (read-year t (max jst-lag bis-lag)) (dec (quot t 12))))

(def ^:private bis-dimensions
  "The stretches a row from the BIS alone can carry: credit and household
  credit, and, outside the panel (--wide-credit), house prices."
  [:credit :mortgages :house-prices])

(defn- dated-row
  "The BIS's inputs alone where there is no Macrohistory row, under
  --dated-credit: a JST country past the panel (it ends in 2020), and,
  under --wide-credit, a country outside it (house prices too)."
  [jst {:keys [from values]} unit y]
  (when (and from (>= y from) (nil? (get jst [unit y])))
    (when-let [d (get values [unit y])]
      {:specific (select-keys (:specific d) bis-dimensions)
       :growth-3y {:credit (get-in d [:growth :credit]) :house (get-in d [:growth :house])}
       :specific-long (assoc (select-keys (:long d) bis-dimensions) :credit-gap-z (get-in d [:gap :credit-gap-z]))})))

(def year-raw-names
  "`year-raw`'s dimensions, in order: the Macrohistory row's, the known
  history, the three-year growth, the extended dimensions."
  (vec (concat year-specific year-invariants year-process year-stabilizers
               [:history-since :history10 :history30] [:growth-credit :growth-house] extended-names)))

(def year-raw-sources
  "Each `year-raw-names` dimension's backcast source: the Macrohistory
  panel's, `extended-sources`; the history is the catalogue's."
  (merge (zipmap (concat year-specific year-invariants year-process year-stabilizers [:growth-credit :growth-house]) (repeat "jst"))
         extended-sources))

(defn- year-raw
  "The year node's raw gauges for a country at origin t, from its
  Macrohistory row and extended dimensions of the year before (published
  by then) and its known history; the world's quantities for every
  country. opts :dated-credit (bnm-9vm), the row by `row-year` and, past
  the panel, the BIS's inputs."
  [jst ext cat unit t & [{:keys [dated-credit]}]]
  (let [y (row-year t dated-credit)
        w (get (world-of jst) y)
        r (merge-with merge w (or (get jst [unit y]) (dated-row jst dated-credit unit y)))
        e (get ext [unit y] (repeat (count extended-names) nil))]
    (vec (concat (map #(get-in r [:specific %]) year-specific)
                 (map #(get-in r [:invariant %]) year-invariants)
                 (map #(get-in r [:process %]) year-process)
                 (map #(get-in r [:stabilizer %]) year-stabilizers)
                 (or (history cat unit t) [nil nil nil])
                 [(get-in r [:growth-3y :credit]) (get-in r [:growth-3y :house])]
                 e))))

(defn- half-raw [jst cat unit t & [{:keys [dated-credit]}]]
  (let [y (row-year t dated-credit)
        r (or (get jst [unit y]) (dated-row jst dated-credit unit y))
        h (history cat unit t)]
    [(get-in r [:specific-long :credit]) (get-in r [:specific-long :mortgages]) (get-in r [:specific-long :house-prices])
     (get-in r [:specific-long :credit-gap-z])
     (get-in r [:invariant :norm-long]) (get-in r [:invariant :resonance])
     (first h) (second h) (get h 2) (get-in r [:invariant :since-world-wave]) (get-in r [:process :world-k10])]))

(def priors
  "What is known, as {scale {group {index-in-group [mean variance]}}}: credit
  booms (Schularick & Taylor 2012), credit with asset booms (Greenwood et al.
  2022), the credit gap (Drehmann & Yetman 2018), displacement in many
  stocks at once (docs/INVARIANTS.md). Everything else starts at zero."
  {:quarter-lead {:credit {0 [0.3 0.1] 2 [0.3 0.1]} :assets {1 [0.2 0.1] 2 [0.2 0.1]}}
   :quarter-w2 {:credit {0 [0.3 0.1] 2 [0.3 0.1]} :assets {1 [0.2 0.1] 2 [0.2 0.1]}}
   :year {:stretches {0 [0.3 0.1] 1 [0.2 0.1] 2 [0.2 0.1]} :invariants {0 [0.2 0.1] 1 [0.2 0.1] 3 [0.2 0.1]}
          :booms {0 [0.3 0.1] 1 [0.2 0.1]}}
   :half-decade {:long-stretch {0 [0.3 0.1] 3 [0.3 0.1]} :long-displacement {1 [0.2 0.1]}}})

(def tensions
  "Opposed aspects within a place, fixed from theory before any run, as
  pairs of gauge indices: at the year (the Macrohistory stretches, in
  bnm.macrohistory/dimensions' order), credit against investment (credit
  growing without productive accumulation), house prices against the wage
  share (asset prices outrunning wages), equity against investment, and
  credit against the wage share (debt standing in for wages); at the
  quarter, credit growth against the curve (credit expanding as the curve
  flattens) and the country's credit cycle against the world's."
  {:year [[0 4] [2 10] [3 4] [0 10]
          ;; household credit ahead of wages, house prices ahead of rents
          ;; (the rent yield's stretch falls as valuations rise), and credit
          ;; ahead of productivity (every country, from WDI and the PWT)
          [39 10] [2 43] [50 46]
          ;; bank equity ahead of nonfinancial (finance ahead of production),
          ;; unproductive credit ahead of profitability, household debt ahead
          ;; of the labour share, corporate debt ahead of profitability, the
          ;; top's income ahead of the bottom half's
          [51 52] [54 56] [61 48] [62 56] [58 59]]
   :quarter-lead [[0 11] [0 12]]
   :quarter-w2 [[0 11] [0 12]]})

(def turns
  "The turn of a boom while the stock is stretched, as [stock flow window]
  (docs/ANATOMY.md: the boom peaks seven to eight quarters before the
  break, house prices first): at the year, credit stretched while house
  prices or equity fall from their three-year peak; at the quarter, the
  credit gap stretched while house prices, the household boom or equity
  fall from their eight-quarter peak."
  {:year [[0 2 3] [0 3 3] [0 51 3] [50 51 3]]
   :quarter-lead [[2 4 8] [2 5 8] [2 7 8] [2 18 8]]
   :quarter-w2 [[2 4 8] [2 5 8] [2 7 8] [2 18 8]]})

(defn- exposure-of
  "A place's openness to what comes down to it at origin t: trade
  openness (exports and imports over GDP) and capital-account openness
  (Chinn-Ito, two years back), 0 where unknown."
  [db regimes unit t]
  [(or (some-> (db [unit "trade/openness"]) (bnm.stocks/value t {:stale 30}) (/ 100.0)) 0.0)
   ;; the Chinn-Ito index is published a year or more late
   (or (get-in regimes [[unit (- (quot t 12) 2)] :capital-openness]) 0.0)])

(defn read-known
  "What is known, as a forecast: bnm.onsets' named model for each window
  (lead and w2 for the quarters, w1 for the next quarter; `run`'s preds,
  refit each year on the years before it, so out of sample at every
  origin), {[window unit q] p}."
  ([run] (read-known run kind))
  ([run kind]
   (with-open [r (io/reader (str "data/runs/" run "/preds.tsv"))]
    (reduce (fn [acc line]
              (let [[k w m q u p] (str/split line #"\t")]
                (if (and (= k kind) (= m "named") (#{"lead" "w2" "w1"} w))
                  (assoc acc [w u (parse-long q)] (parse-double p))
                  acc)))
            {} (line-seq r)))))

(defn year-offset
  "--theory-offset (bnm-ris): the year node's offset at `place` and origin
  `t`, the chance any of its members has an onset by the theory; nil where
  there is none. With `outside` (--theory-outside-panel, t156) a country in
  `panel` reads none; aggregates are as before."
  [theory members panel outside place t]
  (when-not (and outside (contains? panel place))
    (th/any-of (keep #(get theory [% t]) (members place)))))

(defn valuation-quarter
  "The quarter the OECD's house valuation is read at month `t`: two before
  t's quarter (PIT 3, bnm-7yg.8.3.3: it comes out 4-6 months on)."
  [t]
  (- (quot (- (long t) 2) 3) 2))

(defn spec
  "The lattice spec for banking crises."
  [{:keys [db wc jst ext cat units end regimes known quarterly gauge-std dated-credit banking-gauges coverage-db theory-offset theory-world theory-outside-panel world-db panel recession-growth recession-mode contagion first-public]}]
  (let [[_ fin] (nm/financial db wc)
        ;; --banking-gauges (bnm-cpv): the world's leading gauges after the
        ;; year node's own columns
        lead (when banking-gauges (leading-row (second (nm/leading db)) wc))
        sub (into {} (for [u units :let [s (first (geo/parents u))] :when s] [u s]))
        reg (into {} (for [s (set (vals sub))] [s (first (geo/parents s))]))
        parent (merge sub reg (zipmap (set (vals reg)) (repeat "world")))
        countries (sort (keys sub))
        members (fn [place] (if (sub place) [place] (filter #(let [s (sub %)] (or (= s place) (= (reg s) place) (= "world" place))) countries)))
        origins (fn [{:keys [per]}] (filter #(zero? (mod (inc (- % start)) per)) (range start (inc end))))
        ;; the OECD's house valuation, as of the quarter before (published late)
        valuation (fn [u t] (let [q (valuation-quarter t)]
                              [(quarter-stretch (get-in quarterly ["oecd_price_income" u]) q)
                               (quarter-stretch (get-in quarterly ["oecd_price_rent" u]) q)]))
        raw {:quarter-lead (fn [u t] (into (vec (fin u t)) (valuation u t)))
             :quarter-w2 (fn [u t] (into (vec (fin u t)) (valuation u t)))
             :year (cond->> (fn [u t] (year-raw jst ext cat u t {:dated-credit dated-credit}))
                     ;; --backcast exclude (bnm-7yg.8.3.6): sources not yet public read as nothing
                     first-public (#(fn [u t] (kn/mask-backcast year-raw-names year-raw-sources first-public t (% u t))))
                     lead (#(fn [u t] (into (% u t) (lead u t))))
                     ;; --banking-coverage (bnm-7bh): the declared signals after the node's own
                     coverage-db (#(with-coverage % (:row (sg/assemble coverage-db coverage-decls)))))
             :half-decade (fn [u t] (half-raw jst cat u t {:dated-credit dated-credit}))}
        ;; each scale's country gauges at its origins, then standardized by the past
        table (into {} (for [{:keys [name] :as s} scales]
                         [name (into {} (for [t (origins s) u countries] [[u t] ((raw name) u t)]))]))
        ;; --recession-hold (bnm-5lr): an origin's row year a recession
        recession? (when recession-growth
                     (recession-at (recession-of recession-growth) #(row-year % dated-credit) recession-mode))
        ;; --recession-hold rows (bnm-5lr): the year row's ratios held for every group
        table (if-let [cols (when recession? (held-columns-for recession-mode))]
                (update table :year hold-columns recession? cols)
                table)
        std (into {} (for [[name tb] table] [name (standardizer (for [[[_ t] v] tb] [t v]) gauge-std)]))
        n-lead (count leading-names)
        n-own (- (count (second (first (table :year)))) (if lead n-lead 0))
        ;; the gauges against their own history (bnm-11y), the node's own
        ;; columns as before
        std (if lead
              (let [own (standardizer (for [[[_ t] v] (table :year)] [t (subvec v 0 n-own)]) gauge-std)
                    h (history-standardizer lead countries (vec (range n-lead)) start end)]
                (assoc std :year (fn [t v] (into (own t (subvec v 0 n-own)) (h t (subvec v n-own))))))
              std)
        n-own (if coverage-db (- n-own (count coverage-decls)) n-own)
        wiring (cond lead (leading-wiring n-own banking-gauges)
                     coverage-db (coverage-wiring n-own))
        ;; what is known: named's forecast for the window, as log odds (from
        ;; 2000); an aggregate's, the chance any member has a crisis. nil
        ;; elsewhere, where the node starts from climatology
        ;; --theory-offset (bnm-ris): the year node's offset, a logit on its own
        ;; credit stretch and three-year growth (standardized as the node reads
        ;; them, a missing value its mean) refit at each origin on what is known
        year-scale (first (filter #(= :year (:name %)) scales))
        year-target (fn [u t] (let [{:keys [offset horizon]} year-scale
                                     lo (+ t offset) hi (+ t offset horizon)]
                                 (when-some [y (onset-in? cat u t lo hi)] {:y y :known-at (label-known-at cat hi)})))
        ;; the theory's inputs (fn [place origin]), kept in the spec for diagnosis
        theory-inputs-of (when theory-offset
                           (theory-row (fn [u t] (when-let [v (get-in table [:year [u (if (and recession? (theory-held? recession-mode)) (held-origin recession? u t) t)]])] ((std :year) t v)))
                                                  countries theory-inputs (when theory-world theory-world-inputs)
                                                  (when world-db
                                                    (let [row (:row (sg/assemble world-db (for [[n e] theory-world-signals] {:name n :expr e})))
                                                          outside (remove panel countries)]
                                                      (for [i (range (count theory-world-signals))]
                                                        (world-level (fn [u t] (nth (row u t) i)) outside (origins year-scale) 10))))
                                                  ;; --theory-contagion (bnm-ris): exposure to bank-equity stress abroad
                                                  (when contagion
                                                    [(ct/place-z (fn [u t] (ct/log-exposure contagion u t)) countries (origins year-scale) 20)])))
        theory (when theory-offset
                 (th/offsets {:places countries :origins (origins year-scale) :prior 1.0
                              :inputs theory-inputs-of
                              :target year-target}))
        known-at (fn [scale place t]
                   (if (and theory (= :year scale))
                     (year-offset theory members panel theory-outside-panel place t)
                   (let [w ({:quarter-lead "lead" :quarter-w2 "w2"} scale)
                         ps (when w (keep #(get known [w % (quot (- t 2) 3)]) (members place)))]
                     (when (seq ps)
                       (let [p (- 1.0 (reduce * (map #(- 1.0 %) ps)))]
                         (Math/log (/ (max 1e-6 p) (max 1e-6 (- 1.0 p)))))))))
        gauges (fn [scale place t]
                 (let [f (std scale)
                       vs (keep #(some->> (get-in table [scale [% t]]) (f t)) (members place))]
                   (if (seq vs)
                     (apply mapv (fn [& xs] (/ (reduce + xs) (count xs))) vs)
                     (vec (repeat (count (second (first (table scale)))) 0.0)))))
        widths (into {} (for [[name tb] table] [name (count (second (first tb)))]))]
    (cond->
    {:scales scales
     ;; --theory-offset: the offsets and their inputs, for diagnosis (bnm-5lr)
     :theory (when theory {:offsets theory :inputs theory-inputs-of
                           :width (theory-width {:theory-world theory-world :world-db world-db :contagion contagion})})
     :levels [[:country countries]
              [:subregion (sort (set (vals sub)))]
              [:region (sort (set (vals reg)))]
              [:world ["world"]]]
     :offset known-at
     :parent parent
     :start start :end end
     :forget 0.995
     :target (fn [scale place t]
               (let [{:keys [offset horizon]} (first (filter #(= scale (:name %)) scales))
                     lo (+ t offset) hi (+ t offset horizon)
                     ys (keep #(onset-in? cat % t lo hi) (members place))]
                 (when (seq ys) {:y (boolean (some true? ys)) :known-at (label-known-at cat hi)})))
     :gauges gauges
     :gauge-width widths
     :gauge-groups {:quarter-lead quarter-groups :quarter-w2 quarter-groups
                    :year (cond-> year-groups wiring (assoc (if lead :leading :coverage) (:group wiring)))
                    :half-decade half-groups}
     :shrink 0.1
     ;; theory's sign on the contradiction summaries: more strain, more
     ;; risk, held loosely enough for the data to revise
     :contradiction-prior [0.3 0.25]
     :tensions tensions
     :turns turns
     ;; a country's tensions resolve once per onset, when it is known; an
     ;; aggregate has an onset somewhere most of the time, so never
     :resolutions (fn [place]
                    (when (sub place)
                      (into (sorted-set) (map #(known-month cat %) (get-in cat [:onsets place])))))
     :exposure (let [ex (memoize (fn [u t] (exposure-of db regimes u t)))]
                 (fn [_ place t]
                   (let [vs (map #(ex % t) (members place))]
                     (if (seq vs) (apply mapv (fn [& xs] (/ (reduce + xs) (count xs))) vs) [0.0 0.0]))))
     :exposure-width 2
     :coupling 0.1
     :prior (fn [scale _level {:keys [groups]}]
              (into {} (for [[g ixs] (get priors scale) [i mv] ixs] [(nth (groups g) i) mv])))}
      wiring (assoc :gauge-names {:year (:names wiring)} :named-prior {:year (:named-prior wiring)}))))

(def dated-from
  "--dated-credit's first BIS year: the row the December 2003 origin reads."
  2002)

(defn gdp-fall-adjusted
  "--credit-denominator smooth (bnm-5lr): {year ratio} of credit over GDP
  with a fall in nominal GDP taken out: a year whose nominal growth n (from
  real growth and inflation, percent, {year value}) is negative has its
  ratio times 1 + n, the ratio over the year before's GDP. 2009's and
  2020's recessions raised the ratio by shrinking GDP (the ESRB's and the
  ECB's adjusted credit gaps); credit's own growth stays."
  [ratio growth inflation]
  (into {} (for [[y r] ratio
                 :let [g (get growth y) i (get inflation y)
                       n (when (and g i) (- (* (+ 1.0 (/ g 100.0)) (+ 1.0 (/ i 100.0))) 1.0))]]
             [y (if (and n (neg? n)) (* r (+ 1.0 n)) r)])))

(defn- jst-bis
  "{iso {:credit {year v} :mortgages {year v}}}: the BIS's credit to the
  private non-financial sector and to households, December quarters;
  with `bank` ({iso {year value}}, `read-bank-credit`; --splice-credit bank)
  the BIS's bank credit, JST's concept, for the credit input; with `gdp`
  ({iso {:growth {year %} :inflation {year %}}}, --credit-denominator
  smooth) each over GDP with a fall in GDP taken out (`gdp-fall-adjusted`)."
  ([db isos] (jst-bis db isos nil))
  ([db isos bank] (jst-bis db isos bank nil))
  ([db isos bank gdp]
   (into {} (for [u isos
                  :let [adj (if-let [{:keys [growth inflation]} (get gdp u)]
                              #(some-> % (gdp-fall-adjusted growth inflation))
                              identity)]]
              [u {:credit (adj (if bank (get bank u) (some-> (db [u "finance/credit_gdp"]) q4-annual)))
                  :mortgages (adj (some-> (db [u "finance/household_credit_gdp"]) q4-annual))}]))))

(defn dated-credit-inputs
  "{:from :values} for bnm.macrohistory/build's `dated`: the JST
  countries' credit to the private non-financial sector and to households
  from the BIS (finance/credit_gdp, finance/household_credit_gdp), each
  year's December quarter, from `dated-from`."
  ([db jst-rows] (dated-credit-inputs db jst-rows nil))
  ([db jst-rows win] (dated-credit-inputs db jst-rows win nil))
  ([db jst-rows win bank] (dated-credit-inputs db jst-rows win bank nil))
  ([db jst-rows win bank gdp]
   {:from dated-from :values (mh/dated-inputs jst-rows (jst-bis db (set (map :iso jst-rows)) bank gdp) dated-from (if win {:stretch win} {}))}))

(defn wide-credit-values
  "--wide-credit: {[iso year] inputs} from `dated-from` for the countries
  of `units` outside the Macrohistory panel, from the BIS by the JST
  countries' transforms (bnm.macrohistory/dated-inputs): credit, household
  credit (for JST's mortgages) and real residential property prices
  (finance/real_house_prices, log, for JST's real house prices), each
  year's December quarter; three-year credit growth in JST's units by the
  panel's median ratio (bnm.macrohistory/panel-scale). An input whose BIS
  history is too short for its transform is nil, so the country keeps the
  world's inputs alone there.

  opts :bank ({iso {year value}}, `read-bank-credit`; --wide-credit bank):
  the credit input from the BIS's bank credit, JST's concept, in place of
  credit from all lenders, which at a financial centre is mostly non-bank
  and cross-border corporate debt; growth by the panel's ratio of JST's
  loans to it."
  ([db jst-rows units] (wide-credit-values db jst-rows units {}))
  ([db jst-rows units {:keys [bank]}]
  (let [jst-isos (set (map :iso jst-rows))
        scale (mh/panel-scale jst-rows (if bank
                                         (into {} (for [u jst-isos] [u {:credit (get bank u)}]))
                                         (jst-bis db jst-isos))
                              dated-from)
        bis (into {} (for [u (sort (remove jst-isos units))
                           :let [m {:credit (if bank (get bank u) (some-> (db [u "finance/credit_gdp"]) q4-annual))
                                    :mortgages (some-> (db [u "finance/household_credit_gdp"]) q4-annual)
                                    :house-prices (some-> (db [u "finance/real_house_prices"]) q4-annual)}]
                           :when (some seq (vals m))]
                       [u m]))]
    (into {} (for [[[_ y] :as e] (mh/dated-inputs nil bis dated-from {:dims bis-dimensions :scale scale})
                   :when (>= y dated-from)]
               e)))))

(defn read-bank-credit
  "{iso {year value}}: the BIS's bank credit to the private non-financial
  sector, % GDP, fourth quarters (scripts/bis-bank-credit.py)."
  []
  (reduce (fn [acc l] (let [[iso y v] (str/split l #",")] (assoc-in acc [iso (parse-long y)] (parse-double v))))
          {} (rest (str/split-lines (slurp (str bnm.paths/derived "bis-bank-credit.csv"))))))

(defn pwt-vintages
  "{column store} of the Penn World Table's editions under
  bnm.known/vintage-dir (extended-table :pwt-vintages, bnm-7yg.8.3.6), each
  with the edition on disk (`pwt`, PWT 11.0, dated by releases.tsv) as its newest,
  PWT 5.6-7.1's investment share (ki, percent) as csh_i; nil without older
  editions (then read through the release table)."
  [pwt]
  (when (.exists (io/file kn/vintage-dir "MANIFEST.tsv"))
    (let [ed (fn [c] (kn/read-vintages kn/vintage-dir "pwt" c))
          ;; PWT 5.6-7.1's investment share, ki, in percent of real GDP
          ki (for [v (ed "ki")] (update v :rows update-vals #(update-vals % (fn [x] (/ (double x) 100.0)))))]
      (not-empty (into {} (for [c ["csh_i" "labsh" "rtfpna" "rkna" "rgdpna"]
                                :let [st (kn/with-current (kn/vintages (concat (ed c) (when (= c "csh_i") ki)))
                                                          (kn/release-month (kn/read-releases) "pwt" "11.0") (get pwt c))]
                                :when st]
                            [c st]))))))

(defn build
  "The banking lattice's spec to month `end`, from the data on disk, with
  `known-run`'s named forecasts as what is known. opts :catalogue-through,
  the catalogue's uncovered tail unknown (loop audit Test 7); :gauge-std
  :stable, the gauges' standardizer without its flat-history cap (bnm-9fg);
  :dated-credit, the credit-family inputs from the BIS from the December
  2003 origin (bnm-9vm option A, `dated-from`); :banking-gauges :theory or
  :flat, the world's leading gauges at the year node (bnm-cpv,
  `leading-names`); :wide-credit (with it), the same and house prices for
  the countries outside the panel (`wide-credit-values`; :bank, the credit
  input from the BIS's bank credit); :banking-coverage, the declared signals of
  `coverage-decls` at the year node; :banking-spans, each crisis busy to its
  end (`spans-path`, bnm-suj); :backcast :exclude (--backcast exclude). Every input
  as published at each origin (docs/AVAILABILITY.md)."
  ([end known-run] (build end known-run {}))
  ([end known-run {:keys [catalogue-through gauge-std dated-credit banking-gauges wide-credit banking-coverage long-baseline splice-credit theory-offset theory-world theory-outside-panel credit-denominator recession-hold theory-contagion banking-spans backcast]}]
  (let [variables (st/read-variables "data/slow/variables.tsv")
        ;; --backcast exclude: series.tsv's later compilations no earlier than public
        sopts (fn [extra] (cond-> extra (= :exclude backcast) (assoc :backcast-before (nm/backcast-before variables))))
        db (nm/load-series "data/slow/series.tsv" variables (sopts {}))
        jst-rows (mh/read-jst "data/raw/slow/jst/jst.csv")
        ;; --long-baseline N: the level stretches against N years (at least 10)
        win (when long-baseline [long-baseline 10])
        ;; --credit-denominator smooth (bnm-5lr): real growth and inflation, as published
        gdb (when (or (= :smooth credit-denominator) recession-hold)
              (nm/load-series "data/slow/series.tsv" variables
                              (sopts {:vars #{"economy/gdp_growth" "economy/inflation"}})))
        gdp (when (= :smooth credit-denominator)
              (let [gdb (nm/load-series "data/slow/series.tsv" variables
                                        (sopts {:vars #{"economy/gdp_growth" "economy/inflation"}}))]
                (into {} (for [u (map :iso jst-rows)]
                           [u {:growth (some-> (gdb [u "economy/gdp_growth"]) q4-annual)
                               :inflation (some-> (gdb [u "economy/inflation"]) q4-annual)}]))))
        dated (when dated-credit (dated-credit-inputs db jst-rows win (when (= :bank splice-credit) (read-bank-credit)) gdp))
        jst (into {} (for [r (mh/build jst-rows (mh/read-intensity nil) (mh/read-regimes) (mh/read-credit-gap) dated (when win {:stretch win}))]
                       [[(:iso r) (:year r)] r]))
        cat (-> (run-catalogue (catalogue jst-rows) {:catalogue-through catalogue-through
                                                     :banking-spans (when banking-spans (read-spans spans-path))})
                ;; known onsets as the catalogue's editions listed them (bnm-7yg.8.3.6)
                (with-editions (banking-editions jst-rows) (not= :exclude backcast)))
        units (set (filter #(first (geo/parents %)) (keys (:onsets cat))))
        dated (cond-> dated (and dated wide-credit)
                (update :values merge (wide-credit-values db jst-rows units (if (= :bank wide-credit) {:bank (read-bank-credit)} {}))))
        ;; the quarter nodes' origins: the last month of each quarter
        months (range (+ start 2) (inc end) 3)
        wc (nm/world-credit db units months)
        pwt (read-pwt)
        ext (extended-table jst-rows pwt db units (read-annual)
                            (cond-> {:pwt-vintages (pwt-vintages pwt) :backcast backcast}
                              win (assoc :stretch win)
                              dated (assoc :dated-hh {:from dated-from
                                                      :series (into {} (for [u (if wide-credit (into (set units) (map :iso jst-rows)) (set (map :iso jst-rows)))
                                                                             :let [s (db [u "finance/household_credit_gdp"])] :when s]
                                                                         [u (q4-annual s)]))})))]
    (spec {:db db :wc wc :jst jst :ext ext :cat cat :units units :end end :regimes (mh/read-regimes)
           :known (read-known known-run) :quarterly (read-quarterly) :gauge-std gauge-std :dated-credit dated
           :first-public (when (= :exclude backcast) (kn/read-first-public))
           :banking-gauges banking-gauges
           :theory-offset theory-offset
           :theory-world theory-world
           :theory-outside-panel theory-outside-panel
           ;; --theory-contagion (bnm-ris): the claims, GDP and bank returns it reads
           :contagion (when theory-contagion
                        (ct/read-data "data/derived/lbs-claims.csv" "data/slow/series.tsv" "data/derived/lattice-annual.csv"))
           ;; --theory-world (bnm-5lr): the world signals' series, read as the rest are
           :world-db (when (= :all theory-world)
                       (nm/load-series "data/slow/series.tsv" variables
                                       (sopts {:vars (set (map (comp :var second) theory-world-signals))})))
           :panel (set (map :iso jst-rows))
           ;; --recession-hold (bnm-5lr): real growth, as published
           :recession-mode recession-hold
           :recession-growth (when recession-hold
                               (into {} (for [u units :let [g (some-> (gdb [u "economy/gdp_growth"]) q4-annual)] :when g] [u g])))
           ;; --banking-coverage (bnm-7bh): its series alone, read as the rest are
           :coverage-db (when banking-coverage
                          (nm/load-series "data/slow/series.tsv" variables
                                          (sopts {:vars coverage-vars})))}))))

(defn -main [& args]
  (let [{:keys [out end without coupling known without-at downscale pool uncertainty]} (into {} (for [[k v] (partition 2 args)] [(keyword (subs k 2)) v]))
        out (or out "lattice-banking")
        dir (str "data/runs/" out)
        end (or (some-> end parse-long) (+ (* 12 2025) 11))
        sp (cond-> (build end (or known "r6-at"))
             ;; ablations: --without contradiction,feedback  --coupling 0
             without (assoc :without (set (map keyword (str/split without #","))))
             ;; per scale: --without-at quarter-lead:up+feedback,year:exposure
             without-at (assoc :without-at (into {} (for [part (str/split without-at #",")
                                                         :let [[sc gs] (str/split part #":")]]
                                                     [(keyword sc) (set (map keyword (str/split gs #"\+")))])))
             ;; the quarters' offset from the year's forecast (docs/DOWNSCALE.md):
             ;; --downscale year [--pool 0.5] [--uncertainty true]
             downscale (assoc :downscale {:quarter-lead {:from (keyword downscale)} :quarter-w2 {:from (keyword downscale)}})
             pool (assoc :downscale-pool (parse-double pool))
             (= "true" uncertainty) (assoc :downscale-uncertainty true)
             coupling (assoc :coupling (let [c (parse-double coupling)] (when (pos? c) c))))
        _ (println "running the lattice")
        r (lt/run sp)]
    (io/make-parents (str dir "/x"))
    (with-open [w (io/writer (str dir "/forecasts.tsv"))]
      (doseq [{:keys [scale place origin p y]} (:forecasts r)]
        (.write w (str (name scale) "\t" place "\t" origin "\t" p "\t" (if (nil? y) "" y) "\n"))))
    ;; the quarter nodes' country forecasts as onset rows: origin t, the
    ;; quarter q with t its last month, windows lead and w2
    (with-open [w (io/writer (str dir "/preds.tsv"))]
      (doseq [{:keys [scale place origin p y]} (:forecasts r)
              :let [wname ({:quarter-lead "lead" :quarter-w2 "w2"} scale)]
              :when (and wname (= 3 (count place)))]
        (.write w (str kind "\t" wname "\tlattice\t" (quot (- origin 2) 3) "\t" place "\t" p "\t" (if (nil? y) "nil" y) "\n"))))
    (with-open [w (io/writer (str dir "/weights.tsv"))]
      (doseq [[[scale level] hist] (sort-by key (:weights r))
              [t ws] hist
              :when (zero? (mod (- t 11) 12))
              [g wt] (sort-by key ws)]
        (.write w (str (name scale) "\t" (name level) "\t" (quot t 12) "\t" (name g) "\t" wt "\n"))))
    (println "wrote" dir)))
