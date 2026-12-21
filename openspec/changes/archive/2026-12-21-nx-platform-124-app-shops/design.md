# Design

The platform side, the REST contract and the host's rules are in the main change (`nx-gameservers` change
`nx-platform-124-app-shops`). This file holds the decisions of the adapter.

## Flow

```mermaid
sequenceDiagram
    participant P as platform
    participant H as host
    participant S as scenario
    participant G as game server
    P->>H: OpenShopCommand / BuyFromShopCommand (opener, path)
    H->>S: start
    S->>G: opener: board home or NPC talk
    G-->>S: html dialog
    loop each click of the path
        S->>S: L2Html: find click N, check label, fill $vars
        S->>G: bypass of that click
        G-->>S: next html dialog, or the shop
    end
    alt OpenShop
        S-->>H: the dialog or the shop
    else BuyFromShop
        S->>S: entry as the player saw it?
        S->>G: multisell choose / buy list request
        G-->>S: inventory update, messages
        S-->>H: received, spent
    end
    H-->>P: result
```

## Decisions

- **Clicks, not shop ids.** The command carries the clicks the player made from an opener; the host plays them from the
  opener every time. Shops gated by the page a player sees (a guild page, a page behind a condition) stay gated, the
  tax and the list come from the game's own handlers, and nothing about a build's pages lives in the adapter.
  Rejected: opening a list by its id, which skips the dialog and its conditions; a catalog of paths, which drifts on
  every html edit of a server.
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
- **One language per answer.** The command carries the app user's locale; the dialog carries the language the server
  actually served. A path is bound to its language: its labels are that language's.
- **One shop form.** A buy list is a shop whose entry id is the product's item template and whose single ingredient is
  adena at the price with tax, as in the `shop` catalog. Rejected: two result forms.
- **The fee follows the other app fees.** The host reads it from the settings, no field of consent on the command; the
  percent fee is a second kind next to the fixed `FeeSettings`. The game's own tax is taken by the game's handler and
  is part of `spent`, so `gameFee` goes. Rejected: `acceptedAppFee` / `acceptedGameFee` of the old contract.
- **Which clicks a host allows is the host's rule.** A host that loads a character only for the command may refuse
  clicks whose effect would not survive the unload; the adapter carries the refusal `ACTION_NOT_ALLOWED`, never a list
  of bypass prefixes, which belong to a build.

## Refusal reasons

| Reason                             | Status              | When                                                         |
| ---------------------------------- | ------------------- | ------------------------------------------------------------ |
| `FEATURE_DISABLED`                 | `INVALID_STATE`     | shops off, or the Community Board opener off                 |
| `NPC_NOT_ALLOWED`                  | `FORBIDDEN`         | the NPC is not in the host's allowlist                       |
| `NPC_NOT_FOUND`                    | `NOT_FOUND`         | no live NPC of the template to talk to                       |
| `TOO_FAR`                          | `INVALID_STATE`     | a character in the game is not next to the NPC               |
| `CHARACTER_ONLINE`                 | `INVALID_STATE`     | in the game with a client whose packets the host cannot play |
| `CHARACTER_BUSY`                   | `INVALID_STATE`     | a store, a trade, fishing, another command                   |
| `ACTIONS_DISABLED`                 | `INVALID_STATE`     | the character cannot act (dead, stunned)                     |
| `CHARACTER_BANNED`                 | `FORBIDDEN`         |                                                              |
| `ACTION_NOT_ALLOWED`               | `FORBIDDEN`         | the host does not allow that click from the app              |
| `WINDOW_CHANGED`                   | `INVALID_STATE`     | the path no longer matches the server's dialogs              |
| `INPUT_REQUIRED`, `INPUT_INVALID`  | `VALIDATION_FAILED` | inputs of a click (`html-dialogs`)                           |
| `PRICE_CHANGED`                    | `INVALID_STATE`     | the shop or the entry differs from what the player saw       |
| `NOT_ENOUGH_ITEMS`                 | `INVALID_STATE`     | the character cannot pay the price                           |
| `INSUFFICIENT_FEE`                 | `INVALID_STATE`     | the price and the app fee together are not there             |
| `STOCK_EXHAUSTED`, `LIMIT_REACHED` | `INVALID_STATE`     | the shop's stock or a limit of the entry                     |
| `INVENTORY_FULL`                   | `INVALID_STATE`     | the products do not fit                                      |
| `OUTCOME_UNKNOWN`                  | `INTERNAL_ERROR`    | the purchase may have happened, its outcome is unknown       |

## Threat model

- **Attacker:** the player, or a script with the player's platform token; controls every field, the path, the inputs
  and the rate.
- **What holds:** the game's handlers run every rule of the dialog and the shop, as for the PC client; a forged path
  only reaches what a client could click; the host refuses clicks it does not allow before sending them; inputs are
  checked as the client checks them; the entry is checked against what the player saw, so a stale price buys nothing;
  a retry never buys twice. A dialog is untrusted html (it can show other players' names and titles) and is cleaned
  with the dialect's allowlist before any app shows it.
- **Out of scope:** another local OS account, local admin, malware under the player's account, a captured node.
- **Baseline:** the game's own dialogs and shop windows, without the walk to the NPC.

## Open questions

None.
