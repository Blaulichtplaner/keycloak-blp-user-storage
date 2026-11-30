# Blaulichtplaner Keycloak User Storage

Keycloak-Erweiterung (User Storage SPI), mit der sich Nutzer in einer externen App
mit ihrer Blaulichtplaner-E-Mail und einem **externen Passwort** anmelden. Das
Passwort erzeugt der Nutzer in der Blaulichtplaner-App unter
*Profil und Einstellungen → Externe Anmeldung*.

```
Externe App ──E-Mail + Passwort──▶ Keycloak (Login-Formular oder Direct Grant)
                                     └─ blp-user-storage.jar
                                          └─ POST externalAuth-verify (Basic Auth: client_id/secret der Firma)
                                               └─ prüft Passwort, Firmenzugehörigkeit, Sperrung
```

Gebaut und getestet für **Keycloak 26.8.2** (Java 21).

## Bauen

```bash
mvn -q package
```

Ergebnis: `target/blp-user-storage.jar`

## Installation

1. `target/blp-user-storage.jar` in das Verzeichnis `providers/` der Keycloak-Installation kopieren.
2. Keycloak neu starten (im Dev-Modus `bin/kc.sh start-dev`, sonst vorher `bin/kc.sh build`).
3. In der Admin-Konsole des Realms: *User federation → Add Blaulichtplaner provider* und eintragen:
   - **Verify URL**: URL der Blaulichtplaner Function `externalAuth-verify`
   - **Client ID** und **Client Secret**: Zugangsdaten der Firma, vom Blaulichtplaner bereitgestellt
4. Für Apps mit eigener Eingabemaske beim Client *Direct access grants* aktivieren.

## Anmeldung testen

```bash
curl -s http://localhost:8080/realms/<realm>/protocol/openid-connect/token -d grant_type=password -d client_id=<client> -d scope=openid -d username=<email> --data-urlencode password=<externes Passwort>
```

Im Browser: `http://localhost:8080/realms/<realm>/account`

## Lokal gegen den Firebase-Emulator

Läuft der Blaulichtplaner im Firebase-Emulator, lautet die Verify URL
`http://127.0.0.1:5001/<projectId>/europe-west1/externalAuth-verify`.

## Verhalten

- Jede E-Mail-Adresse wird als möglicher Nutzer behandelt; erst die Passwortprüfung fragt den
  Blaulichtplaner. So lässt sich nicht herausfinden, welche Adressen existieren. Eine
  Selbstregistrierung mit E-Mail ist im selben Realm dadurch nicht möglich.
- Nach jeder erfolgreichen Anmeldung werden E-Mail, Vor- und Nachname sowie die Attribute
  `blpUid`, `blpCompanyId` und `blpCompanyLabel` in Keycloak gespeichert.
