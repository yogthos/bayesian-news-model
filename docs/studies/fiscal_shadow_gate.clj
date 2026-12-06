;; Fiscal reversal forward-only shadow: the registered gate (docs/CALIBRATION.md,
;; registered 5 December 2026; bnm-rjz). Written before any shadow output.
;; `interim` reads the origins resolved so far, descriptively; `gate` reads
;; December 2026-2028 and judges (expected June 2032). Refuses unless
;; lb/label-known-at, on the catalogue edition at `end`, says every origin's
;; labels are known, and unless each origin's shadow.tsv matches the sha256
;; its committed manifest recorded. The post-wave rule reads the December
;; 2025 rate of the same countries from the catalogue at `end`.
;; jolt -A:tools -M docs/studies/fiscal_shadow_gate.clj <interim|gate> <end> [years...]
(require '[bnm.fiscal-shadow :as fs] '[bnm.lattice-banking :as lb] '[bnm.ledger :as lg]
         '[bnm.world-run :as wr] '[clojure.edn :as edn] '[clojure.string :as str])

(let [[mode end & ys] *command-line-args*
      end (parse-long end)
      years (case mode "interim" (mapv parse-long (or (seq ys) ["2026"])) "gate" [2026 2027 2028])
      cat ((wr/run-catalogues (wr/options (lg/command "x" end))) "fiscal_consolidation")
      _ (fs/require-known! cat years end)
      label (fn [place t] (when-let [tg (lb/onset-target cat [place] t t (+ t 24))]
                            (if (contains? tg :score) (:score tg) (:y tg))))
      rows (vec (for [y years
                      :let [t (+ (* 12 y) 11) dir (format "shadow/fiscal-reversal/%d-12" y)
                            mf (edn/read-string (slurp (str dir "/manifest.edn")))
                            out (str dir "/shadow.tsv")
                            _ (when-not (= (get-in mf [:outputs out]) (lg/sha256-big out))
                                (throw (ex-info (str out " does not match its manifest") {})))]
                      line (rest (str/split-lines (slurp out)))
                      :let [[place base s1 s2] (str/split line #"\t") yv (label place t)]
                      :when (some? yv)]
                  {:origin t :place place :y yv :base (parse-double base) :S1 (parse-double s1) :S2 (parse-double s2)}))
      places (distinct (map :place rows))
      prior-rate (fn [t] (let [ls (keep #(label % (- t 12)) places)]
                           (when (seq ls) (/ (count (filter true? ls)) (double (count ls))))))
      r (fs/gate rows {:draws 2000 :seed 1 :prior-rate prior-rate})
      fmt (fn [{:keys [diff lo hi]}] (if diff (format "%+.4f [%+.4f %+.4f]" diff lo hi) "n/a"))
      f4 (fn [x] (if (number? x) (format "%+.4f" x) "n/a"))
      cells (fn [g] (str/join "; " (for [k [:wave :post-wave :calm] :let [c (get-in g [:regimes k])]]
                                     (if (= :not-applicable c) (str (name k) " not applicable (no origin; no claim)")
                                         (format "%s (%d origins) AUC %s log %s cost %s" (name k) (:origins c) (f4 (:auc c)) (f4 (:log c)) (f4 (:cost c)))))))
      show (fn [nm against g]
             (println (format "%s against %s (positive better; 90%% intervals conditional on these origins)" nm against))
             (println (format "   log %s   Brier %s   within-origin AUC %s   alert cost %s   false alarms %s"
                              (fmt (:log g)) (fmt (:brier g)) (fmt (:auc g)) (fmt (:cost g)) (fmt (:fa g))))
             (doseq [[y {:keys [rate base candidate]}] (:mean-p g)]
               (println (format "   %d rate %.3f  mean p %s %.3f  %s %.3f  log %s  AUC %s" y rate against base nm candidate
                                (f4 (get-in g [:per-origin y :log])) (f4 (get-in g [:per-origin y :auc])))))
             (println (str "   by regime: " (cells g)))
             (println (format "   hit %.3f (%s %.3f)   false-alarm rate %.3f (%s %.3f)"
                              (get-in g [:hit :candidate]) against (get-in g [:hit :base]) (get-in g [:fa-rate :candidate]) against (get-in g [:fa-rate :base]))))]
  (println (format "fiscal reversal shadow, %s: %d scored rows, %d onsets, origins %s; regimes %s"
                   mode (count rows) (count (filter :y rows)) (str/join " " years) (:regimes r)))
  (show "S1" "t192-rerank" (:S1 r))
  (show "S2" "t192-rerank" (:S2 r))
  (show "S2" "S1" (get-in r [:S2 :vs-S1]))
  (if (= mode "interim")
    (println "Interim: descriptive only. No gate, no adoption, no change to S1, S2, the gate or the code.")
    (do (println (str "S1 checks " (get-in r [:S1 :checks]) " -> " (if (get-in r [:S1 :pass]) "PASS" "FAIL")))
        (println (str "S2 checks " (get-in r [:S2 :checks]) " -> " (if (get-in r [:S2 :pass]) "PASS" "FAIL")))
        (when-not (get-in r [:S1 :pass])
          (println "Result: no prospective evidence established. The experiment closes as registered.")))))
