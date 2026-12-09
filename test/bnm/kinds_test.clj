(ns bnm.kinds-test
  (:require [bnm.kinds :as kinds]
            [clojure.test :refer [deftest is]]))

(deftest catalogues-of-named-kinds-read-only-their-files
  ;; the open world (OPEN-BASELINE) names its kinds: banking's JST and the
  ;; market crashes' share prices are never read, so their absence from an
  ;; overlay is no failure; with no kinds named, every catalogue as before
  (with-redefs [bnm.macrohistory/read-jst (fn [& _] (throw (ex-info "read JST" {})))
                bnm.named/load-series (fn [& _] (throw (ex-info "read series" {})))
                bnm.slow-train/read-variables (fn [& _] (throw (ex-info "read variables" {})))
                bnm.lattice-political/catalogues (fn [& _] {"coup" :c "war_onset" :w})
                bnm.economic-events/read-catalogues (fn [] {"growth_collapse" :g "sovereign_default" :s})]
    (is (= {"coup" :c "growth_collapse" :g} (kinds/catalogues #{"coup" "growth_collapse"})))
    (is (thrown? clojure.lang.ExceptionInfo (kinds/catalogues #{"banking_crisis"})))
    (is (thrown? clojure.lang.ExceptionInfo (kinds/catalogues)))))
