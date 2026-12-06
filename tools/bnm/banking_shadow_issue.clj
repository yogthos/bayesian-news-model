(ns bnm.banking-shadow-issue
  "Issues the banking commodity exposure shadow at one December origin
  (docs/CALIBRATION.md, registered 6 December 2026; bnm-dpw): B1 and B2 on
  the issued base run's banking crises (its catalogue, no span added),
  written to shadow/banking-commodity/<YYYY>-12/ with a manifest (code
  commit, specification, base run and command, every input read and its
  sha256, every output and its sha256, origin, time). Refuses to write over
  an existing origin. Record the manifest's sha256 in docs/CALIBRATION.md
  and commit before the origin's outcomes are out.
  jolt -A:tools -M -m bnm.banking-shadow-issue <base-run> <year> <end>"
  (:require [bnm.banking-shadow :as bs]
            [bnm.forward-shadow :as fw]
            [bnm.named :as nm]
            [bnm.slow-train :as st]
            [bnm.world-run :as wr]))

(def kind "banking_crisis")
(def banking-vars
  "The four registered series; commodities/all_index is not among
  bnm.named's default variables."
  #{"trade/commodity_tot" "economy/agriculture_share" "energy/resource_rents_gdp" "commodities/all_index"})

(defn load-banking
  "The registered series from `path` (data/slow/series.tsv by default),
  transformed as `variables` says (data/slow/variables.tsv), under
  `series-opts`, dated as bnm.named/load-series dates them."
  ([series-opts] (load-banking "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") series-opts))
  ([path variables series-opts]
   (nm/load-series path variables (assoc series-opts :vars banking-vars))))

(defn write-origin!
  "Writes `rows` (place, base, B1, B2) and `manifest` to `dir`; returns the
  manifest's sha256; refuses an existing origin (bnm.forward-shadow)."
  [dir rows manifest]
  (fw/write-origin! dir [:base :B1 :B2] rows manifest))

(defn -main [run year end]
  (fw/issue! {:run run :year year :end end :kind kind :dir "banking-commodity" :cols [:base :B1 :B2]
              :shadow "banking commodity exposure, forward-only (docs/CALIBRATION.md, registered 6 December 2026; bnm-dpw)"
              :specification {:variants {:B1 '[vol24-x-primary] :B2 '[vol24-x-primary vol24-x-primary-x-bust24]}
                              :primary nm/primary-share :vol24 {:var "trade/commodity_tot" :months 24 :min-changes 18 :stale 9}
                              :bust24 {:var "commodities/all_index" :read [:change 24] :stale 3 :sign -1}
                              :functions '[bnm.banking-shadow/vol24 bnm.banking-shadow/readers bnm.banking-shadow/exposure
                                           bnm.banking-shadow/feature-fn bnm.banking-shadow/b1 bnm.banking-shadow/b2
                                           bnm.market-rerank/rerank bnm.named/primary-share]
                              :first-origin bs/first-origin :last-origin bs/last-origin
                              :train-from bs/train-from :rerank-prior 1.0 :spans false}
              :rows-fn (fn [opts forecasts t]
                         (bs/shadow-rows forecasts (bs/options ((wr/run-catalogues opts) kind) (load-banking (wr/series-opts opts))) t))}))
