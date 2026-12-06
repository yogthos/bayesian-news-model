;; Food waves forward-only shadow: the registered gate (docs/CALIBRATION.md,
;; registered 5 December 2026; bnm-z62). Written before any shadow output.
;; `interim` reads the origins resolved so far, descriptively (December 2026
;; expected June 2030, December 2027 June 2031); `gate` reads December
;; 2026-2028 and judges (expected June 2032). Refuses unless
;; lb/label-known-at, on the catalogue edition at `end`, says every origin's
;; labels are known, and unless each origin's shadow.tsv matches the sha256
;; its committed manifest recorded. The post-wave rule reads the December
;; 2025 rate of the same countries from the catalogue at `end`.
;; jolt -A:tools -M docs/studies/food_shadow_gate.clj <interim|gate> <end> [years...]
(require '[bnm.food-shadow :as fs] '[bnm.lattice-banking :as lb] '[bnm.ledger :as lg]
         '[bnm.world-run :as wr] '[clojure.edn :as edn] '[clojure.string :as str])

(let [[mode end & ys] *command-line-args*
      end (parse-long end)
      years (case mode "interim" (mapv parse-long (or (seq ys) ["2026"])) "gate" [2026 2027 2028])
      cat ((wr/run-catalogues (wr/options (lg/command "x" end))) "food_price_shock")
      _ (fs/require-known! cat years end)
      label (fn [place t] (when-let [tg (lb/onset-target cat [place] t t (+ t 24))]
                            (if (contains? tg :score) (:score tg) (:y tg))))
      rows (vec (for [y years
                      :let [t (+ (* 12 y) 11) dir (format "shadow/food-level/%d-12" y)
                            mf (edn/read-string (slurp (str dir "/manifest.edn")))
                            out (str dir "/shadow.tsv")
                            _ (when-not (= (get-in mf [:outputs out]) (lg/sha256-big out))
                                (throw (ex-info (str out " does not match its manifest") {})))]
                      line (rest (str/split-lines (slurp out)))
                      :let [[place base f1 f2] (str/split line #"\t") yv (label place t)]
                      :when (some? yv)]
                  {:origin t :place place :y yv :base (parse-double base) :F1 (parse-double f1) :F2 (parse-double f2)}))
      places (distinct (map :place rows))
      prior-rate (fn [t] (let [ls (keep #(label % (- t 12)) places)]
                           (when (seq ls) (/ (count (filter true? ls)) (double (count ls))))))
      r (fs/gate rows {:draws 2000 :seed 1 :prior-rate prior-rate})
      fmt (fn [{:keys [diff lo hi]}] (if diff (format "%+.4f [%+.4f %+.4f]" diff lo hi) "n/a"))
      f4 (fn [x] (if x (format "%+.4f" x) "n/a"))
      cells (fn [g] (str/join "; " (for [k [:wave :post-wave :calm] :let [c (get-in g [:regimes k])]]
                                     (if (= :not-applicable c) (str (name k) " not applicable (no origin; no claim)")
                                         (format "%s (%d origins) AUC %s log %s cost %s" (name k) (:origins c) (f4 (:auc c)) (f4 (:log c)) (f4 (:cost c)))))))
      show (fn [nm g]
             (println (format "%s against t192-rerank (positive better; 90%% intervals conditional on these origins; the level is common within an origin, so the country bootstrap does not cover origin-to-origin variation)" nm))
             (println (format "   log %s   Brier %s   within-origin AUC %s   alert cost %s   false alarms %s"
                              (fmt (:log g)) (fmt (:brier g)) (fmt (:auc g)) (fmt (:cost g)) (fmt (:fa g))))
             (doseq [[y {:keys [rate base candidate]}] (:mean-p g)]
               (println (format "   %d rate %.3f  mean p base %.3f  %s %.3f  log %s  AUC %s" y rate base nm candidate
                                (f4 (get-in g [:per-origin y :log])) (f4 (get-in g [:per-origin y :auc])))))
             (println (str "   by regime: " (cells g)))
             (println (format "   hit %.3f (base %.3f)   false-alarm rate %.3f (base %.3f)"
                              (get-in g [:hit :candidate]) (get-in g [:hit :base]) (get-in g [:fa-rate :candidate]) (get-in g [:fa-rate :base]))))]
  (println (format "food waves shadow, %s: %d scored rows, %d onsets, origins %s; regimes %s"
                   mode (count rows) (count (filter :y rows)) (str/join " " years) (:regimes r)))
  (show "F1" (:F1 r))
  (show "F2" (get-in r [:F2 :alone]))
  (println (str "F2 - F1: within-origin AUC " (fmt (get-in r [:F2 :vs-F1 :auc])) "   log " (fmt (get-in r [:F2 :vs-F1 :log]))))
  (if (= mode "interim")
    (println "Interim: descriptive only. No gate, no adoption, no change to F1, F2, the gate or the code.")
    (do (println (str "F1 checks " (get-in r [:F1 :checks]) " -> " (if (get-in r [:F1 :pass]) "PASS" "FAIL")))
        (println (str "F2 checks " (get-in r [:F2 :alone :checks]) " -> " (if (get-in r [:F2 :pass]) "PASS" "FAIL")))
        (when-not (get-in r [:F1 :pass])
          (println "Result: no prospective evidence established. The experiment closes as registered.")))))
