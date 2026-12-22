# Protocol

The watch talks to NEXUSWAVE-SERVER itself, over HTTPS. There are no messages between the phone and the watch yet.

## Connecting to the server

The watch signs in by itself over the network it is on; the phone application cannot hand a session over yet.

1. Type the address of the machine: `host` or `host:port`, HTTPS only. Without a port it is 18543, the one of an installation.
2. The watch shows the SHA-256 fingerprint of the certificate and sends nothing else. Compare it with the one the installer printed (or `openssl x509 -noout -fingerprint -sha256 -in <certificate>`) and accept only if it is the same. From then on only that certificate is accepted; after a new certificate, choose the server again.
3. Sign in with a user and password, plus the one-time code when the account has a second factor. With the user left empty, the second field takes the read token of the server.

A session ends after some minutes without use (30 unless changed), after 12 hours and when the server restarts; the watch then asks to sign in again. A read token does not end.

Only the address, the fingerprint and the token are stored. The token is encrypted with a key of the Android Keystore and tied to that address and certificate; the password and the code are never stored, and the application is left out of backups.

## What it shows

How many nodes are online, the offline ones as alerts, and the audio level of each node of the chain. Besides signing in and out, every request is a read: no order is sent. It reads when it is opened and when Refresh is pressed.

| Request | Use |
|---|---|
| `POST /api/v1/login`, `POST /api/v1/logout` | sign in and out |
| `GET /api/v1/info` | check a read token |
| `GET /api/v1/nodes`, `GET /api/v1/chain` | the summary |

Tried only against test doubles and a local test server: not against an installed server, not on a watch.
