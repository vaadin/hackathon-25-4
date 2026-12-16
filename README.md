# Security Status 25.4

A rebuild of Vaadin's two security status pages on Vaadin 25.4, built specification first, for the 25.4 hackathon. Two goals:

1. **Turn the prototype into a production ready Vaadin application** that can be served from vaadin.com.
2. **Cover the new features of Vaadin 25.4** and report the bugs and issues found on the way.

## Where the application lives now

The application, its specifications and its full history moved to the `security-status-app` branch of vaadin/cve-status, where its development continues: https://github.com/vaadin/cve-status/tree/security-status-app

That repository is private. This branch keeps only what the hackathon produced for Vaadin: the issues below.

## The issues this build opened

They carry the `Hackathon 25.4:` prefix, or `PiT 25.4:` for a finding older than this release, and are listed in the platform tracker, https://github.com/vaadin/platform/issues/9642. Each one was reduced to a minimal reproducer project, kept with the application.

**vaadin/flow**

- [#27159](https://github.com/vaadin/flow/issues/27159) Since 25.0 the bootstrap page is served without the headers Spring Security writes
- [#27160](https://github.com/vaadin/flow/issues/27160) A shared signal changed by another thread before a component is attached never reaches its bindings
- [#27172](https://github.com/vaadin/flow/issues/27172) QueryParameters could keep the order the parameters were given in
- [#27173](https://github.com/vaadin/flow/issues/27173) The error callback of the Clipboard API takes a type from an internal package
- [#27187](https://github.com/vaadin/flow/issues/27187) A signal effect runs without the session lock when a RequestEndedEvent listener changes a shared signal
- [#27490](https://github.com/vaadin/flow/issues/27490) AuthenticationContext.logout() sends the browser to the host's root when a proxy serves the application under a path

**vaadin/flow-components**

- [#10752](https://github.com/vaadin/flow-components/issues/10752) Button refuses bindEnabled beside disable on click, also in the new UNTIL_RESPONSE mode
- [#10753](https://github.com/vaadin/flow-components/issues/10753) GridAIController cannot narrow a grid the application already has
- [#10754](https://github.com/vaadin/flow-components/issues/10754) A failed AI turn writes a fixed English sentence the application cannot replace
- [#10755](https://github.com/vaadin/flow-components/issues/10755) Breadcrumbs in ROUTER mode cannot show an item that is not a route of the application
- [#10779](https://github.com/vaadin/flow-components/issues/10779) ComboBox.bindValue before setItems drops the bound value, with only a log line

**vaadin/web-components**

- [#13535](https://github.com/vaadin/web-components/issues/13535) Aura's app layout inset is 1.5vmin unrounded, so the drawer's content sits on fractions of a pixel, posted as PiT 25.4 because it is the same since 25.0, with the fix in [#13534](https://github.com/vaadin/web-components/pull/13534)

**vaadin/browserless-test**

- [#383](https://github.com/vaadin/browserless-test/issues/383) A file served by Download.onClick cannot be fetched from a test, as an Anchor's can
- [#384](https://github.com/vaadin/browserless-test/issues/384) GridContextMenuTester cannot open a menu that uses the 25.4 dynamic content provider

**vaadin/docs**

- [#6739](https://github.com/vaadin/docs/issues/6739) The @Uses note on the production build page covers reflection only, and an injected component is left out the same way

**vaadin/spec-driven-development-demo**

- [#39](https://github.com/vaadin/spec-driven-development-demo/issues/39) architecture.md describes React views, Spring Security and JUnit 5 that the generated project does not have

**Comments on existing issues**, where 25.4 still shows the behaviour or adds a case: [flow#25576](https://github.com/vaadin/flow/issues/25576#issuecomment-7094873357), [flow#26338](https://github.com/vaadin/flow/issues/26338#issuecomment-7094821340), [flow#26391](https://github.com/vaadin/flow/issues/26391#issuecomment-7094873718), [flow#5473](https://github.com/vaadin/flow/issues/5473#issuecomment-7088108706), [browserless-test#29](https://github.com/vaadin/browserless-test/issues/29#issuecomment-7094696694), [docs#6495](https://github.com/vaadin/docs/pull/6495#issuecomment-7082927999).

## Hackathon

- Platform version: 25.4.0-beta2
- Slack: #hackathon-25-4
- Documentation: https://vaadin.com/docs/next/
