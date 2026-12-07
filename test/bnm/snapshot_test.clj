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

(deftest shared-structure-is-written-once-and-read-back-shared
  ;; a lattice state shares structure (every place of a level holds the same
  ;; models at issue): written flat, a 2003 world is 2 GB and reads back into
  ;; more memory than it took
  (let [models (into {} (for [i (range 50)] [i (vec (range 20))]))
        v {:pending (vec (for [p (range 100)] {:place p :ist models}))}
        s (snap/write-str v)
        back (snap/read-str s)]
    (is (= v back))
    (is (< (count s) (* 3 (count (snap/write-str models)))) "the models are written once, not 100 times")
    (is (identical? (:ist (first (:pending back))) (:ist (last (:pending back)))) "and read back as one value")))

(deftest nested-shared-collections-keep-their-numbering
  ;; a shared value inside a shared value, each referenced again only after
  ;; its parent is complete: the reader numbers defs in the order the
  ;; writer did (as each is completed), so every ref finds its own object
  (let [inner (vec (range 10))
        mid (into {} (for [i (range 9)] [i inner]))
        outer (vec (repeat 8 mid))
        v {:a outer :b mid :c inner :d [outer mid inner]}
        back (snap/read-str (snap/write-str v))]
    (is (= v back))
    (is (identical? (:b back) (first (:a back))))
    (is (identical? (:c back) (get (:b back) 0)))
    (is (identical? (:a back) (first (:d back))))
    (is (identical? (:c back) (nth (:d back) 2)))))

(deftest equal-but-distinct-collections-stay-distinct
  (let [a (vec (range 10)) b (vec (range 10))
        back (snap/read-str (snap/write-str [a b]))]
    (is (= [a b] back))
    (is (not (identical? (first back) (second back))) "only the same object is written once")))

(defrecord ^:private Probe [a])

(deftest what-would-read-back-as-something-else-is-refused
  (is (thrown? Exception (snap/write-str {:r (->Probe 1)})) "a record")
  (is (thrown? Exception (snap/write-str [(sorted-map-by > 1 :a 2 :b)])) "a map with its own order")
  (is (thrown? Exception (snap/write-str [(sorted-set-by > 1 2)])) "a set with its own order")
  (is (= (sorted-map 1 2) (snap/read-str (snap/write-str (sorted-map 1 2)))) "the default order is written"))

(deftest identity-is-kept-for-small-shared-values-too
  ;; augur groups :issue-joint rows into origins by the identity of their
  ;; :issue-state (augur.dynamic/by-origin): a two-model state shared by an
  ;; origin's rows must read back as one object, and two origins' equal
  ;; states as two
  (let [o1 {:m1 [0.1] :m2 [0.2]}
        o2 {:m1 [0.1] :m2 [0.2]}
        rows (vec (concat (for [p (range 3)] {:place p :ist o1}) (for [p (range 3)] {:place p :ist o2})))
        back (snap/read-str (snap/write-str rows))]
    (is (= rows back))
    (is (identical? (:ist (back 0)) (:ist (back 2))) "one origin, one state")
    (is (not (identical? (:ist (back 0)) (:ist (back 3)))) "two origins, two states")
    (is (not (re-find #"#bnm/def \[0.1\]" (snap/write-str rows))) "a value seen once is written plainly")))

(deftest equal-maps-are-written-alike
  ;; Jolt keeps a map assoc'd past eight keys an array map, which iterates
  ;; in insertion order, while one read back is a hash map: equal states
  ;; must still write the same bytes (the world store addresses by them)
  (let [a (reduce (fn [m i] (assoc m (keyword (str "k" i)) {[:year (str "p" i)] i})) {} (range 12))
        b (into {} (reverse (seq a)))
        mixed-a (reduce (fn [m k] (assoc m k 1)) {} [:a "b" [:c "d"] 3 :e "f" [:g] 8 :i])
        mixed-b (into {} (reverse (seq mixed-a)))]
    (is (= a b))
    (is (= (snap/write-str a) (snap/write-str b)))
    (is (= (snap/write-str mixed-a) (snap/write-str mixed-b)) "keys of different types too")
    (is (= #{1 2 3 :x "y"} (snap/read-str (snap/write-str #{1 2 3 :x "y"}))))
    (is (= (snap/write-str (into #{} (range 20))) (snap/write-str (into #{} (reverse (range 20))))) "and sets")))

(deftest shared-structure-inside-a-large-map-reads-back
  ;; a large map reads back a hash map and its refs are resolved in that
  ;; order, so it must be written in it: written sorted, a ref came before
  ;; its def and the world's step failed to read its state ("a ref to no def")
  (let [shared [1.0 2.0 3.0]
        m (reduce (fn [m i] (assoc m [:year (str "p" i)] (if (even? i) shared [i]))) {} (range 40))
        back (snap/read-str (snap/write-str m))]
    (is (= m back))
    (is (identical? (back [:year "p0"]) (back [:year "p2"])) "still shared")
    (testing "written alike however it was built"
      (is (= (snap/write-str m) (snap/write-str (into {} (reverse (seq m)))))))))
