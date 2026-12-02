REPO: vaadin/flow
PREFIX: PiT 25.4:
TITLE: After a production build the dev loop keeps serving the stylesheet that build bundled, and apply says the change is in place
---
### Description

Not new in 25.4: 25.3.7 does the same.

In production mode `TaskProcessStylesheetCss` rewrites the `@StyleSheet` files inside `target/classes/META-INF/resources` in place, with their `@import`s inlined and minified. `styles.css` with `@import url("box.css");` becomes `.box{color: red}` in `target/classes`.

If that build runs while the dev loop is running, or before the dev loop is started again on the same `target`, the dev loop never brings the source `styles.css` back:

- An edit to `box.css` and `apply` prints `hmr: 1 resource(s) copied, pushed 1 stylesheet(s) in place`, but `/styles.css` still serves the old bundled content, so the edit never shows.
- `restart`, and even `shutdown` and `start`, serve the same bundled file. Only a new edit to `styles.css` itself copies it back, and the running application keeps serving the old content until it restarts.

### Why it matters

The dev loop reports success while the page stays as it was, so the developer searches their CSS for a bug that is not there. A production build in the same checkout is common, for example to try the production bundle or to build an image, and nothing points back to it.

### Expected

What the dev loop serves always matches the sources. In order of usefulness:

1. `start` and `restart` copy every resource whose content in `target/classes` differs from the source, not only the ones whose source changed since the loop last looked.
2. The production build writes its processed stylesheets somewhere that is not the development output, or the dev loop recognises a processed file and replaces it.
3. At least, `status` or `apply` warns that `target/classes` holds a production build.

### Workaround

Touch the source `styles.css`, `apply`, then `restart`. Or `mvn clean`, or `mvn process-resources`, which copies every resource back regardless of time stamps.

### Reproduce

The project has `@StyleSheet("styles.css")` on the app shell, `styles.css` holding `@import url("box.css");`, and `box.css` holding `.box { color: red; }`. It runs on 8130.

1. `mvn vaadin:install-dev-cli`, then `.vaadin/vaadin-dev start`.
2. `curl -s localhost:8130/styles.css` prints `@import url("box.css");`.
3. With the loop still running: `mvn -Pproduction package -DskipTests`. `target/classes/META-INF/resources/styles.css` now holds `.box{color: red}`.
4. In `src/main/resources/META-INF/resources/box.css` change `red` to `green`, then `.vaadin/vaadin-dev apply`. It prints `hmr: 1 resource(s) copied, pushed 1 stylesheet(s) in place`.
5. `curl -s localhost:8130/styles.css` prints `.box{color: red}`, the bundled file, so the page stays red.
6. `.vaadin/vaadin-dev restart`, then the same `curl`: still `.box{color: red}`. `.vaadin/vaadin-dev shutdown`, `.vaadin/vaadin-dev start`: still `.box{color: red}`.
7. `touch src/main/resources/META-INF/resources/styles.css`, `apply`. The file in `target/classes` is the source again, but `curl` still prints `.box{color: red}` until the application is started again, after which it prints `@import url("box.css");`.

A reproduction prints bundled CSS at step 5. A fix prints `@import url("box.css");` there and the page turns green. Observed on 25.4.0-beta2, and the same steps on 25.3.7 with Spring Boot 4.1.2.

When the loop is started for the first time after the production build, with no `target/devloop` yet, `start` does copy the source back. The stale file survives only when the loop has already seen this `target`.

### Getting the project

[`30-devloop-stale-bundled-stylesheet.zip`](https://github.com/vaadin/hackathon-25-4/raw/COMMIT_SHA/specs/issues/projects/30-devloop-stale-bundled-stylesheet.zip), 3 KB, sources only. Unzip it and follow the steps above, starting with:

```
mvn vaadin:install-dev-cli
```

Found on 25.4.0-beta2.
