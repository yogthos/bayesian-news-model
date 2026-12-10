(ns bnm.open-slow
  "The open baseline's slow layer: data/slow/series.tsv and variables.tsv
  with every variable that is not open dropped or replaced
  (docs/OPEN-BASELINE.md, reduced scope).

  `status` sorts a variable by its variables.tsv source column:
  :open as held; :replace, an open candidate named and built here (BIS CPI
  and FX for WDI's IMF-sourced codes, the World Bank Pink Sheet for the IMF
  commodity prices on FRED); :agency, a public-domain series to fetch from
  the agency rather than FRED (not yet fetched, so left out); :pending,
  upstream terms unread; :blocked, no or unclear with no candidate. Only
  :open and :replace reach the output. A replacement keeps the replaced
  variable's name, frequency and known-at lag, so nothing is known earlier
  than before."
  (:require [bnm.open-econ :as oe]
            [bnm.xlsx :as xlsx]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn- wdi-status
  "{code status} from docs/open/wdi-sources.md."
  []
  (into {} (for [l (str/split-lines (slurp "docs/open/wdi-sources.md"))
                 :let [[_ c s] (re-find #"^\| ([A-Z]{2}\.[A-Z0-9.]+) \| ([a-z-]+) \|" l)] :when c]
             [c s])))

(def wdi-replaced {"FP.CPI.TOTL.ZG" "BIS long CPI" "PA.NUS.FCRF" "BIS WS_XRU"})

(def fred-agency
  "FRED series in the public domain (FRED tag verified or same agency):
  open from the agency, never from FRED (FRED terms item (p))."
  #{"CPIAUCSL" "PAYEMS" "IR" "IQ" "HOUST" "BOPGSTB" "DGS10" "DGS2" "DGS3MO" "TDSP" "DTWEXBGS" "INDPRO"
    "IPG3344S" "M2SL" "TOTALSL" "BUSLOANS" "DRTSCILM" "DHHNGSP" "DCOILBRENTEU" "DCOILWTICO" "TSIFRGHT"
    "T10Y2Y" "T10Y3M"})

(def pinksheet
  "IMF commodity prices on FRED -> the Pink Sheet's counterpart: a column
  of pinksheet-monthly.csv, or [:index header] of the Monthly Indices sheet
  (2010 = 100)."
  {"PALLFNFINDEXM" [:index "Total Index"] "PNRGINDEXM" [:index "Energy"] "PFOODINDEXM" [:index "Food"]
   "PALUMUSDM" "aluminium" "PCOPPUSDM" "copper" "PIORECRUSDM" "iron-ore" "PNICKUSDM" "nickel"
   "PCOALAUUSDM" "coal" "PNGASJPUSDM" "gas-asia" "PNGASEUUSDM" "gas-europe" "PMAIZMTUSDM" "maize"
   "PRICENPQUSDM" "rice" "PSOYBUSDM" "soybeans" "PSUGAISAUSDM" "sugar" "PWHEAMTUSDM" "wheat"})

(def ^:private open-prefixes
  ["BIS" "FAOSTAT crops" "Penn World Table" "V-Dem" "OpenAlex" "GDELT" "CRU TS" "NOAA" "NY Fed" "Caldara"
   "Baker"])

(def ^:private blocked-prefixes
  {"IMF PCTOT" "IMF" "EM-DAT" "EM-DAT" "JODI" "JODI" "Our World in Data" "OWID third party"
   "Ilzetzki" "IRR" "NASA" "GISTEMP"})

(defn status
  "[status why] for a variables.tsv source column; throws on a source no
  rule covers."
  ([src] (status (wdi-status) src))
  ([wdi src]
   (let [code (second (re-find #"World Bank WDI ([A-Z]{2}\.[A-Z0-9.]+)" src))
         fred (second (re-find #"^FRED ([A-Z0-9]+)" src))]
     (cond
       code (cond (wdi-replaced code) [:replace (wdi-replaced code)]
                  (#{"yes-attr" "yes-attr-sa"} (wdi code)) [:open "WDI"]
                  (= "pending" (wdi code)) [:pending "WDI upstream"]
                  :else [:blocked (str "WDI " (wdi code))])
       (str/includes? src "GOV_WGI") [:open "WGI"]
       fred (cond (pinksheet fred) [:pending "Pink Sheet: third-party price sources (Bloomberg, EIG, OPEC) unreconciled"]
                  (fred-agency fred) [:agency "agency original, not yet fetched"]
                  (= "USREC" fred) [:pending "NBER dates"]
                  (= "STLFSI4" fred) [:blocked "FRED own, item (p)"]
                  :else [:blocked "FRED third party"])
       (str/starts-with? src "FAOSTAT consumer prices") [:pending "FAOSTAT CP upstream"]
       (str/starts-with? src "OECD") [:pending "OECD terms"]
       (some #(str/starts-with? src %) open-prefixes) [:open (first (str/split src #" "))]
       :else (if-let [why (some (fn [[p why]] (when (str/starts-with? src p) why)) blocked-prefixes)]
               [:blocked why]
               (throw (ex-info (str "no open-status rule for source " src) {:src src})))))))

(defn- month-end [y m] (str (java.time.YearMonth/of (int y) (int m)) "-" (format "%02d" (.lengthOfMonth (java.time.YearMonth/of (int y) (int m))))))

(defn- next-month-end [y m] (if (= m 12) (month-end (inc y) 1) (month-end y (inc m))))

(defn pinksheet-rows
  "series.tsv rows (unit var freq date known value) of `var` from Pink Sheet
  monthly values {[year month] value}, known at the next month's end as the
  FRED rows they replace."
  [var vals]
  (for [[[y m] x] (sort vals)] ["world" var "m" (month-end y m) (next-month-end y m) (str x)]))

(defn annual-rows
  "series.tsv rows of `var` from {iso {year value}}, each year known its
  unit's own lag (`lags`, {iso months}) after its December."
  [var by-iso lags]
  (vec (for [[iso ys] (sort by-iso) :let [lag (or (lags iso) (throw (ex-info (str "no lag for " iso) {:iso iso})))]
        [y x] (sort ys)]
    [iso var "a" (str y "-12-31") (oe/annual-known y lag) (str x)])))

(defn bis-record
  "The BIS download the open base reads: {:download month :cap :files {zip
  sha256}} (resources/bnm/open/bis-download.edn). t192 keeps ragged.edn's
  \"BIS\" entry."
  []
  (read-string (slurp (io/resource "bnm/open/bis-download.edn"))))

(defn check-bis-files!
  "Refuses when a zip under `dir` is not the one `rec` names, so a later
  download is never dated by an earlier one's month."
  [dir rec]
  (doseq [[f h] (:files rec)
          :let [p (str dir "/" f)]]
    (when-not (and (.exists (io/file p)) (= h ((requiring-resolve 'bnm.world-store/sha256) p)))
      (throw (ex-info (str "bnm.open-slow: " p " is not the BIS download of " (:download rec) "; update resources/bnm/open/bis-download.edn with it")
                      {:file p :expected h})))))

(defn- bis-download
  "The open BIS download's month index and cap, its files checked."
  []
  (let [{:keys [download cap] :as rec} (bis-record)
        _ (check-bis-files! "data/raw/slow/bis" rec)]
    [(+ (* 12 (parse-long (subs download 0 4))) (dec (parse-long (subs download 5 7)))) cap]))

(defn bis-annual
  "{:cpi rows :fx rows} replacing WDI's inflation and exchange rates, dated
  at each unit's own BIS lag (OPEN-BASELINE, availability)."
  [cpi-var fx-var]
  (let [[download cap] (bis-download)
        cpi-rows (oe/read-zip-csv "data/raw/slow/bis/WS_LONG_CPI.zip")
        fx-rows (oe/read-zip-csv "data/raw/slow/bis/WS_XRU.zip")
        code #(first (str/split (or % "") #":"))
        field (fn [r p] (some (fn [[k v]] (when (str/starts-with? k p) v)) r))]
    {:cpi (annual-rows cpi-var (oe/bis-cpi cpi-rows)
                       (oe/unit-lags (oe/last-months cpi-rows #(#{"628" "771"} (code (field % "UNIT_MEASURE:")))) download cap))
     :fx (annual-rows fx-var (oe/clean-fx (oe/bis-fx fx-rows))
                      (oe/unit-lags (oe/last-months fx-rows #(= "A" (code (field % "COLLECTION:")))) download cap))}))

(defn read-pinksheet
  "{FRED id {[year month] value}} for `pinksheet`, from the held csv and xlsx."
  ([] (read-pinksheet "data/raw/market/pinksheet/pinksheet-monthly.csv"
                      "data/raw/market/pinksheet/CMO-Historical-Data-Monthly.xlsx"))
  ([csv xlsx-path]
   (let [[h & rs] (map #(str/split % #"," -1) (str/split-lines (slurp csv)))
         by-col (fn [c] (let [i (.indexOf (vec h) c)]
                          (when (neg? i) (throw (ex-info (str "no Pink Sheet column " c) {:column c})))
                          (into {} (for [r rs :let [v (get r i)] :when (seq v)]
                                     [[(parse-long (subs (first r) 0 4)) (parse-long (subs (first r) 5 7))] (parse-double v)]))))
         sheet (xlsx/read-sheet xlsx-path "Monthly Indices")
         heads (take-while #(not (re-matches #"\d{4}M\d{2}" (or (first %) ""))) sheet)
         data (filter #(re-matches #"\d{4}M\d{2}" (or (first %) "")) sheet)
         by-index (fn [name] (let [i (some (fn [r] (some (fn [[i v]] (when (= name (str/trim (str/replace (or v "") "*" ""))) i))
                                                         (map-indexed vector r)))
                                           heads)]
                               (when-not i (throw (ex-info (str "no Pink Sheet index " name) {:index name})))
                               (into {} (for [r data :let [v (get r i)] :when (and v (re-matches #"-?[0-9.Ee+-]+" v))]
                                          [[(parse-long (subs (first r) 0 4)) (parse-long (subs (first r) 5 7))] (parse-double v)]))))]
     (into {} (for [[id src] pinksheet] [id (if (vector? src) (by-index (second src)) (by-col src))])))))

(defn build
  "{:series rows :variables rows :report [[var status why]]} from the held
  slow layer and the open sources."
  []
  (let [wdi (wdi-status)
        vars (for [l (str/split-lines (slurp "data/slow/variables.tsv"))] (str/split l #"\t" -1))
        st (into {} (for [[v _ _ _ src] vars] [v (status wdi src)]))
        keep? (fn [v] (= :open (first (st v))))
        src-of (into {} (for [[v _ _ _ src] vars] [v src]))
        ps (delay (read-pinksheet))
        bis (delay (bis-annual "economy/inflation" "finance/fx_per_usd"))
        replaced (for [[v _ _ _ src] vars :when (= :replace (first (st v)))]
                   (let [code (second (re-find #"World Bank WDI ([A-Z]{2}\.[A-Z0-9.]+)" src))
                         fred (second (re-find #"^FRED ([A-Z0-9]+)" src))]
                     (cond
                       (= code "FP.CPI.TOTL.ZG") (:cpi @bis)
                       (= code "PA.NUS.FCRF") (:fx @bis)
                       fred (pinksheet-rows v (@ps fred)))))
        held (with-open [r (io/reader "data/slow/series.tsv")]
               (into [] (comp (map #(str/split % #"\t" -1)) (filter #(keep? (second %)))) (line-seq r)))]
    {:series (vec (concat held (apply concat replaced)))
     :variables (vec (for [[v d tr f src desc] vars :when (#{:open :replace} (first (st v)))]
                       [v d tr f (if (= :replace (first (st v))) (str "Open baseline: " (second (st v)) ", own lags (was " src ")") src) desc]))
     :report (vec (for [[v] vars] [v (first (st v)) (second (st v)) (src-of v)]))}))
