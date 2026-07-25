(ns donut.build
  "One build.clj, shared across every donut-party library, so there's no
  per-repo build.clj to hand-copy (and let drift -- several donut-party
  repos' build.clj files declare the wrong `lib` symbol, clearly
  copy-pasted from a different repo and never updated).

  A repo using this needs no build.clj file at all. Its `:build` alias
  just points :ns-default at this namespace:

    :build {:deps       {io.github.donut-party/framework-build
                          {:git/tag \"...\" :git/sha \"...\"}}
            :ns-default donut.build}

  and its deps.edn carries the repo-specific data that would otherwise
  have been hand-written into build.clj, under a :donut/lib key:

    :donut/lib {:name            party.donut/compose
                :description     \"compose data\"
                :github          \"donut-party/compose\"
                :version-prefix  \"0.0\"}

  (Clojure CLI ignores unrecognized top-level deps.edn keys, so this is
  safe -- it's invisible to everything except this namespace.)

  Then: `clojure -T:build jar`, `clojure -T:build install`,
  `clojure -T:build deploy`."
  (:require
   [clojure.edn :as edn]
   [clojure.tools.build.api :as b]
   [deps-deploy.deps-deploy :as dd]))

(defn- project-config
  "Reads :donut/lib out of the calling repo's own deps.edn. Relies on
  `clojure -T:build` running with the calling repo as the working
  directory, same as tools.build's own
  (b/create-basis {:project \"deps.edn\"}) already assumes."
  []
  (or (-> (slurp "deps.edn") edn/read-string :donut/lib)
      (throw (ex-info "deps.edn is missing a :donut/lib config map -- see donut.build's docstring" {}))))

(defn- pom-data
  [{:keys [description github version]}]
  (let [url (str "https://github.com/" github)]
    [[:description description]
     [:url url]
     [:licenses
      [:license
       [:name "MIT"]
       [:url "https://opensource.org/license/mit/"]]]
     [:developers
      [:developer
       [:name "Daniel Higginbotham"]]]
     [:scm
      [:url url]
      [:connection (str "scm:git:" url ".git")]
      [:developerConnection (str "scm:git:ssh:git@github.com:" github ".git")]
      [:tag (str "v" version)]]]))

(defn- jar-opts
  [opts]
  (let [{:keys [name version-prefix] :as config} (project-config)
        version   (format "%s.%s" version-prefix (b/git-count-revs nil))
        class-dir "target/classes"
        src-dirs  ["src" "resources"]]
    (merge
     {:lib       name
      :version   version
      :jar-file  (format "target/%s-%s.jar" name version)
      :basis     (b/create-basis {:project "deps.edn"})
      :class-dir class-dir
      :target    "target"
      :src-dirs  src-dirs
      :pom-data  (pom-data (assoc config :version version))}
     opts)))

(defn jar
  "Build a jar."
  [opts]
  (let [opts (jar-opts opts)]
    (b/delete {:path "target"})
    (b/write-pom opts)
    (b/copy-dir {:src-dirs (:src-dirs opts) :target-dir (:class-dir opts)})
    (b/jar opts)
    opts))

(defn install
  "Build and install the jar to the local .m2 repo. Prints the installed
  version, so scripts driving this (e.g. project-management's
  rebuild-test-app) can capture it from stdout."
  [opts]
  (let [opts (jar opts)]
    (b/install opts)
    (println (:version opts))
    opts))

(defn deploy
  "Build and deploy the jar to Clojars."
  [opts]
  (let [opts (jar opts)]
    (dd/deploy {:installer :remote
                :artifact  (b/resolve-path (:jar-file opts))
                :pom-file  (b/pom-path (select-keys opts [:lib :class-dir]))})
    opts))
