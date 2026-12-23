# Protocol

The watch talks to NEXUSWAVE-SERVER itself, over HTTPS. The only messages between the phone and the watch are those of the handed over session (below).

## Connecting to the server

The watch can sign in by itself over the network it is on, or take the session of the phone application (below).

1. Type the address of the machine: `host` or `host:port`, HTTPS only. Without a port it is 18543, the one of an installation.
2. The watch shows the SHA-256 fingerprint of the certificate and sends nothing else. Compare it with the one the installer printed (or `openssl x509 -noout -fingerprint -sha256 -in <certificate>`) and accept only if it is the same. From then on only that certificate is accepted; after a new certificate, choose the server again.
3. Sign in with a user and password, plus the one-time code when the account has a second factor. With the user left empty, the second field takes the read token of the server.

A session ends after some minutes without use (30 unless changed), after 12 hours and when the server restarts; the watch then asks to sign in again. A read token does not end.

Only the address, the fingerprint and the token are stored. The token is encrypted with a key of the Android Keystore and tied to that address and certificate; the password and the code are never stored, and the application is left out of backups.

## Session from the phone

NEXUSWAVE-ANDROID can hand its session over once the person confirms it there: address, certificate fingerprint and session token, never a password. The watch keeps the token encrypted with its Keystore like one of its own, and replaces whatever server it had. It erases all three when the phone signs out. Signing out on the watch only forgets the session there, because it is the same one the phone is using.

| Data Layer | Content |
|---|---|
| request `/nexuswave/session` | `v`, `address`, `fingerprint`, `token`, `issued`; answered with one byte, 1 when kept |
| data item `/nexuswave/session-revoked` | `at`, no secret |
| capability `nexuswave_watch` | how the phone finds the watch |

Both applications have the identifier `es.electrohobby3d.nexuswave`, and the Data Layer also requires them to be signed with the same key. No release key is configured: a debug build is signed with the debug key of the computer that builds it, so the phone and watch packages must come from the same computer (or be signed afterwards with one key). The packages of two separate GitHub Actions runs have different keys and do not find each other. Both devices need Google Play services.

Tried only with unit tests and a build: not with a real phone and watch.

## What it shows

How many nodes are online, the offline ones as alerts, and the audio level of each node of the chain. It also shows the active alarms and the main and backup chains. Besides signing in and out, the only request that changes anything acknowledges an alarm, after a confirmation and only for an operator, technician or administrator. It sends no order to a node or a chain, so it cannot switch RF on. It reads when it is opened, when Refresh is pressed and after acknowledging.

| Request | Use |
|---|---|
| `POST /api/v1/login`, `POST /api/v1/logout` | sign in and out |
| `GET /api/v1/info` | check a read token |
| `GET /api/v1/nodes`, `GET /api/v1/chain` | the summary |
| `GET /api/v1/alarms`, `GET /api/v1/redundancy` | alarms and chains; a server without them is shown without them |
| `GET /api/v1/me` | the role of the account (not asked with a read token) |
| `POST /api/v1/alarms/acknowledge` | acknowledge an alarm |

Tried only against test doubles and a local test server: not against an installed server, not on a watch.
