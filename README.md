# Core Clash

From the project directory, compile and launch the game with JDK 17 or later.

```powershell
$sources = (Get-ChildItem -Path src/main/java -Recurse -Filter '*.java' -File).FullName
javac --release 17 -encoding UTF-8 -d build/classes $sources
java -cp build/classes coreclash.app.Main
```

For a windowed launch, add `--windowed` after the main class. Add `--weapon-demo` to start a duel with Shock Baton and Gravity Hammer. Run from the project directory so the game can find `assets/` and the saved `keybindings.properties`.

## Project layout

| Directory                           | Contents                                                         |
| ----------------------------------- | ---------------------------------------------------------------- |
| `src/main/java/coreclash/app/`    | Swing entry point, window, menus, input and keybindings          |
| `src/main/java/coreclash/game/`   | Match rules, modes, arena geometry and supply drops              |
| `src/main/java/coreclash/combat/` | Player physics, weapons, attacks and projectiles                 |
| `src/main/java/coreclash/raid/`   | Raid bosses, attack patterns and Intern Bots                     |
| `src/main/java/coreclash/render/` | Match renderer, HUD, effects and image loading                   |
| `assets/`                         | Game art, weapon icons in `weapons/`, source packs and credits |
| `docs/phan-cong/`                 | Five Word assignments, one per project area                      |
| `build/`                          | Local compiler output, ignored by Git                            |

## Controls and modes

Choose **1 Player** or **2 Players** on the opening screen. Both menus offer **1** for Overtime Raid and **2** for Ember Hive. The two-player menu also offers **3** for Local Duel. Solo bosses have half health and attack at a slower pace. Press **Backspace** on the fight menu to change player count. Blue starts with **A/D** to move, **W** to jump, **F** to attack, and **Q** to dash.

Open **Keybindings** from the main menu with **K**. Click a binding and press its new key, or use the arrow keys and Enter. Changes save automatically in the launch directory. Backspace cancels a pending change or returns to the menu.

Hold attack with the Shock Baton to keep shocking enemies in reach. Tap attack to fire the Spark Wand.

During play, **M** returns to the menu. After a round, **R** starts a rematch.
