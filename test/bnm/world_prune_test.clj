(ns bnm.world-prune-test
  "prune! keeps the current world and the one before it, by the parent the
  current manifest records, and every forecast ever written; it removes the
  rest, manifests first, and a kill anywhere leaves both worlds loadable."
  (:require [bnm.world-store :as ws]
            [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing]]))

(defn- fresh-root []
  (let [f (java.io.File/createTempFile "prune" "")]
    (.delete f) (.mkdirs f) (str f)))

(def ^:private kinds ["coup" "war_onset"])

(defn- state [kind t] {:t t :st {:book (sorted-map t {:p 0.1}) :kind kind}})

(defn- entry [root k t]
  (assoc (ws/put-kind! root k (state k t))
         :forecast (ws/put-forecast! root k [{:kind k :origin (dec t) :p (/ t 1000.0)}])))

(defn- commit-world! [root t]
  (ws/commit! root {:t t} (into {} (for [k kinds] [k (entry root k t)]))))

(defn- store [root & ts] (doseq [t ts] (commit-world! root t)) root)

(defn- bytes-of
  "Every file a manifest names, and the manifest, by path: their contents."
  [root path]
  (let [m (read-string (slurp (io/file root path)))]
    (into {path (slurp (io/file root path))}
          (for [[_ e] (:kinds m) f [(:file e) (:file (:forecast e))]] [f (slurp (io/file root f))]))))

(defn- files [root dir] (set (map #(.getName %) (or (.listFiles (io/file root dir)) []))))

(defn- forecasts-valid? [root]
  (every? #(= (str (ws/sha256 (io/file root "forecasts" %)) ".edn") %) (files root "forecasts")))

(defn- manifest-at [root t] (first (filter #(.startsWith % (str "manifests/" t "-")) (ws/manifests root))))

(deftest a-commit-records-the-world-it-replaces
  (let [root (store (fresh-root) 100 101)]
    (is (nil? (:parent (ws/manifest root (manifest-at root 100)))) "the first world has none")
    (is (= (manifest-at root 100) (:parent (ws/current root))))))

(deftest the-current-and-previous-worlds-stay-byte-identical
  (let [root (store (fresh-root) 100 101 102 103)
        cur (ws/current-path root) prev (manifest-at root 102)
        before (merge (bytes-of root cur) (bytes-of root prev))
        forecasts (files root "forecasts")
        r (ws/prune! root)]
    (is (= {:current cur :previous prev} (select-keys r [:current :previous])))
    (is (= before (merge (bytes-of root cur) (bytes-of root prev))))
    (is (= 103 (:t (ws/current root))))
    (is (= 102 (:t (ws/manifest root prev))) "the previous world loads, checked")
    (is (= #{cur prev} (set (ws/manifests root))) "the older manifests are gone")
    (is (= 4 (count (files root "kinds"))) "two worlds of two kinds")
    (is (= forecasts (files root "forecasts")) "no forecast is removed")
    (is (forecasts-valid? root))))

(deftest a-manifest-from-a-killed-commit-does-not-displace-the-previous-world
  (let [root (store (fresh-root) 100 101 102)
        good (manifest-at root 101)]
    ;; the commit of 102 wrote its manifest and died before replacing CURRENT
    (spit (io/file root "CURRENT") good)
    (let [r (ws/prune! root)]
      (is (= {:current good :previous (manifest-at root 100)} (select-keys r [:current :previous])))
      (is (nil? (manifest-at root 102)) "the newer, never current manifest is removed")
      (is (= 101 (:t (ws/current root))))
      (is (= 100 (:t (ws/manifest root (manifest-at root 100))))))))

(defn- note! [root dir k base e]
  (let [f (io/file root "staging" (str dir) (str k ".edn"))]
    (io/make-parents f)
    (spit f (pr-str {:kind k :t 102 :base base :entry e}))))

(deftest staging-left-by-a-dead-world-is-reclaimed-and-live-staging-kept
  (let [root (store (fresh-root) 100 101)
        live (entry root "coup" 102)
        dead (entry root "war_onset" 777)]
    (note! root 102 "coup" (ws/current-path root) live)
    (note! root 101 "war_onset" (manifest-at root 100) dead)
    (spit (io/file root "kinds" ".tmp-dead") "x")
    (spit (io/file root "forecasts" ".tmp-dead") "x")
    (ws/prune! root)
    (is (.exists (io/file root "staging/102/coup.edn")) "a step from the current world can still commit")
    (is (.exists (io/file root (:file live))))
    (is (not (.exists (io/file root "staging/101/war_onset.edn"))) "a step from another world never can")
    (is (not (.exists (io/file root (:file dead)))))
    (is (.exists (io/file root (:file (:forecast dead)))) "its forecast is kept all the same")
    (is (not-any? #(.startsWith % ".tmp-") (concat (files root "kinds") (files root "forecasts"))))))

(deftest pruning-again-changes-nothing
  (let [root (store (fresh-root) 100 101 102)
        _ (ws/prune! root)
        before (into {} (for [d ["kinds" "forecasts" "manifests"]] [d (files root d)]))
        r (ws/prune! root)]
    (is (= before (into {} (for [d ["kinds" "forecasts" "manifests"]] [d (files root d)]))))
    (is (= 0 (:manifests r) (:kinds r) (:notes r)))))

(deftest a-kill-anywhere-in-pruning-leaves-both-worlds-and-a-rerun-finishes
  (let [reference (let [root (store (fresh-root) 100 101 102 103)] (ws/prune! root)
                    (into {} (for [d ["kinds" "forecasts" "manifests"]] [d (files root d)])))
        deletes (let [n (atom 0) root (store (fresh-root) 100 101 102 103)]
                  (binding [ws/*before-delete* (fn [_] (swap! n inc))] (ws/prune! root))
                  @n)]
    (is (pos? deletes))
    (doseq [k (range deletes)]
      (let [root (store (fresh-root) 100 101 102 103)
            cur (ws/current-path root) prev (manifest-at root 102)
            before (merge (bytes-of root cur) (bytes-of root prev))
            n (atom 0)]
        (is (thrown? Exception
                     (binding [ws/*before-delete* (fn [_] (when (= k @n) (throw (ex-info "killed" {}))) (swap! n inc))]
                       (ws/prune! root))))
        (is (= before (merge (bytes-of root cur) (bytes-of root prev))) (str "killed before delete " k))
        (is (= 103 (:t (ws/current root))))
        (ws/prune! root)
        (is (= reference (into {} (for [d ["kinds" "forecasts" "manifests"]] [d (files root d)])))
            (str "the rerun after a kill before delete " k " ends where an unbroken prune does"))))))

(deftest every-pruned-world-s-forecasts-stay-in-the-history
  (let [root (store (fresh-root) 100 101 102 103)]
    (ws/prune! root)
    (ws/prune! root)
    (let [h (ws/forecast-history root)]
      (is (= #{100 101 102 103} (set (map :t h))) "every world, pruned or kept")
      (is (= (* 4 (count kinds)) (count h)) "once each, however often it runs")
      (is (every? #(= (:sha256 %) (ws/sha256 (io/file root (:file %)))) h))
      (is (= [{:kind "coup" :origin 99 :p 0.1}]
             (read-string (slurp (io/file root (:file (first (filter #(and (= 100 (:t %)) (= "coup" (:kind %))) h))))))))
      (is (every? :manifest h)))))

(deftest what-cannot-be-kept-whole-is-refused-and-nothing-removed
  (let [refused? (fn [root & args]
                   (let [before (into {} (for [d ["kinds" "forecasts" "manifests"]] [d (files root d)]))]
                     (and (try (apply ws/prune! root args) false (catch Exception _ true))
                          (= before (into {} (for [d ["kinds" "forecasts" "manifests"]] [d (files root d)]))))))]
    (testing "no CURRENT"
      (let [root (store (fresh-root) 100 101 102)]
        (.delete (io/file root "CURRENT"))
        (is (refused? root))))
    (testing "a CURRENT naming no manifest"
      (let [root (store (fresh-root) 100 101 102)]
        (spit (io/file root "CURRENT") "manifests/nothing.edn")
        (is (refused? root))))
    (testing "a current world that doesn't check out"
      (let [root (store (fresh-root) 100 101 102)]
        (spit (io/file root (:file (get-in (ws/current root) [:kinds "coup"]))) "{}")
        (is (refused? root))))
    (testing "a previous world that doesn't check out"
      (let [root (store (fresh-root) 100 101 102)]
        (spit (io/file root (:file (get-in (ws/manifest root (manifest-at root 101)) [:kinds "coup"]))) "{}")
        (is (refused? root))))
    (testing "a current world that names no parent, unless the previous is given"
      (let [root (store (fresh-root) 100 101 102)
            legacy (read-string (slurp (io/file root (ws/current-path root))))]
        (spit (io/file root (ws/current-path root)) (pr-str (dissoc legacy :parent)))
        (is (refused? root))
        (is (= (manifest-at root 101) (:previous (ws/prune! root {:previous (manifest-at root 101)}))))))))

(deftest a-step-needs-its-reserve-of-free-disk
  (let [root (fresh-root)]
    (is (nil? (ws/check-reserve! root 0)))
    (is (thrown-with-msg? Exception #"free" (ws/check-reserve! root (* 1024 1024 1024 1024 1024))))))
