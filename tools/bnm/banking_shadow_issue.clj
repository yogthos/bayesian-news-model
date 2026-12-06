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
            [bnm.growth-shadow-issue :as gi]
            [bnm.ledger :as lg]
            [bnm.named :as nm]
            [bnm.slow-train :as st]
            [bnm.world-run :as wr]
            [clojure.java.shell :as sh]
            [clojure.string :as str]))

(def kind "banking_crisis")
(def banking-vars
  "The four registered series; commodities/all_index is not among
  bnm.named's default variables."
  #{"trade/commodity_tot" "economy/agriculture_share" "energy/resource_rents_gdp" "commodities/all_index"})

(defn load-banking
  "The registered series from `path` (data/slow/series.tsv by default)
  under `series-opts`, dated as bnm.named/load-series dates them."
  ([series-opts] (load-banking "data/slow/series.tsv" series-opts))
  ([path series-opts]
   (nm/load-series path (st/read-variables "data/slow/variables.tsv") (assoc series-opts :vars banking-vars))))

(defn write-origin!
  "Writes `rows` (place, base, B1, B2) and `manifest` to `dir`; returns the
  manifest's sha256; refuses an existing origin (bnm.forward-shadow)."
  [dir rows manifest]
  (fw/write-origin! dir [:base :B1 :B2] rows manifest))

(defn -main [run year end]
  (let [t (+ (* 12 (parse-long year)) 11)
        dir (format "shadow/banking-commodity/%s-12" year)
        _ (when (.exists (java.io.File. dir)) (throw (ex-info (str dir " exists: an issued origin is never rewritten") {})))
        cmd (lg/command run (parse-long end))
        [rows read] (lg/recording
                     (fn []
                       (let [opts (wr/options cmd)
                             cat ((wr/run-catalogues opts) kind)
                             db (load-banking (wr/series-opts opts))]
                         (bs/shadow-rows (gi/read-forecasts (str "data/runs/" run "/" kind "/forecasts.tsv"))
                                         (bs/options cat db) t))))
        sha (write-origin! dir rows
                           {:shadow "banking commodity exposure, forward-only (docs/CALIBRATION.md, registered 6 December 2026; bnm-dpw)"
                            :origin t :origin-month (str year "-12")
                            :created (str (java.time.Instant/now))
                            :code-commit (str/trim (:out (sh/sh "git" "rev-parse" "HEAD")))
                            :code-dirty (not (str/blank? (:out (sh/sh "git" "status" "--porcelain" "--" "src" "tools" "deps.edn"))))
                            :specification {:variants {:B1 '[vol24-x-primary] :B2 '[vol24-x-primary vol24-x-primary-x-bust24]}
                                            :primary nm/primary-share :vol24 {:var "trade/commodity_tot" :months 24 :min-changes 18 :stale 9}
                                            :bust24 {:var "commodities/all_index" :read [:change 24] :stale 3 :sign -1}
                                            :functions '[bnm.banking-shadow/vol24 bnm.banking-shadow/readers bnm.banking-shadow/exposure
                                                         bnm.banking-shadow/feature-fn bnm.banking-shadow/b1 bnm.banking-shadow/b2
                                                         bnm.market-rerank/rerank bnm.named/primary-share]
                                            :first-origin bs/first-origin :last-origin bs/last-origin
                                            :train-from bs/train-from :rerank-prior 1.0 :spans false}
                            :base-run run :offset "the base run's banking_crisis year country p" :base-command cmd
                            :inputs (lg/hashes (sort (distinct read)))})]
    (println (format "%s: %d rows; manifest %s/manifest.edn sha256 %s" dir (count rows) dir sha))))
