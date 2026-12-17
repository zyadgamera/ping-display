# Ping Display

A simple client-side Fabric mod that shows real player ping:

- in the **tab list**
- next to **name tags** (only where Minecraft already shows a name tag)
- in a small **HUD** box you can drag anywhere and resize

Ping is colored green / yellow / orange / red (up to 60 / 120 / 200 ms / above). Everything can be switched off.

- Minecraft 1.21.11, Fabric Loader + Fabric API (Mod Menu optional, for the settings screen)
- Settings: Mod Menu -> Ping Display -> settings button
- Config file: `config/pingdisplay.json`
- Ping comes straight from the latency Minecraft already tracks for each player, so there are no extra network requests.
