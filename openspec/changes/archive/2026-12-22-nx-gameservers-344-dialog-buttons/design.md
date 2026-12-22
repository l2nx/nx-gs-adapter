# Design

## Decisions

- **One function decides the type and the refusal.** The host maps a bypass to its type; `NOT_ALLOWED` refuses the click, any
  other answer, `null` included, lets it through. Rejected: a predicate for clicks next to a function for types, two rules
  that drift.
- **`null` is "unknown before the click", not "refused".** A headless client sees keys such as `0a3f` in place of actions, so
  it cannot tell, and its clicks work. Rejected: a fourth constant, which every consumer would treat as `null`.
- **`NOT_ALLOWED` and not the action of the button.** What the app may do is the host's rule; naming actions (quest, buffer)
  would bring a build's bypasses into the contract.
- **A list next to the html, not an attribute in it.** The list is typed in the contract, and a reader takes `click` and
  `label` of the next click from it instead of computing the label by the rules of `html-dialogs`.
- **Percent with one decimal digit** (owner, 2026-12-22: the fee is 2.5%), in place of the whole percent of 2026-12-21. The wire
  has `Double` as every other percent of the contract; the host counts in tenths of a percent, so no rounding error of
  `double` reaches an amount. Rejected: two digits, not needed (owner).

## Threat model

Unchanged: `label` is untrusted like the html, it may hold a player's name; an app shows it as text. `type` is a hint for the
screen, the host judges every click again.

## Open questions

None.
