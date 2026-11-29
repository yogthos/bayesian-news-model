(ns bnm.world-run
  "The world model (docs/WORLD-MODEL.md, trials 42 and 43): every kind's
  lattice (bnm.kinds) stepped together, month by month from 1870, each
  reading its parents along the graph's edges, all from before t; then the
  learned world run forward as an artificial system (bnm.world).

  Each kind is built as on its own (bnm.lattice-banking, bnm.lattice-
  political, which builds the economic kinds and market crashes too) with
  the trial 41 design (the quarters on their own gauges, their offset the
  year's forecast pooled with named's, its uncertainty carried down) and,
  at the year and half-decade, one input per parent in its edge's form
  (trial 43's graph, data/runs/sequencing/graph-t43.edn, bnm.relation-
  diag), each nested in the node's own model (with-relations).

    jolt -A:tools -M -m bnm.world-run --out world --without-relations true [--end m] [--kinds a,b] [--smoke true]
                                      [--known r6-at-8ul]
    jolt -A:tools -M -m bnm.world-run --out world --graph path [--placebo true] [--ews path] [--states path]
                                      [--end m] [--kinds a,b] [--smoke true]

  Recursive step 2's options (bead bnm-56c.19), each off by default:
  --world-gauges true (the world state at the year and half-decade,
  bnm.world-gauges), --world-once true (with it: the world gauges once per
  origin as the countries' offset, only food and Brent, fix 3; each gauge
  only at the origins where the kind's lead test passes it, bnm-56c.28,
  --world-gate false for none), --world-extra noise|planted|false [--seed s]
  [--strength s] (the acceptance harness's extra world column; without
  --world-gauges, a group of its own),
  --pwt-stale true (bnm-h8d), --lag-stale true (bnm-x6o: each slow
  series read at its own publication lag, bnm.named/lag-stale),
  --gauge-std stable (bnm-9fg: the gauges' standardizer reads a flat
  history as no spread, not the cap),
  --catalogue-through true (Test 7),
  --year-delay n (bnm-pjg.6: the political and economic kinds' year rows
  read n years later; banking's own table is not delayed), --leak-fixes
  true (bnm-56c.23: Maddison, NMC and banking's PWT read by their
  releases, resources/bnm/releases.tsv; urban growth in one unit),
  --food-outcomes monthly (bnm-56c.30: food price shocks by month from
  FAOSTAT's monthly food inflation, known at its publication lag, nine
  months, not the annual catalogues' eighteen),
  --growth-outcomes quarterly (bnm-56c.37: growth collapses by quarter from
  quarterly GDP per head, data/derived/gdp-quarterly.csv, against the
  annual rule's line, known five months after the quarter; only the 103
  units the quarterly data cover are forecast for the kind, docs/
  GROWTH-QUARTERLY.md; annual-covered, the annual catalogue at those
  units, its comparison),
  --fiscal-outcomes discretionary (t163: fiscal consolidations on the
  discretionary label, the cyclically adjusted balance up 1.5 points and
  real spending not up, bnm.economic-events/discretionary-fiscal),
  --clim-prior kinds|k1,k2 (bnm-56c.26: a node with no resolved outcome
  reads the rate the other kinds' nodes at its scale and level have
  resolved, not 0.5; at every kind run, or at the kinds named, t152),
  --recalibrate-intercept k1,k2 (bnm-7yg.4: the named kinds' year country
  nodes moved by one intercept per December origin from 2003, fitted on
  rows resolved 48 months before, before they are written; t157-recal),
  --theory-signs k1,k2 (bnm-7yg.6: the named kinds' --kind-theory holds
  each slope fit against its declared sign at zero),
  --theory-half-life k:years,... (bnm-7yg.6: the named kinds' --kind-theory
  fit weights each row by 0.5^(age / years)),
  --theory-half-life-level k1,k2 (bnm-7yg.6: the named kinds' half-life
  fit takes its level from the full history, the half-life only its
  slopes; each needs --theory-half-life),
  --fresh-frailty quarter-now (bnm-56c.35, recursive step 4: every kind
  whose catalogue dates onsets within the year gets bnm.lattice-political/
  quarter-now, a frailty-only scale, window three months, known three
  months plus the lag after it; with --set's :frailty {:prior :finer
  :source :quarter-now} its coarser nodes take their prior from it, the
  other kinds their own), and
  --leading true (bnm-56c.36: the leading financial and food gauges,
  bnm.lattice-political/leading-sets, read at their availability date),
  --leading-priors true (with it: their coefficient priors from theory,
  bnm.lattice-political/leading-priors, docs/LEADING.md \"Priors\"),
  --leading-food2 true (bnm-5rn: with --leading, the second food set,
  bnm.lattice-political/food2-sets), --real-lags true (bnm-a1e: every slow
  series at its true publication, bnm.named/real-lags), --lead-std history
  (bnm-11y: the leading gauges standardized against their own history),
  --at-risk catalogue (bnm-96j: a row is at risk only where its kind's
  catalogue rule could date an onset in the window, bnm.kinds/at-risk-rules:
  not within a once-in-n rule's years, not off an annual catalogue's
  Januaries, not after a year of inflation's run),
  --frailty-gauges true (bnm-v1y: the year node's world gauges set its
  frailty's mean instead of entering its models; needs --leading-priors
  true and --set's :frailty), --dated-credit true (bnm-9vm option A:
  banking's credit-family inputs from the BIS from the December 2003
  origin, bnm.lattice-banking/dated-credit-inputs), --banking-coverage
  true (bnm-7bh: nine declared signals at banking's year node,
  bnm.lattice-banking/coverage-decls), --banking-gauges
  true|flat (bnm-cpv: the world's leading gauges at banking's year node,
  at theory's priors or the node's default ones), --wide-credit true
  (with it: the same and house prices for the countries outside the
  Macrohistory panel, bnm.lattice-banking/wide-credit-values),
  --next-quarter true (bnm-56c.38, recursive step 4b: the issuing
  next-quarter scale, window three months from the origin, a leaf no other
  node reads, at every kind whose catalogue for it is sub-annual; food by
  month, growth by quarter, the rest on the run's catalogues; with
  --frailty-gauges its world gauges set its frailty's mean; with
  --horizon-priors true its own leading priors, docs/LEADING.md \"Priors at
  the next quarter\", chosen in-sample),
  --write-reference true (also data/runs/<out>-ref, the forecasts with the
  reference state's p wherever a state is kept apart), --set '{...}' merged into every spec (:state-from :reference,
  :evidence-at :issue, :downscale-learn {:var 1.0}, :learn-offsets
  :mixture, :flow-std-from :resolved).

  --known names the bnm.onsets run whose named model the quarters pool
  with (r6-at when none is named; t50-world-norel reads r6-at-8ul, the
  base of record, t52-world-norel, r6-at-fx).

  A run names its model: --without-relations true is the world without
  relations, the base of record (t48-world-norel); --graph path turns on
  that graph's links (trial 43's is data/runs/sequencing/graph-t43.edn,
  which a run with neither flag used to read). A run with neither is
  refused, as is the base with a link option.

  With --placebo, each country reads its parents at the next country in
  sorted order: the links' placebo. With --ews, each kind's early warning
  (data/runs/sequencing/ews-t44.edn, bnm.ews-diag) is one more nested
  group.

  Writes data/runs/<out>/<kind>/{forecasts,preds,weights}.tsv as the
  lattice tools do, principal.tsv (the principal contradiction of every
  country's year node at every year end), relations.tsv (each relation
  group's weight by kind, scale, level and year), and, from the final
  state, world-baseline.tsv (each kind's chance of an onset in three years
  by country) and world-impulse.tsv (how much an onset of each kind raises
  each other's, averaged over countries), and world-joint.tsv (at every
  year end from 2003, for each edge and country, the simulated chances of
  each onset and of both within three years, from what the world had
  learned by then)."
  (:require [bnm.blocs :as blocs]
            [bnm.kind-theory :as kt]
            [bnm.cli :as cli]
            [bnm.economic-events :as ee]
            [bnm.ews :as ews]
            [bnm.states :as states]
            [bnm.factors :as fac]
            [bnm.kinds :as kinds]
            [bnm.lattice :as lt]
            [bnm.lattice-banking :as lb]
            [bnm.macrohistory :as mh]
            [bnm.aftermath :as af]
            [bnm.year-gauges :as yg]
            [bnm.episode-states :as es]
            [bnm.signals :as sg]
            [bnm.lattice-political :as lp]
            [bnm.lattice-smoke :as smoke]
            [bnm.regime-filter :as rf]
            [bnm.named :as nm]
            [bnm.slow-train :as st]
            [bnm.stocks :as sk]
            [bnm.recalibrate-intercept :as ri]
            [bnm.relations :as rl]
            [bnm.world :as w]
            [bnm.world-gauges :as wg]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def start (* 12 1870))

(def quarter-design
  "Trial 41's chosen design for the quarters."
  {:without-at {:quarter-lead #{:up :down :contradiction :turn :exposure :feedback :relations}
                :quarter-w2 #{:up :down :contradiction :turn :exposure :feedback :relations}}
   :downscale {:quarter-lead {:from :year} :quarter-w2 {:from :year}}
   :downscale-pool 0.5
   :downscale-uncertainty true})

(defn read-graph
  ([] (read-graph "data/runs/sequencing/graph.edn"))
  ([path] (read-string (slurp path))))

(defn parents-of
  "{kind [parent kinds]} from the graph, among `ks`."
  [graph ks]
  (let [in (set ks)]
    (into {} (for [k ks] [k (vec (sort (for [[[j k'] _] graph :when (and (= k k') (in j))] j)))]))))

(defn with-relations
  "`sp` with its :relations: one input per parent, in its edge's form
  (bnm.relations/edge-input), from `books` (an atom of {kind book}, the
  state before t); each link nested in the node's own model, so the
  averaging sets the node with it against the node without it. A link's
  coefficient starts at its edge's sign (mean 0.2 for an exciting edge,
  -0.2 for an inhibiting one, variance 0.1, in the input's spreads).
  Above the countries a place reads the mean of its countries' inputs. An
  edge whose form ends in -own passes the raw form's own part at the
  country (bnm.factors: less what the world's and the region's countries
  share at t), its factor model stepped once per origin and scale, and
  above the countries the countries' mean common part. A kind without
  a parent is left as it is.
  `source` maps the place to the one whose parents it reads (identity, or
  the placebo's other country)."
  ([sp parents books cats scales-of edges source] (with-relations sp parents books cats scales-of edges source {}))
  ([sp parents books cats scales-of edges source {:keys [warning states]}]
  (let [state-group (fn [{:keys [name]}] (keyword "rel" (str/replace name "/" "-")))
        groups (cond-> (into {} (for [[i j] (map-indexed vector parents)] [(keyword "rel" j) [i]]))
                 warning (assoc :rel/warning [(count parents)])
                 (seq states) (into (for [[i st] (map-indexed vector states)]
                                      [(state-group st) [(+ (count parents) (if warning 1 0) i)]])))
        prior (:prior sp)
        ;; above the countries, a place reads the mean of its countries' inputs
        par (:parent sp)
        leaves (remove (set (vals par)) (keys par))
        below (reduce (fn [m c] (reduce #(update %1 %2 (fnil conj []) c) m (take-while some? (iterate par c))))
                      {} leaves)
        members (fn [place] (get below place [place]))
        ;; an own form (:post3-own, ...): the raw form's own part at each
        ;; country (bnm.factors), a factor model per parent, form and scale
        ;; stepped once per origin over the countries whose raw value is
        ;; known then; the reads behind the whole cross-section recorded.
        ;; Above the countries, a place reads its countries' mean of the
        ;; raw form: what they share is what the region carries
        own? (fn [form] (str/ends-with? (name form) "-own"))
        base-of (fn [form] (keyword (subs (name form) 0 (- (count (name form)) 4))))
        owns (atom {})
        scale-for (fn [j scale] (if (contains? (scales-of j) scale) scale :year))
        raw-at (fn [bs j form scale c t] (rl/raw-input form {:kind j :book (bs j) :catalogue (cats j)} (scale-for j scale) c t))
        leaf? (set leaves)
        own-at (fn [bs j form scale t]
                 (let [k [j form (scale-for j scale)]]
                   (or (get-in @owns [k :at t])
                       (let [raws (into {} (for [c leaves :let [r (raw-at bs j (base-of form) scale c t)] :when (some? (:x r))] [c r]))
                             [parts st'] (fac/observe (or (get-in @owns [k :st]) (fac/online par {:discount 0.99}))
                                                      t (update-vals raws :x))
                             latest (reduce max Long/MIN_VALUE (keep :origin (mapcat :reads (vals raws))))
                             at {:own (update-vals parts :own)
                                 :common (update-vals parts :common)
                                 :reads (update-vals raws :reads)
                                 ;; one read standing for the cross-section the factors used
                                 :summary (when (> latest Long/MIN_VALUE)
                                            [{:dir :relation :kind j :scale (scale-for j scale) :place :cross-section :origin latest}])}]
                         (swap! owns assoc k {:st st' :at {t at}})
                         at))))
        ;; an own edge at a country: its own part; above the countries (the
        ;; members already through the placebo's source): their mean common
        ;; part, what they share, never their levels
        own-input (fn [bs j scale place t srcs]
                    (let [{:keys [own common reads summary]} (own-at bs j (:form (edges j)) scale t)]
                      (if (leaf? place)
                        {:x (get own (first srcs)) :reads (into (vec (get reads (first srcs))) summary)}
                        (let [vs (keep common srcs)]
                          {:x (when (seq vs) (/ (reduce + vs) (count vs))) :reads (vec summary)}))))
        input (fn [bs j scale place t]
                (rl/edge-input (:form (edges j)) {:kind j :book (bs j) :catalogue (cats j)} (scale-for j scale) place t))]
    (if (and (empty? parents) (nil? warning) (empty? states))
      sp
    (assoc sp
           :relations (fn [scale place t]
                        (let [bs @books
                              ;; a parent without this scale (no half-decade for the kinds from
                              ;; 1980) is read at its year node
                              ms (members place)
                              ins (for [j parents]
                                    (let [rs (if (own? (:form (edges j)))
                                               [(own-input bs j scale place t (map source ms))]
                                               (map #(input bs j scale (source %) t) ms))]
                                      ;; the members' mean over those known; unknown (nil) without any
                                      {:x (let [vs (keep :x rs)] (when (seq vs) (/ (reduce + vs) (double (count vs)))))
                                       :reads (mapcat :reads rs)}))]
                          {:x (cond-> (mapv :x ins)
                                ;; the kind's early warning: its countries' mean above them
                                warning (conj (let [vs (keep #((:at warning) (source %) t) ms)]
                                                (when (seq vs) (/ (reduce + vs) (double (count vs))))))
                                ;; the kind's stock-flow states, each its countries' mean above them
                                (seq states) (into (for [{:keys [at]} states]
                                                     (let [vs (keep #(at (source %) t) ms)]
                                                       (when (seq vs) (/ (reduce + vs) (double (count vs))))))))
                           :reads (vec (mapcat :reads ins))}))
           :relation-width (into {} (for [{n :name} (:scales sp)] [n (count groups)]))
           :relation-groups (into {} (for [{n :name} (:scales sp)] [n groups]))
           :relation-nest true
           :principal :auto
           :prior (fn [scale level lay]
                    (merge (when prior (prior scale level lay))
                           (into {} (for [j parents :let [ix (get-in lay [:parts (keyword "rel" j)])] :when (seq ix)]
                                      [(first ix) [(* 0.2 (:sign (edges j) 1)) 0.1]]))
                           (when-let [ix (seq (get-in lay [:parts :rel/warning]))]
                             {(first ix) [(* 0.2 (:sign warning)) 0.1]})
                           (into {} (for [st states :let [ix (get-in lay [:parts (state-group st)])] :when (seq ix)]
                                      [(first ix) [(* 0.2 (:sign st)) 0.1]])))))))))

(defn placebo-source
  "The placebo's map from each country to the next in sorted order (the
  last to the first), other places to themselves: a parent read from
  another country carries what is common to the period, not what the
  parent did at the place."
  [countries]
  (let [cs (vec (sort countries))
        m (zipmap cs (conj (subvec cs 1) (first cs)))]
    (fn [place] (get m place place))))

(defn warnings
  "{kind {:sign :at (fn [country t])}} of each kind's early warning
  ({:window w :warnings {kind [series indicator sign]}}, bnm.ews-diag):
  the indicator of the country's own part of the series over the window
  ending at the origin's year, as known then."
  [{:keys [window] ews :warnings :as spec} db countries]
  (when-not (and window ews)
    (throw (ex-info "bnm.world-run/warnings: {:window :warnings} expected (rerun bnm.ews-diag)" {:keys (keys spec)})))
  (let [tree (fac/place-tree countries)
        cs (filter tree countries)
        sigs (into {} (pmap (fn [v] [v (ews/own-indicators (ews/series-panel db cs v) tree window)])
                            (distinct (map first (vals ews)))))]
    (into {} (for [[k [v ind sign]] ews]
               [k {:sign sign :at (fn [c t] (get-in sigs [v c (lp/ended t) ind]))}]))))

(defn states-of
  "{kind [{:name :sign :at (fn [country t])}]} of each kind's chosen
  stock-flow states ({:paths [..] :states {kind [[name sign] ...]}},
  bnm.state-diag), each read as the diagnostic read it (bnm.states/
  readers: a world series' causal z, any other its own part at the
  country, exposures included) as known at the last year ended by the
  origin. :coupled (a coupled engine's directory, bnm.engine) reads the
  stock tables it reproduces from its one table instead."
  [{:keys [paths coupled] chosen :states} countries]
  (let [tree (fac/place-tree countries)
        st (states/read-states paths {:coupled coupled})
        read (states/readers st tree (states/default-pairs st))]
    (into {} (for [[k ss] chosen]
               [k (vec (for [[n sign] ss :let [f (read n)] :when f]
                         {:name n :sign sign :at (fn [c t] (f c (lp/ended t)))}))]))))

(defn known-run
  "The bnm.onsets run whose named model the quarters' offset pools with
  (--known; r6-at, as t48, t49 and the first ledger issue read, when none
  is named). t50-world-norel reads r6-at-8ul, refit on the catalogues
  rebuilt after the gazetteer fix with lapsed sources kept (bead bnm-8ul)."
  [{:keys [known]}]
  (or known "r6-at"))

(defn design-for
  "Trial 41's quarter design for spec `sp`, and with the next-quarter scale
  the same for it: every flow left out, the offset the year's forecast
  carried down, pooled with what is known."
  [sp]
  (if (some #(= :quarter-next (:name %)) (:scales sp))
    (-> quarter-design
        (assoc-in [:without-at :quarter-next] (get-in quarter-design [:without-at :quarter-lead]))
        (assoc-in [:downscale :quarter-next] {:from :year}))
    quarter-design))

(defn build-specs
  "{kind spec} for `ks` to month `end`, the quarters' offset pooled with
  run `known`'s named model. opts (recursive step 2, each off by default):
  :pwt-stale (bnm-h8d), :lag-stale (bnm-x6o), :gauge-std (bnm-9fg), :catalogue-through (Test 7; `cats` should carry
  it too, `catalogues-through`), :leak-fixes (bnm-56c.23), :fresh-frailty
  (a set of kinds given the frailty-only quarter scale, bnm-56c.35)."
  ([ks end cats] (build-specs ks end cats "r6-at"))
  ([ks end cats known] (build-specs ks end cats known {}))
  ([ks end cats known opts]
   (into {} (pmap (fn [k]
                    (let [opts (assoc opts :fresh-frailty (contains? (set (:fresh-frailty opts)) k)
                                      :next-quarter (contains? (set (:next-quarter opts)) k))]
                      (when (and (= k lb/kind) (:fresh-frailty opts))
                        (throw (ex-info "bnm.world-run: banking crises take no fresh frailty scale" {})))
                      (when (and (= k lb/kind) (:next-quarter opts))
                        (throw (ex-info "bnm.world-run: banking crises take no next-quarter scale" {})))
                      (let [sp (if (= k lb/kind) (lb/build end known opts) (lp/build k end known cats start opts))]
                        [k (merge sp (design-for sp))])))
                  ks))))

(defn sub-annual?
  "Whether a catalogue dates its onsets within the year: no month of the
  year holds more than 45% of them (an annual catalogue puts every onset in
  its year's first month; banking's, JST's years with a few modern
  quarters, holds 90% there, conflict onsets' COW years before UCDP 47%).
  Only such a kind's quarter windows resolve fresher than its year's."
  [{:keys [onsets]}]
  (let [ms (map #(mod (long %) 12) (mapcat val onsets))]
    (and (seq ms) (<= (apply max (vals (frequencies ms))) (* 0.45 (count ms))))))

(defn fresh-kinds
  "--fresh-frailty quarter-now (bnm-56c.35): the kinds among `ks` whose
  catalogue (`cats`, after --food-outcomes) is sub-annual."
  [choice ks cats]
  (case choice
    nil #{}
    "quarter-now" (set (filter #(and (not= % lb/kind) (sub-annual? (cats %))) ks))
    (throw (ex-info (str "bnm.world-run: --fresh-frailty takes quarter-now, not " choice) {}))))

(defn finer-where-fresh
  "The specs with a :frailty :prior :finer turned back to :own at a kind
  that has no frailty-only scale (its catalogue is annual: the quarter
  windows resolve no fresher than the year's), said once per kind."
  [specs]
  (into {} (for [[k sp] specs]
             [k (if (and (= :finer (get-in sp [:frailty :prior])) (not-any? :frailty-only (:scales sp)))
                  (do (println "  " k "has no fresh frailty scale: its frailty prior is its own")
                      (update sp :frailty #(-> % (assoc :prior :own) (dissoc :source :cross))))
                  sp)])))

(defn cross-kind-prior
  "bnm-56c.26: (fn [scale level]) -> [onsets rows], the outcomes the other
  kinds' nodes at that scale and level have resolved, read from `clims`
  ({kind {[scale level] [onsets rows]}}, the runner's as of the month), for
  bnm.lattice's :clim-prior: a node with nothing of its own resolved
  issues the rate of onsets of the tracked kinds over its window and level,
  not an even 0.5."
  [clims kind]
  (fn [scale level]
    (reduce (fn [[a b] [k c]]
              (if (= k kind) [a b]
                  (let [[x y] (get c [scale level] [0 0])] [(+ a x) (+ b y)])))
            [0 0] @clims)))

(defn clim-prior-kinds
  "The kinds --clim-prior gives the cross-kind prior: every kind in `ks`
  for kinds, the kinds named for a comma list (t152); nil without it.
  A kind not run is refused."
  [choice ks]
  (when choice
    (if (= "kinds" choice)
      (set ks)
      (let [named (set (str/split choice #","))
            bad (sort (remove (set ks) named))]
        (when (seq bad)
          (throw (ex-info (str "bnm.world-run: --clim-prior names a kind not run: " (str/join "," bad)) {})))
        named))))

(defn with-clim-prior
  "`specs` with bnm.lattice's :clim-prior (cross-kind-prior over `clims`)
  at the kinds in `at`; as they were when `at` is nil."
  [specs at clims]
  (into {} (for [[k sp] specs] [k (cond-> sp (contains? at k) (assoc :clim-prior (cross-kind-prior clims k)))])))

(defn food-outcomes
  "`cats` under --food-outcomes: monthly, food price shocks by month at the
  food CPI's publication lag (bnm.economic-events/with-monthly-food,
  bnm-56c.30); nil, the base's catalogue."
  [cats db choice]
  (case choice
    nil cats
    "monthly" (ee/with-monthly-food cats db)
    (throw (ex-info (str "bnm.world-run: --food-outcomes takes monthly, not " choice) {}))))

(defn at-risk
  "`cats` under --at-risk: catalogue, each kind's rows at risk only where
  its catalogue's rule could date an onset (bnm.kinds/with-catalogue-at-risk,
  bnm-96j; `food` is --food-outcomes, `growth` --growth-outcomes); nil, the
  base's busy months alone."
  ([cats db food choice] (at-risk cats db food choice nil))
  ([cats db food choice growth]
   (case choice
     nil cats
     "catalogue" (kinds/with-catalogue-at-risk cats db food growth)
     (throw (ex-info (str "bnm.world-run: --at-risk takes catalogue, not " choice) {})))))

(defn growth-outcomes
  "`cats` under --growth-outcomes: quarterly, growth collapses by quarter
  (bnm.economic-events/quarterly-growth, bnm-56c.37), dated at the quarter's
  last month and known five months on, at the units the quarterly data
  cover only (the kind's lattice is built over its catalogue's units, so
  the other units drop out of it); annual-covered, the annual catalogue at
  those units, the base the quarterly one is compared with on the same
  units; nil, the base's catalogue. `read` gives the quarterly catalogue
  from `cats`."
  [cats choice read]
  (case choice
    nil cats
    "quarterly" (ee/with-quarterly-growth cats (read cats))
    "annual-covered" (let [us (keys (:from (read cats)))]
                       (update cats "growth_collapse"
                               (fn [c] (reduce (fn [c' k] (update c' k select-keys us)) c [:onsets :busy :from :through]))))
    (throw (ex-info (str "bnm.world-run: --growth-outcomes takes quarterly, not " choice) {}))))

(defn sovereign-outcomes
  "`cats` under --sovereign-catalogue (bnm-7yg.8.11 step 2b): gmd, the
  Global Macro Database's crisis runs throughout; boc, the BoC-BoE
  database's foreign-currency defaults; nil, the base's catalogue. `read`
  gives the named catalogue (data/derived/sovereign-<name>.csv)."
  [cats choice read]
  (case choice
    nil cats
    ("gmd" "boc") (assoc cats "sovereign_default" (read choice))
    (throw (ex-info (str "bnm.world-run: --sovereign-catalogue takes gmd or boc, not " choice) {}))))

(defn fiscal-outcomes
  "`cats` under --fiscal-outcomes: discretionary, fiscal consolidations on
  the discretionary label D2 (t163, bnm.economic-events/discretionary-fiscal:
  the cyclically adjusted balance up 1.5 points, real spending not up) at
  the current catalogue's units with an output gap; nil, the base's
  catalogue. `read` gives the D2 catalogue from `cats`."
  [cats choice read]
  (case choice
    nil cats
    "discretionary" (ee/with-discretionary-fiscal cats (read cats))
    (throw (ex-info (str "bnm.world-run: --fiscal-outcomes takes discretionary, not " choice) {}))))

(defn catalogues-through
  "Every catalogue with its uncovered tail unknown (loop audit Test 7)."
  [cats]
  (update-vals cats #(assoc % :unknown-past-through true)))

(defn once-opts
  "bnm.world-gauges/with-world-once's options: the harness's column, and no
  gate under --world-gate false (822fea8's term, every gauge in it)."
  [{:keys [world-gate]} extra]
  (cond-> {:extra extra} (= "false" world-gate) (assoc :gate nil)))

(defn with-step2
  "The specs with recursive step 2's options (`opts`, from the command
  line): :world-gauges, the world state at the year and half-decade
  (bnm.world-gauges), :world-once with it, the world gauges entered once per
  origin (fix 3, bnm.world-gauges/with-world-once), with :world-extra (noise, planted or false: the
  acceptance harness's extra world column, :seed, :strength; without
  :world-gauges the column alone, as the year's :world-gauges group);
  :set, an EDN map merged into every spec (a nil value removes its key);
  :kind-set, an EDN map {kind map} merged after it into that kind's spec;
  :real-lags, the series read at their true publication (bnm-a1e)."
  [specs {:keys [world-gauges world-once world-extra seed strength real-lags] set-edn :set kind-set-edn :kind-set :as opts} end]
  (let [state (when world-gauges
                (let [db (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv")
                                         (cond-> {:real-lags real-lags} (= :pit (:availability opts)) (merge (nm/pit-series-opts))
                                           (= :exclude (:backcast opts)) (assoc :backcast-before (nm/backcast-before (st/read-variables "data/slow/variables.tsv")))))
                      units (set (filter #(= 3 (count %)) (map first (keys db))))]
                  (wg/load-state db units end {:real-lags real-lags})))
        exposure (when world-gauges (wg/exposure-from))
        merge-map (fn [sp m] (reduce-kv (fn [sp k v] (if (nil? v) (dissoc sp k) (assoc sp k v))) sp m))
        kind-sets (some-> kind-set-edn read-string)
        ;; --kind-set: a kind's own map after --set's
        merge-set (fn [k sp] (cond-> sp
                               set-edn (merge-map (read-string set-edn))
                               (get kind-sets k) (merge-map (get kind-sets k))))]
    (into {} (for [[k sp] specs]
               [k (merge-set k
                   (if (or world-gauges world-extra)
                     (let [countries (filter #(= 3 (count %)) (keys (:parent sp)))
                           year-origins (filter #(zero? (mod (inc (- % (:start sp))) 12)) (range (:start sp) (inc end)))
                           extra (wg/extra-column {:kind (some-> world-extra keyword) :seed (or (some-> seed parse-long) 1)
                                                   :strength (some-> strength parse-double)
                                                   :share (wg/onset-share sp countries) :year-origins year-origins})]
                       (cond
                         (and world-gauges world-once) (wg/with-world-once sp state exposure (once-opts opts extra))
                         world-gauges (wg/with-world sp state exposure {:extra extra})
                         :else
                         ;; without the world state (bnm-56c.23's t51b): the
                         ;; harness's column as a group of its own
                         (let [scales (set (filter #{:year :half-decade} (map :name (:scales sp))))]
                           (assoc sp
                                  :world-gauges (fn [_scale _place t] {:x [(extra t)] :reads []})
                                  :world-width (into {} (for [s scales] [s 1]))))))
                     sp))]))))

(defn reference-forecasts
  "`r`'s forecasts with each p that has a state apart from it (under
  bnm.lattice's :state-from) replaced by the state's p, the reference's
  forecast: the information without the weighting (the step-2 diagnosis's
  Q4)."
  [r]
  (update r :forecasts
          (fn [fs] (mapv (fn [{:keys [scale place origin] :as f}]
                           (let [e (get-in r [:book [scale place] origin])]
                             (if (:issued e) (assoc f :p (:p e)) f)))
                         fs))))

(defn- write-kind [dir kind r]
  (io/make-parents (str dir "/x"))
  (with-open [w (io/writer (str dir "/forecasts.tsv"))]
    (doseq [{:keys [scale place origin p y]} (:forecasts r)]
      (.write w (str (name scale) "\t" place "\t" origin "\t" p "\t" (if (nil? y) "" y) "\n"))))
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
      (.write w (str (name scale) "\t" (name level) "\t" (quot t 12) "\t" (if (namespace g) (str (namespace g) "/" (name g)) (name g)) "\t" wt "\n"))))
  ;; under :regime-clim (step 5c): each year place's pi and the climatology's
  ;; log odds as issued at each origin
  (when-let [rows (seq (for [[[s place] byo] (sort-by key (:book r)) :when (= s :year)
                             [o e] byo :when (:rclim e)
                             :let [[pi lvl] (:rclim e)]]
                         (str place "\t" (quot o 12) "\t" (if (nil? pi) "" pi) "\t" lvl "\n")))]
    (with-open [w (io/writer (str dir "/rclim.tsv"))]
      (doseq [row rows] (.write w ^String row))))
  ;; under bnm.lattice's :frailty: each node's common shock, filtered per origin
  (when-let [fr (:frailty r)]
    (with-open [w (io/writer (str dir "/frailty.tsv"))]
      (doseq [[[scale level] hist] (sort-by key fr)
              [s {:keys [m v rho sd lsd usd rsd cross] :as e}] hist]
        ;; under :level-sds, the level's sd, state and variance as three more
        ;; columns; under :exposure-sds, the slope's sd and each column's
        ;; loading (comma-separated, empty while no slope is chosen); under
        ;; :regional-sds, the regional sd and each group's state
        (.write w (str (name scale) "\t" (name level) "\t" s "\t" m "\t" v "\t" rho "\t" sd
                       (when lsd (str "\t" lsd "\t" (:level e) "\t" (:level-v e)))
                       (when usd (str "\t" usd "\t" (str/join "," (:u e)) "\t" (str/join "," (:u-v e))))
                       ;; under :regional-sds, the regional sd and each group=state
                       (when rsd (str "\t" rsd "\t" (str/join "," (map #(str %1 "=" %2) (:r-groups e) (or (:rs e) (repeat 0.0))))
                                      ;; with their own persistence, the regional rho
                                      (when-let [q (:rrho e)] (str "\t" q))))
                       ;; under :prior :finer, the chosen kappa (0: the node's own prior)
                       (when cross (str "\t" cross))
                       ;; under :gauges (bnm-v1y), beta, its variance and the origin's gauges
                       (when-let [b (:beta e)] (str "\t" (str/join "," b) "\t" (str/join "," (:beta-v e)) "\t" (str/join "," (:g e))))
                       ;; under --regime (bnm-56c.40): whether delta is chosen (it is
                       ;; beta's last) and the origin's regime loading x
                       (when (contains? e :regime) (str "\tregime=" (:regime e) "\t" (:rx e) "\trgain=" (:rgain e)))
                       "\n"))))))

(defn world-of
  "The world for bnm.world from the final states: each kind's year-node
  forecasts by country (the issued ones, under bnm.lattice's :state-from) and, per parent, its edge's form, effect and lag."
  [specs states parents graph cats end]
  (into {} (for [[k sp] specs
                 :let [st (states k)
                       eff (if (:relations sp) (lt/relation-effects sp st :year 0) [])
                       book (lt/book st)]]
             [k {:f (into {} (for [[[s p] byo] book :when (and (= s :year) (= 3 (count p)))
                                   :let [[_ e] (first (rsubseq byo <= end))] :when e] [p (:f (:issued e e))]))
                 :q (into {} (for [[[s p] byo] book :when (and (= s :year) (= 3 (count p)))
                                   :let [[_ e] (first (rsubseq byo <= end))] :when e] [p (:q (:issued e e))]))
                 :window 24
                 :parents (into {} (for [[i j] (map-indexed vector (parents k)) :when (seq eff)]
                                     [j {:form (:form (graph [j k])) :coef (nth eff i) :lag (:known-lag (cats j) 12)}]))}])))

(def graph-t43
  "Trial 43's graph, what a run with no --graph read until 10 November 2026."
  "data/runs/sequencing/graph-t43.edn")

(defn model-choice
  "The model the options name, {:relations? :graph}: --without-relations
  true is the base of record, the world without relations (no graph is
  read); --graph path is the world with that graph's links. Neither is
  refused: a bare run used to turn on trial 43's links. The base with a
  link option (--graph, --placebo, --ews, --states) is refused too, since
  it would drop the option silently."
  [{:keys [without-relations graph placebo ews states]}]
  (let [norel (= "true" without-relations)
        links (seq (for [[k v] [["--graph" graph] ["--placebo" placebo] ["--ews" ews] ["--states" states]] :when v] k))]
    (cond (and norel links)
          (throw (ex-info (str "bnm.world-run: --without-relations true is the world without relations; it does not take "
                               (str/join ", " links))
                          {:options (vec links)}))
          norel {:relations? false :graph nil}
          graph {:relations? true :graph graph}
          :else (throw (ex-info (str "bnm.world-run: name the model: --without-relations true (the base of record, "
                                     "t48-world-norel) or --graph path (links; trial 43's is " graph-t43 ")")
                                {})))))

(defn- flag-choice
  "The true/false option `k` of `opts`: true when \"true\", false when
  \"false\" or absent, refused otherwise."
  [opts k]
  (let [v (get opts k)]
    (when (and v (not (#{"true" "false"} v)))
      (throw (ex-info (str "bnm.world-run: --" (name k) " takes true or false, not " v) {})))
    (= "true" v)))

(defn- enum-choice
  "The option `k` of `opts` looked up in `table` (string -> value), false
  when absent; a value outside it is refused, `takes` naming the ones
  allowed."
  [opts k table takes]
  (let [v (get opts k)]
    (when (and v (not (contains? table v)))
      (throw (ex-info (str "bnm.world-run: --" (name k) " takes " takes ", not " v) {})))
    (get table v false)))

(defn leading-choice
  "--leading true (bnm-56c.36): the leading gauges of bnm.lattice-political/
  leading-sets; --leading-priors true needs it."
  [{:keys [leading leading-priors] :as opts}]
  (when (and (= "true" leading-priors) (not= "true" leading))
    (throw (ex-info "bnm.world-run: --leading-priors true sets the priors of --leading true's gauges" {})))
  (flag-choice opts :leading))

(defn leading-food2-choice
  "--leading-food2 true (bnm-5rn): the second food set,
  bnm.lattice-political/food2-sets, with --leading-priors its priors.
  Needs --leading true; off by default."
  [{:keys [leading] :as opts}]
  (let [on (flag-choice opts :leading-food2)]
    (when (and on (not= "true" leading))
      (throw (ex-info "bnm.world-run: --leading-food2 true adds to --leading true's gauges" {})))
    on))

(defn lead-std-choice
  "--lead-std history (bnm-11y): the leading gauges standardized against
  their own history since 1990, not the node's few origins. Needs
  --leading true; off by default."
  [{:keys [leading lead-std]}]
  (case lead-std
    nil nil
    "history" (if (= "true" leading) :history
                  (throw (ex-info "bnm.world-run: --lead-std history standardizes --leading true's gauges" {})))
    (throw (ex-info (str "bnm.world-run: --lead-std takes history, not " lead-std) {}))))

(defn frailty-gauges-choice
  "--frailty-gauges true (bnm-v1y, recursive step 5a): the year node's
  world gauges set its frailty's mean, beta from their theory priors.
  Needs --leading true --leading-priors true; off by default."
  [{:keys [leading leading-priors] :as opts}]
  (let [on (flag-choice opts :frailty-gauges)]
    (when (and on (not (and (= "true" leading) (= "true" leading-priors))))
      (throw (ex-info "bnm.world-run: --frailty-gauges true moves --leading true's gauges, with --leading-priors true's priors" {})))
    on))

(defn with-frailty-gauges
  "Each spec whose year node reads world gauges (bnm.lattice-political/
  world-leading) with :frailty {:gauges {:year [those]}}, when `on?`. A
  spec with such gauges and no :frailty is refused."
  [specs on?]
  (if-not on?
    specs
    (into {} (for [[k sp] specs]
               [k (let [sp (if-let [ns (seq (filter lp/world-leading (get-in sp [:gauge-names :year])))]
                             (do (when-not (map? (:frailty sp))
                                   (throw (ex-info "bnm.world-run: --frailty-gauges true needs --set's :frailty" {:kind k})))
                                 (assoc-in sp [:frailty :gauges :year] (vec ns)))
                             sp)]
                    ;; bnm-56c.38: the next quarter's world gauges that carry a theory prior
                    (if-let [ns (seq (filter #(and (lp/world-leading %) (get-in sp [:named-prior :quarter-next %]))
                                             (get-in sp [:gauge-names :quarter-next])))]
                      (do (when-not (map? (:frailty sp))
                            (throw (ex-info "bnm.world-run: --frailty-gauges true needs --set's :frailty" {:kind k})))
                          (assoc-in sp [:frailty :gauges :quarter-next] (vec ns)))
                      sp))]))))

(defn banking-spans-choice
  "--banking-spans true (bnm-suj): banking crises busy from onset to end
  (data/derived/banking-spans.tsv, bnm.lattice-banking/with-spans), so the
  years inside a crisis are not rows at risk. Changes the target. Off by
  default."
  [opts]
  (flag-choice opts :banking-spans))

(defn real-lags-choice
  "--real-lags true (bnm-a1e): every slow series read at its true
  publication date (bnm.named/real-lags), the IMF commodity prices two
  months after their month, not series.tsv's one. Off by default."
  [opts]
  (flag-choice opts :real-lags))

(defn long-baseline-choice
  "--long-baseline N (docs/TESTBED.md \"The baseline absorbs the boom\"):
  banking's level stretches against N years (at least 10) in place of ten,
  so a slow boom is not taken into its own baseline. N at least 11; off
  by default."
  [{:keys [long-baseline]}]
  (when long-baseline
    (let [n (parse-long long-baseline)]
      (when-not (and n (> n 10))
        (throw (ex-info (str "bnm.world-run: --long-baseline takes a number of years above 10, not " long-baseline) {})))
      n)))

(defn banking-coverage-choice
  "--banking-coverage true (bnm-7bh step 1, docs/CALIBRATION.md \"Banking
  coverage from declared signals\"): nine signals declared through
  bnm.signals at banking's year node (bnm.lattice-banking/coverage-decls).
  Off by default; not with --banking-gauges (parked), one extra group at a
  time."
  [opts]
  (let [on (flag-choice opts :banking-coverage)]
    (when (and on (get #{"true" "flat"} (:banking-gauges opts)))
      (throw (ex-info "bnm.world-run: --banking-coverage and --banking-gauges add one group each; run one" {})))
    on))

(defn banking-gauges-choice
  "--banking-gauges true|flat (bnm-cpv, docs/LEADING.md \"Banking gauges\"):
  the world's leading gauges at banking's year node, at theory's priors
  (true) or the node's default ones (flat); nil, off, by default."
  [{:keys [banking-gauges]}]
  (case banking-gauges
    (nil "false") nil
    "true" :theory
    "flat" :flat
    (throw (ex-info (str "bnm.world-run: --banking-gauges takes true, flat or false, not " banking-gauges) {}))))

(defn lead-delay-choice
  "--lead-delay n (bnm-pjg.6): the leading gauges read n months late
  (bnm.lattice-political/delayed-lead), the leakage test of the adopted
  --leading. Needs --leading true; off by default."
  [{:keys [leading lead-delay]}]
  (when lead-delay
    (let [n (parse-long lead-delay)]
      (when-not (and n (not (neg? n)))
        (throw (ex-info (str "bnm.world-run: --lead-delay takes a count of months, not " lead-delay) {})))
      (when-not (= "true" leading)
        (throw (ex-info "bnm.world-run: --lead-delay delays --leading true's gauges" {})))
      n)))

(defn dated-credit-choice
  "--dated-credit true (bnm-9vm option A): the banking node's credit,
  mortgage and household credit inputs, and the displacement built from
  them, from the BIS's series from the December 2003 origin, each read once
  published (bnm.lattice-banking/dated-credit-inputs). Off by default."
  [opts]
  (flag-choice opts :dated-credit))

(defn theory-offset-choice
  "--theory-offset true (bnm-ris): banking's year node reads a theory
  forecast as its offset (bnm.lattice-banking/theory-inputs, bnm.theory).
  Off by default."
  [opts]
  (flag-choice opts :theory-offset))

(defn theory-contagion-choice
  "--theory-contagion true (bnm-ris), with --theory-offset: the theory also
  reads each country's exposure to bank-equity stress abroad (bnm.contagion:
  BIS cross-border claims x the fall in each counterparty's bank equity,
  over GDP). Off by default."
  [opts]
  (let [on (flag-choice opts :theory-contagion)]
    (when (and on (not (theory-offset-choice opts)))
      (throw (ex-info "bnm.world-run: --theory-contagion needs --theory-offset true" {})))
    on))

(defn recalibrate-intercept-choice
  "--recalibrate-intercept k1,k2 (bnm-7yg.4, t157-recal): the named kinds'
  year country nodes recalibrated by one intercept per December origin
  from 2003 (bnm.recalibrate-intercept) before they are written; nil
  without the option."
  [{v :recalibrate-intercept}]
  (when v (set (str/split v #","))))

(defn theory-outside-panel-choice
  "--theory-outside-panel true (bnm-ris, t156), with --theory-offset: the
  year node at a Macrohistory panel country reads no offset; elsewhere as
  before (bnm.lattice-banking/year-offset). Off by default."
  [opts]
  (let [on (flag-choice opts :theory-outside-panel)]
    (when (and on (not (theory-offset-choice opts)))
      (throw (ex-info "bnm.world-run: --theory-outside-panel needs --theory-offset true" {})))
    on))

(defn theory-world-choice
  "--theory-world (bnm-5lr), with --theory-offset: funding, the theory also
  reads the panel's bank funding (bnm.lattice-banking/theory-world-inputs,
  t100); true, that and the world signals outside the panel
  (theory-world-signals: reserves). Off by default."
  [{v :theory-world}]
  (case v
    nil false
    "funding" :funding
    "true" :all
    (throw (ex-info (str "--theory-world: funding or true, not " v) {:value v}))))

(defn splice-credit-choice
  "--splice-credit bank (bnm-ris): under --dated-credit, JST's bank loans
  spliced with the BIS's bank credit (JST's concept) in place of its credit
  from all lenders. Off by default; needs --dated-credit true."
  [opts]
  (when-let [v (:splice-credit opts)]
    (when-not (= "bank" v)
      (throw (ex-info (str "bnm.world-run: --splice-credit takes bank, not " v) {})))
    (when-not (dated-credit-choice opts)
      (throw (ex-info "bnm.world-run: --splice-credit bank needs --dated-credit true" {})))
    :bank))

(defn recession-hold-choice
  "--recession-hold (bnm-5lr): true, with --theory-offset the theory reads
  credit from before a recession year (bnm.lattice-banking/held-origin,
  t103); rows, that and the year row's ratio columns held so for every
  group (bnm.lattice-banking/recession-held-columns); debt, the IMF debt
  group's ratios alone, the theory's row as read. Off by default."
  [{v :recession-hold}]
  (case v
    nil false
    "true" true
    "rows" :rows
    "debt" :debt
    (throw (ex-info (str "--recession-hold: true, rows or debt, not " v) {:value v}))))

(defn bloc-theory-choice
  "--bloc-theory kind=k,... (bnm-58f): each named kind's year node adds k x
  the bloc exposure (bnm.blocs) to its offset; nil without the flag."
  [{v :bloc-theory}]
  (when v
    (into {} (for [pair (str/split v #",")
                   :let [[kd k] (str/split pair #"=")
                         k (some-> k parse-double)]]
               (do (when-not k
                     (throw (ex-info (str "--bloc-theory takes kind=k pairs, not " pair) {:value v})))
                   (when-not (contains? kinds/tiers kd)
                     (throw (ex-info (str "--bloc-theory: no kind " kd) {:value v})))
                   [kd k])))))

(defn kind-theory-choice
  "--kind-theory kind,... (bnm-1dw): each kind's year node reads its
  declared theory (bnm.kind-theory) as its offset; nil without the flag.
  Banking has its own (--theory-offset)."
  [{v :kind-theory :as opts}]
  (when v
    (let [ks (for [w (str/split v #",")]
               (let [[k mode] (str/split w #":")]
                 (when (and mode (= lb/kind (kt/kind-of k)))
                   (throw (ex-info "bnm.world-run: --kind-theory: banking's variant replaces the offset; no :add" {:kind w})))
                 (when (and mode (not= "add" mode))
                   (throw (ex-info (str "bnm.world-run: --kind-theory: " w ": the only mode is :add") {:kind w})))
                 k))]
      (doseq [k ks]
        ;; banking's variants extend --theory-offset's theory (t120), replacing its offset
        (when (= (kt/kind-of k) lb/kind)
          (when (or (= k lb/kind) (not (theory-offset-choice opts)))
            (throw (ex-info "bnm.world-run: --kind-theory: banking crises take --theory-offset, and a variant extends it" {}))))
        (when-not (kt/decls k)
          (throw (ex-info (str "bnm.world-run: --kind-theory: no theory declared for " k) {:kind k}))))
      (vec ks))))

(defn impute-choice
  "--impute true|kind,... (bnm-s6m): the theory layers (--kind-theory,
  --global-theory) fill missing inputs (bnm.impute) and read the share
  missing: true for every layer's kinds, or the set of kinds named (t116:
  inflation crises only); false without the flag."
  [{v :impute :as opts}]
  (let [served (set (concat (some-> (:kind-theory opts) (str/split #",") (->> (map #(kt/kind-of (first (str/split % #":"))))))
                            (some-> (:global-theory opts) (str/split #","))))]
    (cond
      (nil? v) false
      (empty? served) (throw (ex-info "bnm.world-run: --impute fills a theory layer's inputs: give --kind-theory or --global-theory" {}))
      (= "true" v) true
      :else (let [ks (set (str/split v #","))]
              (doseq [k ks :when (not (served k))]
                (throw (ex-info (str "bnm.world-run: --impute: no theory layer serves " k) {:kind k})))
              ks))))

(defn shapes-choice
  "--shapes true|kind,... (bnm-asp): the kind theories read each input as
  bnm.kind-theory/shape's columns: true for all, or the set of kinds named;
  false without the flag."
  [{v :shapes :as opts}]
  (let [served (set (some-> (:kind-theory opts) (str/split #",") (->> (map #(kt/kind-of (first (str/split % #":")))))))]
    (cond
      (nil? v) false
      (empty? served) (throw (ex-info "bnm.world-run: --shapes shapes a kind theory's inputs: give --kind-theory" {}))
      (= "true" v) true
      :else (let [ks (set (str/split v #","))]
              (doseq [k ks :when (not (served k))]
                (throw (ex-info (str "bnm.world-run: --shapes: no kind theory for " k) {:kind k})))
              ks))))

(defn raw-prior-choice
  "--raw-prior kind,... (t121): those kind theories fit with every slope's
  prior on its input's own scale (bnm.theory/fits :raw); false without
  the flag."
  [{v :raw-prior :as opts}]
  (let [served (set (some-> (:kind-theory opts) (str/split #",") (->> (map #(kt/kind-of (first (str/split % #":")))))))]
    (cond
      (nil? v) false
      (empty? served) (throw (ex-info "bnm.world-run: --raw-prior sets a kind theory's priors: give --kind-theory" {}))
      :else (let [ks (set (str/split v #","))]
              (doseq [k ks :when (not (served k))]
                (throw (ex-info (str "bnm.world-run: --raw-prior: no kind theory for " k) {:kind k})))
              ks))))

(defn theory-db-opts
  "bnm.named/load-series' options for the theory table at `path`: the slow
  table with its real lags; every table with `wdi-editions` when given
  (PIT 2, bnm-7yg.8.3.2: WDI annual series and those built from them) and
  with :pit-sources when set (PIT 3, bnm-7yg.8.3.3); :ragged under
  --availability pit (bnm-7yg.8.3.6)."
  [path vars {:keys [real-lags wdi-editions pit-sources ragged quotes backcast-before]}]
  (cond-> {:vars vars}
    (= path "data/slow/series.tsv") (assoc :real-lags real-lags)
    wdi-editions (assoc :wdi-editions wdi-editions)
    pit-sources (assoc :pit-sources true)
    ragged (assoc :ragged ragged)
    quotes (assoc :quotes quotes)
    backcast-before (assoc :backcast-before backcast-before)))

(defn- theory-db
  "The theory layers' table: every path in bnm.kind-theory/series-paths,
  read for `vars` (`theory-db-opts`)."
  [vars dating]
  (let [vs (st/read-variables "data/slow/variables.tsv")]
    (apply merge (for [p (kt/paths-for vars)]
                   (nm/load-series p vs (theory-db-opts p vars dating))))))

(defn global-shapes-choice
  "--global-shapes kind,... (t117): the global layer's inputs shaped
  (bnm.kind-theory/shape) for the kinds named; #{} without the flag."
  [{v :global-shapes g :global-theory}]
  (if-not v
    #{}
    (let [ks (set (str/split v #",")) served (set (some-> g (str/split #",")))]
      (doseq [k ks :when (not (served k))]
        (throw (ex-info (str "bnm.world-run: --global-shapes: the global layer does not serve " k) {:kind k})))
      ks)))

(defn global-raw-prior-choice
  "--global-raw-prior kind,... (t123): the global layer's slopes for the
  kinds named fit on priors on each input's own scale (bnm.theory/fits
  :raw); #{} without the flag."
  [{v :global-raw-prior g :global-theory}]
  (if-not v
    #{}
    (let [ks (set (str/split v #",")) served (set (some-> g (str/split #",")))]
      (doseq [k ks :when (not (served k))]
        (throw (ex-info (str "bnm.world-run: --global-raw-prior: the global layer does not serve " k) {:kind k})))
      ks)))

(defn global-driver-precision-choice
  "--global-driver-precision p (t124): the global layer's six world
  drivers fit at p times the default prior precision, the channels at the
  default; nil without the flag."
  [{v :global-driver-precision g :global-theory}]
  (when v
    (when-not g (throw (ex-info "bnm.world-run: --global-driver-precision needs --global-theory" {})))
    (let [p (Double/parseDouble v)]
      (when-not (pos? p) (throw (ex-info "bnm.world-run: --global-driver-precision must be positive" {:p p})))
      p)))

(defn global-theory-choice
  "--global-theory kind,... (bnm-1ft): the global layer (bnm.kind-theory/
  global) on top of each named kind's year offset; nil without the flag."
  [{v :global-theory}]
  (when v
    (let [ks (str/split v #",")]
      (doseq [k ks :when (not (kt/global-kinds k))]
        (throw (ex-info (str "bnm.world-run: --global-theory: the economic kinds only, not " k) {:kind k})))
      ks)))

(defn kind-theory-add
  "The kinds --kind-theory names as kind:add, their theory on top of the
  year offset (t112)."
  [{v :kind-theory}]
  (set (for [w (some-> v (str/split #",")) :let [[k mode] (str/split w #":")] :when (= "add" mode)] (kt/kind-of k))))

(defn with-bloc-theory
  "The named kinds' specs with :offset-add at the year scale (k is a
  year's: docs/ALIGNMENT-DATA.md, \"Bloc exposure offset\"), summed with
  an :offset-add already there."
  [specs choice data]
  (reduce-kv (fn [acc kd k]
               (if (contains? acc kd)
                 (let [f (blocs/offset-add data k)
                       prev (get-in acc [kd :offset-add])]
                   (assoc-in acc [kd :offset-add]
                             (fn [scale place t]
                               (let [o (when prev (prev scale place t))
                                     a (when (= :year scale) (f scale place t))]
                                 (if (and o a) (+ o a) (or a o))))))
                 acc))
             specs (or choice {})))

(defn credit-denominator-choice
  "--credit-denominator smooth (bnm-5lr): under --dated-credit, the BIS's
  credit over GDP with a fall in nominal GDP taken out
  (bnm.lattice-banking/gdp-fall-adjusted). Off by default."
  [opts]
  (when-let [v (:credit-denominator opts)]
    (when-not (= "smooth" v)
      (throw (ex-info (str "bnm.world-run: --credit-denominator takes smooth, not " v) {})))
    (when-not (dated-credit-choice opts)
      (throw (ex-info "bnm.world-run: --credit-denominator smooth needs --dated-credit true" {})))
    :smooth))

(defn regime-choice
  "--regime true (bnm-56c.40, recursive step 5b): the world families'
  calm/stress chains set the year node's level through the frailty. Off by
  default."
  [opts]
  (flag-choice opts :regime))

(def regime-sets
  "Each kind the regime layer reaches: its world family's chain and gauges
  (positions in bnm.named/leading's), and delta's theory prior [mean
  variance] (docs/RECURSIVE.md step 5b: 1.0 where financial stress is the
  kind's own domain, 0.5 where it reaches the kind by transmission, sd
  0.5). The other kinds read no world family."
  {"market_crash" {:chain rf/financial :gauges [:baa12 :us-curve :vix12] :prior [1.0 0.25]}
   "banking_crisis" {:chain rf/financial :gauges [:baa12 :us-curve :vix12] :prior [1.0 0.25]}
   "growth_collapse" {:chain rf/financial :gauges [:baa12 :us-curve :vix12] :prior [0.5 0.25]}
   "food_price_shock" {:chain rf/food :gauges [:world-food12] :prior [0.5 0.25]}})

(defn regime-drivers
  "(fn [t]) -> the family's gauges read at t (bnm.named/leading, at their
  availability dates), each standardized against its own history at the
  quarter ends from `from` before t (bnm.lattice-political/
  history-standardizer, as --lead-std history), nil where unread or with
  under 20 quarter ends of history. World gauges: the same at every place."
  [lead-f names from end]
  (let [ix (mapv #(.indexOf ^java.util.List nm/leading-names %) names)
        h (lp/history-standardizer lead-f ["USA"] ix from end nil)]
    (fn [t] (let [l (lead-f "USA" t)] (h t (mapv #(nth l %) ix))))))

(defn with-regime
  "Each spec of `regime-sets` with :regime at its year node (the chain's
  reader over its year origins, the window its year scale's), when `on?`;
  `lead-f` is bnm.named/leading's reader. A spec without :frailty is
  refused."
  [specs on? lead-f]
  (if-not on?
    specs
    (into {} (for [[k sp] specs]
               [k (if-let [{:keys [chain gauges prior]} (regime-sets k)]
                    (let [{:keys [per offset horizon]} (first (filter #(= :year (:name %)) (:scales sp)))
                          start (:start sp) end (:end sp)
                          origins (filter #(zero? (mod (inc (- % start)) per)) (range start (inc end)))]
                      (when-not (map? (:frailty sp))
                        (throw (ex-info "bnm.world-run: --regime true needs --set's :frailty" {:kind k})))
                      (assoc sp :regime {:year {:at (rf/reader chain origins (regime-drivers lead-f gauges start end)
                                                               (/ (+ (double (or offset 0)) horizon) 12.0))
                                                :prior prior}}))
                    sp)]))))

(defn regime-clim-choice
  "--regime-clim true (bnm-56c.40, recursive step 5c): the year node's
  climatology by regime, each regime's resolved rate weighted by the chain's
  pi at issue. Off by default; not with --regime true (the same signal
  twice). --regime-clim uncentred: the same with the frailty's gauge mean
  reading the gauges as read, not net of their regime mean (added after the
  planted test, before any world run: docs/CALIBRATION.md 'Regime
  climatology'); :uncentred."
  [{:keys [regime regime-clim] :as opts}]
  (let [on (enum-choice opts :regime-clim {"true" true "uncentred" :uncentred "false" false} "true, uncentred or false")]
    (when (and on (= "true" regime))
      (throw (ex-info "bnm.world-run: --regime-clim and --regime true read the same regime twice" {})))
    on))

(defn with-regime-clim
  "Each spec of `regime-sets` with :regime-clim at its year node, when `on?`:
  the family chain's pi at the year origins, nil before its first gauge
  read (bnm.regime-filter/pi-reader), and, where the year node's frailty
  reads world gauges (--frailty-gauges), each one's regime mean at pi
  (its theory sign in the family; 0 for a gauge outside it), which the
  gauge mean reads net of. `lead-f` is bnm.named/leading's reader."
  [specs on? lead-f]
  (if-not on?
    specs
    (into {} (for [[k sp] specs]
               [k (if-let [{:keys [chain gauges]} (regime-sets k)]
                    (let [{:keys [per]} (first (filter #(= :year (:name %)) (:scales sp)))
                          start (:start sp) end (:end sp)
                          origins (filter #(zero? (mod (inc (- % start)) per)) (range start (inc end)))
                          at (rf/pi-reader chain origins (regime-drivers lead-f gauges start end))
                          sign (zipmap gauges (:signs chain))
                          fg (when-not (= :uncentred on?) (seq (get-in sp [:frailty :gauges :year])))]
                      (assoc sp :regime-clim
                             {:year (cond-> {:at at}
                                      fg (assoc :gauge-mean (fn [t] (when-let [p (at t)]
                                                                      (mapv #(if-let [s (sign %)] (rf/emission-mean chain s p) 0.0) fg)))))}))
                    sp)]))))

(defn wide-credit-choice
  "--wide-credit true (with --dated-credit true): the banking node's credit,
  household credit and house-price inputs for the countries outside the
  Macrohistory panel too, from the BIS by the same transforms and lag
  (bnm.lattice-banking/wide-credit-values); bank, the credit input from
  the BIS's bank credit (JST's concept) in place of all lenders'. Off by
  default."
  [{:keys [wide-credit] :as opts}]
  (let [on (enum-choice opts :wide-credit {"true" true "bank" :bank "false" false} "true, bank or false")]
    (when (and on (not (dated-credit-choice opts)))
      (throw (ex-info (str "bnm.world-run: --wide-credit " wide-credit " needs --dated-credit true") {})))
    on))

(def pit-flags
  "The point-in-time options --availability pit implies (PIT 2-5)."
  [:wdi-editions :pit-sources :pit-calendar :pit-releases])

(defn options
  "The options of bnm.world-run `args`: {:out \"x\" ...}, values as given.
  --availability pit (bnm-7yg.8.3.6, docs/AVAILABILITY.md) sets every
  `pit-flags` option true; legacy (the default) leaves them as given."
  [args]
  (let [o (cli/opts args)
        a (:availability o)]
    (when (and a (not (#{"legacy" "pit"} a)))
      (throw (ex-info (str "bnm.world-run: --availability takes legacy or pit, not " a) {})))
    (if (= "pit" a)
      (do (doseq [k pit-flags :when (= "false" (get o k))]
            (throw (ex-info (str "bnm.world-run: --" (name k) " false contradicts --availability pit") {})))
          (merge o (zipmap pit-flags (repeat "true"))))
      o)))

(defn availability-choice
  "--availability: :pit, the availability layer's fixes, or :legacy."
  [opts]
  (if (= "pit" (:availability opts)) :pit :legacy))

(defn backcast-choice
  "--backcast allow|exclude (bnm-7yg.8.3.6): under --availability pit, a
  source held only as one later file (resources/bnm/first-public.tsv) read
  before it was public (:allow, the default) or masked (:exclude); refused
  without --availability pit."
  [opts]
  (let [v (:backcast opts)]
    (when (and v (not (#{"allow" "exclude"} v)))
      (throw (ex-info (str "bnm.world-run: --backcast takes allow or exclude, not " v) {})))
    (when (and (= "exclude" v) (not= :pit (availability-choice opts)))
      (throw (ex-info "bnm.world-run: --backcast exclude needs --availability pit" {})))
    (if (= "exclude" v) :exclude :allow)))

(defn series-opts
  "load-series' options for a reader of data/slow/series.tsv given its own
  `base`: as given under :legacy; under --availability pit every
  point-in-time rule on top (bnm.named/pit-series-opts), so no reader of
  the run is left on series.tsv's flat lags (bnm-7yg.8.3.6)."
  [opts base]
  (cond-> base
    (= :pit (availability-choice opts)) (merge (nm/pit-series-opts))
    (= :exclude (backcast-choice opts)) (assoc :backcast-before (nm/backcast-before (st/read-variables "data/slow/variables.tsv")))))

(def release-calendars
  "t150: the catalogues published once a year, {kind {:month r}}, a year's
  onsets known at month r (0 January) of the next: UCDP/PRIO's Armed
  Conflict Dataset, out by September in every release found (2005, 2008,
  2020; docs/CALIBRATION.md), read at October."
  {"conflict_onset" {:month 9} "war_onset" {:month 9}})

(defn release-calendar-choice
  "--release-calendar kind,... (t150): the kinds among `ks` whose onsets
  are known at their catalogue's release (`release-calendars`), not at
  their :known-lag; nil when off."
  [{v :release-calendar} ks]
  (when v
    (let [named (str/split v #",")]
      (doseq [k named :when (not (release-calendars k))]
        (throw (ex-info (str "bnm.world-run: --release-calendar: no calendar declared for " k) {:kind k})))
      (when-let [bad (seq (remove (set ks) named))]
        (throw (ex-info (str "bnm.world-run: --release-calendar names a kind not run: " (str/join "," bad)) {})))
      named)))

(defn with-release-calendar
  "`cats` with `release-calendars`' :release at `ks` (the inputs that read
  known onsets through bnm.lattice-banking/known-month: the own history,
  the others' counts and the world's share); as they were when `ks` is nil.
  The targets stay known at the window's end plus :known-lag."
  [cats ks]
  (reduce (fn [acc k] (assoc-in acc [k :release] (release-calendars k))) cats ks))

(defn pit-calendar-choice
  "--pit-calendar true (PIT 4, bnm-7yg.8.3.4): banking onsets known 18
  months on (the catalogue's convention, not 12), and the release calendar
  carried to the labels, the aftermath kernels and the benchmarks (each
  catalogue's :pit-calendar). Off by default."
  [opts]
  (flag-choice opts :pit-calendar))

(defn with-pit-calendar
  "`cats` under --pit-calendar."
  [cats]
  (cond-> (update-vals cats #(assoc % :pit-calendar true))
    (cats lb/kind) (assoc-in [lb/kind :known-lag] 18)))

(def edition-kinds
  "Catalogues dated from WDI's annual data (bnm.economic-events): a year's
  onset is known no earlier than the first WDI edition holding the year."
  ["growth_collapse" "inflation_crisis" "currency_crisis"])

(defn with-edition-floors
  "`cats` under --availability pit (bnm-7yg.8.3.6): `edition-kinds` with
  bnm.named/read-wdi-editions as their :known-floor
  (bnm.lattice-banking/known-month)."
  [cats]
  (let [eds (nm/read-wdi-editions)]
    (reduce (fn [cs k] (if (cs k) (assoc-in cs [k :known-floor] eds) cs)) cats edition-kinds)))

(defn with-banking-editions
  "`cats` under --availability pit (bnm-7yg.8.3.6): banking's known onsets
  as its catalogue's editions listed them (bnm.lattice-banking/with-editions);
  `allow-backcast` under --backcast allow."
  [cats allow-backcast]
  (if (cats lb/kind)
    (update cats lb/kind lb/with-editions (lb/banking-editions (mh/read-jst "data/raw/slow/jst/jst.csv")) allow-backcast)
    cats))

(defn run-catalogues
  "The catalogues a run with `opts` fits and scores on: --food-outcomes,
  --at-risk and --catalogue-through applied to bnm.kinds/catalogues. The
  forward ledger scores an issue on its own command's."
  [opts]
  (let [cat-db (when (or (:food-outcomes opts) (:at-risk opts) (:growth-outcomes opts))
                 (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (series-opts opts {:real-lags (real-lags-choice opts)})))]
    (cond-> (-> (food-outcomes (kinds/catalogues) cat-db (:food-outcomes opts))
                ;; bnm-56c.38: the merge of growth-q left this out of run-catalogues
                (growth-outcomes (:growth-outcomes opts) #(ee/quarterly-growth % cat-db))
                (sovereign-outcomes (:sovereign-catalogue opts)
                                    #(get (ee/read-catalogues (str "data/derived/sovereign-" % ".csv")
                                                              (str "data/derived/sovereign-" % "-coverage.csv"))
                                          "sovereign_default"))
                (fiscal-outcomes (:fiscal-outcomes opts)
                                 #(ee/discretionary-fiscal % (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (series-opts opts {}))))
                (at-risk cat-db (:food-outcomes opts) (:at-risk opts) (:growth-outcomes opts)))
      (= "true" (:catalogue-through opts)) catalogues-through
      (banking-spans-choice opts) (update lb/kind lb/with-spans (lb/read-spans lb/spans-path))
      (:release-calendar opts)
      (#(with-release-calendar % (release-calendar-choice opts (keys %))))
      (pit-calendar-choice opts) with-pit-calendar
      (= :pit (availability-choice opts)) with-edition-floors
      ;; after --pit-calendar, whose 18 months the editions' lag takes
      (= :pit (availability-choice opts)) (with-banking-editions (= :allow (backcast-choice opts))))))

(defn fresh-inputs-choice
  "--fresh-inputs true: the political and economic kinds' year row reads
  log GDP per head, growth3 and population growth carried past
  Maddison's release by WDI's growth per head and population growth, each
  WDI year at its first edition in the WDI Database Archives
  (bnm.political-gauges/splice, docs/CALIBRATION.md \"Fresh inputs\").
  Off by default."
  [opts]
  (flag-choice opts :fresh-inputs))

(defn wdi-editions-choice
  "--wdi-editions true: every WDI annual series read no earlier than the
  first WDI Database Archives edition holding its year (bnm.named/
  load-series :wdi-editions): series.tsv's nine months ran a year ahead
  of publication at the Dec 2003-04 origins. Off by default."
  [opts]
  (flag-choice opts :wdi-editions))

(defn pit-sources-choice
  "--pit-sources true (PIT 3, bnm-7yg.8.3.3): the BIS's quarterly series
  read 6 months after the quarter, the Extended PWT no later than the PWT
  it is built from, the OECD's house valuation two quarters back. Off by
  default."
  [opts]
  (flag-choice opts :pit-sources))

(defn pit-releases-choice
  "--pit-releases true (PIT 5, bnm-7yg.8.3.5): a source with a release
  table (Maddison, NMC, PWT) read as nothing before its first release, not
  at the fixed offset. Off by default; it acts only with --leak-fixes."
  [opts]
  (flag-choice opts :pit-releases))

(defn- theory-dating
  "The theory tables' dating options from the run's `opts`."
  [opts]
  {:real-lags (real-lags-choice opts)
   :wdi-editions (when (wdi-editions-choice opts) (nm/read-wdi-editions))
   :pit-sources (pit-sources-choice opts)
   :ragged (when (= :pit (availability-choice opts)) (nm/read-ragged))
   :quotes (when (= :pit (availability-choice opts)) nm/quote-series)
   :backcast-before (when (= :exclude (backcast-choice opts)) (nm/backcast-before (st/read-variables "data/slow/variables.tsv")))})

(defn next-quarter-choice
  "--next-quarter true (bnm-56c.38, recursive step 4b): the issuing
  next-quarter scale, bnm.lattice-political/quarter-next, at every kind
  whose catalogue for it is sub-annual (`nq-kinds`). It replaces the
  frailty-only quarter-now, so --fresh-frailty is refused beside it. Off
  by default."
  [{:keys [fresh-frailty] :as opts}]
  (let [on (flag-choice opts :next-quarter)]
    (when (and on fresh-frailty)
      (throw (ex-info "bnm.world-run: --next-quarter true replaces --fresh-frailty's quarter-now" {})))
    on))

(defn horizon-priors-choice
  "--horizon-priors true (bnm-56c.38): the leading gauges' priors at the
  next quarter its own (bnm.lattice-political/horizon-priors, docs/LEADING.md
  \"Priors at the next quarter\", in-sample for the choice). Needs
  --next-quarter true and --leading-priors true; off by default."
  [{:keys [next-quarter leading-priors] :as opts}]
  (let [on (flag-choice opts :horizon-priors)]
    (when (and on (not (and (= "true" next-quarter) (= "true" leading-priors))))
      (throw (ex-info "bnm.world-run: --horizon-priors true sets the next quarter's priors: it needs --next-quarter true and --leading-priors true" {})))
    on))

(defn nq-catalogues
  "The next-quarter scale's catalogues (recursive step 4b): the run's
  `cats`, food price shocks by month (`food`, a fn of the catalogues, unless
  the run's already are, --food-outcomes monthly) and growth collapses by
  quarter (`growth`, unless --growth-outcomes quarterly), each with its
  at-risk rule under --at-risk catalogue (`db` for inflation's)."
  [cats {:keys [food growth at-risk db] fo :food-outcomes go :growth-outcomes}]
  (let [cs (cond-> cats
             (and (not= "monthly" fo) (cats "food_price_shock")) (assoc "food_price_shock" (food cats))
             (and (not= "quarterly" go) (cats "growth_collapse")) (assoc "growth_collapse" (growth cats)))]
    (bnm.world-run/at-risk cs db "monthly" at-risk "quarterly")))

(defn nq-kinds
  "The kinds among `ks` given the next-quarter scale: those whose catalogue
  for it (`nq`) dates onsets within the year (`sub-annual?`), never banking
  (its lattice is built apart)."
  [nq ks]
  (set (filter #(and (not= % lb/kind) (some-> (nq %) sub-annual?)) ks)))

(defn withdrawn-check
  "Refuses the withdrawn options: --aftermath and --aftermath-net (t130,
  t132) fit onset kernels beside the year node, from onsets before their
  catalogue's publication lag, the fit's intercept dropped and, where the
  node had no year offset, without its base (docs/CALIBRATION.md t132,
  t133). --aftermath-gauges replaces them."
  [opts]
  (doseq [flag [:aftermath :aftermath-net] :when (get opts flag)]
    (throw (ex-info (str "bnm.world-run: --" (name flag) " is withdrawn: its kernels read onsets before their publication lag (docs/CALIBRATION.md t133); use --aftermath-gauges") {}))))

(defn catalogue-onsets
  "{kind {unit [month ...]}} of the run's catalogues `cats`."
  [cats]
  (into {} (for [[k c] cats] [k (into {} (for [[u ms] (:onsets c)] [u (vec ms)]))])))

(defn aftermath-gauges-choice
  "--aftermath-gauges all or kinds (docs/CALIBRATION.md t133): the kinds
  among those run (`ks`) whose year node reads bnm.aftermath's kernels of
  known onsets as a gauge group of its own (af/with-gauges). nil when off;
  a kind not run is refused."
  [{:keys [aftermath-gauges]} ks]
  (when aftermath-gauges
    (let [named (if (= "all" aftermath-gauges) (vec ks) (str/split aftermath-gauges #","))
          bad (remove (set ks) named)]
      (when (seq bad)
        (throw (ex-info (str "bnm.world-run: --aftermath-gauges names a kind not run: " (str/join "," bad)) {})))
      named)))

(defn global-gauges-choice
  "--global-gauges kind,... (docs/CALIBRATION.md t134): the kinds among
  those run (`ks`) whose year node reads the global layer's inputs
  (bnm.kind-theory/global) as a gauge group of its own; nil when off. The
  economic kinds only, and not a kind --global-theory also serves."
  [{v :global-gauges g :global-theory} ks]
  (when v
    (let [named (str/split v #",")
          theory (set (some-> g (str/split #",")))]
      (doseq [k named :when (not (kt/global-kinds k))]
        (throw (ex-info (str "bnm.world-run: --global-gauges: the economic kinds only, not " k) {:kind k})))
      (when-let [bad (seq (remove (set ks) named))]
        (throw (ex-info (str "bnm.world-run: --global-gauges names a kind not run: " (str/join "," bad)) {})))
      (doseq [k named :when (theory k)]
        (throw (ex-info (str "bnm.world-run: --global-gauges and --global-theory both read the global inputs at " k) {:kind k})))
      named)))

(defn with-global-gauges
  "`specs` with `row`'s `width` columns (the global layer's inputs) as
  the year gauge group :global of `ks` (`global-gauges-choice`), named
  after bnm.kind-theory/global's declarations when `width` is theirs; the
  specs as they were when `ks` is nil."
  [specs ks row width gauge-std]
  (if-not ks
    specs
    (let [names (if (= width (count kt/global)) (mapv :name kt/global) (mapv #(keyword (str "global" %)) (range width)))]
      (reduce (fn [acc k] (update acc k yg/with-group row width :global names gauge-std)) specs ks))))

(defn direction-gauges-choice
  "--direction-gauges kind,... (docs/CALIBRATION.md t135): the kinds among
  those run (`ks`) whose year node reads the world's stress by its
  direction (bnm.named/direction) as a gauge group of its own; nil when
  off. Only kinds whose year node reads BAA and the VIX (--leading)."
  [{v :direction-gauges} ks]
  (when v
    (let [named (str/split v #",")]
      (doseq [k named :when (not (every? (set (get-in lp/leading-sets [k :year])) [:baa12 :vix12]))]
        (throw (ex-info (str "bnm.world-run: --direction-gauges: only kinds whose year node reads BAA and the VIX, not " k) {:kind k})))
      (when-let [bad (seq (remove (set ks) named))]
        (throw (ex-info (str "bnm.world-run: --direction-gauges names a kind not run: " (str/join "," bad)) {})))
      named)))

(defn direction-at-choice
  "--direction-at scale,... (t136): the nodes that read --direction-gauges,
  [:year] by default (t135's)."
  [{v :direction-at g :direction-gauges}]
  (if-not v
    [:year]
    (do (when-not g (throw (ex-info "bnm.world-run: --direction-at needs --direction-gauges" {})))
        (mapv keyword (str/split v #",")))))

(defn theory-decay-choice
  "--theory-decay kind,... (docs/CALIBRATION.md t137): the kinds whose
  theory (--kind-theory) reads its legacy stocks (bnm.kind-theory/
  decay-stocks) against time since the kind's last known onset; nil when
  off."
  [{v :theory-decay kt-arg :kind-theory}]
  (when v
    (let [named (str/split v #",")
          theories (set (map kt/kind-of (some-> kt-arg (str/split #","))))]
      (when-let [bad (seq (remove theories named))]
        (throw (ex-info (str "bnm.world-run: --theory-decay names a kind without a theory in --kind-theory: " (str/join "," bad)) {})))
      (doseq [k named :when (not (kt/decay-stocks k))]
        (throw (ex-info (str "bnm.world-run: --theory-decay: no stocks declared for " k) {:kind k})))
      named)))

(defn theory-signs-choice
  "--theory-signs kind,... (bnm-7yg.6): the kinds whose theory
  (--kind-theory) holds each slope fit against its declared sign
  (bnm.kind-theory/signs) at zero; #{} when off."
  [{v :theory-signs kt-arg :kind-theory}]
  (if-not v
    #{}
    (let [named (str/split v #",")
          theories (set (map kt/kind-of (some-> kt-arg (str/split #","))))]
      (when-let [bad (seq (remove theories named))]
        (throw (ex-info (str "bnm.world-run: --theory-signs names a kind without a theory in --kind-theory: " (str/join "," bad)) {})))
      (doseq [k named :when (not (kt/signs k))]
        (throw (ex-info (str "bnm.world-run: --theory-signs: no signs declared for " k) {:kind k})))
      (set named))))

(defn theory-half-life-choice
  "--theory-half-life kind:years,... (bnm-7yg.6): {kind years}, the named
  kinds' theory fit (--kind-theory) weighting each row by 0.5^(age /
  years); {} when off."
  [{v :theory-half-life kt-arg :kind-theory}]
  (if-not v
    {}
    (let [theories (set (map kt/kind-of (some-> kt-arg (str/split #","))))
          pairs (for [item (str/split v #",")
                      :let [[k y] (str/split item #":")
                            h (some-> y parse-double)]]
                  (if (and h (pos? h))
                    [k h]
                    (throw (ex-info (str "bnm.world-run: --theory-half-life takes kind:years with years positive, not " item) {}))))]
      (when-let [bad (seq (remove theories (map first pairs)))]
        (throw (ex-info (str "bnm.world-run: --theory-half-life names a kind without a theory in --kind-theory: " (str/join "," bad)) {})))
      (into {} pairs))))

(defn theory-half-life-level-choice
  "--theory-half-life-level kind,... (bnm-7yg.6): the kinds whose
  --theory-half-life fit keeps the full history's level (bnm.theory/fits
  :level :history); #{} when off."
  [{v :theory-half-life-level :as opts}]
  (if-not v
    #{}
    (let [named (str/split v #",")
          hl (theory-half-life-choice opts)]
      (when-let [bad (seq (remove hl named))]
        (throw (ex-info (str "bnm.world-run: --theory-half-life-level names a kind without --theory-half-life: " (str/join "," bad)) {})))
      (set named))))

(defn theory-decay-precision-choice
  "--theory-decay-precision p (t138): the decay's interaction columns at p
  times the default prior precision; nil when off."
  [{v :theory-decay-precision g :theory-decay}]
  (when v
    (when-not g (throw (ex-info "bnm.world-run: --theory-decay-precision needs --theory-decay" {})))
    (let [p (parse-double v)]
      (when-not (pos? p) (throw (ex-info "bnm.world-run: --theory-decay-precision must be positive" {:p p})))
      p)))

(defn theory-decay-level-choice
  "--theory-decay-level true|false (t139): whether the theory reads the
  decay itself beside its stocks times it; true by default (t137's)."
  [{v :theory-decay-level g :theory-decay}]
  (if-not v
    true
    (do (when-not g (throw (ex-info "bnm.world-run: --theory-decay-level needs --theory-decay" {})))
        (case v "true" true "false" false
          (throw (ex-info (str "bnm.world-run: --theory-decay-level takes true or false, not " v) {}))))))

(def ^:private decay-half-months
  "t137: the decay's half-life, four years, so eight years after an onset
  (the old gate's length, Reinhart and Rogoff's) it reads a quarter."
  48.0)

(defn onset-decay
  "(fn [unit origin]) -> 2^(-(t - m)/48) for the country's latest onset m
  of catalogue `cat` known at t, 0 with none known: time since the onset,
  read only once the onset is published. Known at the catalogue's yearly
  :release when it has one (bnm.lattice-banking/known-month, bnm-7yg.8.3.6:
  the :release was ignored here), else :known-lag (0 without) after it."
  [cat]
  (let [onsets (:onsets cat)
        known (if (:release cat) #(lb/known-month cat %) #(+ % (:known-lag cat 0)))]
    (fn [u t]
      (if-let [m (some->> (get onsets u) (filter #(<= (known %) t)) seq (apply max))]
        (Math/pow 0.5 (/ (- t m) decay-half-months))
        0.0))))

(def year-decay-stocks
  "docs/AFTERMATH-STOCKS.md, fixed before any run: each kind's year-node
  stocks an onset leaves changed for years, by gauge name (the political
  year node's bnm.lattice-political/year-names) or, at banking, its
  stretches and stabilizers; :level false where the node already reads its
  own onsets decaying (growth collapses' t133 kernels, banking's process
  group). Market crashes are left out (their year node passes up the
  quarters', t135)."
  (let [pol (fn [names level] {:names names :level level})]
    {"conflict_onset" (pol [:physical-integrity :repression :soldiers-per-capita :military-executive] true)
     "war_onset" (pol [:physical-integrity :repression :soldiers-per-capita :military-executive] true)
     "violence_surge" (pol [:physical-integrity :repression] true)
     "protest_surge" (pol [:repression :participation :assembly] true)
     "food_price_shock" (pol [:food-inflation :inflation] true)
     "growth_collapse" (pol [:growth3 :inflation] false)
     "banking_crisis" {:banking [:credit :mortgages :house-prices :public-debt :loans-to-deposits] :level false}}))

(defn year-decay-layout
  "{:ix [year gauge index] :level bool} for kind `k`'s `year-decay-stocks`;
  `form` :level (t143), d alone, refused where the node already reads its
  own onsets decaying."
  ([k] (year-decay-layout k :stocks))
  ([k form]
  (when (and (= :level form) (false? (:level (year-decay-stocks k))))
    (throw (ex-info (str "bnm.world-run: --year-decay-form level: " k "'s year node already reads its onsets decaying") {:kind k})))
  (if (= :level form)
    {:ix [] :level true}
  (let [{:keys [names banking level]} (year-decay-stocks k)
        ix-of (fn [v n] (let [i (.indexOf ^java.util.List v n)]
                          (when (neg? i) (throw (ex-info (str "bnm.world-run: no year gauge " n " at " k) {:kind k :name n})))
                          i))]
    {:ix (if banking
           (mapv #(if (= % :loans-to-deposits)
                    (+ (first (:stabilizers lb/year-groups)) (ix-of lb/year-stabilizers %))
                    (ix-of lb/year-specific %))
                 banking)
           (mapv #(ix-of lp/year-names %) names))
     :level level}))))

(defn year-decay-form-choice
  "--year-decay-form stocks|level (t143): the stocks times d with d
  (docs/AFTERMATH-STOCKS.md, t141-t142), or d alone; stocks by default."
  [{v :year-decay-form g :year-decay}]
  (if-not v
    :stocks
    (do (when-not g (throw (ex-info "bnm.world-run: --year-decay-form needs --year-decay" {})))
        (case v "stocks" :stocks "level" :level
          (throw (ex-info (str "bnm.world-run: --year-decay-form takes stocks or level, not " v) {}))))))

(defn year-decay-clock-choice
  "--year-decay-clock onset|end (rank 5): d from the latest known onset
  (t141-t143's), or from the latest month known to be inside an episode
  (bnm.episode-states); onset by default."
  [{v :year-decay-clock g :year-decay}]
  (if-not v
    :onset
    (do (when-not g (throw (ex-info "bnm.world-run: --year-decay-clock needs --year-decay" {})))
        (case v "onset" :onset "end" :end
          (throw (ex-info (str "bnm.world-run: --year-decay-clock takes onset or end, not " v) {}))))))

(defn year-decay-fn
  "Kind `k`'s d, (fn [unit t]), by `clock`: onset-decay from its catalogue
  in `cats`, or bnm.episode-states/end-decay from its states (`annual`,
  es/read-annual; `db`, the series the monthly states read)."
  [clock k cats annual db]
  (let [cat (cats k)]
    (case clock
      :onset (onset-decay cat)
      :end (es/end-decay (es/marks k annual db cat) decay-half-months))))

(defn year-decay-net-choice
  "--year-decay-net none|world (t147): d as it is, or less the mean of every
  catalogue country's d at the same month (net-of-world); none by default."
  [{v :year-decay-net g :year-decay}]
  (if-not v
    :none
    (do (when-not g (throw (ex-info "bnm.world-run: --year-decay-net needs --year-decay" {})))
        (case v "none" :none "world" :world
          (throw (ex-info (str "bnm.world-run: --year-decay-net takes none or world, not " v) {}))))))

(defn net-of-world
  "d (fn [unit t]) less the mean of `units`' d at t: a country's aftermath
  beyond the world's, so that a wave after which most countries read d high
  at once is not read as each one's (diagnosis after t146). The mean is
  computed once per t."
  [d units]
  (let [mean-at (memoize (fn [t] (/ (reduce + (map #(d % t) units)) (double (count units)))))]
    (fn [u t] (- (d u t) (mean-at t)))))

(defn year-decay-choice
  "--year-decay kind,... (docs/AFTERMATH-STOCKS.md): the kinds among those
  run (`ks`) whose year node reads its stocks against time since the last
  known onset; nil when off."
  [{v :year-decay} ks]
  (when v
    (let [named (str/split v #",")]
      (doseq [k named :when (not (year-decay-stocks k))]
        (throw (ex-info (str "bnm.world-run: --year-decay: no stocks declared for " k) {:kind k})))
      (when-let [bad (seq (remove (set ks) named))]
        (throw (ex-info (str "bnm.world-run: --year-decay names a kind not run: " (str/join "," bad)) {})))
      named)))

(defn year-decay-row
  "(fn [unit origin]) -> [d? stock x d ...]: the spec's own year gauges at
  `ix` (as the node reads them, a missing value 0) times d (`d`, onset-
  decay), d itself first when :level."
  [sp {:keys [ix level]} d]
  (let [gauges (:gauges sp)]
    (fn [u t]
      (let [dv (double (or (d u t) 0.0))
            g (gauges :year u t)
            xs (map #(* dv (double (or (nth g % nil) 0.0))) ix)]
        (vec (if level (cons dv xs) xs))))))

(defn with-year-decay
  "`specs` with `year-decay-row` as the year gauge group :decay at `ks`
  (`layouts` {kind layout}, `decays` {kind d}); the specs as they were when
  `ks` is nil. `core` (t142): the columns also in the year node's :core,
  read by every model (t141's group alone took no weight)."
  ([specs ks layouts decays gauge-std] (with-year-decay specs ks layouts decays gauge-std false))
  ([specs ks layouts decays gauge-std core]
   (if-not ks
     specs
     (reduce (fn [acc k]
               (let [lay (layouts k)
                     names (into (if (:level lay) [:decay] []) (map #(keyword (str "stock" % "-x-decay")) (:ix lay)))
                     add (fn [sp] (let [w (get-in sp [:gauge-width :year] 0)
                                        sp' (yg/with-group sp (year-decay-row sp lay (decays k)) (count names) :decay names gauge-std)]
                                    (if core
                                      (update-in sp' [:core :year] (fnil into []) (range w (+ w (count names))))
                                      sp')))]
                 (update acc k add)))
             specs ks))))

(defn year-events-choice
  "--year-events kind,... (t148): the kinds among those run (`ks`) whose
  year node reads GDELT violence's published level (bnm.episode-states/
  violence-level); nil when off."
  [{v :year-events} ks]
  (when v
    (let [named (str/split v #",")]
      (when-let [bad (seq (remove (set ks) named))]
        (throw (ex-info (str "bnm.world-run: --year-events names a kind not run: " (str/join "," bad)) {})))
      named)))

(defn with-year-events
  "`specs` with `row` ((fn [unit origin]) -> [level] or nil) as the year
  gauge group :events at `ks`, its column also in the year node's :core
  (read by every model, as t142 found a group alone takes no weight); the
  specs as they were when `ks` is nil."
  [specs ks row gauge-std]
  (if-not ks
    specs
    (reduce (fn [acc k]
              (update acc k (fn [sp] (let [w (get-in sp [:gauge-width :year] 0)]
                                       (-> (yg/with-group sp row 1 :events [:violence-level] gauge-std)
                                           (update-in [:core :year] (fnil conj []) w))))))
            specs ks)))

(defn year-decay-core-choice
  "--year-decay-core true (t142): the decay columns in the year node's :core;
  false by default (t141's)."
  [{v :year-decay-core g :year-decay}]
  (if-not v
    false
    (do (when-not g (throw (ex-info "bnm.world-run: --year-decay-core needs --year-decay" {})))
        (= "true" v))))

(defn with-aftermath-gauges
  "`specs` with bnm.aftermath's kernels as the year gauges of `ks`
  (`aftermath-gauges-choice`), each kind's onsets known after its
  catalogue's :known-lag; the specs as they were when `ks` is nil."
  ([specs ks cats] (with-aftermath-gauges specs ks cats :stable))
  ([specs ks cats gauge-std]
   (if-not ks
     specs
     (let [ons (catalogue-onsets cats)
           ;; the last month published at t (lb/published-through: the
           ;; lag, or under --pit-calendar the release, PIT 4)
           lags (fn [k t] (lb/published-through (cats k) t))
           kinds (sort (keys cats))]
       (reduce (fn [acc k]
                 (let [countries (second (first (:levels (acc k))))]
                   (update acc k af/with-gauges (af/known-row ons lags k kinds countries) gauge-std)))
               specs ks)))))

(defn spec-opts
  "build-specs' options from the run's `opts`, with the fresh frailty kinds
  (`fresh`) and the next-quarter scale's kinds and catalogues (`nq`,
  `nq-cats`)."
  [{:keys [pwt-stale catalogue-through year-delay leak-fixes] :as opts} {:keys [fresh nq nq-cats]}]
  {:pwt-stale (= "true" pwt-stale)
   :lag-stale (= "true" (:lag-stale opts))
   :gauge-std (some-> (:gauge-std opts) keyword)
   :catalogue-through (= "true" catalogue-through)
   :year-delay (some-> year-delay parse-long)
   :leak-fixes (= "true" leak-fixes)
   :fresh-frailty fresh
   :next-quarter nq :nq-cats nq-cats
   :horizon-priors (horizon-priors-choice opts)
   :leading (leading-choice opts)
   :leading-priors (= "true" (:leading-priors opts))
   :real-lags (real-lags-choice opts)
   :leading-food2 (leading-food2-choice opts)
   :lead-std (lead-std-choice opts)
   :dated-credit (dated-credit-choice opts)
   :banking-gauges (banking-gauges-choice opts)
   :banking-coverage (banking-coverage-choice opts)
   :banking-spans (banking-spans-choice opts)
   :long-baseline (long-baseline-choice opts)
   :splice-credit (splice-credit-choice opts)
   :theory-offset (theory-offset-choice opts)
   :theory-world (theory-world-choice opts)
   :theory-outside-panel (theory-outside-panel-choice opts)
   :theory-contagion (theory-contagion-choice opts)
   :credit-denominator (credit-denominator-choice opts)
   :recession-hold (recession-hold-choice opts)
   :wide-credit (wide-credit-choice opts)
   :fresh-inputs (fresh-inputs-choice opts)
   :wdi-editions (wdi-editions-choice opts)
   :pit-sources (pit-sources-choice opts)
   :pit-releases (pit-releases-choice opts)
   :availability (availability-choice opts)
   :backcast (backcast-choice opts)
   :lead-delay (lead-delay-choice opts)})

(defn pipeline-specs
  "The run's specs for kinds `ks` through `end`: build-specs and every
  layer -main applies after it, in order (the last, the year gauge groups).
  Out of -main so one kind's spec can be built and read without a run."
  [opts ks end cats {:keys [fresh nq nq-cats]}]
  (withdrawn-check opts)
  (-> (build-specs ks end cats (known-run opts) (spec-opts opts {:fresh fresh :nq nq :nq-cats nq-cats}))
    (with-step2 {:world-gauges (= "true" (:world-gauges opts)) :world-once (= "true" (:world-once opts))
                 :world-extra (:world-extra opts) :world-gate (:world-gate opts)
                 :seed (:seed opts) :strength (:strength opts) :set (:set opts) :kind-set (:kind-set opts)
                 :real-lags (real-lags-choice opts) :availability (availability-choice opts) :backcast (backcast-choice opts)}
                end)
    finer-where-fresh
    (#(if-let [ks (kind-theory-choice opts)]
        (kt/with-kind-theory % ks (theory-db (kt/vars ks) (theory-dating opts))
                            (kind-theory-add opts) (impute-choice opts) (shapes-choice opts) (raw-prior-choice opts)
                            (into {} (for [k (theory-decay-choice opts)]
                                       [k (onset-decay (cats k))]))
                            (theory-decay-precision-choice opts) (theory-decay-level-choice opts)
                            {:signed (theory-signs-choice opts) :half-lives (theory-half-life-choice opts)
                             :levels (theory-half-life-level-choice opts)})
        %))
    (#(if-let [ks (global-theory-choice opts)]
        (kt/with-global-theory % ks (theory-db (kt/decl-vars kt/global) (theory-dating opts)) (impute-choice opts) (global-shapes-choice opts) (global-raw-prior-choice opts) (global-driver-precision-choice opts))
        %))
    (with-bloc-theory (bloc-theory-choice opts)
      (when (bloc-theory-choice opts)
        (blocs/read-data "data/derived/alignment-annual.csv" "data/derived/alignment-tie.csv")))
    (with-frailty-gauges (frailty-gauges-choice opts))
    (with-regime (regime-choice opts)
      (when (regime-choice opts)
        (second (nm/leading (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv")
                                            (series-opts opts {:real-lags (real-lags-choice opts)}))))))
    ;; step 5c: after --frailty-gauges, whose gauges it centres
    (with-regime-clim (regime-clim-choice opts)
      (when (regime-clim-choice opts)
        (second (nm/leading (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv")
                                            (series-opts opts {:real-lags (real-lags-choice opts)}))))))
    ;; last: its gauges wrap whatever gauges the earlier steps left
    (with-aftermath-gauges (aftermath-gauges-choice opts ks) cats (some-> (:gauge-std opts) keyword))
    (#(if-let [gks (global-gauges-choice opts ks)]
        (with-global-gauges % gks (:row (sg/assemble (theory-db (kt/decl-vars kt/global) (theory-dating opts)) kt/global))
          (count kt/global) (some-> (:gauge-std opts) keyword))
        %))
    (#(if-let [yks (year-decay-choice opts ks)]
        (with-year-decay % yks (into {} (for [k yks] [k (year-decay-layout k (year-decay-form-choice opts))]))
          (let [clock (year-decay-clock-choice opts)
                [annual db] (when (= :end clock)
                              [(es/read-annual)
                               (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (series-opts opts {}))])]
            (into {} (for [k yks :let [d (year-decay-fn clock k cats annual db)]]
                       [k (case (year-decay-net-choice opts)
                            :none d
                            :world (net-of-world d (sort (keys (:onsets (cats k))))))])))
          (some-> (:gauge-std opts) keyword) (year-decay-core-choice opts))
        %))
    (#(if-let [eks (year-events-choice opts ks)]
        (with-year-events % eks (es/violence-row (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv")
                                                                 (series-opts opts {:real-lags (real-lags-choice opts)})))
          (some-> (:gauge-std opts) keyword))
        %))
    (#(if-let [dks (direction-gauges-choice opts ks)]
        (let [[names row] (nm/direction (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv")
                                                        (series-opts opts {:real-lags (real-lags-choice opts)})))]
          (reduce (fn [acc [k sc]] (update acc k yg/with-scale-group sc row (count names) :direction names
                                           (some-> (:gauge-std opts) keyword) {:every 1 :min-periods 20}))
                  % (for [k dks sc (direction-at-choice opts)] [k sc])))
        %))))

(defn -main [& args]
  (let [{:keys [out end kinds without-relations smoke graph placebo ews states catalogue-through world-gauges clim-prior] :as opts}
        (options args)
        _ (withdrawn-check opts)
        graph (:graph (model-choice opts))
        out (or out "world")
        dir (str "data/runs/" out)
        end (or (some-> end parse-long) (+ (* 12 2025) 11))
        cats (run-catalogues opts)
        ks (if kinds (str/split kinds #",") (sort (keys kinds/tiers)))
        graph (if graph (read-graph graph) {})
        parents (parents-of graph ks)
        warn (when ews
               (warnings (read-string (slurp ews))
                         (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (series-opts opts {:real-lags (real-lags-choice opts)}))
                         (set (filter #(= 3 (count %)) (mapcat (comp keys :from) (vals cats))))))
        chosen (when states
                 (states-of (read-string (slurp states)) (set (filter #(= 3 (count %)) (mapcat (comp keys :from) (vals cats))))))
        fresh (fresh-kinds (:fresh-frailty opts) ks cats)
        ;; --next-quarter true (bnm-56c.38): the scale's catalogues and kinds
        nq-cats (when (next-quarter-choice opts)
                  (let [db (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (series-opts opts {:real-lags (real-lags-choice opts)}))]
                    (nq-catalogues cats {:food #(get (ee/with-monthly-food % db) "food_price_shock")
                                         :growth #(ee/quarterly-growth % db)
                                         :at-risk (:at-risk opts) :db db
                                         :food-outcomes (:food-outcomes opts) :growth-outcomes (:growth-outcomes opts)})))
        nq (if nq-cats (nq-kinds nq-cats ks) #{})
        _ (when (seq nq) (println "  the next-quarter scale at" (str/join "," (sort nq))))
        _ (println "building" (count ks) "kinds" (if (seq fresh) (str "; the fresh frailty scale at " (str/join "," (sort fresh))) ""))
        specs0 (pipeline-specs opts ks end cats {:fresh fresh :nq nq :nq-cats nq-cats})
        books (atom {})
        ;; each kind's resolved counts by node, as of the month (--clim-prior)
        clims (atom {})
        specs0 (with-clim-prior specs0 (clim-prior-kinds clim-prior ks) clims)
        specs (into {} (for [[k sp] specs0]
                         [k (cond-> (if (= "true" without-relations) sp
                                      (with-relations sp (parents k) books cats
                                                      (into {} (for [[j sj] specs0] [j (set (map :name (:scales sj)))]))
                                                      ;; each parent's edge: its form and sign
                                                      (into {} (for [[[j k'] e] graph :when (= k' k)] [j e]))
                                                      (if (= "true" placebo)
                                                        (placebo-source (filter #(= 3 (count %)) (mapcat (comp keys :from) (vals cats))))
                                                        identity)
                                                      {:warning (get warn k) :states (get chosen k)}))
                              (or (= "true" smoke) (:trace-groups opts)) (assoc :trace :inputs))]))
        ;; the runner owns the books atom the relations read
        _ (println "running the world")
        edges (vec (for [[[j k] _] graph :when (and (contains? (set ks) j) (contains? (set ks) k))] [j k]))
        joint-rows (atom [])
        results (let [ks (keys specs)]
                  (loop [states (into {} (for [k ks] [k (lt/start (specs k))]))]
                    (let [t (:t (first (vals states)))
                          y (quot t 12)]
                      (when (zero? (mod t 120)) (println "world at" y))
                      ;; the world's joint forecasts at each year end from 2003, from
                      ;; what it had learned by then: trial 42's second test
                      (when (and (not= "true" without-relations) (not= "true" smoke) (seq edges)
                                 (= 11 (mod t 12)) (<= 2003 y (- (quot end 12) 3)) (pos? (- t start)))
                        (let [wd (world-of specs states parents graph cats (dec t))]
                          (swap! joint-rows into (map #(assoc % :year y) (w/joints wd edges {:horizon 3 :draws 400 :seed y})))))
                      (if (> t end)
                        states
                        (do (reset! books (into {} (for [[k s] states] [k (lt/book s)])))
                            (reset! clims (into {} (for [[k s] states] [k (get-in s [:st :clim])])))
                            (recur (into {} (pmap (fn [[k s]] [k (lt/step (specs k) s)]) states))))))))
        recal (or (recalibrate-intercept-choice opts) #{})
        _ (when-let [bad (seq (remove (set (keys results)) recal))]
            (throw (ex-info (str "bnm.world-run: --recalibrate-intercept names a kind not run: " (str/join "," (sort bad))) {})))
        finished (into {} (for [[k s] results]
                            [k (cond-> (lt/finish s)
                                 ;; --recalibrate-intercept (bnm-7yg.4): the year level, after the run
                                 (recal k) (update :forecasts ri/recalibrate 2003))]))]
    (if (= "true" smoke)
      (let [fails (into {} (for [[k r] (sort-by key finished)]
                             (do (println "==" k) [k (smoke/checks (specs k) r k end)])))
            ;; the artificial world runs on what was learned: a small joint simulation
            fails (if (or (= "true" without-relations) (empty? edges))
                    fails
                    (try (w/joints (world-of specs results parents graph cats end) edges {:horizon 3 :draws 20 :seed 1})
                         (println "  ok   the artificial world simulates its edges")
                         fails
                         (catch Exception e
                           (println "  FAIL the artificial world:" (ex-message e))
                           (assoc fails "world" [(str "the artificial world: " (ex-message e))]))))]
        (doseq [[k fs] fails] (println k (if (empty? fs) "all checks passed" (str (count fs) " failed: " (str/join "; " fs)))))
        (System/exit (if (every? empty? (vals fails)) 0 1)))
      (do
        (doseq [[k r] finished] (write-kind (str dir "/" k) k r))
        ;; --trace-groups FILE (bnm-ris): each group's issued predictive at the
        ;; year country nodes, kind place origin group f q (log odds and their
        ;; variance as the averaging scores them)
        (when-let [f (:trace-groups opts)]
          (with-open [w (io/writer f)]
            (doseq [[k r] finished
                    {:keys [scale level place origin lp]} (:trace r)
                    :when (and (= :year scale) (= :country level) lp)
                    [g {fl :f q :q}] (sort-by key lp)]
              (.write w (str k "\t" place "\t" origin "\t" (name g) "\t" fl "\t" q "\n")))))
        ;; --regime (bnm-56c.40): the family's path at the year origins, year x pi
        (doseq [[k sp] specs :let [at (get-in sp [:regime :year :at])] :when at]
          (with-open [w (io/writer (str dir "/" k "/regime.tsv"))]
            (doseq [t (range (:start sp) (inc end)) :let [[x p] (at t)] :when p]
              (.write w (str (quot t 12) "\t" x "\t" p "\n")))))
        ;; --regime-clim (step 5c): pi at the year origins the chain had read, year pi
        (doseq [[k sp] specs :let [at (get-in sp [:regime-clim :year :at])] :when at]
          (with-open [w (io/writer (str dir "/" k "/regime.tsv"))]
            (doseq [t (range (:start sp) (inc end)) :let [p (at t)] :when p]
              (.write w (str (quot t 12) "\t" p "\n")))))
        ;; --write-reference true: the reference's forecasts as a run of
        ;; their own, <out>-ref
        (when (= "true" (:write-reference opts))
          (doseq [[k r] finished] (write-kind (str dir "-ref/" k) k (reference-forecasts r))))
        (with-open [wr (io/writer (str dir "/principal.tsv"))]
          (doseq [[k r] (sort-by key finished)
                  [[s p] byo] (:book r) :when (and (= s :year) (= 3 (count p)))
                  [o e] byo :when (:principal e)
                  :let [[g c] (:principal e)]]
            (.write wr (str k "\t" p "\t" (quot o 12) "\t" (if (namespace g) (str (namespace g) "/" (name g)) (name g)) "\t" c "\n"))))
        (with-open [wr (io/writer (str dir "/relations.tsv"))]
          (doseq [[k r] (sort-by key finished)
                  [[scale level] hist] (:weights r)
                  [t ws] hist :when (zero? (mod (- t 11) 12))
                  [g wt] ws :when (= "rel" (namespace g))]
            (.write wr (str k "\t" (name scale) "\t" (name level) "\t" (quot t 12) "\t" (name g) "\t" wt "\n"))))
        (when-not (= "true" without-relations)
          (let [world (world-of specs results parents graph cats end)
                base (w/simulate world {:horizon 3 :draws 2000 :seed 1})
                imp (w/impulse world {:horizon 3 :draws 1000 :seed 2})]
            (with-open [wr (io/writer (str dir "/world-baseline.tsv"))]
              (doseq [[k ps] (sort-by key (:p base)) [p x] (sort-by key ps)] (.write wr (str k "\t" p "\t" x "\n"))))
            (with-open [wr (io/writer (str dir "/world-impulse.tsv"))]
              (doseq [[[j k] x] (sort-by key imp)] (.write wr (str j "\t" k "\t" x "\n"))))
            (spit (str dir "/world.edn") (pr-str world)))
          (with-open [wr (io/writer (str dir "/world-joint.tsv"))]
            (doseq [{:keys [j k place year pj pk joint]} @joint-rows]
              (.write wr (str j "\t" k "\t" place "\t" year "\t" pj "\t" pk "\t" joint "\n")))))
        (println "wrote" dir)))))
