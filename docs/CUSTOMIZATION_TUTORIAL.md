# TrapCraft Step-by-Step Customization Tutorial

Everything in TrapCraft can be customized directly on your Android phone without editing source code.

## Step 1: Unlock Developer Mode
1. Open TrapCraft and tap **DEV MODE** in the top-right corner of the Main Menu.
2. On first launch, create a private 4–8 digit **Owner PIN** and an optional recovery hint.
3. This PIN is stored locally as a salted SHA-256 hash. Five incorrect attempts trigger a 30-second cooldown.

## Step 2: Customize Graphics & Audio (1. Asset Manager)
1. Open **1. Asset Manager** in the left sidebar.
2. Choose any slot (`Player Character`, `Background`, `Ground`, `Platforms`, `Spikes`, `Exit Door`, or `Audio` slots).
3. Tap **PICK IMAGE** (uses Android Photo Picker for PNG, JPG, WebP, or sprite sheets) or **PICK AUDIO**.
4. Preview your image, adjust **Width, Height, Scale, Rotation, Opacity, Layer Order, Sprite Cols/Rows**, and tap **APPLY CHANGES**. Physics hitboxes remain intact.

## Step 3: Edit or Build Levels (2. Level Editor)
1. Open **2. Level Editor** and cycle through Levels `1–20`.
2. Tap any `+ Platform`, `+ Falling`, `+ Dashed`, `+ Moving Plat`, `+ Sudden Wall`, `+ Fake Floor`, `+ Gravity Zone`, `+ Spike`, `+ Hidden Spike`, `+ Moving Saw`, `+ Cannon`, `+ Coin`, or `+ Checkpoint` chip to add objects.
3. Drag objects directly on the canvas (toggle **Grid 20px** or **Pan Mode** as needed). Use **Undo/Redo**, **Copy/Duplicate**, and the **Property Inspector** on the right.
4. Tap **TEST LEVEL** to play your changes immediately, then **SAVE & PUBLISH**.

## Step 4: Customize Menus & HUD (3. UI Editor)
1. Open **3. UI Editor** and select any of the 10 screens (`Main Menu`, `Pause`, `Game Over`, `Shop`, `Gameplay HUD`, etc.).
2. Drag buttons/labels directly on the live preview, switch between **Phone** and **Tablet** preview, and edit text, colors, borders, rounded corners, fonts, opacity, and animations.

## Step 5: Customize Touch Controls (4. Control Editor)
1. Open **4. Control Editor**.
2. Choose **Classic Buttons**, **Virtual Joystick**, or **Left-Handed**.
3. Drag Left/Right/Jump or Joystick on the live preview, adjust size/transparency/spacing/jump sensitivity, or upload custom button PNGs.

## Step 6: Tune Character, Physics, Traps, Economy & Shop
- **5. Character Editor**: Adjust visual size, collision hitbox, speed/jump/gravity multipliers, and animation styles with a live animated preview.
- **6. Physics Editor & 7. Trap Editor**: Fine-tune global gravity, air control, friction, and per-trap trigger types (`Proximity`, `Collision`, `Timer`, `Pressure`, `Level Event`, `Manual`), delays, and damage behaviors.
- **9. Economy Editor & 10. Shop Editor**: Adjust coin rewards, add/remove shop cosmetics, set prices, and mark featured items.

## Step 7: Backup, Export & Restore (11 & 12)
- Use **12. Backup & Restore** to create local snapshots before major experiments.
- Use **11. Config Manager** to export/import `.json` configurations via Android Files. Player save progress (`player_save.json`) is stored separately and preserved during config restores.
