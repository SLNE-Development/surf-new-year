# surf-new-year

New year plugin for the network. From New Year's Eve on, players claim a shulker with Nexo items at an NPC.
At the turn of the year everyone gets a message from the server team and three harmless firework rockets. Players
who were not online then get both when they join on January 1st or 2nd.

## Setup

1. Create a database `new_year` (MariaDB or PostgreSQL). Start the microservice once so it writes
   `config/database.yml` and `config/rabbitmq.yml`, fill in the credentials and start it again. Run exactly
   **one** instance.
2. Install `surf-new-year-paper` next to surf-api-paper-server, surf-rabbitmq-paper, surf-core-paper,
   surf-npc-paper and Nexo. Enter the RabbitMQ credentials in the plugin's `rabbitmq.yml`.
3. Fill the shulker in the plugin's `config.yml` and run `/newyear reload`:
   ```yaml
   shulker-color: LIGHT_BLUE
   items:
     - id: my_nexo_item
       amount: 16
   ```
   At most 27 slots. While the config is empty or invalid nobody can claim; `/newyear info` shows why.
4. Create an NPC with surf-npc and link it: `/newyear npc <npc>`.
5. Set the end: `/newyear end 2027-01-07T00:00`.

The server needs a correct system clock. Dates are in Europe/Berlin.

## Commands

Permissions: `surf.newyear.command.newyear`, plus `.info`, `.npc`, `.start`, `.end`, `.preview`, `.reload`.

| Command | Effect |
|---|---|
| `/newyear info` | Claim period, number of claims, linked NPCs, config problems |
| `/newyear npc <npc> [remove]` | Links an NPC or removes the link |
| `/newyear start <yyyy-MM-ddTHH:mm>` | Sets the start; default 2026-12-31T00:00 |
| `/newyear end <yyyy-MM-ddTHH:mm\|none>` | Sets or removes the end; without one claiming stays open |
| `/newyear preview` | Shows only you the midnight message and launches the three rockets at you |
| `/newyear reload` | Reloads the config |

Each player can claim once per season, the new year being celebrated: starts on 2026-12-31 and
2027-01-01 both belong to season 2027. For the next season set the new end first, then
`/newyear start 2027-12-31T00:00`. Message and rockets come every January 1st at 00:00, without any setup, once per
player and server. The text
looks back on 2026: update `newyear.midnight.*` in both translation files before the next turn of the year.

## Unfinished claims

A claim is written to `plugins/surf-new-year-paper/journal/` before the microservice hears of it and repeated
until it is answered, also after a restart. A shulker that does not fit waits there too. The journal belongs
to one server: keep the folder.

## Development

JDK 25. `./gradlew check` runs all tests; the database tests need Docker and are skipped without it.
