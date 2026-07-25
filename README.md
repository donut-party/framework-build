# framework-build

One `build.clj`, shared across every donut-party Clojure library, so
building/installing/deploying a jar doesn't mean hand-copying (and letting
drift) the same ~60 lines of `tools.build` boilerplate into every repo.

## Usage

A repo using this needs **no `build.clj` file at all**. Point its `:build`
alias at this namespace:

```clojure
:build {:deps       {io.github.donut-party/framework-build
                      {:git/tag "v1" :git/sha "..."}}
        :ns-default donut.build}
```

and add the data that would otherwise have been hand-written into
`build.clj` as a `:donut/lib` key at the top level of that repo's own
`deps.edn`:

```clojure
:donut/lib {:name           party.donut/compose
            :description    "compose data"
            :github         "donut-party/compose"
            :version-prefix "0.0"}
```

(The Clojure CLI ignores unrecognized top-level `deps.edn` keys, so this is
invisible to everything except `donut.build`.)

Then:

```
clojure -T:build jar      # build target/<lib>-<version>.jar
clojure -T:build install  # build + install to ~/.m2
clojure -T:build deploy   # build + deploy to Clojars
```

Version is `<version-prefix>.<git commit count>`, matching the scheme
donut-party libraries already use.

## Why

Several donut-party repos' `build.clj` files declare the **wrong** `lib`
symbol -- clearly copy-pasted from a different repo's `build.clj` and never
updated. A shared, data-driven `build.clj` removes the boilerplate that
causes that class of bug: there's no Clojure code left to copy and forget to
edit, just a small data map.

See project-management's `plans/framework-build/` for migration status.
