# Changelog

All notable changes to Talex are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versioning follows
[Semantic Versioning](https://semver.org/).

## [Unreleased]

## [0.9.4] - 2026-12-18

### Added

- The transfer editor gains a full-width rate strip with an auto-filled editable rate, linked or independent amounts, expense/income badge colours when unlinked, account balances in both pickers, and saved payee and labels (ADR-0068).
- The refund picker shows the description on the left, the amount in the centre and the date on the right; `Refund for` sits above the account field renamed `To account`.
- Initial loading surfaces stay invisible for 0.5 s and then fade in over 0.5 s, so screens never flash empty states; Overview search morphs its magnifier into a rotating close button that closes the field and keyboard, and opening search from Overview highlights the Transactions tab.
- The split total becomes a normal non-clickable `Total amount` amount card, and the danger-zone progress fill matches the round thumb with a horizontally filling hold button whose two-tone text stays readable (ADR-0065).
- Danger-zone badge uses `errorContainer`; the Confirm haptic plays when a slide completes.

### Changed

- Description moves below Date on entry, transfer and recurring forms; the unsaved-changes dialog appears only for entered content and puts Cancel on the left (ADR-0064, ADR-0068).
- The Overview action capsule expands leftwards, moves the search icon with it and keeps the title fixed with an ellipsis when space runs out.

### Fixed

- Skip passphrase is removed from Security and is demo-only; stale skip keys on real profiles are cleared on launch so enabling it can no longer crash or block loading (ADR-0067).
- Biometric unlock copies the session key instead of wiping it after a key unlock, refreshes the wrapped biometric key on setup and every passphrase unlock, and discards a stale wrapped key without disabling the setting (ADR-0067).
- The calculator in dialogs uses the opaque panel and lifts the dialog out of its way; the transfer rate cursor disappears with the keyboard; and the Accounts top spacing and compact balance hero stay aligned.

## [0.9.3] - 2026-12-18

### Added

- Security gains a `Skip passphrase` switch for real profiles: when on, the database key is wrapped by an app-private Android Keystore key, the app opens straight into the shell on cold start and does not auto-lock in the background; the switch clears on wipe, resets on restore and re-wraps on passphrase change (ADR-0062).
- Appearance is grouped into Colors, Effects, Interface and Motion sections, and a new animation speed slider (0.75× to 2.5×, default 1×) scales every animation in the app.
- A Layouts hub in Settings gathers Overview, Navigation, Quick-add fan and Calculator layout; the Calculator screen offers Normal or Reversed digit rows, a Smaller or Larger opening size, and auto-open on new transactions. The choices live in plaintext `talex.calculator` preferences and in the settings export (ADR-0057).
- Every Overview tile opens its owning screen: the hero opens Accounts, Works opens Assets, Idle opens Accounts, Lost opens Recurring, Cash flow opens Transactions, Spending opens Category Reports, Investments and Assets open their screens, Budgets and Goals open their lists, Subscriptions opens Recurring and Insights opens the Insights feed.
- The Accounts screen gains a gradient Total balance hero tile (no chart) with the chosen base-currency total and an included-accounts caption, plus a Choose button that opens a checkable sheet of non-archived accounts with Select all/Deselect all. Accounts gain two persisted inclusion flags (schema v8, ADR-0060) exported in the accounts CSV; older CSVs import with both flags on.

### Changed

- The Transactions screen loads entries in keyset-paged chunks of 40 on scroll, fetching labels only for loaded page ids; short filtered pages auto-fill from the next pages and non-date sorts fall back to one complete ordered load.
- The calculator above dialogs now uses the same opaque `surfaceContainerHigh` panel as the regular overlay, and the dialog lifts by the covered part of its height while the calculator is open so the form stays visible.
- Accounts: the Total balance choose action is a circular tonal eye icon button, the screen uses the standard top content padding, and account-type subtotals convert mixed currencies into the base currency instead of disappearing. The Assets net worth card now uses the same gradient `BalanceHeroCard` as the Accounts Total balance hero.
- Budgets and Category Reports use the always-visible Overview month stepper with the year/month grid picker; future months stay disabled.
- Backup CSV list is reordered to Budgets, Goals, Transactions, Accounts, Categories, Labels and App settings; rows sit in a tight segmented stack, Goals and Goal contributions are merged into one combined goals/contributions CSV (legacy goals-only files still import), and `App settings` is shortened (ADR-0066).
- Danger zone is opened by a red `Delete all data` button in a dialog that plays a strong double warning haptic; the three slide rows snap home on early release and play `Feel.Confirm` on completion, and the final button must be held for five seconds with a filling timer and rising vibration (ADR-0065).
- Search opens with a morph animation: the magnifier stretches into a search pill while Overview content fades and scales away, and on Transactions the pill stretches from the right while Sort travels left and stops at the same 16 dp inset.
- All money forms now share one field order led by the amount: budgets (amount → category), goals (amount → name → currency → target date), recurring rules (type → amount → description → account → category → frequency → anchor date → active) and valuations (amount → account → date). Goal contributions, valuations, refunds, balance adjustment and the account-edit reference cash flow enter their amounts through the shared calculator (`HeroAmountCard` / `TonalAmountField`) instead of a decimal keyboard (ADR-0064).
- Account-create and goal currency pickers list only the base currency and currencies with a stored exchange rate, with a hint pointing to Settings → Currency → Exchange rates; the Change base currency screen and the Add rate dialog keep the full ISO 4217 list (ADR-0064).
- Icon selection in account, category and label dialogs is now a compact preview field with a pencil button that opens a scrollable grouped icon sheet. The curated Material Outlined icon set grows from 35 to 73 icons with new food, home, transport, shopping, health, leisure, finance, work and other icons.
- Spending donut: thicker 26 dp ring, slightly smaller half-width donut with only the month and year in the centre, and a right column with a `Total` amount and category amounts in currency instead of percentages. Other Overview tiles use at least `bodyMedium` text (Net worth untouched), Budgets/Goals/Subscriptions rows get 16 dp vertical gaps, and the Assets and liabilities tile drops its descriptive hints.
- Capital split rows become neutral cards with the tinted rectangle moved to the amount on the left and a neutral share bar on the right; the order is Works, Idle, Lost.
- Capital split now stacks all three rows in one column: Works, Lost and Idle each take the full width with the title above, the amount on the left and the share bar on the right.
- Appearance, Security, Insights, Backup and restore, Currency, Language and About now share one settings style: the same section headings, grouped cards and `titleMedium` card titles; Dynamic color sits below the color scheme, and the animation speed card matches the other cards.
- Overview moves Hide/Show amounts and an Edit layout shortcut into the shared three-dot action capsule; the capsule rotates its three-dot icon 90 degrees counterclockwise, collapses after an action, and is shared with the entry form and account detail. The overflow FAB uses the neutral `secondaryContainer` tint when closed and switches to primary when open.
- Trailing top-bar actions keep a shared 48 dp touch target and 4 dp spacing, but only the rightmost action paints the muted `surfaceContainer` circle; the circle is 46 dp inside the touch target and sits on the standard 12 dp trailing inset so its edge lines up with the content tiles. Conditional actions move the circle to whichever action is rightmost.
- Back-arrow buttons are removed from settings sub-screens, account and goal details, reports detail, base currency, the entry form and transaction search; large headers place the title and subtitle on the same row as the three-dot capsule and start content higher, while system back handles return (including closing search).
- Transaction sort labels now start with `Order:` on the filter pill (`Order: newest`, `Order: high to low`, `Order: accounts`, `Order: categories`, `Order: labels`, and so on); the sort sheet drops the prefix and shows only the capitalized option (`Newest`, `High to low`, `Accounts`, `Categories`, …), and the filter row lists Account before Category.
- Transaction filters add multi-select sheets with checkboxes and a `Select all`/`Deselect all` header action for categories, accounts and labels, plus a Label filter pill and an Expenses/Income segmented switch in the category sheet.
- The entry form label field autocompletes existing labels with prefix matches first in an overlay anchored to the field (above it while the keyboard is open), keeping focus and the keyboard open; clicking a suggestion adds it immediately, and a missing label is created right away so it appears on the Labels screen and in filters. The initial form load preserves collected labels and colors so suggestions are available right away.
- Leaving a dirty entry form through the system back gesture or by switching screens from the dock, FAB or fan shows an Unsaved changes dialog with Save, Discard and Cancel.
- Tapping a label on the Labels screen opens Transactions with the filter bar open and only that label selected.
- Hidden amounts now display five asterisks (`*****`) instead of bullets or stars, and the Overview/Layouts entry uses a house icon in the Overview menu, the Layouts hub and the Settings hub.
- Overview adds a calendar action to the three-dot capsule that shows or hides the month switcher with the transaction filter-bar animation; the panel uses the date-field surface style, and tapping the month opens a year/month calendar picker. The eye action now comes before the calendar action, and every three-dot menu button keeps its grey circular background in both closed and open states. The Overview capsule has a 12 dp trailing inset so its right edge aligns with the content tiles.
- The FAB speed-dial stagger no longer restarts on every hover change while swiping, so items reveal smoothly one after another instead of appearing in pauses and batches.
- Moving from the open fan or the plus onto the FAB now always closes the fan, keeps the drag active so no dock slot is highlighted underneath, and hands the gesture to the speed-dial (even at the FAB's top edge); the menu cannot get stuck open after moving away or lifting the finger.
- Overview no longer shows the edit-layout action; its editor is reached from Settings > Layouts, and the empty state points there.
- The calculator panel is trimmed further in both sizes (96 dp header and 6 dp key-row gaps) so it sits cleanly below the transaction card; its digit layout is chosen from a horizontal list of digit-only schematic keypad cards.
- The Overview, Navigation and Fan editors share one layout scaffold: a `Layouts` subtitle, short matching hints, section headers, empty rows, row geometry, drag handles centered on fixed-width count pills, and a `Reset to default` button with the same spacing.
- Overview: the Net worth hero keeps its gradient but aligns its gradient and rim with the account hero and gains a chevron; tapping it now opens Accounts. The Works / Idle / Lost trio becomes a card-tier `OverviewTile` under a Capital split header, with the same three metric tiles as doors to Assets, Accounts and Recurring.
- Accounts: the create and edit account dialogs gain the Total balance and Analytics balance switches; archived accounts are always excluded from both. Analytics, Category reports, Insights, Budgets progress and the Overview flow statistics use only accounts with Analytics balance enabled (ADR-0060, schema v8).
- Overview: the net-worth hero follows the reference card layout with `Balance – <date>`, the signed change `from previous day/week/month`, a `Days / Weeks / Months` scope dropdown (current month, last six months weekly, current year monthly), a chart with dashed grid lines, compact axis labels, date labels and an active-point marker; scrubbing updates the balance, date and relative change. The hero gains the block icon.
- Capital split drops the value hints and orders the tiles `Works / Lost / Idle` with Lost beside Works and each metric keeping its semantic colour.
- Spending becomes a donut-only tile with an `Expenses / Income` switcher, a donut about half the card wide and a narrower legend with percentages that stay visible in a still-running month; Overview flow statistics treat expense amounts by magnitude so demo recurring entries no longer hide the donut or flip expenses negative.
- Category Reports move the category rows to the category-colour design: 36 dp category-tint icon tile, transaction count, slim colourful share bar and percentage, with category-coloured monthly series bars and percentages in the detail view. All Reports text is at least `bodyMedium`; tile captions and empty hints use `bodyMedium` too.
- The Overview layout editor shows the same block icon as each tile (ADR-0061). Every zone header shows a count pill, with limits such as `3/3` on Dock and `3/5` on Fan Sectors. Every Fan row has a drag handle and types move between Sectors and Available by drag, with a placeholder when every type is active.
- Overview cards now share one `OverviewTile` system: the net-worth hero and the Works / Idle / Lost trio stay the hero tier, every other block is a 24 dp card with an icon, a title, an optional period or count caption and a chevron; each card is a tactile door to its screen. Top categories and the donut merge into one Spending tile with a `List / Donut` toggle, and Investments, Budgets, Goals, Assets, Subscriptions and Insights show real previews (accounts, total limits, goal due dates, net assets, next charges, first insight message). The cash flow tile compares income and expenses with the previous month and states the selected month. The old donut block key is dropped on load. ADR-0059.

### Fixed

- Disabling Analytics balance for an account now excludes it from Net worth, the net-worth trend, Capital split, Capital profile, Investments, Assets and liabilities, net assets and every other metric and analytical view; only the Accounts Total balance tile uses the separate Total balance flag. Account group subtotals respect the analytics flag while the Accounts list still shows every account for management (ADR-0063).
- Capital split no longer paints the Lost tile bright red: it uses the neutral `surfaceContainerHigh` tile like the other capital tiles; share bars across metric tiles drop the stop-indicator dot and keep a minimum 4% fill so a small non-zero Lost share stays visible.
- The demo profile never shows the unlock screen: background timeouts no longer lock it, auto-unlock runs on every lock/cold start, and a loading surface replaces the brief passphrase-screen flash; a lost demo key falls back to first-run setup instead of blocking the vault (ADR-0062).
- The Activity window background follows the active theme behind the transparent system bars, so changing the language no longer leaves gray strips at the top and bottom after recreation.
- Large filter and picker sheets now open expanded with a fixed header and scrollable list, so long account, category, refund and label lists scroll smoothly without jumping.
- Opening the FAB menu by tap, swipe or hold now moves the highlight off the active dock slot onto the open FAB, and closing the menu restores the slot highlight.
- Calculator handle flings use the release velocity to choose the snap point: a flick down collapses an expanded panel to compact, a flick up expands it, and catching the handle mid-spring stops the old animation.
- The animation speed slider now also scales the staggered tile and FAB-menu appearance delays, while the calculator caret blinks in real time and ignores the speed.
- Navigation layout no longer flashes the default order before the persisted one when opened, and a way-over-limit drop flashes the counter red once, fades it out and shakes it horizontally with a reject haptic.
- The Fan editor rebuilds its flat list on every drop so the Available placeholder returns after the last type moves into Sectors, letting types be dragged back to the lower list again.
- List sorting matches its labels across transactions, accounts, categories, goals, budgets and recurring rules: locale-aware names, deterministic tie-breakers, base-currency amounts, magnitude amount sorts including recurring rules, canonical transaction type order, full category paths for splits, active-first recurring next-due order, and unnecessary-first category groups that consider children.
- Account balances and recurring amounts in different currencies are compared in the base currency, and filter/picker lists use the same locale-aware name comparator.
- Transaction filters add This week, Custom period (start/end pickers) and Single day, move the Sort pill to the end of the filter row, tint active pills and selected filter rows with a muted primary color, and add Label sorting with labels shown in the row subtitle.

## [0.9.1] - 2026-12-12

### Added

- A shared icon set with nine groups, assignable to categories, accounts and labels when creating and editing them.
- Transaction filters for time, type, category and account, and sort choices, all in one bottom sheet on every list.
- CSV export and import for labels, plus one Settings and preferences file that carries both the database settings and the plaintext preferences (ADR-0052).
- A slide-to-confirm danger zone: three rows the user drags, an arrow that becomes a check, and a `Delete all data` button that unlocks only when all three are complete (ADR-0053).
- The plus exposes one TalkBack action per fan sector, so every transaction type stays reachable without the gesture.

### Changed

- Tags are renamed to labels across the interface, the code and the database (schema v7), and the CSV column follows.
- Transfers are edited in the shared entry form; the separate transfer screen and the quick-add sheet are gone.
- The Backup and restore screen is rebuilt as tonal cards: a lock badge and two wide actions for the snapshot, dataset icons with tonal actions for the CSV list, and an error-tinted danger card.
- The quick-add fan is redrawn as rounded frosted tiles with a constant 6 dp gap, a type-coloured rim, an icon badge and a bold label whose font shrinks to fit any sector count; the ring spans the standard content width.
- The centre button is pulled out of the dock by the finger with a small physical hill at the dock rim, detaches with its own haptic, and morphs into a constant-thickness ring while the fan is open (ADR-0051, ADR-0055).
- A horizontal tab swipe that passes over the plus no longer opens the fan: the fan starts when the finger leaves the dock row upward, and dropping back into the row closes it and selects the slot under it.
- The dock's tap, hold, slot, fan and speed-dial gestures run through one state machine, so gestures flow between the slots, the plus, the fan and the FAB without lifting the finger (ADR-0050, ADR-0056).
- Dock slot icons bounce on an M3 spring when the finger swipes onto a slot or the tab changes, the plus glyph does the same on press, and the open FAB is a true circle.
- The FAB speed-dial items appear and leave one by one at the same speed as the fan tiles.
- On the transaction form the dock highlights no section and focuses the plus instead.
- Overview blocks share one card style, and the dock keeps its section highlighted on child screens.
- The demo profile covers a full year and its opening balances are dated a year back, so the net-worth charts no longer spike.
- Income and Expense icons are swapped: Income shows the down-left arrow and Expense the up-right arrow.

### Fixed

- Overview blocks can be reordered again: the editor no longer steals the drag, the list has a bounded height, and the order persists on every move.
- Horizontal dock swipes and the FAB hold-and-slide work again, the plus no longer swallows the dock gesture, and a long-press on the FAB peeks the menu and closes it on release.
- The quick-add fan sits fully above the dock and returns to the slot swipe with its highlight when the finger drops back into the dock.
- A gesture that starts on the plus never opens the FAB speed-dial even on screens opened from the FAB, while dragging from the FAB onto the dock and back keeps the menu and the fan in their own zones.
- The FAB label no longer shows the active destination's name while the fan is open.
- The plus follows the finger and keeps one spring-driven size across hover, the entry form and the fan, returning to normal while gliding on the form.
- The dock swipe preview is visible again on the transaction form.
- Fan tiles have a uniform border without thickened corners, and hovering brightens the icon badge disc.
- Every snackbar uses the same offset above the dock, so plain messages no longer slide under the dock.
- One sort button opens a single sheet with sorting and every filter; the separate filter row is gone.
- Screen transitions and dock label changes are shorter and no longer bounce.
- The delete-all-data section is always visible at the bottom of Backup and restore.

## [0.9.0] - 2026-12-11

### Added

- German translation: every string and plural is localized, and the language picker lists German next to English and Ukrainian.
- Full-fidelity CSV datasets: accounts, categories, transactions, budgets, goals and goal contributions each export and import from the Backup and restore screen, with idempotent upserts by id, atomic writes and an import report listing skipped rows (ADR-0047, supersedes ADR-0027).
- Overview blocks for investments, budgets, goals, assets and liabilities, subscriptions and a compact insights summary; they ship hidden so the default dashboard keeps its five-block hierarchy.
- Quick-add fan: hold the plus button and swipe up to open a half-ring of transaction types, then release on a sector to open that form directly. Two to five sectors (Transfer, Expense, Income, Refund by default) are ordered by drag in Settings, Navigation, Quick-add fan.
- Assignable category icons from a curated set, stored in the new nullable `categories.icon` column (schema v6); the transaction list and category rows render the chosen glyph.
- Customizable Overview: a pencil action opens a sheet where the blocks are reordered by drag, shown or hidden with a switch and reset to the shipped order; the layout lives in plaintext preferences.
- Screen transitions with predictive back on Android 13+: top-level destinations fade through, hierarchy pushes fade while sliding, and reduced motion keeps only short fades.
- A shared sort control on transactions, accounts, categories, goals, budgets and recurring rules, remembered per screen.
- Delete all data in Settings, Security and Privacy: a danger zone that requires three explicit switches and wipes the database, its metadata and the in-memory key before returning to setup.
- The demo profile now has a second currency (a USD travel card), a cross-currency transfer and three active subscriptions.

### Changed

- The quick-add fan is one opaque, tinted half-ring on a modal scrim that stops at the dock; labels and icons are drawn in the same layer as the sectors and the ring is positioned from the measured plus centre.
- The entry route accepts `SPLIT` and `REFUND`, so the fan can open either form directly.
- The Backup and restore screen groups the CSV actions into one dataset list with export and import per row.
- The remaining Ukrainian strings for appearance, navigation and the new Phase 9 keys are filled in, so both translations are complete.
- The demo profile's history spans four months with budgets, two goals, an apartment valuation history and recurring subscriptions.

### Fixed

- Holding the plus button opens the quick-add sheet again: the gesture no longer arms the long press with a coroutine timeout inside the pointer scope.
- A cancelled gesture, a system back or a window change can no longer leave the fan or its hint stuck open.

## [0.8.3] - 2026-12-08

### Added

- Account type is chosen in the same draggable bottom sheet as categories, both when creating and when editing an account.
- The account screen has a balance hero card, a day-grouped history with daily totals and a single action capsule.

### Changed

- The blur strength and opacity sliders open as soon as Frosted blur is on.
- The account history matches the Transactions screen and opens the same entry and transfer editors; assets show their valuation history in the same rows.
- Transfer and Refund swapped places in the entry-type bar, so Transfer sits fourth.
- The three-dot form action is a plain icon button until it is opened, then a tonal capsule.
- The calculator opens above an amount dialog without closing it or dimming the screen.
- Changing a setting on Appearance or Navigation brings the dock back if a scroll had hidden it.

### Fixed

- Appearance no longer shows the Frosted blur switch twice.
- The account history no longer leaves an extra gap between days.
- Opening a transaction for editing no longer opens the calculator by itself.
- Opening and adjustment rows no longer repeat their label twice.

## [0.8.2] - 2026-12-08

### Added

- Blur options in Appearance: the Frosted blur row now has a chevron that expands Strength and Opacity sliders, applied to the dock, top bars, calculator and speed-dial.
- The dock's add button turns into a confirmation check as soon as an entry form has an amount and a category, and saves it in one tap.
- The transaction form's top-bar actions collapse into one three-dot capsule and fold back after five seconds.

### Changed

- The calculator is frosted again like the dock: it now renders inside the app window instead of its own plain window.
- The deletion snackbar sits a little higher with a clear gap above the dock and follows the dock down and back up as it hides on scroll.
- Transfer is back in the entry-type bar next to Expense, Income, Split and Refund, including while editing.

### Fixed

- Flinging the calculator up into the expanded layout and back no longer twitches: the release velocity now pushes in the drag direction and the key size cannot overshoot.

## [0.8.1] - 2026-12-08

### Added

- Undo after deleting a transaction, a transfer, an account, a category, a tag, a goal or a recurring rule: the snackbar sits above the dock and stays until it disappears or you tap Undo.
- Every category in the transaction list shows its colour as a tinted icon tile, so the list matches the analytics.
- The category breakdown legend and share bars carry each category's colour next to the donut.

### Changed

- The snackbar timer bar is thinner and subtler.
- Language names follow the app language: an English build shows English and Ukrainian, a Ukrainian build shows Англійська and Українська.
- The Insights settings screen is titled Insights, and its Ukrainian name is Інсайти.

### Fixed

- The calculator has a real frosted background blur on Android 12 and later instead of a flat tonal panel.

## [0.8.0] - 2026-12-03

### Added

- A dedicated Insights screen with four sections: alerts, advice, motivation and forecasts, reachable from the dock or the FAB menu.
- Motivation for completed and in-progress goals, budget and savings streaks, current-month budget headroom and net-worth growth.
- Forecasts for goal completion pace, month-end budget projection and recurring payments due in the next seven days.
- A Never re-lock timeout that keeps the session in memory until a manual lock or a process restart.
- A three-zone navigation editor with Dock, FAB menu and Hidden, drag reordering and cross-zone moves; Settings cannot be hidden.
- A tag creator on the Tags screen and tag autosuggest in the entry form.
- A circular (donut) breakdown in analytics.
- A quick-entry chooser on a long-press of the centre add button.
- Four more seed colours and a Dynamic swatch that leads the colour row on supported devices.
- A language bottom sheet and a richer About screen with license, source and developer links.
- Compact, Cozy and Comfy density options that scale paddings across the app.
- A colour for every category, shown as a square and reused in the analytics donut and the transaction category picker.
- A searchable parent picker and a square colour palette in the category editor.
- Undo when you remove a budget.

### Changed

- A seed colour now tints the whole palette, including backgrounds and neutral surfaces.
- Alerts and advice moved off the Overview; the Overview is now a pure capital dashboard.
- Categories show nested children with an indent instead of a dash prefix.
- The navigation editor reorders screens by dragging between Dock, FAB and Hidden, and the Dock always keeps three entries.
- The account, rate, recurring, asset, goal, tag, category and budget dialogs use the tonal fields and pickers.
- The Transactions search is a capsule that opens from the Overview search.
- The snackbar sits above the dock at the dialog width and shows a timer bar on its bottom edge.
- The demo profile spans four months, includes a completed goal and a property valuation history.
- Insights settings gain motivation and forecast switches.

### Fixed

- Dragging a screen into Hidden works and no longer jumps.
- The calculator opens above add and edit dialogs and no longer dims the screen.
- Long-pressing the FAB and releasing without a choice closes the menu.

## [0.7.3] - 2026-12-02

### Added

- An "Allow screenshots" switch in Security, off by default, so the app stays private unless you opt out.

### Fixed

- The dock tabs switch screens again; the Overview tab no longer stopped responding after you left it.

## [0.7.2] - 2026-12-02

### Added

- Swipe left or right across the entry form to switch between expense, income, split, refund and transfer.
- A date stepper with previous and next arrows beside the date.
- The currency badge is tinted by type: red for spending, green for income, violet for transfer and amber for a refund.

### Changed

- The calculator keeps the add button centred, opens by morphing out of the dock and follows the finger 1:1 while resizing.
- The calculator panel is frosted like the dock, without dimming the screen, and the value is written as soon as you confirm.
- The calculator keys use the app font, a bolder weight and a backspace icon.
- The entry form uses one tonal style for every field, with a thinner label, a multiline description and tags under the add-tag field.
- Split is a separate operation type, and notes are merged into the description.
- The bottom save button is gone; saving stays in the top bar.
- The overflow button opens and closes with a medium haptic, and switching tabs uses a soft one.
- Tapping an open dock tab no longer replays its screen animation.

### Fixed

- Dragging the calculator no longer stutters or slows down near the compact size.
- Erasing in the calculator no longer cross-fades the whole expression.
- The dock can be dragged both ways between a tab and the overflow button, and the highlight disappears when the finger leaves the pill.
- Passing over the add button no longer opens the overflow menu.
- The overflow menu closes on a route change, the calculator opening or the dock hiding.

## [0.7.1] - 2026-12-02

### Changed

- The calculator now rises from the dock as a smooth bottom sheet, with the add button turning into its drag handle.
- The floating dock keeps the add button centred while the active label and the overflow button share the width.
- Tab icons are larger and shrink while pressed, the active tab label is larger, and the overflow button uses a three-line menu icon.

### Fixed

- Haptic feedback now works on devices that do not support composition primitives.
- A tab label switches to the light colour as its highlight leaves, so it no longer fades out as dark text over the frosted pill.
- Holding the overflow button now selects the item under the finger instead of the one above it.
- The overflow menu opens on a simple long-press, and the finger can move from a tab to a menu item and back without lifting.
- The dock no longer hides on a swipe when the screen has nothing to scroll.

## [0.7.0] - 2026-12-01

### Added

- A new Material 3 Expressive design with six color palettes, a pure black theme, frosted blur and four font choices.
- A floating bottom dock with a centred add button, configurable screens and an overflow menu that opens by tap or hold-and-slide.
- A redesigned capital dashboard with an interactive net-worth trend, works/idle/lost tiles and a role and risk breakdown.
- A faster entry form with a large amount card, bottom-sheet pickers and a spring-driven calculator.
- A redesigned welcome wizard and unlock screen with step progress, haptic feedback and a rejection shake.
- Transactions grouped by day with a daily total and clear type icons.
- Accounts grouped by type, with a large balance header and quick actions on the account screen.
- Budgets, goals, reports and recurring payments now share the same segmented layout and animated progress bars.
- Screen readers announce masked amounts and chart summaries, and the dock works without drag gestures.

### Changed

- The dock shows a full label only for the active screen and wraps long words.
- The calculator settles with springs and shakes on invalid input.
- Large amounts shrink to fit instead of being cut off at large font sizes.

### Fixed

- The dock no longer leaves a background plate when it hides, and the overflow menu stays on screen.
- The floating add button now matches the dock height.

## [0.6.2] - 2026-11-26

### Added

- A calculator for every amount field: digits, + − × ÷, parentheses, percent, equals, clear, backspace and a movable cursor.
- Drag the calculator handle to switch between the compact and large key layouts, with a quick flick and a matching close animation.
- A Refund type in the transaction form with a picker for the original expense, the amount and the destination account.

### Changed

- The center + opens the expense form directly, and the type selector switches between expense, income, split, refund and transfer.
- A transfer is entered and saved in the same form instead of a separate screen.
- Search on the transactions screen moved to a top-bar button.
- Amount fields open the calculator instead of the system keyboard.

### Fixed

- The transaction form now has a save action in the top bar, so saving no longer requires scrolling to the bottom.

## [0.6.1] - 2026-11-26

### Added

- Edit any transaction from the list and save it in place with full revalidation.
- Create a refund from an expense; the refund returns the money and reduces the original spending.
- Open category reports from the More menu: a ranking by expense or income and a per-month drill-down.
- See a subscriptions overview with the active count and monthly expense and income totals.
- Settings is grouped into General, Finance and About.

### Changed

- The More menu now includes category reports.

## [0.6.0] - 2026-11-26

### Added

- Assign each asset a capital role (income, neutral or drain) and a risk tier (low, medium or high); the overview adds a capital-by-role breakdown, a capital-by-risk breakdown and the medium-and-high share.
- Get local alerts for a negative cash-flow streak, a falling net worth, an over-budget month, risky allocation and idle cash.
- Read short advice about a rising category, an unbudgeted top category and a change in the savings rate.
- Adjust every insight threshold and switch each signal off in the Insights settings.
- Search transactions across the whole history by description, payee or notes.
- Type a small expression such as 20,10-12= in the amount field and get the result before saving.
- Fetch rates from a fallback provider, so UAH and other currencies missing from ECB data work.
- Choose the number of decimal places for rates.
- Turn sync on or off for each currency; a disabled pair stays manual-only.
- See a one-time note about where rates come from and what data is sent.
- Fetch a single pair's rate from the add-rate form with a button next to the currency.
- Schedule rate refresh on launch, weekly, monthly or a custom number of days.

### Changed

- The demo profile is marked in Settings only; the permanent banner left the main screens.
- Schema v5 adds the capital role, risk and reference cash flow to accounts, and a refund link to entries.

## [0.5.0] - 2026-11-24

### Added

- Start with a demo profile from the first-run screen: example accounts, entries,
  budgets, a goal, a property and a loan are created without a passphrase, so the
  app is browsable immediately.
- Convert the demo into a real profile by setting a master passphrase, or delete
  its data from Settings; the demo is marked with a banner and kept across
  restarts.
- The onboarding wizard now covers the master passphrase, base currency, the
  first account and the default categories.
- Change the master passphrase in Settings: the database is re-encrypted with the
  new key and the app locks so the new passphrase is proven.
- Choose when the app re-locks: immediately, 30 seconds, 1, 5 or 15 minutes.
- Turn biometric unlock on or off; disabling it clears the wrapped key.
- Hide every amount on screen from Settings or with the eye button on the
  overview.
- Choose the app language in Settings: follow the system, English or Ukrainian.
- Manage exchange rates on a dedicated screen: see the pairs in use, add or
  override a dated rate, review history and delete a point.
- Update rates explicitly from frankfurter.app with one tap; the app makes no
  network call on its own.
- Change the base currency from Settings with a preview; open budget limits are
  converted using stored rates and closed history stays unchanged.
- Pick any ISO 4217 currency in the currency selectors, with the six common ones
  first and a search field.
- Choose the three screens on the bottom bar; the center add button and More stay
  fixed, and the choice survives a restart.
- Map CSV columns interactively when a file uses different headers, then import
  it as usual.
- Manage tags on a dedicated screen: rename a tag everywhere or delete it
  without touching the transactions.

### Changed

- The re-lock timeout is configurable instead of fixed at one minute.

### Fixed

- Asset accounts no longer appear in the account pickers for transactions, transfers and recurring rules, so they cannot be selected where they are not supported.

## [0.4.0] - 2026-11-12

### Added

- Analytics screen with income and expenses over time, cash flow, spending by
  category with subcategory roll-up and the net-worth trend, all in the base
  currency.
- A shared period selector (month, year, custom range) used by analytics and
  budgets; the budget screen now navigates across months.
- Export transactions and categories to CSV, with header detection, a preview and
  an import report that lists skipped rows with a reason.
- Import transactions from CSV atomically: splits expand one row per line,
  transfers export as a linked pair, and duplicate imports are skipped.
- Export one encrypted `.talex` backup file holding the database and its KDF
  sidecar, and restore it by entering the backup passphrase.

### Changed

- Budget editing is limited to the current month; past months stay read-only so
  history is not rewritten.

## [0.3.0] - 2026-11-12

### Added

- Set a monthly limit for an expense category and see spent, remaining, the
  percentage and an over-budget flag; changing a limit does not rewrite past
  months and a missing exchange rate is shown as incomplete.
- Create savings goals with a target amount, an optional date and a contribution
  log; negative contributions are withdrawals.
- Add valuation-based asset accounts (property, vehicle, other asset) with manual
  dated valuations; the balance is the latest valuation.
- See net worth, and see assets joined to works while liabilities reduce net worth
  only.
- Mark an expense category as unnecessary so its spending counts as lost money
  next to subscriptions.
- Account detail shows valuation history for asset accounts.

### Changed

- The capital trend now shows net worth, including assets and liabilities, instead
  of cash only.
- The lost metric now combines subscriptions and spending in unnecessary
  categories.
- The works metric includes valuation-based assets.

### Fixed

- Switching an account between entry-based and valuation-based types is rejected,
  so entries and valuations cannot be orphaned.

## [0.2.0] - 2026-11-11

### Added

- Edit, archive and delete accounts, and open an account detail screen with its
  transactions.
- Seed, create, rename and archive income and expense categories with one level
  of subcategories.
- Record income and expenses with an account, category, date, description, payee,
  notes and tags.
- Record transfers between accounts, including cross-currency transfers with an
  editable rate and a local rate table.
- Split an income or expense across several categories of one top-level category.
- Create recurring rules; due entries are generated on unlock, dated on the
  schedule, and pausing does not backfill.
- See works, idle and lost money, monthly income and expenses, a savings rate, a
  30-day cash trend and top spending categories.
- Sort and filter transactions; a category that is in use links to its filtered
  transaction list.
- Adjust an account balance; the difference is stored as an adjustment entry.
- The center add button offers expense, income and transfer.

### Changed

- Descriptions are optional.
- A split total is computed from its lines instead of being typed.
- Accounts can be deleted with confirmation; linked transfer sides are removed.
- Databases from 0.1.0 are migrated automatically.

### Fixed

- The Transactions tab opens the list instead of the last transaction form.
- Validation errors show the correct message instead of "Something went wrong".
- The archived-accounts toggle only appears when there is an archived account.

## [0.1.0] - 2026-11-10

### Added

- Android app skeleton with Material 3, dynamic color and a bottom bar with a
  center quick-add and a trailing menu.
- First-run wizard for the master passphrase and base currency, plus passphrase
  and biometric unlock.
- Encrypted local database with Room over SQLCipher; the key is derived from the
  master passphrase with Argon2id.
- Account list and account creation with an opening balance, stored as a system
  entry.
- Automatic re-lock after one minute in the background and on every cold start.
- Screenshots and the recents preview are blocked, and the app requests no
  network permission.
- English base and Ukrainian translation for the first-run and account screens.
- Documentation foundation: product plan, architecture, database, security,
  ledger, roadmap, decision log and ADRs 0001-0020.

### Fixed

- Biometric unlock saves the wrapped database key on the first passphrase
  unlock, so the biometric button appears on later launches.
