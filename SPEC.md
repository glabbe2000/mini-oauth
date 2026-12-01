# Mini OAuth 2.0 Platform — Specification

> Source: *Défi technique – Mini plateforme OAuth 2.0* (Portage Cybertech, PDF in repo root), plus decisions agreed with the project owner during spec review.
> Status markers: **[C]** = from the challenge, **[O]** = from the project owner, **[D]** = design decision agreed during review, **⚠ OPEN** = still to be confirmed/verified.

---

## 1. Context

This is a technical test for a job application. The evaluators will look at:

- understanding of API security mechanisms;
- basic knowledge of OAuth 2.0 and JWT;
- use of Spring frameworks and Java security APIs;
- code quality, readability, testability;
- architecture choices and the ability to explain them;
- how AI tools are integrated in the dev cycle (prompts, generated code, adjustments).

Consequence: **every piece of code must be explainable**. We favour standard, framework-provided mechanisms and keep our own code small and readable.

---

## 2. Requirements

### 2.1 Functional (from the challenge)

1. **[C]** Provide two REST APIs: an **Authorization Server** (AS) and a **Resource Server** (RS).
2. **[C]** The AS issues **signed JWTs**.
3. **[C]** A caller obtains a token with a **POST request carrying the subject as a parameter**.
4. **[C]** The RS exposes a **secured HelloWorld endpoint**.
5. **[C]** The RS **verifies and validates** tokens issued by the AS.
6. **[C]** To simulate key rotation, the RS can verify a token **signed with a new key**. A full rotation mechanism on the AS is *not* required.
7. **[C]** An end-to-end demo can be done with Postman or another tool (→ IntelliJ HTTP Client, see req. 14).
8. **[C]** Java / Spring Boot.
9. **[C]** Delivered as a GitHub repository.
10. **[C][O]** A README with build, run and test instructions, plus any relevant information.

### 2.2 Non-functional (from the project owner)

11. **[O]** Java 25, with the **latest stable version** of every framework and library (see §5).
12. **[O]** Unit tests for Service-layer classes.
13. **[O]** Integration tests using `@SpringBootTest`.
14. **[O]** IntelliJ HTTP Client request files in a root folder named `httpRequest/`.
15. **[O]** REST inputs/outputs use `*DTO` classes. Service-layer inputs/outputs use `*Model` classes. **DTOs never reach the Service layer and Models never reach the Controller layer.** Where a Controller calls a Service, a `*Facade` sits between them and converts DTO ↔ Model with MapStruct.
16. **[O]** The demo runs both `@SpringBootApplication` classes from IntelliJ, plus the ITs. No deployment.
17. **[O]** Coding rules:
    1. Composition over inheritance.
    2. Small classes and small methods.
    3. Javadoc only when the method name and parameters aren't self-explanatory.
    4. No comments on trivial code. Comments only for complex or non-standard code.
    5. Prefer existing libraries (Spring, Lombok, Apache Commons, Guava, …) over hand-written equivalents.
    6. Lombok rather than Java records. `@Value` (getters only, immutable) for DTOs and Models; `@Getter`/`@Setter`/`@Data` only where mutation is genuinely needed.

---

## 3. Design decisions (agreed during review)

These are **not** in the challenge. Each one is a deliberate choice and should be presented as such in the README and in the interview.

| # | Decision | Rationale |
|---|----------|-----------|
| D1 | **Maven multi-module**: `authorization-server`, `resource-server`, `e2e-tests`. | Two separately runnable apps show that the RS only knows the AS's *public* keys, fetched over HTTP. |
| D2 | AS built on **Spring Authorization Server** (part of Spring Security 7) with the standard `client_credentials` grant, plus an `OAuth2TokenCustomizer` that copies the `subject` request parameter into the `sub` claim. ✅ Confirmed by the spike (build step 2), so the custom-endpoint fallback isn't needed. | Maximum reuse of standard, battle-tested code. Keeps the standard token endpoint and client authentication while honouring "subject as a parameter". Known semantic stretch: `client_credentials` normally means "token for the client itself". Here it means "a trusted client asks for a token about `subject`". Document this. |
| D3 | The token endpoint **requires client authentication** (`client_secret_basic` = HTTP Basic `client_id:client_secret`). One client is registered in `application.yml` with a **BCrypt-hashed** secret. | The challenge leaves the endpoint open, so anyone could mint a token for anyone. The token endpoint authenticates *clients*, not users. User + password at the token endpoint would be the *Resource Owner Password Credentials* grant, which RFC 9700 (OAuth 2.0 Security BCP) says **MUST NOT** be used and OAuth 2.1 removes. |
| D4 | **Key rotation simulation**: RSA keys live in memory on the AS, each with a unique `kid`. `POST /admin/keys/rotate` generates a new **active signing key**. The previous key's **private part is discarded** and only its **public part stays published** in the JWKS, so tokens it signed remain verifiable but nothing new can be signed with it. The RS re-fetches the JWKS when it meets an unknown `kid`. | Shows real-world rotation (publish new key, keep old key for verification only) without a full lifecycle (scheduling, retirement, persistence). |
| D5 | `/admin/**` is protected by **separate admin credentials** (HTTP Basic, `ROLE_ADMIN`), distinct from the OAuth client. The user comes from Boot's standard `spring.security.user.*` properties with a `{bcrypt}` password, so there's no own code. | Rotating keys is an operator action, not something an OAuth client should be able to trigger. |
| D6 | HelloWorld requires scope **`hello.read`**. | Shows the difference between authentication and authorization: no or invalid token → **401**; valid token without the scope → **403**. |
| D7 | Tokens carry **`aud` = `hello-api`** (the RS's identifier). The RS validates signature, `iss`, `aud`, `exp`/`nbf`. | Without audience validation, a token minted for another API would be accepted. Claims follow RFC 9068 (JWT profile for access tokens): `iss`, `sub`, `aud`, `exp`, `iat`, `jti`, `client_id`, `scope`. |
| D8 | **RS256**, RSA 2048-bit keys, token TTL **5 minutes** (configurable). | Asymmetric signing: the RS never holds a secret able to *create* tokens. HS256 would require sharing the signing secret with every RS. |
| D9 | **OpenAPI / Swagger UI** (springdoc) on both apps. | Self-documenting endpoints. Limitation: springdoc only sees `@RestController`s, so the SAS filter endpoints (`/oauth2/token`, `/oauth2/jwks`) are not listed. |
| D10 | **Controller → Facade → Service** wherever an own `@RestController` calls a Service (here: key rotation and HelloWorld). The Facade converts DTO ↔ Model with a MapStruct mapper, the Controller only knows DTOs, and the Service only knows Models. Framework-provided endpoints (SAS token/JWKS/metadata) have no own layers. | Strict boundary between the REST contract and the business model, without adding layers where we write no code. |
| D11 | **Tests**: unit tests for services; `@SpringBootTest` ITs per module (RS ITs serve a test JWKS with OkHttp `MockWebServer`); a dedicated **`e2e-tests`** module starts **both packaged jars as separate processes** (`java -jar`, free ports) and runs the full rotation scenario over real HTTP. | Per-module ITs cover each app's edge cases in isolation. The e2e test proves the real cross-server flow, including the unknown-`kid` JWKS refresh, and that the packaged jars work. *Changed during implementation:* the original plan of both apps in one JVM doesn't work cleanly. Both jars ship an `application.yml` (one hides the other), and on a shared classpath each context picks up the other app's auto-configuration (e.g. SAS's `JwtDecoder` built from a local random key could replace the RS's JWKS-based one). |
| D12 | Ports: AS **9000**, RS **8080**. | Conventional (SAS samples use 9000). |
| D13 | `subject` **must be a UUID**: canonical `8-4-4-4-12` hex form, accepted case-insensitively and emitted in lowercase in `sub` (RFC 9562 §4). Anything else → `400 invalid_request`. | The challenge doesn't define it. A good `sub` is an opaque, stable, unique user id. An email can change, can be reassigned and is PII readable by anyone holding the token; a name isn't unique. Enforcing a UUID makes that best practice explicit. Watch out: `java.util.UUID.fromString` is lenient (it accepts e.g. `1-1-1-1-1`), so validation must check the canonical format, not just that parsing succeeds. |

---

## 4. Out of scope

1. Full key-rotation lifecycle on the AS: scheduled rotation, key retirement/expiry, grace periods.
2. Persistent storage of clients, keys, users or authorizations. Everything is in memory, and a restart of the AS produces a new key set, which invalidates outstanding tokens.
3. Multi-instance/clustered AS (the key state is per JVM).
4. End-user login flows: `authorization_code`, PKCE, login page, consent, OpenID Connect (ID tokens, userinfo).
5. Refresh tokens (not issued for `client_credentials`), token revocation, token introspection, opaque tokens. SAS may expose some of these endpoints by default; they are neither used nor tested.
6. Multiple clients, dynamic client registration, and other client-auth methods (`private_key_jwt`, mTLS).
7. Production-grade key storage (KMS, HSM, keystore files).
8. HTTPS/TLS. In production the token endpoint **must** be served over TLS (credentials and tokens travel in clear otherwise).
9. Docker, docker-compose, CI/CD, any deployment.
10. Postman collection (replaced by IntelliJ HTTP Client files).
11. OpenAPI documentation of the SAS filter endpoints.
12. Rate limiting, audit logging, metrics/monitoring.
13. Any frontend.
14. Enforcing the `typ: at+jwt` header (RFC 9068).

---

## 5. Tech stack

Versions verified on Maven Central on **2026-12-01**. Libraries managed by the Spring Boot BOM are not pinned separately.

| Concern | Choice | Version |
|---------|--------|---------|
| Language | Java | **25** |
| Build | Maven (multi-module) | Maven 3.9+ / plugins managed by Boot (compiler 3.16.0, surefire/failsafe 3.6.1) |
| Framework | Spring Boot | **4.2.0** |
| Security | Spring Security (includes Spring Authorization Server) | **7.2.0** (Boot-managed) |
| AS starter | `spring-boot-starter-security-oauth2-authorization-server` | Boot-managed |
| RS starter | `spring-boot-starter-security-oauth2-resource-server` | Boot-managed |
| JWT/JOSE | Nimbus JOSE + JWT (transitive via Spring Security) | Boot-managed |
| JSON | Jackson **3** (Boot 4 default, package `tools.jackson`) | 3.1.8 (Boot-managed) |
| Boilerplate | Lombok | **1.18.48** |
| Mapping | MapStruct (+ `lombok-mapstruct-binding` 0.2.0) | **1.6.3** (latest stable; 1.7.0 is still Beta) |
| Utilities | Apache Commons Lang 3 (only if needed) | 3.22.0 |
| API docs | springdoc-openapi (`springdoc-openapi-starter-webmvc-ui`) | **3.2.1** |
| Unit tests | JUnit Jupiter 6, Mockito, AssertJ | 6.1.3 / 5.24.0 / 3.27.7 (Boot-managed) |
| ITs | `spring-boot-starter-test`, `@SpringBootTest`, `MockMvc` / `RestTestClient` | Boot-managed |
| JWKS stub (RS ITs) | OkHttp `mockwebserver3-junit5` | **5.5.1** |
| Manual demo | IntelliJ HTTP Client (`httpRequest/*.http`) | — |

Version-related notes:
- Boot 4 still publishes the old starter names (`spring-boot-starter-oauth2-*`). We use the new `spring-boot-starter-security-oauth2-*` names.
- Lombok and MapStruct both run as annotation processors. They must be declared in `maven-compiler-plugin` `annotationProcessorPaths` in this order: Lombok, `lombok-mapstruct-binding`, MapStruct processor.

---

## 6. Architecture

### 6.1 Overview

```
                      (1) POST /oauth2/token
                          Basic demo-client:****
                          grant_type=client_credentials&scope=hello.read&subject=<uuid>
 ┌──────────────┐  ───────────────────────────────────────────►  ┌──────────────────────────┐
 │              │  ◄───────────────────────────────────────────  │  Authorization Server     │
 │   Caller     │      { access_token: <JWT signed, kid=K1> }    │  :9000                    │
 │ (IntelliJ    │                                                │  - /oauth2/token  (SAS)   │
 │  HTTP client │                                                │  - /oauth2/jwks   (SAS)   │
 │  / e2e test) │                                                │  - /admin/keys/rotate     │
 │              │                                                └────────────▲─────────────┘
 │              │      (2) GET /api/hello                                     │ (3) GET /oauth2/jwks
 │              │          Authorization: Bearer <JWT>          ┌─────────────┴────────────┐
 │              │  ───────────────────────────────────────────► │  Resource Server :8080    │
 │              │  ◄─────────────────────────────────────────── │  - /api/hello             │
 └──────────────┘      { "message": "Hello, <uuid>!" }          │  validates sig/iss/aud/   │
                                                                │  exp/scope                │
                                                                └──────────────────────────┘
```

The RS fetches the JWKS (public keys only) lazily and caches it. When a token arrives with an **unknown `kid`**, it re-fetches the JWKS.

### 6.2 Key-rotation scenario (the demo's core)

1. AS starts with key **K1** (active). JWKS = {K1}.
2. Client gets **token A** (header `kid=K1`). RS validates it: 200.
3. Admin calls `POST /admin/keys/rotate`. AS generates **K2** and makes it active. JWKS = {K2, K1}.
4. Client gets **token B** (`kid=K2`).
5. RS receives token B. `kid=K2` isn't in its cache, so it re-fetches the JWKS, finds K2, and returns 200.
6. RS receives token A again. K1 is still published, so it returns 200.

### 6.3 Module layout

```
mini-oauth/
├── pom.xml                         parent: Boot 4.2.0, Java 25, plugin & processor config
├── authorization-server/
│   └── src/main | src/test (unit) | src/test-integration (IT)
├── resource-server/
│   └── src/main | src/test (unit) | src/test-integration (IT)
├── e2e-tests/                      runs both packaged jars as processes
│   └── src/test-e2e
├── httpRequest/
│   ├── http-client.env.json        demo URLs + demo credentials
│   ├── 01-token.http
│   ├── 02-hello.http
│   ├── 03-jwks.http
│   └── 04-key-rotation-scenario.http
├── README.md
└── SPEC.md
```

`spring-boot-maven-plugin` repackages with `<classifier>exec</classifier>`: the executable jar is `*-exec.jar`, and the plain jar stays a normal dependency. `e2e-tests` declares both app modules as test dependencies with all transitive dependencies excluded. That's only so the reactor packages them first; their classes aren't used. Failsafe passes the jar paths as system properties.

### 6.4 Authorization Server (`com.glabbe2000.minioauth.authserver`)

Packages are organized **by type** **[O]**: `config`, `controller`, `dto`, `facade`, `mapper`, `model`, `repository` (in-memory key storage), `security` (Spring Authorization Server extensions), `service`. Tests mirror the package of the class they test.

| Package | Class | Responsibility |
|---------|-------|----------------|
| `config` | `AuthorizationServerSecurityConfig` | `SecurityFilterChain` for SAS endpoints (token, JWKS, metadata). Plugs `SubjectAuthenticationValidator` into the `client_credentials` provider, chained after SAS's default scope validator. |
| `config` | `AdminSecurityConfig` | `SecurityFilterChain` for everything else: `/admin/**` (HTTP Basic, `ROLE_ADMIN`), permit-all for Swagger UI and `/error`, deny all the rest. Stateless, CSRF disabled (non-browser API). |
| `config` | `TokenProperties` | `@ConfigurationProperties("minioauth.token")`: `audience`. |
| `config` | (Boot auto-config) | Registered client from `spring.security.oauth2.authorizationserver.client.*` (hashed secret, scope, grant, TTL). Admin user from `spring.security.user.*`. |
| `service` | `RsaKeyFactory` | Generates a 2048-bit RS256 signing `RSAKey` with a random UUID `kid` (Nimbus `RSAKeyGenerator`). |
| `model` | `SigningKeys` | Immutable snapshot: active key (with private part) + retired keys (public part only). `rotateTo()`, `publishedKeySet()`, `publishedKeyIds()`. |
| `repository` | `SigningKeyStore` | Holds the current `SigningKeys` in an `AtomicReference`; `current()`, `rotate()`. Thread-safe. |
| `config` | `JwkConfig` | Two beans: the `JWKSource` published at `/oauth2/jwks` (public keys, active + retired), and the `JwtEncoder` used by SAS to sign (sees **only** the active private key, so no key-selection ambiguity). |
| `security` | `SubjectParameterResolver` | Reads the `subject` request parameter; returns it as a lowercase canonical UUID or throws `invalid_request` (missing, repeated, non-canonical). |
| `security` | `SubjectAuthenticationValidator` | SAS `client_credentials` validation hook: rejects an invalid `subject` with `400` before any token is generated. |
| `security` | `AccessTokenClaimsCustomizer` | `OAuth2TokenCustomizer<JwtEncodingContext>`: `sub` = subject, `aud` = configured audience, `client_id` claim. |
| `controller` | `KeyRotationController` | `POST /admin/keys/rotate` → `KeyRotationResponseDTO`. Knows only DTOs. |
| `facade` | `KeyRotationFacade` | Calls the service and maps `KeyRotationModel` → `KeyRotationResponseDTO`. |
| `service` | `KeyRotationService` | Business logic: rotate and return a `KeyRotationModel` (active `kid`, published `kid`s). Knows only Models. |
| `mapper` | `KeyRotationMapper` | MapStruct `KeyRotationModel` → `KeyRotationResponseDTO`. |
| `model` / `dto` | `KeyRotationModel` / `KeyRotationResponseDTO` | Service-layer result / REST response (`activeKeyId`, `publishedKeyIds`). |

### 6.5 Resource Server (`com.glabbe2000.minioauth.resourceserver`)

| Package | Class | Responsibility |
|---------|-------|----------------|
| `config` | `ResourceServerSecurityConfig` | `SecurityFilterChain`: `/api/hello` requires `SCOPE_hello.read`; Swagger UI permitted; everything else authenticated; `oauth2ResourceServer().jwt()`. |
| `controller` | `HelloController` | `GET /api/hello` → `HelloResponseDTO`. Gets the subject from the authenticated `Jwt`. Knows only DTOs. |
| `facade` | `HelloFacade` | Calls the service with the subject and maps `HelloModel` → `HelloResponseDTO`. |
| `service` | `HelloService` | Builds a `HelloModel` greeting for a subject. Knows only Models. |
| `mapper` | `HelloMapper` | MapStruct `HelloModel` → `HelloResponseDTO`. |
| `model` / `dto` | `HelloModel` / `HelloResponseDTO` | Service-layer result / REST response (`message`). |

JWT validation relies on Spring Boot properties, with no custom decoder unless the spike shows one is needed:

```yaml
spring.security.oauth2.resourceserver.jwt:
  jwk-set-uri: http://localhost:9000/oauth2/jwks   # where to fetch public keys
  issuer-uri:  http://localhost:9000               # used for `iss` validation
  audiences:   hello-api                           # `aud` validation
```

Setting `jwk-set-uri` explicitly avoids an OIDC/metadata discovery call at startup, so the RS can start before the AS.

### 6.6 Endpoints

| App | Method & path | Auth | Purpose |
|-----|---------------|------|---------|
| AS | `POST /oauth2/token` | HTTP Basic (client) | Issue JWT. Form params: `grant_type=client_credentials`, `subject`, optional `scope`. |
| AS | `GET /oauth2/jwks` | none | Public keys (JWK Set). |
| AS | `GET /.well-known/oauth-authorization-server` | none | AS metadata (provided by SAS). |
| AS | `POST /admin/keys/rotate` | HTTP Basic (admin) | Generate a new active signing key. |
| AS/RS | `/swagger-ui.html`, `/v3/api-docs` | none | OpenAPI. |
| RS | `GET /api/hello` | Bearer JWT with `hello.read` | HelloWorld. |

### 6.7 Token format (example)

```json
// header
{ "alg": "RS256", "kid": "6c1f…-…" }
// payload
{
  "iss": "http://localhost:9000",
  "sub": "3f2b8c1e-9d4a-4e7b-a6c5-1b2d3e4f5a6b",
  "aud": ["hello-api"],
  "client_id": "demo-client",
  "scope": ["hello.read"],
  "iat": 1796000000, "nbf": 1796000000, "exp": 1796000300,
  "jti": "…"
}
```

Token response (RFC 6749 §5.1, produced by SAS):
```json
{ "access_token": "eyJ…", "token_type": "Bearer", "expires_in": 299, "scope": "hello.read" }
```

### 6.8 Expected error behaviour

| Situation | Status | Details |
|-----------|--------|---------|
| Token request, wrong/missing client credentials | 401 | `{"error":"invalid_client"}` |
| Token request, missing, blank or non-UUID `subject` | 400 | `{"error":"invalid_request"}` (where it's raised: ⚠ OPEN, O2) |
| Token request, scope not allowed for client | 400 | `{"error":"invalid_scope"}` |
| Hello, no token | 401 | `WWW-Authenticate: Bearer resource_metadata="…/.well-known/oauth-protected-resource"` (Spring Security 7 adds the RFC 9728 metadata pointer) |
| Hello, bad signature / unknown key / expired / wrong `iss` / wrong `aud` | 401 | `WWW-Authenticate: Bearer error="invalid_token"` |
| Hello, valid token without `hello.read` | 403 | `WWW-Authenticate: Bearer error="insufficient_scope"` |
| Rotate, no or wrong admin credentials (including OAuth client credentials) | 401 | |

### 6.9 Configuration and demo credentials

Credentials are kept in `application.yml`, overridable through environment variables, and hashed with `{bcrypt}`. The plaintext demo values appear only in `httpRequest/http-client.env.json` and the README, flagged as **demo-only**.

| What | Proposed value |
|------|----------------|
| OAuth client | `demo-client` / `changemeplease` (scope `hello.read`) |
| Admin user | `admin` / `changemeplease-admin` |

### 6.10 Testing strategy

| Level | Where | What |
|-------|-------|------|
| Unit | AS | `SigningKeyStore` / `KeyRotationService`: initial key, rotation changes active `kid`, old keys kept, published set contains public parts only (no private exponent). `SubjectParameterResolver`: accepts canonical UUIDs (any case, normalized to lowercase); rejects missing, repeated, blank, non-UUID, and lenient forms like `1-1-1-1-1`. `AccessTokenClaimsCustomizer`: sets `sub`, `aud`, `client_id`. `RsaKeyFactory`: key size, use, alg, unique `kid`. |
| Unit | RS | `HelloService`: greeting content. |
| IT (`@SpringBootTest`) | AS | Token issued with valid client → decodes with JWKS key, claims as in §6.7. Bad client creds → 401. Missing or non-UUID subject → 400. JWKS contains only public keys. Rotate as admin → 200 and JWKS has 2 keys; new token has new `kid`. Rotate anonymously or with client creds → 401. |
| IT (`@SpringBootTest`) | RS | `MockWebServer` serves a test JWKS; tests sign their own tokens with test keys. Cases: valid → 200; no token → 401; expired → 401; wrong `iss` → 401; wrong `aud` → 401; signed by unknown key → 401; missing scope → 403; **new `kid` added to the JWKS after the first fetch → 200** (refresh on unknown `kid`). |
| E2E (plain JUnit) | `e2e-tests` | Both `*-exec.jar` started with `java -jar` on free ports (`TestSocketUtils`), RS pointed at the AS via command-line properties, readiness awaited with Awaitility, process logs in `target/e2e-logs/`. Runs the §6.2 scenario, plus "no scope → 403" and "tampered token → 401", with Spring's `RestClient`. |

Layout and naming **[O]**: unit tests in `src/test/java` (`*Test`, Surefire), integration tests in `src/test-integration/java` (`*IT`, Failsafe), e2e tests in `e2e-tests/src/test-e2e/java` (`*IT`, Failsafe). Test methods are named `given<Precondition>_when<Action>_then<ExpectedOutcome>` **[O]**. The extra folders are added as test sources by `build-helper-maven-plugin`, configured once in the parent POM with an `integration-test.directory` property (`e2e-tests` overrides it). All test folders compile into the same test classpath, so the folder separation is for readability, and the class-name suffix decides which plugin runs a test. `mvn verify` runs all.

### 6.11 IntelliJ HTTP Client files (`httpRequest/`)

- `http-client.env.json`: `dev` environment (URLs, demo credentials).
- `01-token.http`: valid token request; without scope; wrong secret; missing subject; non-UUID subject; scope not allowed.
- `02-hello.http`: with the stored token; without a token; with a tampered token; with a token lacking the scope (403).
- `03-jwks.http`: view the JWKS and AS metadata.
- `04-key-rotation-scenario.http`: the §6.2 scenario, chained with response-handler scripts (`client.global.set(...)`, `client.test(...)`) so it can run top to bottom.

### 6.12 README content

1. What it is (one paragraph) and a link to SPEC.md.
2. Prerequisites (JDK 25, Maven).
3. Build and test (`mvn verify`).
4. Run (the two `@SpringBootApplication` classes from IntelliJ, or `mvn -pl <module> spring-boot:run`).
5. Demo walk-through using `httpRequest/` (including key rotation).
6. Design decisions (summary of §3).
7. "What I would do differently in production": persistent/HSM keys, automated rotation with key retirement, TLS, real user login (`authorization_code` + PKCE), opaque `sub`, a managed IdP (Keycloak, Entra ID, …).
8. AI usage notes (the challenge says this will be discussed).

---

## 7. Open items

| # | Item | Proposal | How it gets closed |
|---|------|----------|--------------------|
| O1 | ✅ **Resolved**: can `OAuth2TokenCustomizer` read the extra `subject` form parameter? | Yes. `OAuth2ClientCredentialsAuthenticationConverter` puts every parameter except `grant_type`/`scope` into the grant's `getAdditionalParameters()` (a `String`, or `String[]` if repeated). | Spike + `AuthorizationServerIT`. |
| O2 | ✅ **Resolved**: where to reject an invalid `subject`. | SAS has a dedicated hook: `OAuth2ClientCredentialsAuthenticationProvider.setAuthenticationValidator(...)`. We chain ours after `DEFAULT_SCOPE_VALIDATOR`. It runs after client authentication (bad client → 401 first) and before token generation. | Spike + `AuthorizationServerIT`. |
| O3 | ✅ **Resolved**: multiple keys vs. unambiguous signing key. | Better than the planned customizer: SAS uses a `JwtEncoder` bean when present, so the encoder's key source returns only the active private key, while the published `JWKSource` returns public keys. | Spike + `AuthorizationServerIT`. |
| O4 | ✅ **Resolved**: does the RS's default JWKS source re-fetch on an unknown `kid`? | Yes, with no configuration needed. `NimbusJwtDecoder.withJwkSetUri` builds a Nimbus `JWKSourceBuilder` source (cached, 5 min by default) that re-fetches once when no key matches. Caveat: Spring calls `.rateLimited(false)`, so every unknown `kid` triggers a fetch (documented in the README as a limitation). | `ResourceServerIT.givenKeyPublishedAfterFirstJwksFetch_whenCallingHelloWithTokenSignedByIt_thenJwksIsFetchedOnceMoreAndTokenIsAccepted` (asserts exactly one extra fetch) + e2e. |
| O5 | ✅ **Resolved**: Maven `groupId` and base package. | `com.glabbe2000.minioauth` → `….authserver`, `….resourceserver`, `….e2e`. | Confirmed by owner. |
| O6 | ✅ **Resolved**: retention of old keys after rotation. | Keep all keys until restart (in memory, demo only). | Confirmed by owner. |
| O7 | ✅ **Resolved**: HelloWorld response body (not specified by the challenge). | `{"message":"Hello, <subject>!"}` | Confirmed by owner. |
| O8 | ✅ **Resolved**: default scope when the token request omits `scope`. | The token has no `scope` claim (the SAS provider only grants requested scopes), so the RS will return 403. | `AuthorizationServerIT.givenNoRequestedScope_whenRequestingToken_thenTokenHasNoScope`. |
| O9 | ✅ **Resolved**: can Boot's `spring.security.oauth2.authorizationserver.client.*` properties cover the client registration? | Yes (hashed secret, auth method, grant, scope, TTL). The `RegisteredClientRepository` auto-config is independent of Boot's default SAS filter chain, so it still applies with our own chains. | Spike + `AuthorizationServerIT`. |

---

## 8. Build steps (in order)

Each step ends with `mvn verify` green and a commit.

> Progress: ✅ steps 1–12 done: 21 unit tests + 19 ITs + 3 e2e tests green (`mvnw verify`), both servers smoke-tested over HTTP with curl (token, hello, rotation, Swagger UI, metadata). The `httpRequest/` files were written but not executed (no IntelliJ HTTP Client CLI here); their requests mirror the curl checks and the tests. Step 13 (final review) is pending owner review.

1. **Scaffold**: parent POM (Boot 4.2.0 parent, Java 25, Lombok + MapStruct processor paths, Surefire/Failsafe), `.gitignore`, empty modules `authorization-server`, `resource-server`, `e2e-tests` with their `@SpringBootApplication` classes, ports 9000/8080.
2. **Spike (AS)**: minimal SAS with one client, the `subject` → `sub` customizer and two keys in the `JWKSource`. Close **O1, O2, O3, O9**. Update this SPEC with the outcome. If O1 fails, switch to the D2 fallback before going further.
3. **AS keys**: `RsaKeyFactory`, `SigningKeyStore`, `JwkSourceConfig` + unit tests.
4. **AS token**: security config, registered client (properties or bean), `SubjectValidator` (UUID), `SubjectTokenCustomizer` (`sub`, `aud`, `kid`, `client_id`) + unit tests.
5. **AS admin**: `AdminSecurityConfig`, `KeyRotationService`, `KeyRotationFacade`, `KeyRotationController`, DTO/Model/mapper + service unit tests.
6. **AS ITs**: token, JWKS, rotation, error cases (§6.10). Close **O8**.
7. **RS**: security config (properties from §6.5, scope rule), `HelloService`, `HelloFacade`, `HelloController`, DTO/Model/mapper + service unit test.
8. **RS ITs** with `MockWebServer` (§6.10). Close **O4**.
9. **E2E module**: both packaged jars as separate processes, full rotation scenario (§6.2).
10. **OpenAPI**: springdoc on both apps, Swagger UI permitted in security configs, bearer auth scheme on the RS.
11. **`httpRequest/`** files (§6.11). Manually run the whole scenario against both apps started from IntelliJ.
12. **README** (§6.12).
13. **Final review**: coding rules (§2.2 req. 17), no unused code or dependencies, open items all closed or explicitly documented.

---

## 9. Glossary (quick OAuth / JWT reference)

| Term | Meaning |
|------|---------|
| **Authorization Server (AS)** | Issues tokens after authenticating the caller. |
| **Resource Server (RS)** | The API being protected. It trusts tokens signed by the AS. |
| **Client** | An application calling the AS to get a token. Authenticated with `client_id` + `client_secret`. |
| **Resource owner** | The (human) user. Authenticates on the AS's login page in real flows (out of scope here). |
| **Grant type** | How a client proves it may get a token (`client_credentials`, `authorization_code`, …). |
| **JWT** | A signed, base64url-encoded JSON token: `header.payload.signature`. **Signed, not encrypted**: anyone can read the claims. |
| **JWS / RS256** | The signature part. RS256 = RSA + SHA-256: signed with a private key, verified with the public key. |
| **JWK / JWKS** | JSON representation of a key / a set of keys. The AS publishes its **public** keys at the JWKS URL. |
| **`kid`** | Key ID in the JWT header. It tells the RS which JWKS key to verify with, and it's what makes rotation possible. |
| **`iss` / `sub` / `aud` / `exp`** | Issuer / subject (who the token is about) / audience (which API it's for) / expiry. |
| **Scope** | A permission carried by the token (`hello.read`). Checked by the RS for authorization. |
| **401 vs 403** | 401 = "who are you?" (no/invalid token). 403 = "I know who you are, but you're not allowed" (missing scope). |
