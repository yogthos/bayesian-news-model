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
       fred (cond (pinksheet fred) [:replace "World Bank Pink Sheet"]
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
  "series.tsv rows of `var` from {iso {year value}}, each year known at
  `lag` months after its end (WDI's 9)."
  [var by-iso lag]
  (for [[iso ys] (sort by-iso) [y x] (sort ys)
        :let [k (.plusMonths (java.time.YearMonth/of (int y) 12) (long lag))]]
    [iso var "a" (str y "-12-31") (month-end (.getYear k) (.getMonthValue k)) (str x)]))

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
        replaced (for [[v _ _ _ src] vars :when (= :replace (first (st v)))]
                   (let [code (second (re-find #"World Bank WDI ([A-Z]{2}\.[A-Z0-9.]+)" src))
                         fred (second (re-find #"^FRED ([A-Z0-9]+)" src))]
                     (cond
                       (= code "FP.CPI.TOTL.ZG") (annual-rows v (oe/bis-cpi (oe/read-zip-csv "data/raw/slow/bis/WS_LONG_CPI.zip")) 9)
                       (= code "PA.NUS.FCRF") (annual-rows v (oe/clean-fx (oe/bis-fx (oe/read-zip-csv "data/raw/slow/bis/WS_XRU.zip"))) 9)
                       fred (pinksheet-rows v (@ps fred)))))
        held (with-open [r (io/reader "data/slow/series.tsv")]
               (into [] (comp (map #(str/split % #"\t" -1)) (filter #(keep? (second %)))) (line-seq r)))]
    {:series (vec (concat held (apply concat replaced)))
     :variables (vec (for [[v d tr f src desc] vars :when (#{:open :replace} (first (st v)))]
                       [v d tr f (if (= :replace (first (st v))) (str (second (st v)) " (open baseline; was " src ")") src) desc]))
     :report (vec (for [[v] vars] [v (first (st v)) (second (st v)) (src-of v)]))}))
