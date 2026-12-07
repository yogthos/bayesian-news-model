(ns bnm.world-store
  "Worlds kept on disk, committed whole or not at all (docs/LIBRARY.md).

    root/kinds/<sha256>.edn          a kind's state, written once, never changed
    root/forecasts/<sha256>.edn      a kind's latest forecasts beside it, likewise
    root/manifests/<t>-<sha256>.edn  a world: its origin, code, toolchain,
                                     inputs, and each kind's file and hash
    root/CURRENT                     the current manifest's path

  A step writes each kind's new state to a new file, named by its content,
  then the manifest, then replaces CURRENT, each written to a temporary
  file, synced, and renamed into place, the directory synced after. Until
  CURRENT is replaced the last world is current and every file it names
  untouched, so a step that dies anywhere leaves it loadable: never a world
  of kinds at different origins. clean! removes what no kept world names."
  (:require [bnm.snapshot :as snap]
            [clojure.java.io :as io]
            [clojure.java.shell :as sh]
            [clojure.string :as str]
            [jolt.ffi :as ffi]))

(def ^:private c-open (ffi/foreign-fn "open" [:string :int] :int))
(def ^:private c-fsync (ffi/foreign-fn "fsync" [:int] :int))
(def ^:private c-close (ffi/foreign-fn "close" [:int] :int))

(defn- sync!
  "Flushes the file or directory at `path` to the disk."
  [path]
  (let [fd (c-open (str path) 0)]
    (when (neg? (long fd)) (throw (ex-info (str "bnm.world-store: cannot open " path " to sync") {:path (str path)})))
    (try (when-not (zero? (long (c-fsync fd)))
           (throw (ex-info (str "bnm.world-store: fsync failed on " path) {:path (str path)})))
         (finally (c-close fd)))))

(defn sha256
  "The SHA-256 of the file at `path`, in hex, by the system's shasum (or
  sha256sum); bnm.ledger hashes its large files with it."
  [path]
  (let [r (sh/sh "shasum" "-a" "256" (str path))
        r (if (zero? (:exit r)) r (sh/sh "sha256sum" (str path)))]
    (when-not (zero? (:exit r)) (throw (ex-info (str "bnm.world-store: cannot hash " path) r)))
    (first (str/split (:out r) #"\s+"))))

(defn sha256-text
  "The SHA-256 of string `s` (UTF-8), in hex, by the system's shasum (or
  sha256sum)."
  [s]
  (let [r (sh/sh "shasum" "-a" "256" :in s)
        r (if (zero? (:exit r)) r (sh/sh "sha256sum" :in s))]
    (when-not (zero? (:exit r)) (throw (ex-info "bnm.world-store: cannot hash text" r)))
    (first (str/split (:out r) #"\s+"))))

(defn- move! [^java.io.File from ^java.io.File to]
  (java.nio.file.Files/move (.toPath from) (.toPath to)
                            (into-array java.nio.file.CopyOption [java.nio.file.StandardCopyOption/ATOMIC_MOVE]))
  (sync! (.getParentFile to)))

(defn- write-addressed!
  "Writes `x` with `write` to dir/<prefix><sha256>.edn, named by its content:
  to a temporary file, synced, hashed, then renamed, unless a file of that
  content is there already, which is left as it is. Its path under `root`."
  [root dir prefix write x]
  (let [d (io/file root dir)
        _ (.mkdirs d)
        tmp (io/file d (str ".tmp-" (java.util.UUID/randomUUID)))]
    (try
      (write tmp x)
      (sync! tmp)
      (let [h (sha256 tmp)
            name (str prefix h ".edn")
            to (io/file d name)]
        (if (.exists to) (.delete tmp) (move! tmp to))
        {:file (str dir "/" name) :sha256 h :bytes (.length to)})
      (finally (when (.exists tmp) (.delete tmp))))))

(defn put-kind!
  "Writes a kind's state data (bnm.snapshot/state->data) to its own file,
  never one a world already names. Its entry for commit!: {:file :sha256 :bytes}."
  [root _kind data]
  (write-addressed! root "kinds" "" (fn [f x] (snap/write-file! f x)) data))

(defn put-forecast!
  "Writes a kind's latest forecast rows to their own file, named by content,
  for its world's entry: {:file :sha256 :bytes}. Visible only once a
  committed manifest names it beside the kind's state."
  [root _kind rows]
  (write-addressed! root "forecasts" "" (fn [f x] (spit f (pr-str x))) (vec rows)))

(defn- check-file! [root kind what {:keys [file sha256] :as e}]
  (let [f (io/file root (str file))]
    (when-not (.exists f)
      (throw (ex-info (str "bnm.world-store: " kind "'s " what " " file " is missing") {:kind kind :entry e})))
    (when-not (= sha256 (bnm.world-store/sha256 f))
      (throw (ex-info (str "bnm.world-store: " kind "'s " what " " file " does not match its hash") {:kind kind :entry e})))))

(defn- check-entry! [root kind e]
  (check-file! root kind "state" e)
  (when-let [fe (:forecast e)] (check-file! root kind "forecast" fe)))

(defn commit!
  "Makes the world of `meta` ({:t ...} and what the world was built on) and
  `entries` ({kind entry}, from put-kind!) current, once every kind file
  checks out against its hash: the manifest is written, then CURRENT
  replaced. Returns the manifest."
  [root meta entries]
  (doseq [[k e] entries] (check-entry! root k e))
  (let [m (assoc meta :format 1 :kinds (into (sorted-map) entries))
        {:keys [file]} (write-addressed! root "manifests" (str (:t meta) "-")
                                         (fn [f x] (spit f (pr-str x))) m)
        tmp (io/file root (str "CURRENT.tmp-" (java.util.UUID/randomUUID)))]
    (spit tmp file)
    (sync! tmp)
    (move! tmp (io/file root "CURRENT"))
    m))

(defn current-path
  "The current manifest's path under `root`, or nil."
  [root]
  (let [f (io/file root "CURRENT")]
    (when (.exists f) (str/trim (slurp f)))))

(defn manifest
  "The manifest at `path` under `root`, every kind file it names checked
  against its hash."
  [root path]
  (let [m (try (read-string (slurp (io/file root path)))
               (catch Throwable e
                 (throw (ex-info (str "bnm.world-store: the manifest " path " cannot be read") {:path path} e))))]
    (when-not (and (map? m) (= 1 (:format m)) (map? (:kinds m)))
      (throw (ex-info (str "bnm.world-store: " path " is not a world manifest") {:path path})))
    (doseq [[k e] (:kinds m)] (check-entry! root k e))
    m))

(defn current
  "The current world's manifest, checked, or nil when none was committed."
  [root]
  (when-let [p (current-path root)] (manifest root p)))

(defn read-kind
  "Kind `kind`'s state data in world `m`, checked against its hash and its
  world's origin."
  [root m kind]
  (let [e (or (get-in m [:kinds kind]) (throw (ex-info (str "bnm.world-store: no " kind " in this world") {:kind kind})))]
    (check-entry! root kind e)
    (let [data (snap/read-file (io/file root (:file e)))]
      (when-not (= (:t m) (:t data))
        (throw (ex-info (str "bnm.world-store: " kind " is at " (:t data) ", its world at " (:t m)) {:kind kind})))
      data)))

(defn read-forecast
  "Kind `kind`'s latest forecast rows in world `m`, checked against their
  hash; refuses a world that holds none for it."
  [root m kind]
  (let [e (or (get-in m [:kinds kind :forecast])
              (throw (ex-info (str "bnm.world-store: this world holds no forecasts for " kind) {:kind kind})))]
    (check-file! root kind "forecast" e)
    (read-string (slurp (io/file root (:file e))))))

(defn manifests
  "The manifests' paths under `root`, newest origin first."
  [root]
  (->> (.listFiles (io/file root "manifests"))
       (remove #(str/starts-with? (.getName %) "."))
       (sort-by (fn [f] [(- (parse-long (first (str/split (.getName f) #"-")))) (.getName f)]))
       (mapv #(str "manifests/" (.getName %)))))

(defn clean!
  "Removes every manifest but the newest `keep` (the current always among
  them) and every kind file none of those names, temporary files left by a
  step that died included."
  [root keep]
  (let [cur (current-path root)
        kept (distinct (cons cur (take keep (manifests root))))
        named (set (for [p kept [_ e] (:kinds (read-string (slurp (io/file root p))))
                         f [(:file e) (:file (:forecast e))] :when f] f))]
    (doseq [p (manifests root) :when (not (some #{p} kept))] (.delete (io/file root p)))
    (doseq [dir ["kinds" "forecasts"]
            f (.listFiles (io/file root dir))
            :let [p (str dir "/" (.getName f))]
            :when (not (contains? named p))]
      (.delete f))
    (doseq [dir ["kinds" "forecasts"] :when (.exists (io/file root dir))] (sync! (io/file root dir)))
    nil))
