;; Growth regimes forward-only shadow: the registered gate (docs/CALIBRATION.md,
;; registered 4 December 2026; bnm-dmp). Written before any shadow output.
;; `interim` reads December 2026 only, descriptively (expected June 2030);
;; `gate` reads December 2026-2028 and judges (expected June 2032). Refuses
;; unless lb/label-known-at, on the catalogue edition at `end`, says every
;; origin's labels are known, and unless each origin's shadow.tsv matches the
;; sha256 its committed manifest recorded.
;; jolt -A:tools -M docs/studies/growth_shadow_gate.clj <interim|gate> <end>
(require '[bnm.growth-shadow :as gs] '[bnm.lattice-banking :as lb] '[bnm.ledger :as lg]
         '[bnm.world-run :as wr] '[clojure.edn :as edn] '[clojure.java.io :as io] '[clojure.string :as str])

(let [[mode end] *command-line-args*
      end (parse-long end)
      years (case mode "interim" [2026] "gate" [2026 2027 2028])
      cat ((wr/run-catalogues (wr/options (lg/command "x" end))) "growth_collapse")
      rows (vec (for [y years
                      :let [t (+ (* 12 y) 11) dir (format "shadow/growth-regimes/%d-12" y)
                            known (lb/label-known-at cat (+ t 24))
                            _ (when (> known end)
                                (throw (ex-info (format "labels for December %d are known only from month %d (end %d)" y known end) {})))
                            mf (edn/read-string (slurp (str dir "/manifest.edn")))
                            out (str dir "/shadow.tsv")
                            _ (when-not (= (get-in mf [:outputs out]) (lg/sha256-big out))
                                (throw (ex-info (str out " does not match its manifest") {})))]
                      line (rest (str/split-lines (slurp out)))
                      :let [[place base g1 g2] (str/split line #"\t")
                            tg (lb/onset-target cat [place] t t (+ t 24))]
                      :when tg]
                  {:origin t :place place :y (if (contains? tg :score) (:score tg) (:y tg))
                   :base (parse-double base) :G1 (parse-double g1) :G2 (parse-double g2)}))
      r (gs/gate rows {:draws 2000 :seed 1})
      fmt (fn [{:keys [diff lo hi]}] (format "%+.4f [%+.4f %+.4f]" diff lo hi))
      show (fn [nm g]
             (println (format "%s against t192-rerank (positive better; 90%% intervals conditional on these origins)" nm))
             (println (format "   AUC %s   log %s   alert cost %s   false alarms %s"
                              (fmt (:auc g)) (fmt (:log g)) (fmt (:cost g)) (fmt (:fa g))))
             (println (str "   per origin AUC change: " (str/join ", " (for [[y d] (:per-origin g)] (format "%d %s" y (if d (format "%+.4f" d) "n/a"))))))
             (println (format "   hit %.3f (base %.3f)   false-alarm rate %.3f (base %.3f)"
                              (get-in g [:hit :candidate]) (get-in g [:hit :base]) (get-in g [:fa-rate :candidate]) (get-in g [:fa-rate :base]))))]
  (println (format "growth regimes shadow, %s: %d scored rows, %d onsets, origins %s"
                   mode (count rows) (count (filter :y rows)) (str/join " " years)))
  (show "G1" (:G1 r))
  (show "G2" (get-in r [:G2 :alone]))
  (println (str "G2 - G1 AUC " (fmt (get-in r [:G2 :vs-G1]))))
  (if (= mode "interim")
    (println "Interim: descriptive only. No gate, no adoption, no change to G1, G2, the gate or the code.")
    (do (println (str "G1 checks " (get-in r [:G1 :checks]) " -> " (if (get-in r [:G1 :pass]) "PASS" "FAIL")))
        (println (str "G2 checks " (get-in r [:G2 :alone :checks]) ", beats G1: " (boolean (some-> (get-in r [:G2 :vs-G1 :lo]) pos?))
                      " -> " (if (get-in r [:G2 :pass]) "PASS" "FAIL")))
        (let [only (fn [y] (gs/gate (filterv #(= (quot (:origin %) 12) y) rows) {:draws 2000 :seed 1}))]
          (println "Descriptive check, not a variant or a rescue: December 2026 against December 2028 (windows do not overlap)")
          (doseq [y [2026 2028]] (println (format "   %d G1 AUC %s" y (fmt (get-in (only y) [:G1 :auc]))))))
        (when-not (get-in r [:G1 :pass])
          (println "Result: no prospective evidence established. The experiment closes as registered.")))))
