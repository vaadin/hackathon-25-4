# Feature 05: Answer by CVE

## Overview

One or more advisory ids, with or without a version, answered the way screen 3 of the delivered design answers them, laid out as the live prototype lays it out, compared in `specs/reviews/prototype/cve.md`. Covers C1 to C6.

## Layout

Under the customer shell's H1, purpose and lookup, the answer's title, the ids asked, is an H2 kept for screen readers and visually hidden, D-270. When several ids are asked, an H3 "N advisories" opens the answer, with the aside "Answered for V" or "Enter your version above to answer for it", and each id's answer is a framed box of its own, D-242. Each id then reads, in order: its verdict card, Across supported versions, and Details. The card's headline and every section heading are H3, D-186. The card is tinted by its state with a border all round and the state word in capitals; the line cards sit four to a row in the 912 pixel column, each tinted by its state, the reader's own outlined.

The answer takes the prototype's look, D-271. The measured card, asked with no version, is blue with a filled information mark, never the up arrow, since there is nothing to upgrade to yet, D-287. A card or line card for an advisory reported only through Spring Boot is amber with a filled information mark, D-287. The other cards are tinted by state with a filled mark: a tick for not affected and fixed, an up arrow for fix available, an exclamation for every form of affected, a question mark for not assessed yet and for not in our measurements. The line cards are drawn as the home page's. The label of the version field beside the ids is at the lookup's size. The three layers sit in one framed box like an accordion, though each is its own `Details` and several may be open.

## Behaviour

### The verdict cards

One card per id, and the state decides the words, taken from the source page's settled set: fixed in X when the reader's version is affected and a release clears it, affected, not assessed yet, affected through Spring Boot when Spring Boot pins the version, affected through a discontinued product, not affected, fixed, measured when no version was given, or not in our measurements. A risk verdict whose every route is the Spring Boot an application declares, `theirs_risk`, does not reach the version through Vaadin: the card's word is "Through Spring Boot", its headline "X reaches V only through Spring Boot", and its why says the fix is a newer Spring Boot or a version property in the application's own pom, D-187, D-287. With no version, the measured card says it is not answered for a version yet, and when every origin of the advisory is `spring-boot` it adds that where it is reported it arrives through Spring Boot and no Vaadin release moves it, D-287. The headline with a version answers the one question, is this fixed for me, with the exact release to move to, and that release is on the reader's line by construction, rule 6.11.11.

- Actions, on every card except Not in our measurements: first "View X release notes" for the fix release, when there is one; then Copy answer for your ticket, only when a version was given, D-229. It puts the card's own words on the clipboard through the platform's Clipboard API, whose observed form reads the browser's success back, D-63: "<state word>: <headline>", then the why sentences on one line, then "Scanned <date>" when the version was measured, then the page's absolute address, each on its own line. It confirms with "The answer for <id> is on your clipboard", or warns "Your browser did not let this page write to the clipboard". Last comes the scan date with a clock icon. The source page could not build this without a server and drew the not built dialog; this application has the server.
- An id we never measured says so plainly and nothing else, rule C6. An entry of the address that is no CVE or GHSA id at all, which only a hand typed address carries, gets the same card in the same plain words, after the cards of the ids that parse, and is never looked up, D-226.

### Across supported versions

One small card per line the version screen's All supported versions would list: newest first, prereleases only when the reader's own line is one. Each card is a link to the same advisory answered for that line, `/cve/<id>/<newest measured release of the line>`, and on the reader's own line `/cve/<id>/<the reader's version>`, so following a card never leaves the advisory asked for a page about the whole release, D-287. When every origin of the advisory is `spring-boot` and a line would read affected or reported, it reads "Through Spring Boot", "No Vaadin release moves it", tinted amber, as the version screen lists it among the Spring Boot findings and does not count it against Vaadin, D-287. Otherwise its word comes first from the verdict on that release, then from `coverage`: affected, fixed, never affected, reported, not measured yet, with the detail sentences, in X and later, a prerelease, enterprise only X, measured on X, nothing to do. The reader's line reads "L · yours" and names the release the finding is gone in. The heading's aside reads "Your version is V" or "Enter your version above".

### Details

The design's heading, Details, with the owning id named when several ids were asked. Three layers. With one advisory on the page only the first is open on arrival; with several, all three start shut, D-242, so each answer reads as its card first:

1. **What this means**: impact, Vaadin's assessment in the catalogue's own words, and Source, where it reaches a Vaadin application from and the dependency it rides in on, unestablished said as such.
2. **Affected modules and the fix**: the modules, the dependency in the box, one sentence per package on the reader's line ("X 2.21.4, as we scanned the newest 24.9 release. The library fixes it in 2.21.7.") or a table of every line when no version was given, do this now, fix, who ships it, expected, PR links, handover, and other per package verdicts, each naming its coordinate with the differing part marked, rules 6.4.8 and 6.4.9.
3. **The advisory and the evidence**: severity, summary, the commentary through Markdown, read from the advisory document's copy of the verdict, D-196, the measured affected range with its count and the range the verdict is written for in one paragraph, what the fix actually was, first seen, the link to cve.org or the GitHub advisory, aliases.

No badges on the verdict card, rule 6.11.12: who ships the fix lives in the fix column, aliases live beside the record.

### Multiple ids

Cards stack in the order asked. The details section exists once per id, each named. The version field applies to all of them.

## Edge cases

| Scenario | Behaviour |
| --- | --- |
| An id with no version given | The measured card: what the catalogue knows, no claims about the reader |
| An id fixed below the reader's version | Fixed, not reported on the reader's version |
| Ids separated by newlines and semicolons mixed | All parsed, order kept, duplicates collapsed |
| A GHSA alias asked beside the CVE we track for it | Answered once, under the tracked CVE, with the asked alias named in the evidence layer. A GHSA asked alone that has no document of its own gets the "not tracked under that name" card, D-62 |
| A version given that we never measured | Said once above the cards, only when at least one id resolved: "We have not measured Vaadin V. Each answer below says what we measured on the lines we follow, not what it means for V.", with the link "Answer these for X, the nearest release we measured, instead" |
| An address whose ids do not parse, `/cve/GHSA-aaaa-bbbb-cccc` | The not in our measurements card for each entry that does not parse, "X is not in anything we scanned", as the prototype says, D-226 |

## Acceptance criteria

### AC1: One card per id, the right state
- [x] Every state in the fixture set renders its wording
- [x] The fix release named is on the reader's line
- [x] An unknown id is answered plainly

### AC2: Copy answer works
- [x] The clipboard receives the composed answer and the notice confirms
- [x] The composed text names the id, the verdict, the reader's version and the move, and nothing the data does not carry

### AC3: The layers are the design's
- [x] Only the first layer is open on arrival, with one advisory on the page
- [x] Absent fields are omitted
- [x] Per package verdicts each name their coordinate

### AC4: Across versions tells each line's truth
- [x] The reader's line is marked yours and names the release the finding is gone in
- [x] Each line card answers the same advisory for its line, never the whole release
- [x] A line reached only through Spring Boot reads so, amber, never red

## Test cases

| Id | Given | When | Then | Tier | Verified by |
| --- | --- | --- | --- | --- | --- |
| CVE-01 | A fixed advisory and an affected version | Opening `/cve/<id>/<v>` | Fixed in X headline, release notes action | browserless | `CveViewBrowserlessTest` |
| CVE-02 | The same id, no version | Opening `/cve/<id>` | The measured card, no claims about the reader | browserless | `CveViewBrowserlessTest` |
| CVE-03 | Three ids mixed separators | Submitting the lookup | Three cards in asked order | browserless | `CveViewBrowserlessTest` |
| CVE-04 | An unknown id | Opening it | Not in our measurements, nothing else | browserless | `CveViewBrowserlessTest` |
| CVE-05 | The coverage fixture | Rendering across versions | Line cards match the fixture, yours marked | browserless | `CveViewBrowserlessTest` |
| CVE-06 | Copy answer | Clicking it | Clipboard holds the composed answer, notice shown | testbench | `CopyAnswerIT` |
| CVE-07 | A two package advisory | Opening layer two | Two verdicts, coordinates named, difference marked | browserless | `CveViewBrowserlessTest` |
| CVE-08 | An advisory with no workaround field | Layer one | No workaround row | browserless | `CveViewBrowserlessTest` |
| CVE-10 | An advisory whose only origin is Spring Boot, no version | Opening `/cve/<id>` | The measured card says it arrives through Spring Boot; the lines that report it read Through Spring Boot, amber, each linking to `/cve/<id>/<release>` | browserless | `CveViewBrowserlessTest` |
| CVE-09 | An address whose id does not parse, alone and beside one that does | Opening it | The plain not in anything we scanned card for it, after the parsed id's answer, no copy action | browserless | `CveViewBrowserlessTest` |

## Still open

Written from the code at the close of the prototype alignment, D-186 to D-196 and D-226 included. Each line names where the code shows it and the decision or draft behind it.

- Copy answer reads success back through the platform's observed clipboard write, not through a typed JavaScript call, D-63, D-157. Its error callback avoids naming a type that is still internal; remove that when the type becomes public, draft 15.
- An alias asked alone, a GHSA for a CVE we track, is not answered under the tracked id: it resolves only when another asked id lists it as an alias, otherwise its card says the id is not tracked under that name, `CveView`, D-62, the alias map data need in `FEEDBACK-25.4.md`.
- An id fixed below the reader's version reads "Fixed" only when the reader's line ever reported it; on a line that never did, the word is "Not affected", `CveRules`, D-66.
- The reader's own line card follows the version document, not `coverage`, when the two disagree, `CveView`, D-64, confirmed against the prototype as an app extra, D-189.
- Kept as app extras where the prototype says less or something false, D-189: the not measured note and its link, the `from_build` sentence, the per package table of every line with its marked difference, `cve.evidence.askedAs`, the copy answer itself, which the prototype does not build.
- The copied answer ends with the address of the page it was copied from, so a ticket can come back to the answer, and the card without a version has no copy action, because it answers nothing yet. Decided by Manolo on 2026-11-23, P-10, D-229. The address is built from the request, so behind a proxy it is right only when the proxy's forwarded headers are honoured.
- An address whose ids do not parse is answered since D-226; it used to show the H2 and nothing under it.
- What the prototype shows and the data does not carry: the advisory's publication date after "First seen by our scans", a data need row in `FEEDBACK-25.4.md`, D-179.
- No test asserts the several ids layout of D-242 yet: the H3 "N advisories", each answer framed, every layer shut.
