# Hibernate query audit

This audit covers the Java sources under `src/main/java` in ActivityMaster, EntityAssist and the neighbouring ne1world checkout on 2 December 2026. The suite uses Hibernate ORM 8.0.0.CR2 and Hibernate Reactive 5.1.0.CR3. The counts below measure source call sites. One site can construct many SQL statements at runtime. [Hibernate Reactive migration guide](https://docs.hibernate.org/reactive/5.1/migration-guide/)

## EntityAssist count callers

| ActivityMaster module | Builder count calls in the checked-in revision | Exact-count terminals after the changes |
| --- | ---: | ---: |
| Client | 21 | 16 |
| Core | 19 | 1 |
| Geography | 12 | 0 |

The 16 client totals implement `numberOf…()` for relationships. Each corresponding `has…()` uses the same filtered builder and calls `exists()`. Core's remaining total is `countDefaultSecurity()`. The bootstrap paths use `hasDefaultSecurity()` to test whether a row already has any in-date grants. The Mail parser's `Multipart.getCount()` is a MIME part count. The ne1.world production Java scan found no direct EntityAssist `getCount()` calls. Test probes that assert an exact count continue to exercise that API.

Use `getOrNull()` when the caller needs the matching row and creates an alternative on a miss. The structured-address component and type, telephone anchor type, active flag and resource item type lookups now read their existing value in one query. Some geography and service lookups apply different constraints or prepare a detached projection on the hit path. Their existence gates and subsequent lookups have distinct responsibilities.

## Native query inventory

| Source tree | Native Hibernate query creation sites after the changes | Main concentrations |
| --- | ---: | --- |
| ActivityMaster | 221 in 42 files | Core 47, Marketplace 39, Documents 34, Forums 21, Notifications 17, Conversations 16, Payments 11, Client 9, Wallet 6, Native Image 6, Translations 5, Geography 3, Profiles 3, User Sessions 3, Mail 1 |
| ne1.world | 231 in 72 files | Plugin Support 92, Web Core 34, Lobby Service 18, Profile Boundary 17, Ripples and Pomodoro 10 each, Achievements 8, Workspace 7. Other boundaries account for 35. |
| EntityAssist | 2 in one file | Native Image PostgreSQL smoke setup |

To list each location from the DevelopmentSuite checkout, run the following command. It includes calls that pass assembled SQL. Vert.x SQL clients, migrations, HQL and test sources fall outside this native Hibernate call-site metric.

```sh
rg -n '\bcreateNative(Query|MutationQuery|SelectionQuery)\s*\(' \
  -g '**/src/main/java/**/*.java' ActivityMaster EntityAssist ../ne1world
```

| Query shape | Decision and examples |
| --- | --- |
| Presence by primary key | Wallet account and movement replay, Payment attempt replay and Profile party lookup now use EntityAssist `exists()`. Admission, locks and replay validation stay in the service. |
| Mapped scalar by primary key | `EA.selectById()` uses the caller's stateless session and typed metamodel attributes, including for plain JPA entities. Core reads only the binary column of `ResourceItemDataValue` and keeps its nullable result and defensive copy. |
| Facets and grouped projections | EntityAssist applies every grouping key and every HAVING condition in the same criteria query. An attribute count projects SQL COUNT. An exact total on a grouped builder counts groups and the builder can still return the projected rows. Marketplace facet queries also share a dynamically assembled search predicate with the item list and total. Any migration should compare all three on the same dataset. |
| Recursive and correlated predicates | The structured-address ancestry query uses a bounded recursive edge traversal with a database-clock validity check. Its outer projection now uses EXISTS. The ne1.world connection relationship probe likewise uses EXISTS and keeps its realm, endpoint, visibility and grant predicates. |
| Exact cardinality and totals | Translation token validation compares the count with the number of distinct input tokens. NE1 canonical authority checks can explicitly reject duplicate identity or grant rows. Notification unread counts and marketplace result totals return numbers to callers. |
| Database-specific operations | Transaction-scoped advisory locks, ordered locking reads, conflict-aware writes, materialized actor-token expansion, JSON operations and window functions carry concurrency or PostgreSQL-specific behavior. Existing native statements express these requirements directly. |
| Native counts still worth profiling | NE1 profile self-access and workspace taxonomy installation each check a grant count before creating a missing grant. A native EXISTS can express these checks. The installer SQL and its grant fixtures are the appropriate place to verify each change. |

## PostgreSQL plan check

On PostgreSQL 18, a disposable 100,000-row fixture represented enterprise, relationship type and active status, with a partial index on the two keys for active links. A matching pair had 667 active rows. `EXPLAIN (ANALYZE, BUFFERS)` showed the count feeding all 667 rows from a bitmap heap scan into the aggregate. EXISTS returned after one index entry and one heap fetch. A missing enterprise returned false with zero heap fetches. These are fixture observations. Application latency depends on real cardinalities, indexes, locks and round trips.

The ne1.world pending-requests page benchmark returned 20 items and a continuation cursor in each of 35 reads against a fresh PostgreSQL 18 database. Each page executed four SQL statements. This establishes a query-count baseline for future changes to the page.

## Verification

| Scope | Result |
| --- | --- |
| EntityAssist | 11 tests passed, including grouped totals, multiple HAVING predicates, nullable projections and reuse after an existence check. |
| ActivityMaster | 75 tests passed across type management, security, hierarchy, profiles, geography, documents, Mongo-backed resource JSON, wallet and payments. Three additional address-management tests failed on the required `address.addresstypeid` column. All three produced the same PostgreSQL constraint violation on the original sources. |
| ne1.world | 187 tests passed across business registration, profile authority, connections and canonical identity, including the separately enabled pending-requests page benchmark. |
