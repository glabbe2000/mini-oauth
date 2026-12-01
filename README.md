# Mini OAuth 2.0 Platform

Two Spring Boot REST APIs exploring the basics of OAuth 2.0 and JWT:

- **Authorization Server** (port `9000`): issues **RS256-signed JWT access tokens** for a requested subject and publishes its public keys (JWKS).
- **Resource Server** (port `8080`): exposes a secured **HelloWorld** endpoint and validates those tokens: signature, issuer, audience, expiry and scope.

It also **simulates key rotation**: the signing key can be rotated at runtime, and the Resource Server accepts tokens signed with the new key *and* tokens signed before the rotation, with no restart.

Full specification, decisions and their rationale: [SPEC.md](SPEC.md).

---

## Prerequisites

- **JDK 25**
- Nothing else: Maven is provided by the wrapper (`mvnw` / `mvnw.cmd`).

## Build and test

```bash
./mvnw verify          # Windows: mvnw.cmd verify
```

This runs, per module:

| Module | Unit tests (`src/test`, `*Test`, Surefire) | Integration tests (`src/test-integration`, or `src/test-e2e` for e2e; `*IT`, Failsafe) |
|--------|--------------------------------|-------------------------------------|
| `authorization-server` | key generation and rotation, subject validation, token claims | `@SpringBootTest` + MockMvc: token issuance, error cases, JWKS, rotation, admin security |
| `resource-server` | greeting service | `@SpringBootTest` + MockMvc, with a fake JWKS served by OkHttp `MockWebServer`: valid / missing / malformed / expired / wrong issuer / wrong audience / unknown key / forged key / unsigned (`alg: none`) tokens, missing scope (403), key picked up after rotation |
| `e2e-tests` | none | Starts **both packaged jars as separate processes** on free ports and runs the full rotation scenario over real HTTP |

## Run

From IntelliJ, run the two `@SpringBootApplication` classes:

- `authorization-server/.../AuthorizationServerApplication`
- `resource-server/.../ResourceServerApplication`

Or from a terminal (in two shells):

```bash
./mvnw -pl authorization-server spring-boot:run
./mvnw -pl resource-server spring-boot:run
```

The Resource Server doesn't need the Authorization Server at startup: it fetches the public keys on the first request.

## Demo

### With the IntelliJ HTTP Client (`httpRequest/`)

Select the **`dev`** environment, then run:

| File | What it shows |
|------|---------------|
| `01-token.http` | Get a token (with and without scope), plus rejected requests: wrong client secret (401), missing or non-UUID subject (400), unknown scope (400) |
| `02-hello.http` | Call HelloWorld: valid token (200), no token (401), tampered token (401), token without scope (403) |
| `03-jwks.http` | Public keys and metadata documents of both servers |
| `04-key-rotation-scenario.http` | **The rotation demo**, run top to bottom: token A → 200 → rotate → JWKS has 2 keys → token B → 200 → token A still 200 |

### With Swagger UI

- Authorization Server: http://localhost:9000/swagger-ui.html (admin API only; the OAuth endpoints are servlet filters, not controllers)
- Resource Server: http://localhost:8080/swagger-ui.html (click *Authorize* and paste an access token)

### Demo credentials (demo only)

They're stored BCrypt-hashed in `application.yml`. Override them with environment variables in any real deployment.

| Role | User | Password | Used for |
|------|------|----------|----------|
| OAuth client | `demo-client` | `changemeplease` | `POST /oauth2/token` |
| Operator | `admin` | `changemeplease-admin` | `POST /admin/keys/rotate` |

---

## How it works

```
 Client ── POST /oauth2/token (Basic demo-client, subject=<uuid>, scope=hello.read) ──► Authorization Server :9000
        ◄── { access_token: <JWT, header kid=K1>, token_type: Bearer, expires_in: 299 }

 Client ── GET /api/hello (Authorization: Bearer <JWT>) ──► Resource Server :8080
                                                              │ GET /oauth2/jwks (once, then cached;
                                                              │ re-fetched when an unknown kid shows up)
        ◄── { "message": "Hello, <uuid>!" }                   ▼
                                                           Authorization Server
```

### Endpoints

| Server | Endpoint | Auth | Purpose |
|--------|----------|------|---------|
| AS | `POST /oauth2/token` | HTTP Basic (OAuth client) | Issue a JWT. Form: `grant_type=client_credentials`, `subject` (UUID), optional `scope` |
| AS | `GET /oauth2/jwks` | none | Public signing keys |
| AS | `GET /.well-known/oauth-authorization-server` | none | AS metadata (RFC 8414) |
| AS | `POST /admin/keys/rotate` | HTTP Basic (admin) | Make a new key the signing key |
| RS | `GET /api/hello` | Bearer JWT with scope `hello.read` | HelloWorld |
| RS | `GET /.well-known/oauth-protected-resource` | none | RS metadata (RFC 9728) |

### Access token

```json
{ "kid": "<active key id>", "alg": "RS256" }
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

## Main design decisions

Details and rationale in [SPEC.md §3](SPEC.md#3-design-decisions-agreed-during-review).

- **Spring Authorization Server, standard `client_credentials` grant.** The challenge asks for "a POST with the subject as a parameter", which no standard grant does. So the standard token endpoint is kept, and a small token customizer copies the extra `subject` parameter into `sub`. The client's identity stays in `client_id`.
- **The token endpoint authenticates the client** (HTTP Basic, hashed secret) and not a user. Sending a user's password to the token endpoint is the *password* grant, which RFC 9700 says **must not** be used.
- **`subject` must be a UUID.** A good `sub` is an opaque, stable, unique identifier. Email addresses can change, can be reassigned, and are personal data readable by anyone holding the token (JWTs are signed, not encrypted).
- **RS256 (asymmetric).** The Resource Server only ever holds public keys, so it can verify tokens but never create them.
- **Key rotation.** The signer only sees the active private key. After a rotation the old private key is discarded and only its public part stays published, so already-issued tokens remain verifiable until they expire. The Resource Server finds new keys by `kid` with no configuration change.
- **Audience and scope.** Tokens are issued for `aud=hello-api` and the Resource Server rejects other audiences. HelloWorld requires scope `hello.read`: a missing or invalid token gets **401**, a valid token without the scope gets **403**.
- **Layers.** Controller (`*DTO` only) → Facade (MapStruct DTO ↔ Model) → Service (`*Model` only), wherever we own a controller.

## Known limitations (demo scope)

- **Everything is in memory.** Restarting the Authorization Server creates a new key, which invalidates every outstanding token. Running several instances wouldn't work either, because each would have its own keys.
- **Old keys are published until restart.** There's no retirement after the token lifetime.
- **Spring Authorization Server's default `InMemoryOAuth2AuthorizationService` keeps every issued authorization.** Memory grows with the number of tokens.
- **Plain HTTP.** Credentials and tokens travel in clear.
- **The JWKS refresh-on-unknown-`kid` is not rate-limited.** Spring Security turns off Nimbus's rate limiting, so a flood of tokens with random `kid`s triggers one JWKS fetch each against the Authorization Server.

## What I would do in production

- Use a managed identity provider (Keycloak, Entra ID, Okta, …) or Spring Authorization Server backed by a database.
- Keep keys in a KMS or HSM. Rotate them on a schedule, and retire a key once every token it signed has expired.
- Log real users in with `authorization_code` + PKCE (and OpenID Connect), not a subject chosen by the client.
- Use TLS everywhere. Consider stronger client authentication (`private_key_jwt`, mTLS) and sender-constrained tokens (DPoP).
- Rate-limit JWKS refreshes, and add audit logging and metrics.

## Project layout

```
authorization-server/   Spring Authorization Server, key management, admin API
resource-server/        HelloWorld API, JWT validation
e2e-tests/              end-to-end scenario against both packaged jars

Inside each module: src/main, src/test (unit tests), src/test-integration (integration tests),
and src/test-e2e for e2e-tests.
httpRequest/            IntelliJ HTTP Client demo requests
SPEC.md                 specification and design decisions
```

## Tech stack

Java 25 · Spring Boot 4.2 · Spring Security 7.2 (incl. Spring Authorization Server) · Nimbus JOSE + JWT · Lombok · MapStruct · springdoc-openapi · JUnit 6 · AssertJ · OkHttp MockWebServer · Awaitility

## AI usage

> TODO (author): describe how AI tools were used (prompts, what was generated, what was adjusted and why). The challenge says this will be discussed in the interview.
