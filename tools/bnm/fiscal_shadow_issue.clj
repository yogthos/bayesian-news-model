(ns bnm.fiscal-shadow-issue
  "Issues the fiscal reversal shadow at one December origin
  (docs/CALIBRATION.md, registered 5 December 2026; bnm-rjz): S1 and S2 on
  the issued base run's fiscal consolidations, written to
  shadow/fiscal-reversal/<YYYY>-12/ with a manifest (code commit,
  specification, base run and command, every input read and its sha256,
  every output and its sha256, origin, time). Refuses to write over an
  existing origin. Record the manifest's sha256 in docs/CALIBRATION.md and
  commit before the origin's outcomes are out.
  jolt -A:tools -M -m bnm.fiscal-shadow-issue <base-run> <year> <end>"
  (:require [bnm.fiscal-shadow :as fs]
            [bnm.forward-shadow :as fw]
            [bnm.growth-shadow-issue :as gi]
            [bnm.ledger :as lg]
            [bnm.named :as nm]
            [bnm.slow-train :as st]
            [bnm.world-run :as wr]
            [clojure.java.shell :as sh]
            [clojure.string :as str]))

(def kind "fiscal_consolidation")
(def fiscal-path "data/derived/fiscal-series.tsv")
(def fiscal-vars #{"fiscal/expenditure_gdp" "fiscal/balance_gdp"})

(defn load-fiscal
  "The fiscal series as the theory layers read them, under `series-opts`
  (from `path`, data/derived/fiscal-series.tsv by default)."
  ([series-opts] (load-fiscal fiscal-path series-opts))
  ([path series-opts]
   (nm/load-series path (st/read-variables "data/slow/variables.tsv") (wr/theory-db-opts path fiscal-vars series-opts))))

(defn write-origin!
  "Writes `rows` (place, base, S1, S2) and `manifest` to `dir`; returns the
  manifest's sha256; refuses an existing origin (bnm.forward-shadow)."
  [dir rows manifest]
  (fw/write-origin! dir [:base :S1 :S2] rows manifest))

(defn -main [run year end]
  (let [t (+ (* 12 (parse-long year)) 11)
        dir (format "shadow/fiscal-reversal/%s-12" year)
        _ (when (.exists (java.io.File. dir)) (throw (ex-info (str dir " exists: an issued origin is never rewritten") {})))
        cmd (lg/command run (parse-long end))
        [rows read] (lg/recording
                     (fn []
                       (let [opts (wr/options cmd)
                             cat ((wr/run-catalogues opts) kind)]
                         (fs/shadow-rows (gi/read-forecasts (str "data/runs/" run "/" kind "/forecasts.tsv"))
                                         (fs/options cat (load-fiscal (wr/series-opts opts))) t))))
        sha (write-origin! dir rows
                           {:shadow "fiscal reversal, forward-only (docs/CALIBRATION.md, registered 5 December 2026; bnm-rjz)"
                            :origin t :origin-month (str year "-12")
                            :created (str (java.time.Instant/now))
                            :code-commit (str/trim (:out (sh/sh "git" "rev-parse" "HEAD")))
                            :code-dirty (not (str/blank? (:out (sh/sh "git" "status" "--porcelain" "--" "src" "tools" "deps.edn"))))
                            :specification {:variants {:S1 '[exp24 bal24] :S2 '[:S1 :then median-exp24-level]}
                                            :priors fs/priors :intercept false :origin-weight "1/n per origin"
                                            :functions '[bnm.fiscal-shadow/readers bnm.fiscal-shadow/feature-fn bnm.fiscal-shadow/level-input
                                                         bnm.fiscal-shadow/level-x bnm.fiscal-shadow/s1 bnm.fiscal-shadow/s2
                                                         bnm.market-rerank/rerank bnm.forward-shadow/level-fit augur.logit/fit]
                                            :first-origin fs/first-origin :train-from fs/train-from :rerank-prior 1.0}
                            :base-run run :offset "the base run's fiscal_consolidation year country p" :base-command cmd
                            :inputs (lg/hashes (sort (distinct read)))})]
    (println (format "%s: %d rows; manifest %s/manifest.edn sha256 %s" dir (count rows) dir sha))))
