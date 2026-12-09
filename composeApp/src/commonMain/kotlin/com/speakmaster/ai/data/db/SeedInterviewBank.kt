package com.speakmaster.ai.data.db

import com.speakmaster.ai.domain.model.InterviewQuestion
import com.speakmaster.ai.domain.model.InterviewTrack

private fun iq(
    track: InterviewTrack,
    topic: String,
    difficulty: String,
    question: String,
    keyPoints: List<String>,
    modelAnswer: String
) = InterviewQuestion(
    track = track,
    topic = topic,
    difficulty = difficulty,
    question = question,
    keyPoints = keyPoints,
    modelAnswer = modelAnswer
)

object SeedInterviewBank {
    fun all(): List<InterviewQuestion> = listOf(
        // CORE JAVA & JVM
        iq(
            InterviewTrack.CORE_JAVA_JVM,
            "Collections Internals",
            "Senior",
            "Walk me through how HashMap works internally in Java 8+ and how ConcurrentHashMap differs under high concurrency.",
            listOf(
                "hashCode() perturbation & bucket index via (n - 1) & hash",
                "Linked list to Red-Black Tree conversion (TREEIFY_THRESHOLD = 8, MIN_TREEIFY_CAPACITY = 64)",
                "Load factor 0.75 & power-of-two resizing",
                "ConcurrentHashMap Java 8: CAS on empty bins + synchronized on head node of colliding bin, no global Segment locks"
            ),
            "In Java 8 and later, HashMap stores entries in a backing array of Nodes whose capacity is always a power of two. When you call put, it computes the key's hashCode, mixes the higher bits down to reduce collisions, and finds the bucket index using bitwise AND with capacity minus one. If keys collide, they form a linked list, and once a bucket reaches 8 nodes with table capacity at least 64, it converts into a balanced Red-Black Tree, bounding worst-case lookup to O(log N) instead of O(N). When size exceeds capacity times the 0.75 load factor, it doubles capacity and rehashes. By contrast, HashMap is not thread-safe and can lose updates or corrupt state under concurrent writes. ConcurrentHashMap solves this without locking the whole map: in Java 8+, it uses lock-free CAS when inserting into an empty bucket, and synchronizes only on the head node of that specific bucket on collision, allowing high read and write throughput across threads."
        ),
        iq(
            InterviewTrack.CORE_JAVA_JVM,
            "Java 21 Virtual Threads",
            "Senior",
            "What are Java 21 Virtual Threads, when should you use them over platform threads, and what is thread pinning?",
            listOf(
                "Lightweight JVM-managed threads mounted on carrier platform threads (ForkJoinPool)",
                "Ideal for high-throughput blocking I/O (HTTP calls, JDBC), NOT CPU-bound heavy math",
                "Continuation unmounts when blocking I/O occurs",
                "Pinning occurs inside synchronized blocks or JNI calls; prefer ReentrantLock"
            ),
            "Virtual Threads, finalized in Java 21 via Project Loom, are lightweight threads managed by the JVM rather than the OS. Instead of a 1-to-1 OS thread per task with megabytes of stack, millions of virtual threads can be multiplexed onto a small pool of carrier platform threads. Whenever a virtual thread hits a blocking I/O operation like an HTTP or JDBC call, the JVM parks its continuation and unmounts it so the carrier thread immediately serves another virtual thread. They shine for high-concurrency I/O-bound microservices, letting us write clean synchronous code with reactive-level scalability—though they don't speed up CPU-bound computation. One key gotcha is thread pinning: in Java 21, entering a synchronized block while performing blocking I/O pins the virtual thread to its carrier thread, starving concurrency—so replacing synchronized with ReentrantLock around I/O paths is best practice."
        ),
        iq(
            InterviewTrack.CORE_JAVA_JVM,
            "Multithreading & CompletableFuture",
            "Mid",
            "How do you orchestrate multiple parallel downstream service calls with timeouts and fallbacks using CompletableFuture?",
            listOf(
                "supplyAsync with custom dedicated Executor (avoid shared commonPool for blocking I/O)",
                "allOf / thenCombine for parallel fan-out and aggregation",
                "orTimeout / completeOnTimeout (Java 9+) for SLA bounds",
                "exceptionally / handle for graceful degradation"
            ),
            "To fan out parallel calls cleanly, I avoid the default ForkJoinPool.commonPool for blocking I/O and pass a dedicated bounded Executor or VirtualThreadPerTaskExecutor into CompletableFuture.supplyAsync. I launch independent calls concurrently—say user profile, order history, and loyalty points—then combine them using thenCombine or CompletableFuture.allOf. Crucially, I attach completeOnTimeout or orTimeout from Java 9 onward so one slow downstream call cannot stall the request thread past our SLA, and I chain handle or exceptionally on each branch to return a safe fallback or partial response while logging the failure."
        ),
        iq(
            InterviewTrack.CORE_JAVA_JVM,
            "JVM Memory & Garbage Collection",
            "Senior",
            "Explain the JVM memory model, how G1GC works, and how you diagnose a production memory leak in Java.",
            listOf(
                "Heap (Young: Eden + S0/S1, Old/Tenured) vs Metaspace vs Thread Stacks",
                "G1GC divides heap into equal regions, tracks Remembered Sets, prioritizes garbage-rich regions within pause target",
                "Memory leak causes: static collections, unclosed streams/connections, ThreadLocal without remove()",
                "Diagnosis: jcmd/jmap heap dump -> Eclipse MAT dominator tree & GC roots"
            ),
            "The JVM separates memory into thread-private stacks for frames and local primitives, Metaspace in native memory for class metadata, and the shared Heap divided into Young and Old generations. G1GC partitions the heap into thousands of equal-sized regions, tracks cross-region references via Remembered Sets, and evacuates live objects from the regions with the highest garbage ratio first to stay within a predictable pause-time goal. In Java, a memory leak happens when objects are no longer logically needed but remain reachable from GC roots—common culprits are static caches without eviction, unclosed listeners, or ThreadLocal variables in pooled threads where remove() wasn't called. To diagnose one in production, I check GC logs and Prometheus heap sawtooth trends, capture a heap dump using jcmd GC.heap_dump on an isolated instance, and inspect the Dominator Tree in Eclipse MAT to trace the exact retaining path back to its GC root."
        ),
        iq(
            InterviewTrack.CORE_JAVA_JVM,
            "SOLID & OOP Design",
            "Mid",
            "Can you explain the Dependency Inversion and Open/Closed principles with a real Java example?",
            listOf(
                "OCP: open for extension, closed for modification",
                "DIP: high-level modules depend on abstractions, not concrete implementations",
                "Example: PaymentProcessor depending on PaymentGateway interface with Stripe/Razorpay beans"
            ),
            "The Open/Closed Principle states that modules should be open for extension but closed for modification, while Dependency Inversion states that high-level business logic should depend on abstractions rather than concrete details. In practice, suppose I'm building an order checkout service. Instead of hardcoding a StripeClient inside OrderService with an if-else chain for payment providers, I define a PaymentGateway interface in the domain layer. StripeGateway and RazorpayGateway implement that interface in the infrastructure layer. OrderService receives the PaymentGateway abstraction via constructor injection. When the business adds Apple Pay later, we add a new implementation without modifying a single line of OrderService."
        ),
        iq(
            InterviewTrack.CORE_JAVA_JVM,
            "Java 8–21 Modern Features",
            "Mid",
            "How do Records, Sealed Classes, and Pattern Matching in Java 17–21 improve domain modeling compared to classic POJOs?",
            listOf(
                "Records eliminate boilerplate for immutable data carriers",
                "Sealed classes restrict inheritance hierarchy cleanly",
                "Exhaustive switch pattern matching gives compile-time safety without Visitor boilerplate"
            ),
            "Records, Sealed Classes, and Pattern Matching let us model Algebraic Data Types cleanly in modern Java. A Record gives us a concise immutable value object with canonical constructor, equals, hashCode, and toString generated automatically. Combined with a sealed interface—for example, a PaymentResult sealed interface permitting only Approved, Declined, and Pending—the compiler knows every possible subtype at compile time. Then we can use exhaustive switch pattern matching with deconstruction, so if someone adds a new result state later, the compiler flags every unhandled switch branch immediately, preventing silent runtime bugs."
        ),
        iq(
            InterviewTrack.CORE_JAVA_JVM,
            "equals, hashCode & Immutability",
            "Mid",
            "Why must equals() and hashCode() stay consistent, and how do you create a truly immutable class in Java?",
            listOf(
                "Contract: equal objects must return identical hashCode; reverse not required",
                "Breaking it causes HashMap/HashSet lookups to miss entries",
                "Immutable class: final class, private final fields, no setters, defensive copies for mutable fields/collections"
            ),
            "The contract states that if two objects are equal according to equals(), they must return the exact same hashCode(). If you override equals() without hashCode(), two logically equal keys land in different HashMap buckets, so lookups and Set deduplication silently fail. To build a truly immutable class, I mark the class final so subclasses can't mutate behavior, make all fields private and final, omit setters, and perform defensive copies both in the constructor and in getters for any mutable components like Date or List—or use List.copyOf()."
        ),

        // SPRING BOOT & MICROSERVICES
        iq(
            InterviewTrack.SPRING_BOOT_MICROSERVICES,
            "Spring Boot Auto-Configuration & IoC",
            "Mid",
            "How does Spring Boot Auto-Configuration work under the hood, and what is the Spring Bean lifecycle?",
            listOf(
                "@SpringBootApplication combines @Configuration, @ComponentScan, @EnableAutoConfiguration",
                "AutoConfiguration.imports + @ConditionalOnClass / @ConditionalOnMissingBean",
                "Bean lifecycle: Instantiate -> Populate properties -> BeanNameAware/ApplicationContextAware -> PostProcessBeforeInit -> @PostConstruct/InitializingBean -> PostProcessAfterInit (AOP proxies) -> Ready -> @PreDestroy"
            ),
            "At startup, @SpringBootApplication enables @EnableAutoConfiguration, which reads auto-configuration classes listed in META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports. Each configuration uses @Conditional annotations like @ConditionalOnClass, @ConditionalOnProperty, and @ConditionalOnMissingBean—meaning Spring only wires a default DataSource or Jackson mapper if the library is on the classpath and you haven't defined your own bean. During the Bean lifecycle, Spring instantiates the bean, injects dependencies via constructor or fields, invokes Aware interfaces, runs BeanPostProcessor before-initialization hooks, calls @PostConstruct, then runs after-initialization hooks—which is where AOP proxies for @Transactional or @Async are wrapped—before serving requests and finally calling @PreDestroy on shutdown."
        ),
        iq(
            InterviewTrack.SPRING_BOOT_MICROSERVICES,
            "JPA & Hibernate N+1 Problem",
            "Senior",
            "What causes the Hibernate N+1 query problem, how does @Transactional propagation work, and how do you fix N+1 in production?",
            listOf(
                "1 query loads N parents, then lazy-loading child collections triggers N extra SELECTs",
                "Fixes: JOIN FETCH, @EntityGraph, @BatchSize, or DTO projection queries",
                "Watch out for JOIN FETCH + pagination (in-memory pagination warning) -> solve via 2-step ID fetch + WHERE IN",
                "@Transactional proxy pitfall: self-invocation bypasses proxy; rollback defaults to unchecked exceptions"
            ),
            "The N+1 problem happens when JPA executes 1 query to fetch N parent entities—say 50 Orders—and then executes 50 separate SELECT queries as your code loops over each order's lazily loaded LineItems. I fix this using a JPQL JOIN FETCH or @EntityGraph when fetching single entities or unpaginated lists, or by writing a direct DTO projection query when we only need read-only fields. A crucial nuance is combining JOIN FETCH with pagination: Hibernate falls back to fetching all rows and paginating in memory, so for paginated screens I first query the paginated parent IDs, then run a second JOIN FETCH query using WHERE id IN. Also, with @Transactional, remember Spring uses AOP proxies—calling a @Transactional method from another method in the same class bypasses the proxy completely."
        ),
        iq(
            InterviewTrack.SPRING_BOOT_MICROSERVICES,
            "Resilience4j & Microservices Fault Tolerance",
            "Senior",
            "How do you prevent cascading failures across microservices using Circuit Breakers, Retries, and Idempotency?",
            listOf(
                "Circuit Breaker states: CLOSED -> OPEN -> HALF_OPEN (Resilience4j)",
                "Timeouts + bounded retries with exponential backoff + jitter (only on idempotent operations)",
                "Idempotency keys in Redis/DB to prevent duplicate charges on retry",
                "Bulkhead isolation so one slow downstream doesn't exhaust all Tomcat/worker threads"
            ),
            "To stop one flaky downstream service from taking down the entire platform, I layer timeouts, bulkheads, circuit breakers, and smart retries. First, every HTTP client needs strict connect and read timeouts plus a Resilience4j Bulkhead so a slow dependency only consumes a capped pool of threads. Next, a Circuit Breaker monitors failure-rate and slow-call thresholds; once breached, it trips to OPEN and fails fast with a fallback, protecting both our threads and the struggling service until HALF_OPEN probes confirm recovery. Finally, I only retry transient errors with exponential backoff and jitter on operations protected by an idempotency key stored in Redis or a unique DB constraint, ensuring retries never trigger duplicate payments or orders."
        ),
        iq(
            InterviewTrack.SPRING_BOOT_MICROSERVICES,
            "Spring Security & JWT Architecture",
            "Mid",
            "Design a stateless JWT authentication and refresh-token flow in Spring Security 6.",
            listOf(
                "SecurityFilterChain bean with SessionCreationPolicy.STATELESS",
                "OncePerRequestFilter extracts Bearer token, validates signature/expiry/claims, sets SecurityContextHolder",
                "Short-lived Access JWT (5–15 min) + HttpOnly Secure Refresh Token stored/revocable in Redis/DB",
                "RBAC via @PreAuthorize and method security"
            ),
            "In Spring Security 6, I configure a SecurityFilterChain with CSRF disabled for stateless APIs and SessionCreationPolicy.STATELESS. I register a custom OncePerRequestFilter before UsernamePasswordAuthenticationFilter that reads the Authorization Bearer header, verifies the JWT signature using RS256 or HMAC, checks expiration and issuer, and populates SecurityContextHolder with the user's GrantedAuthorities. Because pure stateless JWTs cannot be easily revoked mid-flight, I keep access tokens short-lived—around 10 minutes—and pair them with a rotating refresh token stored in an HttpOnly cookie and backed by Redis or a database table so compromised sessions can be revoked immediately."
        ),
        iq(
            InterviewTrack.SPRING_BOOT_MICROSERVICES,
            "Kafka & Event-Driven Microservices",
            "Senior",
            "How do you guarantee reliable message publishing and at-least-once idempotent consumption with Kafka and Spring Boot?",
            listOf(
                "Transactional Outbox Pattern + Debezium/poller avoids dual-write DB+Kafka inconsistency",
                "Producer acks=all + enable.idempotence=true",
                "Consumer manual/record-level offset commit + idempotency table/key check",
                "Dead Letter Topic (DLT) with RetryableTopic for poison pills"
            ),
            "A classic pitfall in microservices is the dual-write problem: committing to Postgres and then publishing to Kafka can leave them out of sync if the broker or app crashes in between. I solve that with the Transactional Outbox pattern—writing the business entity and an outbox event row in the exact same local database transaction, and having a Debezium CDC connector or relay publish it to Kafka. On the producer side, I enable acks=all and idempotence. On the consumer side, since Kafka delivers at-least-once, I make consumers idempotent by recording processed event IDs in a deduplication table or Redis, and configure Spring Kafka's @RetryableTopic with exponential backoff routing unrecoverable poison pills to a Dead Letter Topic for inspection."
        ),
        iq(
            InterviewTrack.SPRING_BOOT_MICROSERVICES,
            "Docker & Production Packaging",
            "Mid",
            "How do you optimize a Spring Boot Dockerfile for small image size, fast builds, and fast startup?",
            listOf(
                "Multi-stage build (Maven/Gradle builder -> slim JRE runtime like eclipse-temurin:21-jre-alpine)",
                "Spring Boot layered JARs (dependencies, snapshot-dependencies, application) for Docker layer caching",
                "Non-root user + explicit JVM memory flags (-XX:MaxRAMPercentage=75.0)",
                "Graceful shutdown + /actuator/health readiness/liveness probes"
            ),
            "I use a multi-stage Dockerfile so build tools and source code never ship to production. Using Spring Boot's layered JAR feature or Buildpacks, I separate immutable third-party dependencies from application classes so Docker reuses cached dependency layers on every build. In the final stage, I run on a minimal JRE image as a non-root user, configure MaxRAMPercentage so the JVM respects container cgroup limits, and wire Spring Boot Actuator's liveness and readiness probes alongside server.shutdown=graceful so Kubernetes drains active requests cleanly during rollouts."
        ),

        // DATABASES & SQL
        iq(
            InterviewTrack.DATABASES_SQL,
            "B-Tree Indexing & Composite Indexes",
            "Senior",
            "How do MySQL InnoDB B+Tree indexes work, and what is the leftmost prefix rule for composite indexes?",
            listOf(
                "Clustered index on Primary Key stores full row in leaf nodes; secondary indexes store PK pointer",
                "Composite index (a, b, c) is sorted by a, then b, then c",
                "Leftmost prefix: queries on (a), (a,b), (a,b,c) use index; (b,c) alone skips it",
                "Covering index avoids extra primary-key lookup (Using index in EXPLAIN)"
            ),
            "In MySQL InnoDB, the primary key is a clustered B+Tree index whose leaf pages contain the actual table rows, while secondary indexes store the indexed columns plus the primary key as a pointer. Because B+Tree keeps keys sorted in balanced pages, lookups take O(log N) disk reads. For a composite index on (tenant_id, status, created_at), rows are sorted first by tenant_id, then status, then created_at. Under the leftmost prefix rule, MySQL can use that index for queries filtering on tenant_id alone, tenant_id and status, or all three—but not if you skip tenant_id and filter only on status. Also, if your SELECT only asks for columns already inside the index, it becomes a covering index and skips the extra clustered-index lookup altogether."
        ),
        iq(
            InterviewTrack.DATABASES_SQL,
            "ACID & Transaction Isolation Levels",
            "Senior",
            "Compare the four SQL isolation levels and explain which concurrency anomalies each prevents.",
            listOf(
                "Dirty Read, Non-Repeatable Read, Phantom Read",
                "Read Uncommitted -> Read Committed -> Repeatable Read (MySQL default via MVCC) -> Serializable",
                "MVCC snapshots vs gap locks / Next-Key Locks in InnoDB"
            ),
            "SQL defines four isolation levels trading concurrency for consistency. Read Uncommitted allows dirty reads of uncommitted changes and is rarely used. Read Committed prevents dirty reads—every statement reads a fresh committed snapshot—but can still see non-repeatable reads if another transaction commits between two reads. Repeatable Read, which is MySQL InnoDB's default, uses MVCC snapshots so a transaction sees a consistent view throughout, and InnoDB uses Next-Key locks on locking reads to prevent phantom rows as well. Finally, Serializable enforces strict sequential equivalence using shared read locks, eliminating all anomalies at the cost of higher contention."
        ),
        iq(
            InterviewTrack.DATABASES_SQL,
            "Query Optimization & EXPLAIN",
            "Mid",
            "Walk me through how you optimize a slow SQL query in production using EXPLAIN.",
            listOf(
                "Check EXPLAIN / EXPLAIN ANALYZE: look at type (ALL vs ref/range/const), key, rows, Extra (Using filesort, Using temporary)",
                "Avoid functions on indexed columns (e.g. DATE(created_at) = ... breaks index)",
                "Replace deep OFFSET pagination with keyset/cursor pagination",
                "Consider composite index ordering (equality columns first, range columns last)"
            ),
            "I start by running EXPLAIN ANALYZE on the slow query to inspect the actual execution plan, row estimates, and time spent per node. Red flags include type=ALL meaning a full table scan, huge rows examined versus rows returned, or Using filesort and Using temporary. Common fixes are eliminating functions on indexed columns—for example rewriting YEAR(created_at) = 2026 as a half-open date range so the index stays usable—adding a composite index with equality filters before range filters, and replacing deep OFFSET pagination with cursor-based keyset pagination so the database doesn't scan and discard thousands of earlier rows."
        ),
        iq(
            InterviewTrack.DATABASES_SQL,
            "Normalization vs Denormalization",
            "Mid",
            "When do you deliberately denormalize a relational schema instead of staying in 3rd Normal Form?",
            listOf(
                "3NF eliminates update anomalies and redundancy; ideal for OLTP writes",
                "Denormalize selectively for read-heavy dashboards, historical snapshots (e.g., invoice unit price), or avoiding expensive multi-table joins",
                "Protect consistency via triggers, application transactions, or async materialized views"
            ),
            "I default to 3rd Normal Form for transactional OLTP systems because it eliminates redundant storage and update anomalies. However, I deliberately denormalize in two scenarios. First, for immutable historical accuracy—like storing the product's price and name directly on an OrderItem row so future catalog price edits don't rewrite past invoices. Second, for read-heavy analytics or high-QPS feeds where joining five tables hurts p99 latency—such as maintaining a precomputed comment_count column or a read-optimized summary table updated transactionally or asynchronously."
        ),

        // FRONTEND (REACT & WEB)
        iq(
            InterviewTrack.FRONTEND_REACT_WEB,
            "React Hooks & Rendering Optimization",
            "Mid",
            "Explain when you actually need useMemo and useCallback versus when they hurt performance, and common useEffect pitfalls.",
            listOf(
                "useMemo caches expensive computations or stabilizes object references passed to React.memo children",
                "useCallback stabilizes function identity for memoized children or effect dependencies",
                "Overusing them adds memory/comparison overhead for trivial primitives",
                "useEffect pitfalls: stale closures, missing cleanup for subscriptions/timers, deriving state in effect instead of during render"
            ),
            "Many developers wrap every function in useCallback, which adds allocation and dependency comparison overhead without real benefit if the child component isn't wrapped in React.memo or the value isn't in a dependency array. I reach for useMemo only for genuinely expensive calculations or to keep object references stable for memoized children, and useCallback when passing callbacks to React.memo components or custom hook dependencies. With useEffect, the biggest pitfalls are forgetting cleanup functions for timers and WebSockets—which causes leaks—having stale closures from omitted dependencies, and using useEffect to compute derived state that should simply be calculated inline during render."
        ),
        iq(
            InterviewTrack.FRONTEND_REACT_WEB,
            "Virtual DOM, Reconciliation & Browser Rendering",
            "Mid",
            "How does React reconciliation work, and how does the browser turn HTML/CSS/JS into pixels?",
            listOf(
                "React Fiber diffs Virtual DOM trees using component type and stable keys (never array index for dynamic lists)",
                "Browser Critical Rendering Path: DOM + CSSOM -> Render Tree -> Layout (Reflow) -> Paint -> Composite",
                "Avoid layout thrashing; animate transform/opacity on GPU compositor layer"
            ),
            "React maintains an in-memory Fiber tree representing the UI. When state changes, it diffs the new element tree against the previous one: matching component types update in place, while mismatched types tear down and remount. Stable keys let React track reordered list items accurately instead of scrambling local state. Under the hood in the browser, HTML builds the DOM and CSS builds the CSSOM; combining them produces the Render Tree, followed by Layout to compute geometry, Paint to fill pixels, and Compositing layers onto the GPU. To hit 60fps, I avoid forcing synchronous reflows and animate transform and opacity, which run purely on the compositor thread."
        ),
        iq(
            InterviewTrack.FRONTEND_REACT_WEB,
            "CORS & Web Security",
            "Mid",
            "Why does CORS exist, how does a preflight OPTIONS request work, and how do you fix CORS errors properly in Spring Boot?",
            listOf(
                "Browser Same-Origin Policy protects users from malicious cross-origin requests with ambient credentials",
                "Non-simple requests (custom headers like Authorization, JSON Content-Type, PUT/DELETE) trigger OPTIONS preflight",
                "Backend returns Access-Control-Allow-Origin (never '*' with allowCredentials=true), Allow-Methods, Allow-Headers"
            ),
            "CORS is enforced by the browser as a controlled relaxation of the Same-Origin Policy, protecting logged-in users from malicious sites silently calling APIs using their cookies. Simple GET/POST requests go straight through, but requests with JSON content types, custom headers like Authorization, or PUT/DELETE methods trigger an automatic OPTIONS preflight request first. On a Spring Boot backend, I configure a CorsConfigurationSource bean explicitly listing allowed frontend origins, methods, and headers—remembering that if allowCredentials is true, Access-Control-Allow-Origin cannot be a wildcard star, and Spring Security's .cors() must run before authentication filters so preflight requests aren't rejected with 401."
        ),

        // DSA & SYSTEM DESIGN
        iq(
            InterviewTrack.DSA_SYSTEM_DESIGN,
            "System Design: URL Shortener",
            "Senior",
            "Design a scalable URL Shortener like Bitly handling 100M daily active users and low-latency redirects.",
            listOf(
                "Clarify read-heavy ratio (100:1), short code length (7 chars Base62 = 62^7 ≈ 3.5T)",
                "ID generation: ZooKeeper/Snowflake/DB range allocator (avoid collisions & DB bottleneck)",
                "301 (browser caches, misses analytics) vs 302 (hits server, preserves click analytics)",
                "Read path: CDN / Redis cache-aside in front of sharded DB + async Kafka click-analytics pipeline"
            ),
            "I'd start by clarifying scale: URL shorteners are heavily read-skewed—say 100 reads per write—and redirects need sub-50ms p99 latency. With 7-character Base62 codes, we get roughly 3.5 trillion unique URLs. For collision-free generation at scale, I'd use a distributed range allocator or Snowflake-style 64-bit ID generator encoded in Base62 rather than random hashing with retry loops. For redirects, I'd return HTTP 302 rather than 301 if we need accurate click analytics, since 301s are cached aggressively by browsers. On the read path, a Redis cluster sits as a cache-aside layer in front of a key-value store sharded by short code, handling 80–90% of hot redirects in memory, while click events are emitted asynchronously to Kafka for analytics aggregation."
        ),
        iq(
            InterviewTrack.DSA_SYSTEM_DESIGN,
            "System Design: Distributed Rate Limiter",
            "Senior",
            "How would you design a distributed API Rate Limiter across multiple API Gateway instances?",
            listOf(
                "Algorithms: Token Bucket (burst-friendly) vs Sliding Window Log/Counter",
                "Centralized atomic state via Redis + Lua script (EVAL) to avoid read-then-write race conditions",
                "Failure mode: fail-open vs fail-closed depending on security vs availability",
                "Response headers: X-RateLimit-Remaining, Retry-After with HTTP 429"
            ),
            "For an API gateway rate limiter, I prefer the Token Bucket algorithm when we want to allow short bursts while capping average throughput, or a Sliding Window Counter for strict accuracy with low memory overhead. Because multiple stateless gateway nodes handle requests concurrently, storing counters in local memory breaks global limits—so I centralize state in Redis. Crucially, checking and decrementing the bucket cannot be two separate Redis calls, or concurrent requests will race; I execute it atomically inside a single Redis Lua script. We return HTTP 429 with Retry-After headers when exhausted, and configure the gateway to fail open if Redis ever blips on non-critical endpoints so a cache outage doesn't cause a total site outage."
        ),
        iq(
            InterviewTrack.DSA_SYSTEM_DESIGN,
            "DSA: Sliding Window & Hashing",
            "Mid",
            "How do you explain the Sliding Window + HashMap pattern verbally for 'Longest Substring Without Repeating Characters'?",
            listOf(
                "Naive O(N^2) checks all substrings; Sliding Window achieves O(N) time and O(min(N, charset)) space",
                "Two pointers (left, right) + HashMap<Char, Int> storing last seen index",
                "When char seen inside current window (>= left), jump left = lastIndex + 1"
            ),
            "Brute-forcing all substrings takes O(N squared) time. Instead, I use a Sliding Window with two pointers—left and right—and a HashMap mapping each character to its most recent index. As the right pointer expands through the string, if we encounter a character that already exists in the map AND its last index is greater than or equal to our current left boundary, we jump left directly to lastIndex + 1 instead of shrinking one step at a time. At every step, we update the character's index and track the maximum window length (right - left + 1). Since each pointer moves forward at most N times, total time complexity is O(N) and space complexity is O(min(N, alphabet size))."
        ),
        iq(
            InterviewTrack.DSA_SYSTEM_DESIGN,
            "DSA: Trees & Graphs (BFS vs DFS)",
            "Mid",
            "How do you choose between BFS and DFS, and how do you explain topological sort in an interview?",
            listOf(
                "BFS (Queue): shortest path in unweighted graphs, level-order traversal",
                "DFS (Recursion/Stack): cycle detection, connected components, backtracking, path existence",
                "Topological Sort (Kahn's BFS with in-degrees) for DAG dependency resolution like build systems"
            ),
            "I reach for BFS with a queue whenever I need the shortest path in an unweighted graph or level-by-level traversal, because BFS explores nodes in increasing distance from the source. I choose DFS when exploring all paths, backtracking, or checking connectivity and cycles. For dependency scheduling—like course prerequisites or Maven module builds—I explain Kahn's algorithm for Topological Sort: build an adjacency list and an in-degree count for each node, push all nodes with zero in-degree into a queue, pop them one by one while decrementing neighbors' in-degrees, and if the output count equals total nodes, we have a valid ordering; otherwise there's a dependency cycle."
        ),

        // HR & BEHAVIORAL (STAR)
        iq(
            InterviewTrack.HR_BEHAVIORAL_STAR,
            "Tell Me About Yourself",
            "All Levels",
            "Tell me about yourself and why you're excited about this Java Full Stack / SDE role.",
            listOf(
                "Present -> Past -> Future formula (60–75 seconds crisp)",
                "Highlight measurable impact (latency, throughput, reliability, delivery)",
                "Connect directly to why this team's scale/domain excites you"
            ),
            "I'm a Java Full Stack Software Engineer with experience building scalable backend services in Java and Spring Boot alongside responsive React and Kotlin interfaces. In my recent project, I led the redesign of our order-processing and reporting pipeline—fixing Hibernate N+1 bottlenecks, adding Redis caching, and cutting p95 API latency by 55% while supporting zero-downtime releases. Before that, I built full-stack customer portals with JWT authentication and clean CI/CD automation. Right now, I'm excited about joining a strong engineering team like yours where I can own high-throughput distributed systems end-to-end and keep raising the bar on code quality and reliability."
        ),
        iq(
            InterviewTrack.HR_BEHAVIORAL_STAR,
            "Handling a Production Incident (STAR)",
            "Mid",
            "Tell me about a time you diagnosed and resolved a critical production bug under pressure.",
            listOf(
                "Situation: brief context & business impact",
                "Task: your clear ownership",
                "Action: systematic triage (metrics/logs -> rollback/mitigation -> root cause fix)",
                "Result: measurable recovery + long-term prevention"
            ),
            "During a major promotional launch, our checkout service suddenly started throwing 504 timeouts for roughly 15% of users. As the on-call backend engineer, my priority was restoring service fast and then finding the root cause. I first checked our observability dashboard and noticed database connection pool saturation coinciding with a newly deployed webhook listener. Instead of debugging live on a broken release, I triggered a feature-flag rollback within four minutes to stabilize checkout. Afterwards, profiling showed a synchronous external HTTP call inside a @Transactional block was holding DB connections open during third-party slowness. I refactored the webhook dispatch to an async outbox queue with strict timeouts and added a connection-pool saturation alert. Checkout error rates dropped back to 0.01%, and that architecture pattern became our team standard."
        ),
        iq(
            InterviewTrack.HR_BEHAVIORAL_STAR,
            "Disagreement & Teamwork (STAR)",
            "Mid",
            "Describe a time you disagreed with a teammate or manager on a technical decision. How did you resolve it?",
            listOf(
                "Focus on objective trade-offs, not ego",
                "Listen deeply to the other side's constraints",
                "Propose a small benchmark/prototype or disagree-and-commit"
            ),
            "When designing a new notification service, a senior teammate advocated splitting it into four separate microservices immediately, while I believed a modular monolith with clean internal boundaries would get us to market faster without distributed operational overhead. Rather than debating opinions, I asked to understand his main concern—which turned out to be isolating bursty email retries from core API latency. Together we wrote a two-page trade-off doc and ran a quick load prototype: keeping one Spring Boot deployment with a separate Kafka consumer group and bulkhead solved the isolation risk while cutting deployment complexity by 70%. He agreed to start modular and revisit extraction if throughput crossed 5k RPS, which shipped three weeks ahead of schedule."
        )
    )
}
