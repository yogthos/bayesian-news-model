(ns bnm.growth-shadow-issue
  "Issues the growth regimes shadow at one December origin (docs/CALIBRATION.md,
  registered 4 December 2026; bnm-dmp): G1 and G2 on the issued base run's
  growth collapses, written to shadow/growth-regimes/<YYYY>-12/ with a
  manifest (code commit, specification, base run and command, every input
  read and its sha256, every output and its sha256, origin, time). Refuses
  to write over an existing origin. Record the manifest's sha256 in
  docs/CALIBRATION.md and commit before the origin's outcomes are out.
  jolt -A:tools -M -m bnm.growth-shadow-issue <base-run> <year> <end>"
  (:require [bnm.growth-shadow :as gs]
            [bnm.ledger :as lg]
            [bnm.named :as nm]
            [bnm.slow-train :as st]
            [bnm.world-run :as wr]
            [clojure.java.io :as io]
            [clojure.java.shell :as sh]
            [clojure.pprint :as pp]
            [clojure.string :as str]))

(def kind "growth_collapse")

(defn read-forecasts [path]
  (with-open [r (io/reader path)]
    (vec (for [line (line-seq r) :let [[s place o p] (str/split line #"\t")]]
           {:scale (keyword s) :place place :origin (parse-long o) :p (parse-double p)}))))

(defn rows->tsv [rows]
  (apply str "place\tbase\tG1\tG2\n"
         (for [{:keys [place base G1 G2]} rows] (str place "\t" base "\t" G1 "\t" G2 "\n"))))

(defn -main [run year end]
  (let [t (+ (* 12 (parse-long year)) 11)
        dir (format "shadow/growth-regimes/%s-12" year)
        _ (when (.exists (io/file dir)) (throw (ex-info (str dir " exists: an issued origin is never rewritten") {})))
        cmd (lg/command run (parse-long end))
        [rows read] (lg/recording
                     (fn []
                       (let [opts (wr/options cmd)
                             cat ((wr/run-catalogues opts) kind)
                             db (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (wr/series-opts opts))]
                         (gs/shadow-rows (read-forecasts (str "data/runs/" run "/" kind "/forecasts.tsv"))
                                         {:G1 (gs/options cat db :G1) :G2 (gs/options cat db :G2)} t))))
        out (str dir "/shadow.tsv")]
    (io/make-parents out)
    (spit out (rows->tsv rows))
    (let [manifest {:shadow "growth regimes, forward-only (docs/CALIBRATION.md, registered 4 December 2026; bnm-dmp)"
                    :origin t :origin-month (str year "-12")
                    :created (str (java.time.Instant/now))
                    :code-commit (str/trim (:out (sh/sh "git" "rev-parse" "HEAD")))
                    :code-dirty (not (str/blank? (:out (sh/sh "git" "status" "--porcelain" "--" "src" "tools" "deps.edn"))))
                    :specification {:variants gs/variants :functions '[bnm.growth-shadow/feature-fn bnm.growth-shadow/readers
                                                                       bnm.growth-shadow/options bnm.market-rerank/rerank]
                                    :first-origin gs/first-origin :train-from gs/train-from :prior 1.0}
                    :base-run run :offset "the base run's growth_collapse year country p" :base-command cmd
                    :inputs (lg/hashes (sort (distinct read)))
                    :outputs (lg/hashes [out])
                    :rows (count rows)}
          mpath (str dir "/manifest.edn")]
      (spit mpath (with-out-str (pp/pprint manifest)))
      (println (format "%s: %d rows; manifest %s sha256 %s" dir (count rows) mpath (lg/sha256-big mpath))))))
