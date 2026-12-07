(ns bnm.build-binary
  "Builds a binary that carries its own identity (bnm.build-info): writes
  the checkout's to target/build-info/bnm/build-info.edn, outside every
  path whose change makes the checkout dirty, then builds with the
  :release alias, which embeds it beside resources/.

    jolt -A:tools -M -m bnm.build-binary NS OUT     ; e.g. bnm.world-step bin/world-step

  Refuses a checkout that differs from its commit unless
  BNM_WORLD_ALLOW_DIRTY=true."
  (:require [bnm.build-info :as bi]
            [clojure.java.io :as io]
            [clojure.java.shell :as sh]))

(def info-file "target/build-info/bnm/build-info.edn")

(defn write-info!
  "Writes the checkout's identity where the :release build embeds it; returns it."
  []
  (let [id (bi/checkout)]
    (bi/check! id (= "true" (System/getenv "BNM_WORLD_ALLOW_DIRTY")))
    (io/make-parents info-file)
    (spit info-file (bi/build-info-text id))
    id))

(defn -main [ns out]
  (let [id (write-info!)
        r (sh/sh "jolt" "-A:tools:release" "build" "-m" ns "-o" out)]
    (print (:out r)) (binding [*out* *err*] (print (:err r)))
    (println "built" out "from" (:code id) (if (:dirty id) "(dirty)" ""))
    (shutdown-agents)
    (System/exit (:exit r))))
