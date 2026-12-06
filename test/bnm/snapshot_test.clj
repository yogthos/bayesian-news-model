(ns bnm.snapshot-test
  "A lattice state written and read back is the same state, and stepping
  on from it gives what stepping on from the original gives, byte for byte."
  (:require [bnm.lattice :as lt]
            [bnm.lattice-golden-test :as golden]
            [bnm.snapshot :as snap]
            [clojure.test :refer [deftest is testing]]))

(defn- run-to [spec s t] (loop [s s] (if (>= (:t s) t) s (recur (lt/step spec s)))))

(deftest values-survive-a-round-trip
  (let [v {:d [0.1 (/ 1.0 3) 4.9E-324 1.7976931348623157E308 -0.0 ##Inf ##-Inf]
           :sorted (sorted-map 3 :c 1 :a 2 (sorted-set 5 4))
           :nested {[:month "a1"] (sorted-map 10 {:p 0.25} 2 {:p 0.5})}
           :s #{1 2} :l '(1 2) :k :x :str "a\"b" :nil nil :b false}
        back (snap/read-str (snap/write-str v))]
    (is (= v back))
    (is (sorted? (:sorted back)) "a sorted map reads back sorted")
    (is (sorted? (get-in back [:sorted 2])) "and a sorted set")
    (is (sorted? (get-in back [:nested [:month "a1"]])))
    (is (= (Double/doubleToRawLongBits -0.0) (Double/doubleToRawLongBits (nth (:d back) 4))) "-0.0 stays negative")
    (is (Double/isNaN (first (snap/read-str (snap/write-str [##NaN])))))))

(deftest a-function-is-refused-not-written
  (is (thrown? Exception (snap/write-str {:f inc}))))

(deftest a-saved-state-steps-on-as-the-original
  (let [spec (golden/spec)
        s (run-to spec (lt/start spec) 100)
        data (snap/state->data s)
        back (snap/data->state spec (snap/read-str (snap/write-str data)))]
    (testing "the state reads back equal, but for its memoized resolutions"
      (is (= (update s :st dissoc :resolutions) (update back :st dissoc :resolutions)))
      (is (fn? (get-in back [:st :resolutions]))))
    (testing "stepped to the end, both give the same forecasts and book, printed byte for byte"
      (let [end (inc (:end spec))
            a (lt/finish (run-to spec s end))
            b (lt/finish (run-to spec back end))]
        (is (= (pr-str (:forecasts a)) (pr-str (:forecasts b))))
        (is (= (pr-str (:book a)) (pr-str (:book b))))
        (is (= (pr-str (:models a)) (pr-str (:models b))))))))

(deftest a-file-is-written-whole-and-read-back
  (let [f (java.io.File/createTempFile "snap" ".edn")
        v {:a (sorted-map 2 [0.5 -0.0]) :b #{:x}}]
    (snap/write-file! f v)
    (is (= v (snap/read-file f)))
    (is (not (.exists (java.io.File. (str f ".tmp")))) "no temporary file left behind")
    (.delete f)))
