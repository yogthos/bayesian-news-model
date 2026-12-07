(ns bnm.build-info
  "The code and toolchain a world is built with (docs/LIBRARY.md). A built
  binary carries them in bnm/build-info.edn, written by
  tools/bnm/build_binary.clj when it builds, and answers only from it: a
  binary that lacks it refuses, rather than ask the machine it runs on,
  which has no checkout and maybe another jolt. Run from a checkout, they
  come from git, deps.edn and the installed jolt.

    {:code <commit> :dirty <checkout differs from it> :deps {lib pin} :jolt <version>}"
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.java.shell :as sh]
            [clojure.string :as str]
            [jolt.host]))

(def resource-name "bnm/build-info.edn")

(def model-paths
  "What the code of a world is: a checkout that differs from its commit
  here is dirty."
  ["src" "tools" "resources" "deps.edn"])

(defn deps-pins
  "{lib pin} of a deps map: a git dependency's sha, a maven one's version, a
  local one's root."
  [deps]
  (into (sorted-map)
        (for [[lib coord] deps]
          [lib (or (:git/sha coord) (:mvn/version coord) (:local/root coord))])))

(defn checkout
  "The identity of the checkout in the working directory."
  []
  (let [git #(str/trim (str (:out (apply sh/sh "git" %&))))]
    {:code (git "rev-parse" "HEAD")
     :dirty (boolean (seq (apply git "status" "--porcelain" "--" model-paths)))
     :deps (deps-pins (:deps (edn/read-string (slurp "deps.edn"))))
     :jolt (str/trim (str (:out (sh/sh "jolt" "--version"))))}))

(defn build-info-text
  "`id` as build-info.edn holds it: the same identity, the same bytes."
  [id]
  (pr-str (into (sorted-map) (update (select-keys id [:code :dirty :deps :jolt]) :deps #(into (sorted-map) %)))))

(defn read-build-info [text] (edn/read-string text))

(defn binary?
  "Whether this is a built binary: one carries its resources embedded."
  []
  (boolean (seq (jolt.host/embedded-resource-names))))

(defn resolve-identity
  "The identity from `resource` (build-info.edn's text, or nil) when
  `binary?`, else from `(checkout)`, with its :source. A binary without its
  build-info refuses."
  [{:keys [binary? resource checkout]}]
  (if binary?
    (if resource
      (assoc (read-build-info resource) :source :build)
      (throw (ex-info (str "bnm.build-info: this binary carries no " resource-name "; build it with tools/bnm/build_binary.clj") {})))
    (assoc (checkout) :source :checkout)))

(defn build-identity
  "This program's identity: its build's when a built binary, else its checkout's."
  []
  (resolve-identity {:binary? (binary?)
                     :resource (some-> (io/resource resource-name) slurp)
                     :checkout checkout}))

(defn check!
  "Refuses an identity whose code is not a commit, or, unless `allow-dirty?`,
  a checkout that differed from its commit: neither could be built again."
  [id allow-dirty?]
  (when-not (and (string? (:code id)) (re-matches #"[0-9a-f]{40}" (:code id)))
    (throw (ex-info (str "bnm.build-info: no commit names this code (" (pr-str (:code id)) ")") {:code (:code id)})))
  (when (and (:dirty id) (not allow-dirty?))
    (throw (ex-info "bnm.build-info: the code differs from its commit; commit first" {:code (:code id)}))))

(defn -main
  "Prints this program's identity: `jolt -M -m bnm.build-info`, or a binary
  built from this namespace."
  []
  (prn (build-identity)))
