;; The slow layer's 194 variables (data/slow/variables.tsv) by open status
;; after the replacements recorded in docs/OPEN-BASELINE.md, by domain.
;; Statuses: open (as held), replace (an open candidate is named and
;; checked or to be checked), pending (terms unread), blocked (no or
;; unclear, no candidate). docs/OPEN-BASELINE.md, reduced scope.
;;
;;   jolt -A:tools -M docs/open/scope_check.clj
(ns scope-check
  (:require [clojure.string :as str]))

(def wdi-status
  "docs/open/wdi-sources.md"
  (into {} (for [l (str/split-lines (slurp "docs/open/wdi-sources.md"))
                 :let [[_ c s] (re-find #"^\| ([A-Z]{2}\.[A-Z0-9.]+) \| ([a-z-]+) \|" l)] :when c]
             [c s])))

(def wdi-replace
  "IMF-sourced WDI codes with an open candidate (OPEN-BASELINE, CPI and FX)."
  {"FP.CPI.TOTL.ZG" "BIS long CPI (FAOSTAT pending)" "PA.NUS.FCRF" "BIS WS_XRU"})

(def fred-public
  "Public-domain agency series: open when fetched from the agency, not FRED."
  #{"CPIAUCSL" "PAYEMS" "IR" "IQ" "HOUST" "BOPGSTB" "DGS10" "DGS2" "DGS3MO" "TDSP" "DTWEXBGS" "INDPRO"
    "IPG3344S" "M2SL" "TOTALSL" "BUSLOANS" "DRTSCILM" "DHHNGSP" "DCOILBRENTEU" "DCOILWTICO" "TSIFRGHT"
    "T10Y2Y" "T10Y3M"})

(def fred-pinksheet
  "IMF commodity prices on FRED with a World Bank Pink Sheet counterpart (CC BY 4.0)."
  #{"PALLFNFINDEXM" "PALUMUSDM" "PCOPPUSDM" "PIORECRUSDM" "PNICKUSDM" "PCOALAUUSDM" "PNGASJPUSDM"
    "PNGASEUUSDM" "PNRGINDEXM" "PMAIZMTUSDM" "PFOODINDEXM" "PRICENPQUSDM" "PSOYBUSDM" "PSUGAISAUSDM"
    "PWHEAMTUSDM"})

(defn status [src]
  (let [wdi (second (re-find #"World Bank WDI ([A-Z]{2}\.[A-Z0-9.]+)" src))
        fred (second (re-find #"^FRED ([A-Z0-9]+)" src))]
    (cond
      wdi (let [s (wdi-status wdi)]
            (cond (wdi-replace wdi) [:replace (wdi-replace wdi)]
                  (#{"yes-attr" "yes-attr-sa"} s) [:open "WDI"]
                  (= "pending" s) [:pending "WDI upstream"]
                  :else [:blocked (str "WDI " s)]))
      (str/includes? src "GOV_WGI") [:open "WGI"]
      fred (cond (fred-public fred) [:replace "agency original"]
                 (fred-pinksheet fred) [:replace "WB Pink Sheet"]
                 (= "USREC" fred) [:pending "NBER dates"]
                 (= "STLFSI4" fred) [:blocked "FRED own, item (p)"]
                 :else [:blocked "FRED third party"])
      (str/starts-with? src "BIS policy rates") [:open "BIS; US from the Fed Board"]
      (str/starts-with? src "BIS consumer prices") [:open "BIS"]
      (str/starts-with? src "BIS") [:open "BIS"]
      (str/starts-with? src "FAOSTAT consumer prices") [:pending "FAOSTAT CP upstream"]
      (str/starts-with? src "FAOSTAT crops") [:open "FAOSTAT"]
      (str/starts-with? src "Penn World Table") [:open "PWT"]
      (str/starts-with? src "V-Dem") [:open "V-Dem (SA)"]
      (str/starts-with? src "OpenAlex") [:open "OpenAlex"]
      (str/starts-with? src "GDELT") [:open "GDELT"]
      (str/starts-with? src "CRU TS") [:open "CRU (ODbL)"]
      (str/starts-with? src "NOAA") [:open "NOAA"]
      (str/starts-with? src "NY Fed") [:open "NY Fed"]
      (str/starts-with? src "Caldara") [:open "GPR"]
      (str/starts-with? src "Baker") [:open "EPU"]
      (str/starts-with? src "OECD") [:pending "OECD terms"]
      (str/starts-with? src "IMF PCTOT") [:blocked "IMF"]
      (str/starts-with? src "EM-DAT") [:blocked "EM-DAT"]
      (str/starts-with? src "JODI") [:blocked "JODI"]
      (str/starts-with? src "Our World in Data") [:blocked "OWID third party"]
      (str/starts-with? src "Ilzetzki") [:blocked "IRR"]
      (str/starts-with? src "NASA") [:blocked "GISTEMP"]
      :else (throw (ex-info (str "no rule for " src) {:src src})))))

(let [rows (for [l (str/split-lines (slurp "data/slow/variables.tsv"))
                 :let [[v d _ _ src] (str/split l #"\t")]]
             [v d (status src)])
      ks [:open :replace :pending :blocked]
      by-d (group-by second rows)]
  (println "| domain | open | replace | pending | blocked |")
  (println "|---|---|---|---|---|")
  (doseq [[d rs] (sort by-d)]
    (let [f (frequencies (map (comp first #(nth % 2)) rs))]
      (println (str "| " d " | " (str/join " | " (map #(get f % 0) ks)) " |"))))
  (let [f (frequencies (map (comp first #(nth % 2)) rows))]
    (println (str "| all " (count rows) " | " (str/join " | " (map #(get f % 0) ks)) " |")))
  (println)
  (doseq [k [:blocked :pending]]
    (println (name k) ":" (str/join ", " (for [[v _ [s why]] rows :when (= s k)] (str v " (" why ")"))))))
