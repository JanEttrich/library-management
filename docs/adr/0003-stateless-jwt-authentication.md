# 0003. Stateless JWT authentication with self-issued HS256 tokens

- **Status:** Accepted
- **Date:** 2026-12-17
- **Related:** FR-M1, FR-M2, FR-M3, BR-8, NFR Security

## Context

The spec asks for stateless authentication with JWT, BCrypt password hashes and role checks on every endpoint. The
stack uses Spring Security with the OAuth2 Resource Server, which validates JWTs but doesn't issue them.

The open questions were:

- **Who issues the tokens:** an external authorization server (Keycloak, Spring Authorization Server) or the
  application itself via `POST /auth/login`.
- **How tokens are signed:** a shared secret (HMAC) or a key pair (RSA/EC).
- **What goes into the token**, especially the subject. Emails can change (FR-M3), so an email subject could point
  to a different account after a change and a re-registration of the old address.
- **CSRF and sessions** for an API that clients call with a bearer token.

There is a single application. It issues and verifies its own tokens, and no other service reads them.

## Decision

The application issues its own JWTs on `POST /api/v1/auth/login` and validates them with the OAuth2 Resource Server.
Tokens are signed with **HS256** and one shared secret.

**Login**

- `AuthService` calls an `AuthenticationManager` (`ProviderManager` with a `DaoAuthenticationProvider`).
  `LibraryUserDetailsService` loads the user by email. The email is normalized with `trim()` and
  `toLowerCase(Locale.ROOT)`, the same way as at registration.
- Passwords use `PasswordEncoderFactories.createDelegatingPasswordEncoder()`: BCrypt by default, stored as
  `{bcrypt}…` so the algorithm can be changed later without invalidating existing hashes.
- `SUSPENDED` maps to `UserDetails.disabled`. Unknown email, wrong password and suspended account all return the same
  401 `ProblemDetail` ("Invalid email or password").

**Token**

| Claim   | Value                                                                                    |
|---------|------------------------------------------------------------------------------------------|
| `iss`   | `library.security.jwt.issuer` (`library-management`), checked by the decoder             |
| `iat`   | Time of login                                                                            |
| `exp`   | `iat` + `library.security.jwt.expiration` (1h). No refresh tokens                        |
| `sub`   | The user's **id**, not the email                                                         |
| `roles` | Spring authorities including the prefix, e.g. `["ROLE_MEMBER"]`                          |

- The id gets into `sub` because `LibraryUserDetailsService` passes it as the `UserDetails` "username"
  (`withUsername(String.valueOf(user.getId()))`), so `Authentication#getName()` returns it. Login still uses the
  email; the lookup ignores the username in the returned object.
- `JwtAuthenticationConverter` reads the `roles` claim with authority prefix `""`, because the prefix is already in the
  token. `hasRole('LIBRARIAN')` and `@PreAuthorize` work as usual.
- Login returns `TokenResponse(token, expiresIn)`, with `expiresIn` in seconds as in OAuth 2.0's `expires_in`.

**Key**

- The secret is a Base64-encoded random value of at least 32 bytes (`openssl rand -base64 32`), bound via
  `JwtProperties` (`library.security.jwt.secret`). `SecurityConfig.jwtSecretKey()` fails at startup if it is shorter.
- `dev` and `test` each have their own committed key (`application-dev.properties`,
  `application-test.properties`). Production supplies it through the environment variable
  `LIBRARY_SECURITY_JWT_SECRET`. `application.properties` has no default, so a missing secret stops the app at
  startup.

**Filter chain**

- CSRF is disabled and the session policy is `STATELESS`. Tokens travel in the `Authorization` header, which browsers
  don't attach automatically, so CSRF doesn't apply.
- `/api/v1/auth/login`, `/api/v1/auth/register` and the health endpoint are public. Everything else requires a valid
  token.

## Consequences

- **No external infrastructure:** no authorization server, no key distribution, a single secret to manage.
- **Tokens can't be revoked.** A member who is suspended, or whose role changes, keeps their old token and its roles
  until it expires (at most 1h). Business rules that depend on the account state, especially BR-8, must therefore read
  the user's status from the database, never from the token.
- **Rotating the secret logs everyone out:** all issued tokens become invalid at once. That's acceptable here.
- **Switch to RSA** if another service ever needs to verify tokens, so it gets a public key instead of the signing
  secret.
- **`Jwt#getIssuer()` throws** because it converts `iss` to a `URL`, and `library-management` isn't one. Read the
  claim with `getClaimAsString("iss")`, or change the issuer to a URL (e.g. `https://library.example`).
- **The "username" in `UserDetails` holds the id**, which can surprise readers. If the token ever needs more than the
  id (e.g. the membership number as a claim), replace Spring's `User` with a custom `UserDetails` implementation.
- **Controllers get the current user** with `@AuthenticationPrincipal Jwt jwt` and pass `Long.valueOf(jwt.getSubject())`
  to the service.
- **Tests:** `JwtRoundTripTest` covers the token layer without a Spring context. Web tests use
  `SecurityMockMvcRequestPostProcessors.jwt()` instead of turning the filters off.
- **Not decided here:** the role hierarchy and where role checks live (URL rules or `@PreAuthorize`). See
  `docs/status.md`.
