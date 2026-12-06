(ns bnm.world-score-test
  (:require [bnm.world-score :as ws]
            [clojure.test :refer [deftest is]]))

(deftest linked-kinds-include-states
  ;; a kind is linked when it has a parent, a warning or a stock-flow state
  (is (= #{"b" "c" "d"}
         (ws/linked-kinds {["a" "b"] {}} {:warnings {"c" []}} {:states {"d" [["x" 1]]}})))
  (is (nil? (ws/linked-kinds nil nil nil))))
