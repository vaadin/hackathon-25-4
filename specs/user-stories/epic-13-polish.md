# Epic 13: Tests, sweep and demo polish

**Goal:** the tables true, the sweeps green, the record whole. No new behaviour.
**Feature spec:** `specs/features/13-polish.md`
**Dependencies:** everything that landed.

---

### US-13.1: Reconcile the tables

**Tasks:**
- [x] Every named test class exists, every checkbox reflects reality
- [x] Still open sections written from the code

**Verified by:** `SpecConsistencyTest`

---

### US-13.2: The sweeps

**Tasks:**
- [x] The literal sweep, the absence sweep, the browserless additions exercised

**25.x APIs:** browserless testers, JUnit 6 extensions, AI view testing.
**Verified by:** `NoHardcodedStringsTest`, `AbsenceSweepBrowserlessTest`, `TeamAbsenceSweepBrowserlessTest`

---

### US-13.3: The record

**Tasks:**
- [x] `specs/implementation/DEMO.md`, `specs/implementation/REPORT.md`, `specs/implementation/NEXT.md`
- [x] `specs/FEEDBACK-25.4.md` reconciled against `specs/issues/`

**Verified by:** reading them

---

## Definition of Done

- [x] The gate is green, the tables are true, the demo walks clean
