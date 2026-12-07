(ns bnm.world-step-test
  "A world is committed only when every kind stepped from the same world,
  to the same month, built from the same code, toolchain, inputs and
  command: a step of several hours must not mix two checkouts or two
  editions of a file."
  (:require [bnm.world-step :as wstep]
            [bnm.world-store :as ws]
            [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing]]))

(def ^:private kinds ["coup" "war_onset"])

(def ^:private fp {:code "abc" :toolchain {:jolt "jolt v0.8.33"} :inputs {"data/slow/series.tsv" "11"} :command ["--out" "x"]})

(defn- fresh-root []
  (let [f (java.io.File/createTempFile "world" "")] (.delete f) (.mkdirs f) (str f)))

(defn- stage! [root t kind fingerprint]
  (let [e (ws/put-kind! root kind {:t t :st {:kind kind}})]
    (wstep/write-note! root {:t t :kind kind :base (ws/current-path root) :entry e :fingerprint fingerprint})))

(deftest a-world-of-one-build-is-committed-with-its-fingerprint
  (let [root (fresh-root)]
    (doseq [k kinds] (stage! root 5 k fp))
    (wstep/commit! root 5 kinds)
    (is (= 5 (:t (ws/current root))))
    (is (= fp (:fingerprint (ws/current root))) "the manifest records what the world was built from")))

(deftest kinds-built-from-different-builds-are-not-committed
  (doseq [[what other] {"code" (assoc fp :code "def")
                        "an input" (assoc-in fp [:inputs "data/slow/series.tsv"] "22")
                        "the toolchain" (assoc-in fp [:toolchain :jolt] "jolt v0.8.34")
                        "the command" (assoc fp :command ["--out" "y"])}]
    (let [root (fresh-root)]
      (doseq [k kinds] (stage! root 4 k fp))
      (wstep/commit! root 4 kinds)
      (stage! root 5 "coup" fp)
      (stage! root 5 "war_onset" other)
      (is (thrown? Exception (wstep/commit! root 5 kinds)) (str "a kind built from other " what))
      (is (= 4 (:t (ws/current root))) "and the last world stays current"))))

(deftest a-note-must-be-the-kind-its-file-names
  (let [root (fresh-root)]
    (doseq [k kinds] (stage! root 5 k fp))
    (spit (io/file root "staging" "5" "coup.edn")
          (pr-str (assoc (read-string (slurp (io/file root "staging" "5" "coup.edn"))) :kind "war_onset")))
    (is (thrown? Exception (wstep/commit! root 5 kinds)))
    (is (nil? (ws/current root)))))

(deftest every-kind-must-have-stepped
  (let [root (fresh-root)]
    (stage! root 5 "coup" fp)
    (is (thrown? Exception (wstep/commit! root 5 kinds)))))

(deftest a-step-from-a-world-built-otherwise-is-refused
  ;; moving a world to new code or inputs is an explicit migration, never a step
  (let [root (fresh-root)]
    (doseq [k kinds] (stage! root 4 k fp))
    (wstep/commit! root 4 kinds)
    (is (nil? (wstep/check-base! (ws/current root) fp)) "the same build steps on")
    (is (thrown? Exception (wstep/check-base! (ws/current root) (assoc fp :code "def"))))
    (is (thrown? Exception (wstep/check-base! (ws/current root) (assoc-in fp [:inputs "data/slow/series.tsv"] "22"))))
    (is (nil? (wstep/check-base! nil fp)) "a first world has no base")
    (is (= 4 (:t (ws/current root))) "nothing changed")))

(deftest a-checkout-that-differs-from-its-commit-is-refused
  (is (nil? (wstep/check-clean! fp false)))
  (is (thrown? Exception (wstep/check-clean! (assoc fp :dirty true) false)) "its fingerprint says nothing reproducible")
  (is (nil? (wstep/check-clean! (assoc fp :dirty true) true)) "unless development says so"))
