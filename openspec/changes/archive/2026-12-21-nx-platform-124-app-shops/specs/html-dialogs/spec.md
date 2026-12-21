## Purpose

How every client of the platform reads an `html-dialog` of the game (an NPC dialog, a Community Board page, later quest
and tutorial pages) and clicks through it: the client's html dialect, the numbering of its clickables, the rewrite of
bypass actions for the platform and the allowlist the platform sanitizes with. The module `l2-protocol-game-html`
(`protocols/game/html`) holds it; scenarios and the platform call it, no one parses dialog html on their own.

## ADDED Requirements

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
script, event handler attributes, `style` and `javascript:` URLs are not in it.

#### Scenario: A player's name with markup

- **WHEN** a page shows a player's title holding `<script>` or `onclick`
- **THEN** cleaning with `SAFELIST` removes it and keeps the page's own buttons
