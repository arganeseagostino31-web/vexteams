# VexTeams — estensione per VexBot 3.3.16 (Fabric, MC 1.21.11)

Add-on server-side. Vexbot e' un MOD FABRIC (non un plugin Bukkit/Paper): questa estensione e' un secondo mod Fabric da mettere in `mods/` accanto a Vexbot e a Fabric API.

## Cosa fa
1. **Primo ingresso** (anche per gli op, configurabile): il giocatore scrive in chat il nome del team, poi sceglie il colore in una GUI.
2. Il team viene **creato automaticamente su Vexbot** (nome, colore nametag, giocatore dentro).
3. Si apre la **schermata team di Vexbot** (comando in `teamScreenCommand`); quando la chiude (min. `teamScreenDelayTicks`) si apre la **GUI kit** con tutti gli item di Minecraft, per categoria (Utensili, Armi, Armature, Cibo, Blocchi, Altro).
4. Gli admin limitano i kit: categorie consentite, item vietati (anche con `*`), whitelist, totale oggetti.
5. I **non-op** usano i comandi Vexbot (`/vexbot ...` o `/vt ...`) **solo sul proprio team**, con tetto **50 bot** (`/vexteams cap <n>`). Gli **op** non hanno il tetto.

## Comandi
- Giocatori: `/vt <comando vexbot>` (con tab-complete), `/vexbot ...` (riscritto in automatico), `/vexteams setup`, `/vexteams kit`
- Admin: `/vexteams reload | cap <n> | reset <team>`
- Admin kit: `/vexteams kitadmin info | enabled <bool> | category <CAT> allow|deny | ban <item> | unban <item> | only add <item> | only clear | maxitems <n>`

## Sicurezza: comandi negati ai non-op (default)
`when` (esegue comandi arbitrari -> escalation di privilegi), `null` e `raid` (grief), `settings`, `movement`, `ffa`, `namepool`, `names`, `spawnarea`, `kit`, `paneltest` (globali per il server).
Per concedere davvero TUTTO svuota `nonOpDeniedRoots` in `config/vexteams.json` (non consigliato).

## Compilazione
```
gradle build        # (o ./gradlew build con il wrapper del template Fabric)
```
1. Parti da https://fabricmc.net/develop/template/ per 1.21.11 e verifica in `gradle.properties` `fabric_version` , versione Loom e Gradle.
2. Copia `src/` e `build.gradle` sopra al template.
3. Il jar finale e' in `build/libs/vexteams-1.0.0.jar`.

## IMPORTANTE: codice NON compilato ne' testato
Scritto leggendo i `.class` di Vexbot (firme di `TeamManager`, `KitManager`, `VexBotApi`) ma senza poter compilare ne' avviare un server. Punti da verificare al primo build/avvio:
- `Compat.java`: API permessi 1.21.11 (`isOp(nameAndId())`, `LevelBasedPermissionSet.GAMEMASTER`, `withPermission`). Qui vanno quasi tutte le correzioni di compilazione.
- `BotTeam.nameTagColour` e' una String: il formato atteso (es. `red`) e' un'ipotesi.
- Layout array kit (`KitManager.apply`): ipotizzato come inventario vanilla (0-35, armatura 36-39, offhand 40).
- Il comando `vexbot team` apre davvero la schermata team? Cambialo in `teamScreenCommand` se serve.
- Il mixin su `CommandDispatcher.parse` e' lo stesso approccio del `LegacyCommandRewriteMixin` di Vexbot; il tab-complete funziona su `/vt`, non su `/vexbot`.
- Vexbot e' "All-Rights-Reserved": l'add-on lo usa solo via reflection, senza includerne codice.
