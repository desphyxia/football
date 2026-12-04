# Super Footy '94

A two-player football game in the style of FIFA 94: angled stadium view, pixel-art players, 11-a-side, set pieces, replays, and a roaring (synthesised) crowd.
It runs in a web browser with no install or build step. To play on a TV with **two PS4 controllers**, install the small **Android TV app** (no PC needed), or stream it from a PC with **Steam Link**.

- 2 players head-to-head, or 1 player against the CPU
- 16 national teams with home and away kits (clashing kits switch automatically)
- 11, 7 or 5-a-side; half length from 2 to 10 minutes
- Passing, through balls, lobs and crosses, powered shots with aiming, headers and volleys, standing and slide tackles
- Throw-ins, corners, goal kicks, free kicks and penalties, plus goal replays
- Radar, controller rumble, and an attract-mode demo match behind the menus

## Controls (PS4 controller)

| Button | Attacking | Defending |
|---|---|---|
| Left stick / D-pad | Move | Move |
| ✕ Cross | Pass | Switch player |
| □ Square | Shoot (hold for power, aim with stick) | Slide tackle |
| ○ Circle | Lob / cross | Tackle |
| △ Triangle | Through ball | – |
| R1 / R2 | Sprint | Sprint |
| L1 | – | Switch player |
| OPTIONS | Pause | Pause |

Tips:
- Pressing pass or shoot just before the ball arrives makes a one-touch pass, volley or header.
- Shots at full power are hard to keep down. A half-charged shot aimed at a corner is often best.
- At set pieces, aim with the stick and watch the yellow dotted line.

Keyboard (for testing on the PC): **Player 1** uses WASD to move, F/Space to pass, G to shoot, R to lob, T for through ball, Q to switch, Left Shift to sprint and Esc to pause. **Player 2** uses the arrow keys, K to pass, L to shoot, O to lob, P for through ball, U to switch, Right Shift to sprint and Enter to pause. F2 toggles fullscreen.

## 1. Try it on your PC

1. Download this repo: **Code → Download ZIP**, then extract it to, for example, `C:\Games\football`.
2. Double-click `index.html` to open it in Chrome (or Edge).
3. Press ✕ on a controller to join, use left/right to pick a team, then press ✕ to get ready.

## 2. Play on your Android TV / Google TV (TCL etc.), no PC needed

The TV app has the whole game inside it, so it works offline. Both PS4 controllers pair straight to the TV.

1. **Pair both controllers:** TV Settings → Remotes & Accessories → Pair remote or accessory. On each PS4 controller hold **Share + PS** until the light flashes fast, then pick *Wireless Controller* on the TV.
2. **Install Downloader** (by AFTVnews) from the TV's Play Store.
3. **Let Downloader install apps:** Settings → Apps → Security & restrictions → Unknown sources → turn on **Downloader**. (On some TVs you first have to unlock developer options: Settings → System → About → click *Android TV OS build* 7 times.)
4. **Open Downloader**, type this address and press Go:
   ```
   desphyxia.github.io/football/tv
   ```
   That's served by GitHub Pages (Settings → Pages → Source: *GitHub Actions*). The APK itself is at `desphyxia.github.io/football/tv.apk`, and also at `github.com/desphyxia/football/releases/latest/download/super-footy-tv.apk`.
5. Choose **Install**, then **Open**. Super Footy '94 now has a banner under Apps on the home screen; move it to your favourites row if you like.
6. Press ✕ on each controller to join.

On the TV:
- The remote's **Back** button pauses the match (press it again to resume). In the menus it goes back a step, and on the start screen it closes the app.
- The **Home** button pauses the match too.
- If a controller goes to sleep or disconnects, the match pauses until it's back.

**Updating:** the app is rebuilt automatically when the game changes on `main`. Repeat step 4 to install the new version over the old one.

**If "App not installed" appears**, the app on the TV was signed with a different key (e.g. a test build). Uninstall Super Footy '94 from the TV (Settings → Apps), then install again.

How it works: `tv/` is a tiny Android app with no libraries. It shows `index.html` full screen and passes each controller's buttons and sticks to the game, because the TV's built-in browser view doesn't pass controllers to web pages by itself. The build copies `index.html` and `js/` into the app.
Build it yourself: `cd tv && gradle assembleRelease` (needs JDK 17, Gradle 8.14 and the Android SDK 34).
The workflow `.github/workflows/tv-app.yml` builds and publishes it. Published builds are signed with the app's own key, so each one installs over the last. The key is kept in two repository secrets, `TV_KEYSTORE_B64` and `TV_KEYSTORE_PASSWORD`, never in the repo; without them the workflow still builds the APK but doesn't publish it.

## 3. Play on your TV with Steam Link

Steam Link streams your PC to the TV, so the game runs in Chrome on the PC and Steam sends both controllers to it.

1. In Steam on the PC: **Games → Add a Non-Steam Game to My Library → Browse…** and pick
   `C:\Program Files\Google\Chrome\Application\chrome.exe`.
2. Right-click the new **Google Chrome** entry → **Properties**:
   - **Name:** `Super Footy 94`
   - **Launch options** (change the path if you extracted somewhere else):
     ```
     --kiosk --autoplay-policy=no-user-gesture-required --user-data-dir="C:\Games\football\chrome-profile" "file:///C:/Games/football/index.html"
     ```
3. **Controller layout:** in Properties → Controller, leave Steam Input on. Then make sure the game uses the **Gamepad** layout, not "Web Browser" or "Desktop", which turn the stick into a mouse. In Big Picture: select the game → ⚙ → Controller settings → Browse layouts → *Gamepad*.
4. Pair both PS4 controllers with the Steam Link (Steam Link settings → Controller), launch **Super Footy 94** from the library, and press ✕ on each controller to join.
5. To quit: press the **PS button** → *Exit Game* (or Alt+F4 on the PC).

What the launch options do:
- `--kiosk`: fullscreen with no browser bars.
- `--autoplay-policy=no-user-gesture-required`: lets the game play sound right away. Browsers block sound until you click or press a key, and controller buttons don't count.
- `--user-data-dir=…`: opens a separate Chrome window, so kiosk mode works even if Chrome is already open, and Steam can tell when the game closes.

Using Edge instead: point the shortcut at `C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe` and add `--edge-kiosk-type=fullscreen` to the same launch options.

## Troubleshooting

- **The controller does nothing.** Press ✕ once, because browsers only show controllers after a button press. If the stick moves a mouse pointer, Steam is using the wrong layout (see step 3 of the Steam Link section).
- **One controller joined as both players.** Some setups show the same pad twice. Press ○ on the extra slot to remove it, then join with the second controller.
- **No sound.** Add the `--autoplay-policy` launch option, or press any key on the PC keyboard once.
- **TV app: a controller does nothing.** Make sure it's paired in the TV's settings (its light should be solid), then press ✕.
- **Input feels laggy (Steam Link).** In Steam Link settings, set streaming quality to *Fast* and use a wired network if you can.

## How it's built

Plain HTML5 canvas and JavaScript, with no libraries and no build step. `index.html` loads the files in `js/`:

| File | What it does |
|---|---|
| `util.js` | Math helpers and the angled projection |
| `data.js` | Teams, kits, colours |
| `input.js` | Gamepads (standard mapping), keyboard, and controllers passed in by the TV app |
| `audio.js` | Synthesised sound effects and crowd |
| `sim.js` | Match engine: physics, rules, team AI, goalkeepers, replays |
| `cpu.js` | CPU opponent (drives a virtual controller) |
| `render.js` | Pre-rendered stadium and pixel-art sprites |
| `main.js` | Menus, HUD, main loop |
| `tv/` | The Android TV app (see section 2) |
