# Signing

No signing key is in this repository, and none may be added to it. The repository is public, and a
key in a public repository lets anyone sign an APK that Android installs as an upgrade of this app
over someone's data.

Both keys live outside the tree, with copies in the places this machine keeps them:

| Key | Where it lives | What it is for |
| --- | --- | --- |
| Install key | `/workspace/sh-calendar-keys/sh-calendar-install-key.jks` (copy in `/downloads/keystore/`) | Signs every preview build handed over, so the next build installs over the last one and his events stay. Alias `androiddebugkey`, certificate SHA-256 `80db5e59c9023eaaef8a4982d7618e0ca2e04e48aaf367449d3c11c547b799e8`. Must never be regenerated: a new key is a different app to Android, and the only way forward would be an uninstall, which takes his events with it. |
| Release key | `/home/sandbox/keys/sh-calendar-release.jks`, passwords in `/home/sandbox/keys/release.properties` (mode 600), copies in `/workspace/sh-calendar-keys/` and `/downloads/keystore/` | RSA 4096, alias `sh-calendar`, valid to 10 May 2054, certificate SHA-256 `DA:7D:C8:5D:13:32:76:94:13:A3:AD:5A:05:CF:7C:44:6A:44:65:4C:7C:8B:83:26:3C:ED:07:88:FC:1E:6E:49`. Signs the first published build, and from then on it cannot change. |

A build signs with the release key only when it is given
`-PshReleaseProps=/home/sandbox/keys/release.properties`; without it a release build is unsigned and
a debug build uses the install key.

The legacy app is not in this repository either: Gate 1 downloads `SH-Calendar-2.16.39.apk` from its
own release and checks its SHA-256 before installing it.
