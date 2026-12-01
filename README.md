<h1 align="center">☕ FedJVM · Federated systems on the JVM</h1>

<h3 align="center">Open-source Java projects explained through their design: an architecture where bad data cannot exist, a live multiplayer demo, Java concept guides with official docs, and a design-first tutorial.</h3>

<p align="center">
  <a href="https://FedJVM.github.io/"><img src="https://img.shields.io/badge/website-FedJVM.github.io-e76f00.svg" alt="Website: FedJVM.github.io" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--2.0--or--later-blue.svg" alt="License: GPL-2.0-or-later" /></a>
  <img src="https://img.shields.io/badge/Java-27%20(preview%20features)-5382a1.svg" alt="Java 27 with preview features" />
  <img src="https://img.shields.io/badge/Spring%20Boot-4.1-6db33f.svg" alt="Spring Boot 4.1" />
  <img src="https://img.shields.io/badge/site-static%20HTML%2C%20Python%20build-0e2a47.svg" alt="Static HTML site built with Python" />
  <img src="https://img.shields.io/badge/Keystone-v2.4.1-f89820.svg" alt="Keystone v2.4.1" />
</p>

<p align="center">
  <b>🌐 Website: <a href="https://FedJVM.github.io/">FedJVM.github.io</a></b> ·
  <a href="https://FedJVM.github.io/site/keystone/">Keystone</a> ·
  <a href="https://FedJVM.github.io/site/keystone/demo/">Live demo</a> ·
  <a href="https://FedJVM.github.io/site/java/">Java concepts</a> ·
  <a href="https://FedJVM.github.io/site/articles/">Design articles</a> ·
  <a href="https://FedJVM.github.io/site/keystone/tutorials/">Tutorial</a> ·
  <a href="https://FedJVM.github.io/site/java-resources/">Official Java resources</a>
</p>

<p align="center">
  <a href="https://FedJVM.github.io/"><img src="site/previews/home.jpg" width="88%" alt="FedJVM: architecture for Java systems that share data safely" /></a>
</p>

**FedJVM** is a collection of open-source **Java** projects about **federated systems**: software that lets several independent parties share data and behaviour while one server stays in charge of what is true. Every project follows the same architecture and the same philosophy, and every project is explained three ways: a **live demo** you drive from the browser, a **design-first tutorial**, and **articles** on the Java features behind it. The site is plain static HTML on GitHub Pages; the project servers run on your own machine.

> **The philosophy in one line:** a Java system exists to process and share the data on its host. Data is the subject, code is the governor, Java's type system is the referee, and every consumer receives a projection, never the data itself.

## 📦 Projects

| Project | What it is | Links |
|---|---|---|
| ⚙️ **[Keystone](https://FedJVM.github.io/site/keystone/)** | A Java 27 + Spring Boot server that lets a studio publish one multiplayer game and share it with partner websites: signed releases, authoritative 64 Hz matches, anti-cheat with evidence, an audited economy and every change routed through a mutation gateway. | [Live demo](https://FedJVM.github.io/site/keystone/demo/) · [Tutorial](https://FedJVM.github.io/site/keystone/tutorials/) · [API overview](https://FedJVM.github.io/site/keystone/api/) · [Source](keystone/) |
| ☕ **[Java concepts](https://FedJVM.github.io/site/java/)** | 8 standalone guides to the language features underneath every project, each with its JEP, the Java Language Specification and the API docs. | [All guides](https://FedJVM.github.io/site/java/) |
| 🧭 **[Design articles](https://FedJVM.github.io/site/articles/)** | 11 concept-first essays on the philosophy and the ten design rules, with Keystone as the case study. | [All articles](https://FedJVM.github.io/site/articles/) |
| 🎓 **[Keystone tutorial](https://FedJVM.github.io/site/keystone/tutorials/)** | 8 lessons that turn the rules into Java you write yourself, ending in the live demo. | [Start lesson 1](https://FedJVM.github.io/site/keystone/tutorials/what-is-keystone/) |

---

## 🏛️ The FedJVM architecture

Whatever the domain, every FedJVM project has the same five layers in the same order, and each one is enforced by a Java language feature rather than by convention.

```text
 callers ──intent──▶ ┌──────────────┐                         ┌──────────────┐ ──view──▶ consumers
                     │   Boundary   │  lift raw input into    │  Projection  │  one view record
                     │              │  typed values           │              │  per consumer
                     └──────┬───────┘                         └──────▲───────┘
                            ▼                                        │
                     ┌───────────────────────────────────────────────┴───────┐
                     │  Governor: the single owner of a resource             │
                     │  field · aggregate · lifecycle · authority checks     │
                     │  accept the intent, or return a typed rejection       │
                     └──────┬────────────────────────────────────────────────┘
                            ▼
                     ┌───────────────────────────────────────────────────────┐
                     │  Mutation gateway: capability checked · change logged │
                     └──────┬────────────────────────────────────────────────┘
                            ▼
                     ┌───────────────────────────────────────────────────────┐
                     │  Port: storage behind an interface · any adapter      │
                     └───────────────────────────────────────────────────────┘
```

| Layer | Its job | Java that enforces it | Read more |
|---|---|---|---|
| **Boundary** | HTTP, sockets and events stop here. Payloads are lifted into records; a failed lift means the request never existed. | records, compact constructors | [Make illegal states unrepresentable](https://FedJVM.github.io/site/articles/make-illegal-states-unrepresentable/) |
| **Governor** | Exactly one component owns each resource and decides every change. | sealed types, pattern matching | [Data is the subject](https://FedJVM.github.io/site/articles/data-is-the-subject/) |
| **Mutation gateway** | Mutations require a typed capability and are written to a transition log. | capability types, immutable log entries | [Capabilities and the audit log](https://FedJVM.github.io/site/articles/capabilities-and-the-audit-log/) |
| **Port** | Storage is a detail behind an interface with a correct in-memory adapter. | interfaces, configuration-chosen adapters | [Ports and in-memory adapters](https://FedJVM.github.io/site/articles/ports-and-in-memory-adapters/) |
| **Projection** | Nothing internal is serialised; each consumer gets exactly what it may see. | view records | [Sharing by projection](https://FedJVM.github.io/site/articles/sharing-by-projection/) |

### The ten design rules

| Rule | In one line |
|---|---|
| **R1** One owner | Only the owning governor writes a resource; others ask it. |
| **R2** Typed identity | A `PlayerId` is not a `MatchId` is not a `String`; mixing them must not compile. |
| **R3** Lift at the edge | Raw input never reaches a mutator. |
| **R4** Rejections are data | A refusal names the rule, the level, the actor and the time. |
| **R5** States are types | A method legal in one lifecycle state accepts only that state's type. |
| **R6** Capabilities | The right to mutate is a typed value passed into the mutator. |
| **R7** Everything recorded | Who, which intent, before, after and version, for every change. |
| **R8** Projections only | Domain records are never serialised to the outside. |
| **R9** Rules are data | Limits, cooldowns and rates are versioned, validated resources. |
| **R10** Ports | Storage engines are swappable through configuration alone. |

---

## ⚙️ Keystone: a fair referee for federated multiplayer games

**[▶ Open the live demo](https://FedJVM.github.io/site/keystone/demo/)**: a studio ships a game, a partner website joins and brands it, two players fight, one tries to cheat, and a moderator decides. Every button sends a real request to a Keystone server running on your machine.

```bash
git clone https://github.com/FedJVM/FedJVM.github.io.git
cd FedJVM.github.io/keystone
mvn spring-boot:run
```

Then open the [live demo](https://FedJVM.github.io/site/keystone/demo/). If Keystone is not running, the demo says so and keeps checking. Keystone needs **JDK 27** and **Maven**; preview and incubator flags are already set in the `pom.xml`.

| Who | What Keystone gives them |
|---|---|
| 🎮 **Game developer** | Rulesets the server enforces, signed and fingerprinted releases, staged rollouts, adoption reports |
| 🌐 **Partner website** | Branding within platform bounds, a live update stream (SSE), signed webhooks, royalty statements |
| 🧑 **Portal player** | A full client with verified downloads, fair matchmaking, a persistent inventory |
| 🧑‍🤝‍🧑 **Federated player** | A light client on the partner's site, same matches, no second account |
| 🛡️ **Platform operator** | Quarantined matches with evidence, verdict review, partner and player standing, tunable anti-cheat |

| Built with | Why |
|---|---|
| **Records and compact constructors** | An over-limit move, a malformed version or a negative balance cannot be represented |
| **Sealed interfaces and pattern matching** | Release, match, verdict, partner and trade lifecycles are closed sets of states, checked exhaustively |
| **Virtual threads** | Each live match ticks 64 times a second on its own cheap thread |
| **Vector API (incubator)** | Behaviour fingerprints and hit tests use SIMD lanes |
| **Spring Boot 4** | REST, a WebSocket arena stream, SSE for partners, typed configuration validated at startup |
| **RFC 9457 problem details** | Every refusal carries a `ruleId` and a constraint `level` |

| Useful addresses with Keystone running | |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| OpenAPI document | http://localhost:8080/v3/api-docs |
| Rule catalogue | http://localhost:8080/api/v1/rules |

Browsers may call Keystone from the origins in `keystone.site.allowed-origins` (`https://FedJVM.github.io` and any port on `localhost` / `127.0.0.1` by default). Use Chrome, Edge or Firefox: Chrome asks permission before a public site reaches your local network, and Safari blocks `http://localhost` requests from `https` pages.

---

## ☕ Java concepts

Standalone guides to the Java features every FedJVM project relies on. Each one starts from the problem the feature solves, covers the rules the compiler enforces and the pitfalls, and links to the JEP, the JLS and the API docs.

| Guide | What it covers |
|---|---|
| [Records](https://FedJVM.github.io/site/java/records/) | Learn what a Java record generates, how to validate in compact constructors, why records are only shallowly immutable, how they serialize, and when to avoid them. |
| [Sealed classes](https://FedJVM.github.io/site/java/sealed-classes/) | How Java sealed classes and interfaces work: permits, final, sealed and non-sealed subtypes, package and module rules, exhaustive switch, state machines and enums. |
| [Pattern matching](https://FedJVM.github.io/site/java/pattern-matching/) | A guide to Java pattern matching: instanceof and switch patterns, when guards, nested record patterns, dominance, exhaustiveness, null, _ and preview status. |
| [Immutability](https://FedJVM.github.io/site/java/immutability/) | Write immutable classes and value objects in Java: final fields, records, List.of vs unmodifiableList, defensive copies, JLS 17.5 final field safety and withers. |
| [Generics](https://FedJVM.github.io/site/java/generics/) | Java generics from first principles: type parameters, bounds, wildcards and PECS, type erasure, bridge methods, raw types, heap pollution and a sealed Result type. |
| [Optional and null](https://FedJVM.github.io/site/java/optional-and-null/) | Null safety in Java: what Optional is for, its API, requireNonNull and record constructors, case null in switch, JSpecify and Valhalla null-restricted types. |
| [Exceptions](https://FedJVM.github.io/site/java/exceptions/) | Java exceptions in depth: the Throwable hierarchy, checked vs unchecked, try-with-resources, custom exceptions, result types, stack trace cost and RFC 9457 errors. |
| [Virtual threads](https://FedJVM.github.io/site/java/virtual-threads/) | How Java virtual threads work: carrier threads, Thread.ofVirtual, per-task executors, pinning after JEP 491, semaphores, scoped values and when they do not help. |

## 🧭 Design articles

The philosophy and the ten rules, one idea per article, with Keystone as the case study and honest notes on trade-offs.

| Guide | What it covers |
|---|---|
| [Data is the subject](https://FedJVM.github.io/site/articles/data-is-the-subject/) | A design philosophy for Java services: four claims about data, ten rules derived from them, one owner per resource, and a review checklist for any codebase. |
| [Make illegal states unrepresentable](https://FedJVM.github.io/site/articles/make-illegal-states-unrepresentable/) | Enforce Java constraints at field, aggregate and lifecycle level with records, compact constructors and sealed types, and lift raw input into them at the edge. |
| [Typed identity](https://FedJVM.github.io/site/articles/typed-identity/) | Why each identifier deserves its own Java type: single-field records for IDs, parsing at the edge, flattening in views, and keeping boilerplate and cost low. |
| [Rejections are data](https://FedJVM.github.io/site/articles/rejections-are-data/) | Treat a rejected request as a typed fact: rule id, level, actor and time. Exceptions vs sealed results in Java, exhaustive switch, and RFC 9457 problem details. |
| [Capabilities and the audit log](https://FedJVM.github.io/site/articles/capabilities-and-the-audit-log/) | Pass the right to mutate as a typed Java capability, route every write through one gateway with optimistic versions, and log who changed what, before and after. |
| [Sharing by projection](https://FedJVM.github.io/site/articles/sharing-by-projection/) | Why a Java service should return one view record per consumer, not domain objects; how game interest management works; and why views are a security boundary. |
| [The server is the referee](https://FedJVM.github.io/site/articles/the-server-is-the-referee/) | How an authoritative Java game server works: intents not results, a 64 Hz server clock on virtual threads, bounded queues, rewind windows and conserved rewards. |
| [Rules are data](https://FedJVM.github.io/site/articles/rules-are-data/) | Replace scattered constants with versioned rulesets built from records and sealed types, and bind fail-fast @ConfigurationProperties records that hide secrets. |
| [Ports and in-memory adapters](https://FedJVM.github.io/site/articles/ports-and-in-memory-adapters/) | Keep storage behind ports, give every port a correct in-memory adapter, run one contract test suite against all adapters and select them with configuration. |
| [Trust across websites](https://FedJVM.github.io/site/articles/trust-across-websites/) | How Keystone lets partner sites embed a game safely: fingerprinted keys, origin-bound tokens, signed webhooks, SSE, SRI hashes, signed links and SSRF checks. |
| [Modern Java feature map](https://FedJVM.github.io/site/articles/modern-java-feature-map/) | A map from design goals to JDK features in a real JDK 27 project: records, sealed types, patterns, virtual threads, previews, Vector API and compact headers. |

## 🎓 Keystone tutorial

Lessons 3 to 7 are design exercises you do in your own scratch Java project; lesson 8 follows one change through the live demo.

| # | Lesson | You'll learn |
|---|---|---|
| 1 | [What Keystone is](https://FedJVM.github.io/site/keystone/tutorials/what-is-keystone/) | Keystone in plain English: one game shared with many websites, fair matches, the five users U1 to U5, and the resources each single owner governs in Java. |
| 2 | [Run Keystone locally](https://FedJVM.github.io/site/keystone/tutorials/run-keystone-locally/) | Install JDK 27 and Maven, start Keystone with mvn spring-boot:run or the jar and its preview flags, open Swagger UI and connect the live demo to localhost:8080. |
| 3 | [Think in resources](https://FedJVM.github.io/site/keystone/tutorials/think-in-resources/) | A hands-on design exercise: list your service's data, give each resource one owner, sort constraints into three levels, and name its mutators and projections. |
| 4 | [Constraints as types](https://FedJVM.github.io/site/keystone/tutorials/constraints-as-types/) | Turn rules into Java types: validate a field in a record compact constructor, use typed IDs, check an aggregate rule, and lift raw input at the boundary. |
| 5 | [Lifecycles with sealed types](https://FedJVM.github.io/site/keystone/tutorials/lifecycles-with-sealed-types/) | Model a release lifecycle as a sealed interface of records, write methods that accept only the right state, and let an exhaustive switch catch every new state. |
| 6 | [Mutation gateway](https://FedJVM.github.io/site/keystone/tutorials/mutation-gateway/) | Route every change through one Java gateway: a sealed capability for who may act, a pure mutator, an optimistic version check and a transition log entry. |
| 7 | [Share through projections](https://FedJVM.github.io/site/keystone/tutorials/share-through-projections/) | Design one Java view record per consumer, convert domain types to wire-friendly fields, build computed views, and keep domain records out of your JSON entirely. |
| 8 | [Follow a change end to end](https://FedJVM.github.io/site/keystone/tutorials/follow-a-change-end-to-end/) | Play the six-chapter Keystone demo against your local server and map each step, from release to verdict, to resources, rules, lifecycles and projections. |

---

## 🔗 Official Java resources

The specifications, enhancement proposals and API docs behind every idea on the site. The same list is on the website at **[Official Java resources](https://FedJVM.github.io/site/java-resources/)**, and every article ends with the official links for its topic.

### The Java language and its specification

The definitive rules of the language and the virtual machine, plus the official learning path.

| Resource | What it is for |
|---|---|
| [Java Language and VM Specifications](https://docs.oracle.com/javase/specs/) | The Java Language Specification and JVM Specification for every Java SE release. |
| [JLS: Record classes](https://docs.oracle.com/javase/specs/jls/se25/html/jls-8.html#jls-8.10) | The exact rules for record components, canonical and compact constructors. |
| [dev.java: Learn Java](https://dev.java/learn/) | Oracle's official tutorials, from first steps to records, sealed classes and pattern matching. |
| [Inside Java](https://inside.java/) | News, articles and podcasts from the people who build Java at Oracle. |

### JDK Enhancement Proposals behind FedJVM

Each JEP explains a feature's motivation, design and trade-offs. These are the ones FedJVM's projects rely on.

| Resource | What it is for |
|---|---|
| [JEP 395: Records](https://openjdk.org/jeps/395) | Transparent carriers for immutable data, with compact constructors for validation. |
| [JEP 409: Sealed Classes](https://openjdk.org/jeps/409) | Restrict which classes may extend a type, so lifecycles become closed sets of states. |
| [JEP 441: Pattern Matching for switch](https://openjdk.org/jeps/441) | Exhaustive switches over sealed hierarchies, checked by the compiler. |
| [JEP 440: Record Patterns](https://openjdk.org/jeps/440) | Deconstruct records directly inside patterns. |
| [JEP 444: Virtual Threads](https://openjdk.org/jeps/444) | Lightweight threads that make one thread per task affordable again. |
| [JEP 338: Vector API (Incubator)](https://openjdk.org/jeps/338) | The first incubation of the API for SIMD computations on the JVM. |
| [JEP 519: Compact Object Headers](https://openjdk.org/jeps/519) | Smaller object headers that cut heap use for programs with many small objects. |
| [JEP 12: Preview Features](https://openjdk.org/jeps/12) | How preview language and VM features work and why they need --enable-preview. |
| [JEP index](https://openjdk.org/jeps/0) | Every JDK Enhancement Proposal, with its status and target release. |

### Java SE API documentation

Reference pages for the core classes the articles mention.

| Resource | What it is for |
|---|---|
| [java.lang.Record](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Record.html) | The base class of every record, with the contract for equals, hashCode and toString. |
| [java.util.concurrent](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/package-summary.html) | Executors, concurrent collections and locks used by game clocks and queues. |
| [java.time.Duration](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/Duration.html) | Typed amounts of time, used for every timeout and time-to-live in configuration. |
| [Virtual threads guide](https://docs.oracle.com/en/java/javase/25/core/virtual-threads.html) | Oracle's guide to using, scheduling and observing virtual threads. |

### Getting a JDK

Where to download OpenJDK builds and follow the project.

| Resource | What it is for |
|---|---|
| [jdk.java.net](https://jdk.java.net/) | Official OpenJDK early-access and general-availability builds. |
| [OpenJDK](https://openjdk.org/) | The home of the open-source Java platform: projects, mailing lists and source. |

### Web standards used by Keystone

The non-Java standards that Keystone's API and file delivery follow.

| Resource | What it is for |
|---|---|
| [RFC 9457: Problem Details for HTTP APIs](https://www.rfc-editor.org/rfc/rfc9457) | The format Keystone uses to explain every refused request. |
| [MDN: Subresource Integrity](https://developer.mozilla.org/en-US/docs/Web/Security/Subresource_Integrity) | How browsers verify downloaded files against a published hash. |
| [MDN: Server-sent events](https://developer.mozilla.org/en-US/docs/Web/API/Server-sent_events) | The one-way streaming protocol partner sites use to hear about new releases. |
| [Semantic Versioning](https://semver.org/) | The version numbering rules every Keystone release follows. |
| [Spring Framework: CORS](https://docs.spring.io/spring-framework/reference/web/webmvc-cors.html) | How Spring decides which browser origins may call an API. |

---

## 🏗️ How the site is built

| Path | What it is |
|---|---|
| `index.html`, `404.html`, `sitemap.xml`, `robots.txt`, `site/` | The generated static site that GitHub Pages serves. Do not edit by hand. |
| `site-src/layout.html` | The page layout: head with every SEO and social tag, header, footer. |
| `site-src/pages.json` | Each page's title, description, keywords, related pages and official Java links, plus navigation, projects and the resources list. |
| `site-src/pages/` | Page bodies as HTML fragments. |
| `site-src/static/` | CSS, JavaScript, images and the Keystone live demo app, copied into `site/`. |
| `scripts/build_site.py` | The site generator (Python 3, no dependencies). |
| `scripts/PreviewImages.java` | Draws a 1200×630 link preview card for every page (title, section, description), run by the build. |
| `keystone/` | The Keystone Java project (Maven). |

```bash
python3 scripts/build_site.py
python3 -m http.server 8000
```

The build needs Python 3 and a JDK (for the preview cards). It refuses to finish when a page has a broken internal link or module import, a duplicate title or description, a description outside 70 to 175 characters, anything other than exactly one `<h1>`, a non-https official link or an unexpanded token.

Every page is ready to be shared and indexed: a unique title and description, a canonical URL, Open Graph and Twitter tags with its **own preview image** (so links shared on WhatsApp, Slack, LinkedIn or X show the page's title card), JSON-LD structured data (articles, breadcrumbs, FAQs, collections, the project and the author), a sitemap entry with its last-commit date, and an entry in the site search index.

To add a project, create its folder next to `keystone/`, add its pages under `site-src/pages/`, and register them and its card in `site-src/pages.json`.

---

## ❓ Questions

<details>
<summary><b>Why is the site static if Keystone is a server?</b></summary>

So that every article, tutorial and reference page loads instantly from GitHub Pages, is indexed by search engines, and keeps working when no server is running. Only the live demo needs Keystone, and it runs on your own machine at `http://localhost:8080`.
</details>

<details>
<summary><b>The live demo says the project is not up at localhost. What do I do?</b></summary>

Start Keystone with `cd keystone && mvn spring-boot:run` and wait for "Started KeystoneApplication". The demo checks again every few seconds. If you run Keystone on another port, add `?server=http://localhost:9090` to the demo address.
</details>

<details>
<summary><b>Do I need Java 27 to follow the articles?</b></summary>

No. The design exercises use records and sealed interfaces, which any JDK from 17 onwards supports. JDK 27 is only needed to run Keystone itself, because it uses preview features and the incubating Vector API.
</details>

<details>
<summary><b>Is Keystone production-ready?</b></summary>

It is a teaching system first: storage is in memory, everything runs in one process, and the design notes list the remaining gaps openly. The architecture, the constraint model and the tests are the parts meant to be reused.
</details>

---

## 🔎 Keywords

java, modern java, java 27, java design, software design, domain modelling java, make illegal states unrepresentable, java records, compact constructor, sealed classes, sealed interfaces, pattern matching for switch, record patterns, virtual threads, project loom, structured concurrency, scoped values, vector api, compact object headers, java generics, java optional, null safety java, java exceptions, immutability java, value objects, typed ids, capability security, audit log, event sourcing, hexagonal architecture, ports and adapters, contract tests, spring boot, spring boot 4, configuration properties, rfc 9457, problem details, cors, server-sent events, websocket, authoritative game server, multiplayer game server java, anti-cheat, lag compensation, federated systems, multi-tenant, subresource integrity, ssrf, FedJVM, Keystone

---

## 📄 License

Copyright (C) 2026 Abhishek Sengar

Keystone, the site generator and the FedJVM website are free software: you can redistribute them and/or modify them under the terms of the **GNU General Public License, version 2 or (at your option) any later version** (`GPL-2.0-or-later`), as published by the Free Software Foundation.

They are distributed in the hope that they will be useful, but **without any warranty**, without even the implied warranty of merchantability or fitness for a particular purpose. See the [`LICENSE`](LICENSE) file for the full text.

Every Java source file in [`keystone/`](keystone/) and [`scripts/`](scripts/), the site generator [`scripts/build_site.py`](scripts/build_site.py) and the design notes [`keystone/design-thinking.txt`](keystone/design-thinking.txt) start with the identifier `SPDX-License-Identifier: GPL-2.0-or-later`, and Keystone's `pom.xml` declares the same licence. The vendored [Lit](https://lit.dev/) runtime in `site-src/static/vendor/` keeps its own BSD-3-Clause license. Java and OpenJDK are trademarks or registered trademarks of Oracle and/or its affiliates; FedJVM is an independent project.
