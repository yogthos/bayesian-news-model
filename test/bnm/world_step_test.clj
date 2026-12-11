(ns bnm.world-step-test
  (:require [bnm.benchmarks :as bm]
            [bnm.world :as w]
            [bnm.world-store]
            [bnm.world-step :as wst]
            [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing]]))

(defn- tmp-dir []
  (let [d (io/file (System/getProperty "java.io.tmpdir") (str "wst-" (System/nanoTime)))] (.mkdirs d) (str d)))

(deftest a-deferred-run's-outcomes-are-written-beside-its-forecasts-and-read-back
  (let [dir (tmp-dir)]
    (spit (str dir "/forecasts.tsv")
          (str "year\tAAA\t23999\t0.2\t\n" "year\tBBB\t23999\t0.1\t\n" "year\tCCC\t23999\t0.3\t\n" "year\tAAA\t24011\t0.4\t\n"))
    (wst/write-outcomes! dir [{:scale :year :place "AAA" :origin 23999 :y true :known-at 24030 :edition "e1"}
                              {:scale :year :place "BBB" :origin 23999 :y false :known-at 24030 :edition "e1"}
                              {:scale :year :place "CCC" :origin 23999 :known-at 24030}])
    (testing "the outcome log as scale, place, origin, label, known at; unresolvable entries left out"
      (is (= "year\tAAA\t23999\ttrue\t24030\nyear\tBBB\t23999\tfalse\t24030\n" (slurp (str dir "/outcomes.tsv")))))
    (testing "read-rows takes a row's label from outcomes.tsv when the run is deferred"
      (let [rows (bm/read-rows dir)]
        (is (= true (:y (first (rows [:year "AAA"])))))
        (is (nil? (:y (second (rows [:year "AAA"])))) "not yet resolved")
        (is (= false (:y (first (rows [:year "BBB"])))))
        (is (nil? (:y (first (rows [:year "CCC"])))) "unresolvable")))))

(deftest a-run-without-outcomes-reads-as-before
  (let [dir (tmp-dir)]
    (spit (str dir "/forecasts.tsv") "year\tAAA\t23999\t0.2\ttrue\nyear\tBBB\t23999\t0.1\t\n")
    (let [rows (bm/read-rows dir)]
      (is (= true (:y (first (rows [:year "AAA"])))))
      (is (nil? (:y (first (rows [:year "BBB"]))))))))

(deftest a-step-refuses-below-its-disk-reserve-and-writes-nothing
  (let [root (tmp-dir)]
    (binding [w/*reserve-bytes* (* 1024 1024 1024 1024 1024)]
      (doseq [[what f] [["step" #(w/step-kind! root 24000 "coup")]
                        ["migrate" #(w/migrate-kind! root "coup")]
                        ["transition" #(w/transition-kind! root 24000 "coup")]]]
        (is (thrown-with-msg? Exception #"reserve" (f)) what)))
    (is (empty? (.listFiles (io/file root))))))

(deftest prune-from-the-command-line
  (let [root (tmp-dir)
        e #(bnm.world-store/put-kind! root "coup" {:t % :st {}})]
    (doseq [t [100 101 102]] (bnm.world-store/commit! root {:t t} {"coup" (e t)}))
    (is (re-find #"kept .*102.* and .*101.*; removed 1 manifests, 0 notes, 1 kind files"
                 (with-out-str (wst/prune! root nil))))))

(deftest status-from-the-command-line
  (let [root (tmp-dir) dir (tmp-dir) gate (str (tmp-dir) "/usability-open.edn")]
    (doseq [[p text] {"data/raw/vintages/MANIFEST.tsv" "source\tversion\tpublished\tpath\tcountries\tyears\nvdem\tv11.1\t2021-04\tvdem/v11.1\t202\t1789-2020\n"
                      "data/slow/coverage.tsv" "coup\t2026-01\n"}]
      (io/make-parents (io/file dir p)) (spit (io/file dir p) text))
    (let [fp {:base :open :inputs (into {} (for [p ["data/raw/vintages/MANIFEST.tsv" "data/slow/coverage.tsv"]]
                                             [p (bnm.world-store/sha256 (io/file dir p))]))}]
      (spit gate (pr-str {:base :open :run "open-u24323" :from 2003 :to 2022 :family 13
                          :world {:manifest "manifests/24323-u.edn" :sha256 "dd" :fingerprint fp}
                          :kinds {"coup" {:grade "probabilities" :status :development-eligible}}}))
      (bnm.world-store/commit! root {:t 24320 :fingerprint fp} {"coup" (bnm.world-store/put-kind! root "coup" {:t 24320 :st {}})}))
    (is (re-find #"wrote status/24320-[0-9a-f]{64}\.edn for manifests/24320-.*: 1 kind development-eligible"
                 (with-out-str (wst/status! root gate dir))))
    (let [s (read-string (slurp (io/file root (bnm.world-store/status-path root (bnm.world-store/current-path root)))))]
      (is (= [{:source "vdem" :edition "v11.1" :published "2021-04" :through "2020"}
              {:source "catalogue" :kind "coup" :through "2026-01"}]
             (:freshness s))))))

(deftest a-finished-run-says-which-world-it-came-from
  (let [root (tmp-dir) fp {:code "abc" :inputs {"a.tsv" "11"}}]
    (bnm.world-store/commit! root {:t 7 :fingerprint fp} {"coup" (bnm.world-store/put-kind! root "coup" {:t 7 :st {}})})
    (let [cur (bnm.world-store/current-path root)]
      (is (= {:manifest cur :sha256 (bnm.world-store/sha256 (io/file root cur)) :fingerprint fp}
             (wst/provenance root))))))
