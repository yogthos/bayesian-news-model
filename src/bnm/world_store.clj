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

(defn- shasum
  "The hex SHA-256 the system's shasum (or sha256sum) gives for `args`,
  refusing with `what` named when neither can."
  [what & args]
  (let [r (apply sh/sh "shasum" "-a" "256" args)
        r (if (zero? (:exit r)) r (apply sh/sh "sha256sum" args))]
    (when-not (zero? (:exit r)) (throw (ex-info (str "bnm.world-store: cannot hash " what) r)))
    (first (str/split (:out r) #"\s+"))))

(defn sha256
  "The SHA-256 of the file at `path`, in hex, by the system's shasum (or
  sha256sum); bnm.ledger hashes its large files with it."
  [path]
  (shasum path (str path)))

(defn sha256-text
  "The SHA-256 of string `s` (UTF-8), in hex, by the system's shasum (or
  sha256sum)."
  [s]
  (shasum "text" :in s))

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

(defn current-path
  "The current manifest's path under `root`, or nil."
  [root]
  (let [f (io/file root "CURRENT")]
    (when (.exists f) (str/trim (slurp f)))))

(defn put-status!
  "Writes a world's status sidecar to status/<t>-<sha256>.edn, named by its
  content. Its path under `root`."
  [root t data]
  (:file (write-addressed! root "status" (str t "-") (fn [f x] (spit f (pr-str x))) data)))

(defn commit!
  "Makes the world of `meta` ({:t ...} and what the world was built on) and
  `entries` ({kind entry}, from put-kind!) current, once every kind file
  checks out against its hash: the manifest is written, naming the world
  it replaces as :parent, then CURRENT replaced. Returns the manifest.

  With `:status`, a function of the new manifest's path and the manifest,
  its result is written as the world's status sidecar (bnm.world-status)
  after the manifest and before CURRENT moves: a status that cannot be made
  commits nothing, and the last world and its status stay current."
  ([root meta entries] (commit! root meta entries nil))
  ([root meta entries {:keys [status]}]
  (doseq [[k e] entries] (check-entry! root k e))
  (let [parent (current-path root)
        m (cond-> (assoc meta :format 1 :kinds (into (sorted-map) entries)) parent (assoc :parent parent))
        {:keys [file]} (write-addressed! root "manifests" (str (:t meta) "-")
                                         (fn [f x] (spit f (pr-str x))) m)
        _ (when status (put-status! root (:t meta) (status file m)))
        tmp (io/file root (str "CURRENT.tmp-" (java.util.UUID/randomUUID)))]
    (spit tmp file)
    (sync! tmp)
    (move! tmp (io/file root "CURRENT"))
    m)))

(defn- statuses
  "Each status file under root/status as [file data], data nil unless the
  file is named <t>-<sha256>.edn by its content and reads as a map."
  [root]
  (for [f (or (seq (.listFiles (io/file root "status"))) [])
        :let [[_ h] (re-matches #"\d+-([0-9a-f]{64})\.edn" (.getName f))]]
    [f (when (and h (= h (sha256 f)))
         (let [x (try (read-string (slurp f)) (catch Throwable _ nil))] (when (map? x) x)))]))

(defn status-path
  "The path under `root` of the status sidecar of the world at manifest
  `path`: a file named by its content whose :manifest is `path`; nil when
  none is."
  [root path]
  (some (fn [[f x]] (when (= path (:manifest x)) (str "status/" (.getName f)))) (statuses root)))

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
    (doseq [dir ["kinds" "forecasts" "status"]
            f (.listFiles (io/file root dir))
            :let [p (str dir "/" (.getName f))]
            :when (not (contains? named p))]
      (.delete f))
    (doseq [dir ["kinds" "forecasts"] :when (.exists (io/file root dir))] (sync! (io/file root dir)))
    nil))

(def ^:dynamic *before-delete*
  "Called with each file prune! is about to delete; the tests kill it here."
  (fn [_]))

(defn- delete! [^java.io.File f] (*before-delete* f) (.delete f))

(defn- listed [root dir] (or (seq (.listFiles (io/file root dir))) []))

(defn- read-edn [f] (try (read-string (slurp f)) (catch Throwable _ nil)))

(defn- notes
  "Each staged step's note under root/staging, as [file note], the note nil
  when it cannot be read."
  [root]
  (for [d (listed root "staging") :when (.isDirectory d)
        f (.listFiles d) :when (str/ends-with? (.getName f) ".edn")]
    [f (read-edn f)]))

(defn- note-base [n] (or (:base n) (:migrates n) (:transitions n)))

(def ^:private history-file "history.edn")

(defn forecast-history
  "Every forecast file any world of this store has named, one entry each:
  {:manifest :t :kind :file :sha256}. prune! records a world here before it
  removes the world's manifest, and never removes a forecast file."
  [root]
  (let [f (io/file root history-file)]
    (if (.exists f)
      (->> (str/split-lines (slurp f))
           (keep #(try (read-string %) (catch Throwable _ nil)))   ; a line a kill cut short
           (filter map?)
           distinct vec)
      [])))

(defn- record-history!
  "Appends each manifest's forecast entries not in the history yet."
  [root]
  (let [have (set (forecast-history root))
        new (for [p (manifests root)
                  :let [m (read-edn (io/file root p))] :when (map? m)
                  [k e] (:kinds m) :let [fe (:forecast e)] :when fe
                  :let [h {:manifest p :t (:t m) :kind k :file (:file fe) :sha256 (:sha256 fe)}]
                  :when (not (contains? have h))]
              h)]
    (when (seq new)
      (let [f (io/file root history-file)]
        (spit f (apply str (map #(str (pr-str %) "\n") new)) :append true)
        (sync! f)))))

(defn prune!
  "Keeps the current world, the world before it (the current manifest's
  :parent, or `previous` for a manifest older than parents) and every
  forecast file, recorded in forecast-history first; removes the other
  manifests, then staged notes no step from the current world left, then
  the kind files neither kept world nor a live note names, temporary files
  included, and the status sidecars of worlds neither kept nor in the
  forecast history (a commit that died after writing one). Refuses,
  removing nothing, unless both worlds check out. A kill
  anywhere leaves both loadable, and a rerun finishes the job. Not to run
  beside a step or commit. Counts what it removed."
  ([root] (prune! root {}))
  ([root {:keys [previous]}]
   (let [cur (or (current-path root) (throw (ex-info "bnm.world-store: no CURRENT; nothing pruned" {:root (str root)})))
         m (manifest root cur)
         parent (:parent m)
         _ (when (and parent previous (not= parent previous))
             (throw (ex-info (str "bnm.world-store: the current world's parent is " parent ", not " previous "; nothing pruned") {})))
         prev (or parent previous
                  (when-not (= [cur] (manifests root))
                    (throw (ex-info "bnm.world-store: the current world names no parent; give the previous world. Nothing pruned" {:current cur}))))
         _ (when prev (manifest root prev))
         kept (set (remove nil? [cur prev]))
         _ (record-history! root)
         staged (notes root)
         live (filter (fn [[_ n]] (and n (= cur (note-base n)))) staged)
         dead (remove (set live) staged)
         old (remove kept (manifests root))]
     (doseq [p old] (delete! (io/file root p)))
     (sync! (io/file root "manifests"))
     (doseq [[f _] dead] (delete! f))
     (doseq [d (listed root "staging") :when (and (.isDirectory d) (empty? (.listFiles d)))] (.delete d))
     (let [named (set (concat (for [p kept [_ e] (:kinds (manifest root p))] (:file e))
                              (for [[_ n] live :let [f (get-in n [:entry :file])] :when f] f)))
           gone (for [f (listed root "kinds") :when (not (contains? named (str "kinds/" (.getName f))))] f)
           tmps (for [f (listed root "forecasts") :when (str/starts-with? (.getName f) ".tmp-")] f)
           remembered (into kept (map :manifest (forecast-history root)))
           _ (doseq [[f x] (statuses root) :when (not (contains? remembered (:manifest x)))] (delete! f))
           n (count (doall (for [f (concat gone tmps)] (delete! f))))]
       (doseq [dir ["kinds" "forecasts"] :when (.exists (io/file root dir))] (sync! (io/file root dir)))
       {:current cur :previous prev :manifests (count old) :notes (count dead) :kinds n}))))

(defn check-reserve!
  "Refuses when the disk under `root` (or its nearest existing parent) has
  fewer than `bytes` free, by df."
  [root bytes]
  (let [dir (loop [f (.getAbsoluteFile (io/file root))] (if (or (.exists f) (nil? (.getParentFile f))) f (recur (.getParentFile f))))
        r (sh/sh "df" "-Pk" (str dir))
        free (when (zero? (:exit r))
               (some-> (second (str/split-lines (:out r))) (str/split #"\s+") (nth 3 nil) parse-long (* 1024)))]
    (when-not free (throw (ex-info (str "bnm.world-store: cannot read the free space under " root) r)))
    (when (< (long free) (long bytes))
      (throw (ex-info (str "bnm.world-store: " free " bytes free under " root ", below the reserve of " bytes)
                      {:free free :reserve bytes})))))
