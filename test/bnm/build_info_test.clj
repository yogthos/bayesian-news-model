(ns bnm.build-info-test
  "A world is fingerprinted by the code and toolchain that built it. A
  built binary carries them from its build and never asks the machine it
  runs on; a checkout answers from git and deps.edn. Neither may pass for
  the other, and an identity that names no code, or uncommitted code, is
  refused."
  (:require [bnm.build-info :as bi]
            [clojure.test :refer [deftest is]]))

(def ^:private id {:code "f5e5bebf5c0fcef184224c4d9c9fc14e7b37e96b" :dirty false
                   :deps {'io.github.jlt-commons/augur "3a9e"} :jolt "jolt v0.8.34"})

(deftest a-binary-answers-from-its-build
  (is (= (assoc id :source :build)
         (bi/resolve-identity {:binary? true :resource (bi/build-info-text id) :checkout #(throw (ex-info "asked the checkout" {}))}))))

(deftest a-binary-without-its-build-info-refuses
  (is (thrown? Exception (bi/resolve-identity {:binary? true :resource nil :checkout (constantly id)}))
      "never the checkout's identity in its place"))

(deftest a-checkout-answers-from-git
  (is (= (assoc id :source :checkout) (bi/resolve-identity {:binary? false :resource nil :checkout (constantly id)}))))

(deftest build-info-is-deterministic
  (is (= (bi/build-info-text id) (bi/build-info-text (into {} (reverse (seq id))))))
  (is (= id (bi/read-build-info (bi/build-info-text id)))))

(deftest an-identity-naming-no-code-or-uncommitted-code-is-refused
  (is (nil? (bi/check! id false)))
  (doseq [bad [(assoc id :code "") (assoc id :code nil) (dissoc id :code) (assoc id :code "not-a-sha")]]
    (is (thrown? Exception (bi/check! bad false)) (pr-str (:code bad))))
  (is (thrown? Exception (bi/check! (assoc id :dirty true) false)))
  (is (nil? (bi/check! (assoc id :dirty true) true)) "unless development allows it")
  (is (thrown? Exception (bi/check! (assoc id :code "") true)) "never code it can't name"))

(deftest deps-pins-are-each-dependency's-version
  (is (= {'a/b "abc" 'c/d "1.2" 'e/f "../f"}
         (bi/deps-pins {'a/b {:git/sha "abc" :git/tag "v1"} 'c/d {:mvn/version "1.2"} 'e/f {:local/root "../f"}}))))
