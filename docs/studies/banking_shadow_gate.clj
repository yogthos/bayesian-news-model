;; Banking commodity exposure forward-only shadow: the registered gate
;; (docs/CALIBRATION.md, registered 6 December 2026; bnm-dpw). Written before
;; any shadow output. `interim` reads the origins resolved so far,
;; descriptively; `gate` reads December 2026-2030 and judges (expected June
;; 2034). No extension past five origins, no rescue variants. Refuses unless
;; lb/label-known-at, on the catalogue edition at `end`, says every origin's
;; labels are known, and unless each origin's shadow.tsv matches the sha256
;; its committed manifest recorded. The post-wave rule reads the December
;; 2025 rate of the same countries (banking's catalogue, no span added) from the catalogue at `end`.
;; jolt -A:tools -M docs/studies/banking_shadow_gate.clj <interim|gate> <end> [years...]
(require '[bnm.banking-shadow :as fs] '[bnm.lattice-banking :as lb] '[bnm.ledger :as lg]
         '[bnm.world-run :as wr] '[clojure.edn :as edn] '[clojure.string :as str])

(let [[mode end & ys] *command-line-args*
      end (parse-long end)
      years (case mode "interim" (mapv parse-long (or (seq ys) ["2026"])) "gate" [2026 2027 2028 2029 2030])
      cat ((wr/run-catalogues (wr/options (lg/command "x" end))) "banking_crisis")
      _ (fs/require-known! cat years end)
      label (fn [place t] (when-let [tg (lb/onset-target cat [place] t t (+ t 24))]
                            (if (contains? tg :score) (:score tg) (:y tg))))
      rows (vec (for [y years
                      :let [t (+ (* 12 y) 11) dir (format "shadow/banking-commodity/%d-12" y)
                            mf (edn/read-string (slurp (str dir "/manifest.edn")))
                            out (str dir "/shadow.tsv")
                            _ (when-not (= (get-in mf [:outputs out]) (lg/sha256-big out))
                                (throw (ex-info (str out " does not match its manifest") {})))]
                      line (rest (str/split-lines (slurp out)))
                      :let [[place base b1 b2] (str/split line #"\t") yv (label place t)]
                      :when (some? yv)]
                  {:origin t :place place :y yv :base (parse-double base) :B1 (parse-double b1) :B2 (parse-double b2)}))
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
  (println (format "banking commodity shadow, %s: %d scored rows, %d onsets, origins %s; regimes %s"
                   mode (count rows) (count (filter :y rows)) (str/join " " years) (:regimes r)))
  (show "B1" "t192-rerank" (:B1 r))
  (show "B2" "t192-rerank" (:B2 r))
  (show "B2" "B1" (get-in r [:B2 :vs-B1]))
  (println (str "   calm origins' false-alarm change: B1 " (f4 (get-in r [:B1 :calm-fa])) "  B2 " (f4 (get-in r [:B2 :calm-fa]))))
  (if (= mode "interim")
    (println "Interim: descriptive only. No gate, no adoption, no change to B1, B2, the gate or the code.")
    (do (println (str "B1 checks " (get-in r [:B1 :checks]) " -> " (if (get-in r [:B1 :pass]) "PASS" "FAIL")))
        (println (str "B2 checks " (get-in r [:B2 :checks]) " -> " (if (get-in r [:B2 :pass]) "PASS" "FAIL")))
        (when-not (get-in r [:B1 :pass])
          (println "Result: no prospective evidence established. The experiment closes as registered.")))))
