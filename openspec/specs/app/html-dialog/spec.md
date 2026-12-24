# app/html-dialog Specification

## Purpose

How every client of the platform reads an `html-dialog` of the game (an NPC dialog, a Community Board page, later quest
and tutorial pages) and clicks through it: the client's html dialect, the numbering of its clickables, the rewrite of
bypass actions for the platform and the allowlist the platform sanitizes with. The module `l2-protocol-game-html`
(`protocols/game/html`) holds it; scenarios and the platform call it, no one parses dialog html on their own.

Parent: `app/shop`

## Requirements

### Requirement: Read html as the client does

`L2Html.parse` SHALL read a dialog with the client's tag set: `button`, `edit`, `multiedit`, `combobox`, `img` and `br`
are void, the client's own tags (`fstring` and the like) are known, an unknown tag stays in the document as
written. What an html parser would read as plain text to the end of the page (`script`, `textarea`, CDATA and the like, a
comment without an end) MUST NOT hide the rest of the page: a page shows titles of other players.

#### Scenario: A button without a closing tag

- **WHEN** a page writes `<button value="Potions" action="bypass -h x">` followed by text and another button
- **THEN** the text and the second button are siblings of the first button, not its children

#### Scenario: A player's title opens an html tag

- **WHEN** a title in the page holds `<textarea>` or `<!--` without an end
- **THEN** the buttons after it are still clickables

#### Scenario: A broken page

- **WHEN** tags are unclosed or misnested
- **THEN** parsing still yields a document and every button and link of it

### Requirement: One numbering of clickables

`clickables()` SHALL list every `button` and `a` with a non-blank `action` in document order, numbered from 0, each with its
label (the button's `value`, else its text; the link's text; trimmed, none for an icon-only one), its bypass and the names of the `$` variables the bypass
carries.

#### Scenario: Two equal labels

- **WHEN** a page has two buttons labelled "Back"
- **THEN** they get two numbers and the same label

#### Scenario: A button with its text inside

- **WHEN** a page writes `<Button action="bypass -h x">Exchange</Button>` without a `value`
- **THEN** its label is `Exchange`

#### Scenario: An icon-only button

- **WHEN** a button has neither a `value` nor a text
- **THEN** it is a clickable without a label

#### Scenario: A bypass with inputs

- **WHEN** a button's action is `bypass -h 1a2 $count $kind`
- **THEN** its variables are `count` and `kind`

### Requirement: Fill inputs as the client does

`L2Html.bypassOf(clickable, values)` SHALL replace each `$name` of the bypass with its value, and refuse before any
packet when a variable has no value or a blank one (`INPUT_REQUIRED`) and when a value breaks its input: longer than
the input's `length`, not a number for `type="number"`, not one of a `combobox`'s options, or holding a control
character (`INPUT_INVALID`).

#### Scenario: A missing value

- **WHEN** the button carries `$count` and the click gives no value for it
- **THEN** the answer is `INPUT_REQUIRED` and nothing is sent

#### Scenario: An action of the client itself

- **WHEN** the action is not a bypass, such as `link`
- **THEN** the answer is `NOT_A_BYPASS` and nothing is sent

#### Scenario: A combobox value outside its list

- **WHEN** the value of a combobox is not one of its options
- **THEN** the answer is `INPUT_INVALID`

### Requirement: Dialogs leave without bypass keys

`withClickIds()` SHALL return the dialog html with each clickable's `action` replaced by `data-click="<number>"` of the
same numbering; no bypass string of the server stays in the html.

#### Scenario: Numbers match the clicks

- **WHEN** the platform shows a dialog and the player clicks `data-click="3"`
- **THEN** the scenario that replays that click finds the clickable number 3 of the same page

### Requirement: One allowlist of the dialect

`L2Html.SAFELIST` SHALL be the tags and attributes of the client's dialect that may be shown, `data-click` included;
script, event handler attributes, `style` and `javascript:` URLs are not in it. `L2Html.clean` MUST return html any html
parser reads the same way: the client's void tags but `img` and `br` come with an end tag.

#### Scenario: A browser reads the cleaned page

- **WHEN** a page has a text after a button or an `edit`
- **THEN** a browser shows the text after it, not inside it

#### Scenario: A player's name with markup

- **WHEN** a page shows a player's title holding `<script>` or `onclick`
- **THEN** cleaning with `SAFELIST` removes it and keeps the page's own buttons

## Decisions

- **One html module for every dialog.** `L2Html` is the only place that knows how the client reads html: shops now,
  quest and custom dialogs later reuse it; the platform sanitizes with the same dialect. Rejected: a regex reader in
  each scenario (attributes in any order, unclosed tags, links and buttons differ); numbering on the platform apart
  from the click search in the adapter, two implementations that drift on one page.
- **jsoup with the client's tag set.** The client writes `<button ...>` without a closing tag; HTML5 parsing would put
  the following text inside the button. jsoup's `TagSet` (since 1.20.1; custom void tags since 1.22.1) declares the
  client's void and custom tags. jsoup has no dependencies of its own; the module is Java 21 like every
  `l2-protocol-*` module. Rejected: HtmlUnit-neko (Xerces), validator.nu (W3C DOM only, no cleaner), Jericho and
  TagSoup (unmaintained), HtmlCleaner (no selectors, no allowlist cleaner).
- **A click is its number and its label.** Number = position of the button or link in document order; the label (the
  button's value or text, the link's text, `null` for an icon-only button) is checked on replay, a mismatch answers `WINDOW_CHANGED` before the click. Rejected:
  label only (two "Back" buttons on one page), number only (an edited page clicks the neighbour silently). A headless
  client cannot decode a host's bypass keys, so the label is the check both clients share.
- **Html on the wire.** The dialog travels as html with `data-click` instead of bypass actions; how an app shows it is
  the platform's choice. Rejected: an own node tree, which re-invents html and loses the layout.
- **Markup in a player's title must not hide the page.** A tag an html parser reads as plain text to the end (`textarea`,
  CDATA, a comment without an end) is neutralised before parsing: the client shows the buttons after it, so must every
  reader.

## Out of scope

- Client strings inside a dialog (`<fstring>`, `&$N;`): no shop page uses them; resolved with quests (l2nx/nx-gamedata#96).

## Threat model

- **Attacker:** a player whose name, title or clan text the server prints into a dialog another player opens in the app.
- **What holds:** `clean` keeps the dialect's allowlist only: no script, event handler, `style` or URL in an image
  attribute; ids forged in a title are removed before the real ones are set.
- **Out of scope:** the server itself as the attacker, a captured node.
- **Baseline:** the game client, which renders the same markup without a script engine.
