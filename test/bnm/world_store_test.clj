(ns bnm.world-store-test
  "A world is committed whole or not at all: kind states go to immutable,
  content-addressed files, and only writing the manifest pointer last makes
  a new world current. A step that dies anywhere before that leaves the
  last world loadable, intact."
  (:require [bnm.world-store :as ws]
            [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing]]))

(defn- fresh-root []
  (let [f (java.io.File/createTempFile "world" "")]
    (.delete f) (.mkdirs f) (str f)))

(def ^:private kinds ["coup" "war_onset" "banking_crisis"])

(defn- state [kind t] {:t t :st {:book (sorted-map t {:p 0.1}) :kind kind} :forecasts [[kind t 0.25]]})

(defn- commit-world! [root t]
  (ws/commit! root {:t t :code "abc" :toolchain "jolt v0.8.33"}
              (into {} (for [k kinds] [k (ws/put-kind! root k (state k t))]))))

(defn- loads-as [root t]
  (let [m (ws/current root)]
    (and (= t (:t m))
         (every? (fn [k] (= (state k t) (ws/read-kind root m k))) kinds))))

(deftest a-committed-world-is-current-and-reads-back
  (let [root (fresh-root)]
    (is (nil? (ws/current root)) "an empty store has no world")
    (commit-world! root 100)
    (is (loads-as root 100))
    (commit-world! root 101)
    (is (loads-as root 101) "the newer world")))

(deftest a-step-that-dies-before-its-commit-leaves-the-last-world
  (doseq [written (range (inc (count kinds)))]
    (let [root (fresh-root)]
      (commit-world! root 100)
      ;; the next step writes some kinds, then dies before committing
      (doseq [k (take written kinds)] (ws/put-kind! root k (state k 101)))
      (is (loads-as root 100) (str "after " written " of the next world's kinds were written")))))

(deftest a-kind-file-is-never-overwritten
  (let [root (fresh-root)
        e (ws/put-kind! root "coup" (state "coup" 100))
        f (io/file root (:file e))
        before (.lastModified f)]
    (Thread/sleep 1100)
    (is (= e (ws/put-kind! root "coup" (state "coup" 100))) "the same state is the same file")
    (is (= before (.lastModified f)) "and it isn't rewritten")
    (is (not= (:file e) (:file (ws/put-kind! root "coup" (state "coup" 101)))) "a new state is a new file")))

(deftest what-does-not-check-out-is-refused
  (testing "a manifest that doesn't parse"
    (let [root (fresh-root)]
      (commit-world! root 100)
      (spit (io/file root (ws/current-path root)) "{:t 1")
      (is (thrown? Exception (ws/current root)))))
  (testing "a kind file missing"
    (let [root (fresh-root)
          m (do (commit-world! root 100) (ws/current root))]
      (.delete (io/file root (get-in m [:kinds "coup" :file])))
      (is (thrown? Exception (ws/current root)))))
  (testing "a kind file changed on disk"
    (let [root (fresh-root)
          m (do (commit-world! root 100) (ws/current root))
          f (io/file root (get-in m [:kinds "coup" :file]))]
      (spit f (str (slurp f) " "))
      (is (thrown? Exception (ws/read-kind root m "coup")))))
  (testing "a kind at another origin than its world's"
    (let [root (fresh-root)]
      (ws/commit! root {:t 100} {"coup" (ws/put-kind! root "coup" (state "coup" 99))})
      (is (thrown? Exception (ws/read-kind root (ws/current root) "coup")))))
  (testing "a commit naming a kind file that isn't there"
    (let [root (fresh-root)]
      (is (thrown? Exception (ws/commit! root {:t 1} {"coup" {:file "kinds/none.edn" :sha256 "00"}})))
      (is (nil? (ws/current root)) "and nothing became current"))))

(deftest old-generations-are-cleaned-only-when-asked
  (let [root (fresh-root)]
    (doseq [t [100 101 102]] (commit-world! root t))
    (ws/put-kind! root "coup" (state "coup" 103))   ; an orphan from a step that died
    (let [files #(set (map str (file-seq (io/file root "kinds"))))
          before (files)]
      (ws/clean! root 2)
      (is (loads-as root 102))
      (is (= 101 (:t (ws/manifest root (second (ws/manifests root))))) "the world before is kept")
      (is (< (count (files)) (count before)) "the oldest world and the orphan are gone"))))

(deftest forecast-files-are-kept-with-their-world-and-cleaned-with-it
  (let [root (fresh-root)
        world! (fn [t] (ws/commit! root {:t t}
                                   {"coup" (assoc (ws/put-kind! root "coup" (state "coup" t))
                                                  :forecast (ws/put-forecast! root "coup" [{:origin (dec t) :p 0.1}]))}))]
    (doseq [t [100 101 102]] (world! t))
    (ws/put-forecast! root "coup" [{:origin 102 :p 0.9}])   ; from a step that died
    (ws/clean! root 1)
    (is (= [{:origin 101 :p 0.1}] (ws/read-forecast root (ws/current root) "coup")))
    (is (= 1 (count (.listFiles (io/file root "forecasts")))) "the older worlds' and the orphan are gone")))

(deftest text-is-hashed-as-its-utf-8-bytes
  (is (= "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad" (ws/sha256-text "abc"))))
