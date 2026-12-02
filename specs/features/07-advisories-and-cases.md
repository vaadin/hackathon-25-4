# Feature 07: Advisories and cases

## Overview

The full catalogue for the reader who wants the list, and the demo case index. Covers H2's far end, and the cases screen the demos script against.

## Behaviour

### Advisories

Laid out as the live prototype lays it out, compared in `specs/reviews/prototype/advisories.md`.

- Under the customer shell's lookup, the H2 "Every advisory we have measured" with the aside "N in all, newest scan of every line we follow", and the prototype's tip, D-191. The view's title "All advisories" is the trail's leaf.
- Filter pills: all, then one per verdict present, each in the published label's words except used only in specific configurations, which reads "only in some setups" with the label whole on hover, D-291, in the prototype's order, real risk first and not on a current release last, each with its count in lighter type, driving `?verdict=<applicability>`. A row is listed under its listed verdict: in triage on no current release is not on a current release, D-192. The counts are of rows shown against the filter, and the line under the pills says the shown count against the total, rule 6.3.11: "N advisories, worst first"; with a pill, "N of M advisories shown: <verdict words>".
- A Grid over `index.advisories`, sorted worst severity first, then oldest, then id, the source ordering rule 6.4.22. With no published date the oldest step is not applied, D-81, as in the prototype.
- Columns: id, severity, owner chip, every package whole and one to a line, the verdict in customer words, the risk one in the error badge, and a chevron ending the row, D-194. No impact column, D-82: the prototype has none either.
- A row opens `/cve/<id>` with no version, even when the lookup holds one. Only the menu's "Ask about <id> on my version" carries the lookup's version. Opened inside the team's shell at `/findings/advisories`, D-237, a row and Ask open the answer at `/findings/cve/...`, D-246.
- A field "Id, package or verdict", short enough for the left panel, D-291, with a magnifying glass and a clear button narrows the list, D-285, as the verdict queue's field does, D-280. It filters as the reader types, after a short pause, and the address follows as `?q`, beside `?verdict`, without a navigation; the pills keep it. A row stays when the words appear, ignoring case, in its id, its severity, one of its packages, modules or origins, or the words of its listed verdict. It narrows the list only: the pills and the line under them still count without the words. Under the field, "N advisories of M match X." or "No advisory matches X.", M being the rows the pill leaves; with nothing typed that line is not drawn. The prototype has the same field over its list.
- Inside the team's shell the search field and the verdict pills leave the page for the left panel, under the destinations, as "Find an advisory" and "Verdict", D-282, D-285, and the heading row is dropped, the H2 because the shell's bar already titles the page and the aside because the count under the tip already counts. At `/advisories` they stay above the list.
- Inside the team's shell a column "Lines" after the packages counts the followed lines this advisory still reaches: those whose card on the answer by advisory is not green, that is a risk, through Spring Boot, in triage, or reported with no verdict, D-295. Hovering the count lists those lines, newest first, without opening the row. The count comes from the advisory's own document, `cases/cve/<id>.json`, read through the cache, which warms every listed advisory's document when the index moves; the count sits in a ball that stretches with a second digit. An advisory that reaches no line draws nothing and has no hover, D-295, and a row whose document is not there yet has an empty cell too, rule 4. At `/advisories` the column is not drawn.
- Inside the team's shell the id, severity, who fixes it, package, lines and verdict sort from their headers, D-296: CVE ids by year then number with the other ids after them, worst severity, Vaadin's fixes, the first package alphabetically, the fewest lines and real risk first, ascending, with what the index leaves unestablished last; descending reverses it. Between equal rows the list keeps its own order. At `/advisories` the order is fixed, as in the prototype.
- Inside the team's shell a third group in the left panel, "Arrives through", under "Verdict", D-297, whose pills complete its title: all; "Spring Boot", every advisory the `origins` of the index say the Spring Boot an application declares brings, alone or beside Vaadin; "Spring Boot only", those it alone brings; "Vaadin & Spring Boot", those both bring, so the two before add up; "Vaadin", those `vaadin` or `vaadin-spring-only` brings; then from the index's `modules`, D-298, "Vaadin kits" and "Vaadin kits only", what a kit brings and what only kits bring, the kits being `control-center-starter`, `kubernetes-kit-starter`, `sso-kit-starter`, `vaadin-swing-kit-flow`, `vaadin-swing-kit-client`, `appsec-kit-starter` and `observability-kit-starter`, and "Components" and "Components only" the same for `vaadin-spreadsheet-flow`, `@vaadin/vaadin-charts`, `@vaadin/charts`, `vaadin-classic-components-flow` and `@vaadin/react-components-pro`. Each pill has the whole sentence on hover, carries its count and writes `?origin=` with `spring-boot`, `spring-boot-only`, `vaadin-and-spring-boot`, `vaadin`, `kits`, `kits-only`, `components` or `components-only`, keeping `?verdict` and `?q`, as the verdict pills keep `?origin`. Each group counts the rows the other leaves, and the line under the tip names both filters. A row Spring Boot brings carries "via Spring Boot" under its packages, with the index's origin labels on hover. At `/advisories` there is no such group, no mark, and `?origin` is ignored.
- A context menu per row through `GridContextMenu` with dynamic content: copy the id, open the record at cve.org or GitHub, and "Ask about <id>", which opens the answer for the id, or "Ask about <id> on my version" when the reader already gave a version, which opens the answer on it, P-14, D-230. Dynamic because the record link depends on the row. Not in the prototype, kept, D-193.

### Cases

Laid out as the live prototype's `#cases` lays it out, compared in `specs/reviews/prototype/cases.md`.

- `/cases`, unlisted, no link from anywhere, titled "Every case": the H2 "Every case, with a real example" with the catalogue's date, the prototype's tip, and every state the customer screens can show in the source page's three groups, each headed by the prototype's words with its aside: what the design asks for and the measurements cannot give, cases that do not occur today, cases you can go and look at. Fed by `cases/cases.json`.
- Within a group the most frequent first. A row: the count, the title with the screen word under it, "Would need:" and the catalogue's `needs` where it has one, and a See one link, or a cannot or none today chip, D-195.
- The groups come in the order impossible, none today, renderable, headed "What the design asks for and the measurements cannot give", "Cases that do not occur today" and "Cases you can go and look at", with the asides "N of them", "The layout exists and nothing reaches it" and "N of them". An empty group reads "None.". The count is shown for every renderable case, under none today only when it is 0, and never for an impossible case. The chip reads "cannot" in the error variant, or "none today" plain. A case with no title shows its id.
- `/cases/<id>` goes straight to the live example of that case, by a forward, so a demo script names a state rather than a release. It goes to `/cases` when the case has no live example or the data cannot be read.
- It exists for demos and review: walking every state without hunting for data that exhibits it.

## Edge cases

| Scenario | Behaviour |
| --- | --- |
| A verdict with zero advisories | Its pill does not render |
| `?verdict=` naming an unknown value | Ignored, everything shown |
| `?q=` matching no row | An empty list and "No advisory matches X."; the pills keep their counts |
| A case pointing at data that no longer exhibits it | It moves to the none today group on render, never a broken link |

## Acceptance criteria

### AC1: The list is the catalogue
- [ ] Order is severity, then age, then id
- [x] Pills carry counts and write the flag through the navigation helper
- [x] Owner chips follow the fix owner rule

- [x] Inside the team's shell the Lines column counts the lines that are not green on the answer by advisory and lists them on hover, D-295

- [x] Inside the team's shell the id, severity, who fixes it, package, lines and verdict sort; the customer's list does not, D-296

- [x] Inside the team's shell the "Arrives through" pills narrow the list to what Spring Boot brings, what only it brings, what both bring, or what Vaadin brings, and the rows Spring Boot brings say so, D-297

### AC2: The context menu acts
- [x] Copy id fills the clipboard
- [x] The record link matches the row's advisory

### AC3: Cases cover the states
- [x] Every renderable state has a working See one link

## Test cases

| Id | Given | When | Then | Tier | Verified by |
| --- | --- | --- | --- | --- | --- |
| ADV-01 | The index fixture | Opening advisories | Fixture order, worst first | browserless | `AdvisoriesBrowserlessTest` |
| ADV-02 | The risk pill | Clicking it | Only risk rows, `?verdict=risk`, count matches | browserless | `AdvisoriesBrowserlessTest` |
| ADV-03 | A row's context menu | Opening it | The items name the row's id and record host | browserless | `AdvisoriesBrowserlessTest` |
| ADV-06 | The index fixture | Opening `/advisories?q=` with a package, an id, then words nothing carries | Only the rows that carry the words, the count line, the pills keeping `?q` | browserless | `AdvisoriesBrowserlessTest` |
| ADV-07 | The index fixture and the advisory documents | Opening `/findings/advisories`, then `/advisories` | CVE-2016-1000027 counts the lines its answer does not show green and its tooltip lists them; a row that reaches no line and a row with no document have empty cells and no tooltip; the customer page has no Lines column | browserless | `TeamAdvisoriesBrowserlessTest` |
| ADV-08 | The index fixture and the advisory documents | Sorting `/findings/advisories` by lines descending, by verdict, by id, then opening `/advisories` | The advisory reaching most lines first; real risk rows first; CVE-2026-8763 before CVE-2026-45292 and a GHSA id last; no sortable column on the customer page | browserless | `TeamAdvisoriesBrowserlessTest` |
| ADV-09 | The index fixture | Opening `/findings/advisories?origin=spring-boot`, `?origin=spring-boot-only`, `?origin=vaadin-and-spring-boot`, `?origin=kits`, `?origin=kits-only`, `?origin=components`, `?origin=components-only`, then `/advisories?origin=spring-boot` | 165 rows, the verdict pills keeping the origin, CVE-2016-1000027 marked and CVE-2019-10202 not; 124 rows; 41 rows; 178, 28, 57 and 4 rows; all 535 rows, no mark and no origin group | browserless | `TeamAdvisoriesBrowserlessTest` |
| ADV-04 | The cases fixture | Opening `/cases` | Three groups, counts, See one links resolve | browserless | `CasesBrowserlessTest` |
| ADV-05 | A case id with a live example | Opening `/cases/<id>` | Its example's screen opens | browserless | `CasesBrowserlessTest` |

## Still open

Written from the code at the close of the prototype alignment, 2026-11-22. Each line names where the code shows it and the decision or draft behind it.

- AC1: the list is ordered by severity, then by id; the oldest first step is not applied because the index carries no published date, `AdvisoryRules`, D-81, D-92. The same gap keeps US-7.1's first task, the grid in the source order, from being true.
- No one line impact column: `index.advisories` carries no impact text, `AdvisoriesView`, D-82, and the prototype shows none either, D-193.
- No search over the catalogue for a customer: the prototype has none either, so none was added, P-14.
- The context menu is announced by nothing on the screen, and stays so: Manolo's call on 2026-11-23, P-14. The prototype has no menu, it is an app extra, D-193.
- An unknown `?verdict` is ignored and everything shown, where the prototype shows an empty list, D-84, D-193.
- Why an impossible case cannot be drawn is not published, only its `needs`, and for one case of five: a data need row in `FEEDBACK-25.4.md`, D-195.
- A case whose fact the index does not carry is checked only for its example's existence, so it can stay renderable after the data stops exhibiting it, `customer/CaseRules`, D-88.
- Workaround to remove when draft 18 is answered: `GridContextMenuTester.open` throws on a `setDynamicContentProvider` menu, so the tests fire the before open event themselves, `AdvisoriesTesting`.
