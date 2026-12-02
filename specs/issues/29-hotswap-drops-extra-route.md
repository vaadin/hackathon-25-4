REPO: vaadin/flow
PREFIX: PiT 25.4:
TITLE: A hotswap of a @Route class drops the other paths registered for it with RouteConfiguration
---
### Description

Not new in 25.4: 25.3.5 does the same.

A view annotated `@Route("report")` that is also registered at a second path in code, `RouteConfiguration.setRoute("admin/report", ReportView.class)` from a `VaadinServiceInitListener`, loses the second path the first time `ReportView` is hotswapped. After the reload `admin/report` answers "Couldn't find route" until the application restarts.

`RouteUtil.updateRouteRegistry` handles a modified class with `@Route(registerAtStartup = true)` like this:

```java
routeConf.removeRoute(componentClass);   // every path of the class
routeConf.setAnnotatedRoute(componentClass); // only the annotated one
```

The first call removes every path of the class, and the second puts back only the one from the annotation. The method's Javadoc already keeps routes registered in code when the class has no `@Route`. A class with both is not covered.

### Why it matters

Any edit to the view, even a blank line, silently breaks a page that was working. It looks like a broken route in the application, not like a hotswap side effect, and the only way back is a restart. Serving one view under two layouts, a public one and an admin one, is the usual reason for the second path. It happens with every hotswap path that calls Flow's hotswapper: the dev loop, an IDE on JetBrains Runtime, HotswapAgent.

### Expected

After the hotswap both paths resolve, as before it. For a modified class, only the routes that came from its annotations are removed and put back. Paths registered in code stay as they are.

### Workaround

Restart the application after editing such a view.

### Reproduce

`HotswapRouteTest` registers `ReportView` at its annotated path and at `admin/report`, then calls `RouteUtil.updateRouteRegistry(registry, Set.of(), Set.of(ReportView.class), Set.of())`, which is what the hotswapper calls when `ReportView` is redefined. It prints the paths that resolve before and after.

```
mvn test
```

Observed on 25.4.0-beta2, and the same on 25.3.5 with Spring Boot 4.1.2:

```
before hotswap: [report, admin/report]
after hotswap:  [report]
expected: <[report, admin/report]> but was: <[report]>
```

A reproduction prints `after hotswap:  [report]` and fails the test. A fix prints both paths and passes.

The project also runs, `mvn spring-boot:run` on 8129, with `ExtraRoutes` registering `admin/report` the way an application does. In the application where this was found, adding a blank line to the view and running the dev loop's `apply` (`redefineClasses`, `onHotswap completed=true`) was enough: the second path answered "Couldn't find route" right after.

### Getting the project

[`29-hotswap-drops-extra-route.zip`](https://github.com/vaadin/hackathon-25-4/raw/COMMIT_SHA/specs/issues/projects/29-hotswap-drops-extra-route.zip), 4 KB, sources only. Unzip it and:

```
mvn test
```

Found on 25.4.0-beta2.
