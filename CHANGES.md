# Syntax changes from v0
## Breaking changes
### Names first and more words
- Names are more important, and need to be more easily scannable, than the type of statement, so names come first, the statement type keyword second.
- Words are more searchable and scannable than symbols, so the following words are introduced:
    - `is` for definitions, so `def foo: 5;` will be `foo is 5;`
    - `set` for mutations, so `@: 7;` will be `@ set 7;`
    - The word `matches` is introduced for conditions, `?($foo matches <'a.*'>)` instead of `?($foo <'a.*'>)`
    - `data` constructs are replaced by the word `requires` between the identifier and the matcher (the word `local` is not used)
    - As mentioned below, the anonymous inline templates will just use `templates ... end` instead of the weird `\( ... \)`
    - Also, indexed array templates will be handled by the new harmonized projection syntax, see below

### Harmonizing projections
- Projections will get a clear and general transform step at the end, marked by `->`, e.g. `$(5; -> 0)` will select the 5th element of the array and then transform it to `0` (OK, this example ends up being useless, but it is simple and shows the syntax). The advantage of the "inside" transform is that overlying structure can be kept.
- Since there will be an arrow (`->`) in the projection transform step, it makes sense to just use regular `$` instead of `§`
- The current value that a lens applies to is made accessible as $.
- The special array context words `first` and `last` are removed, just use range without specific bound, e.g. `..`, `~..` or `2..~`. If needed, use `$::first` and `$::last`.
- `..` will be introduced as a short form of `first..last` (and will also work as an *all* selector for non-indexed collections like relations)
- Relative indexing of arrays: `$(1\)` is the first element, `$(2\)` the second, `$(\1)` the last, `$(\2)` second last, and so on.
- Relative bounds can be used, so `1\..` will be from the first element, `2\..` from the second, `..\2` to the second last, whatever the type or offset of the index.
- As a consequence, the structure transform projection, e.g. `$({x:, y: §.y + 1"1"})` will become `$(-> {x:, y: $.y + 1"1"})` for a structure value, equivalent to `$ -> {x:, y: $.y + 1"1"}`, or `$(..; -> {x:, y: $.y + 1"1"})` for a collection of structures.
- Array templates will be folded in as projections, so `$ -> \[i]($ * $i! \)` will be written instead `$(.. as i; -> $ * $i)`
- The magic property of the structure transform projection to apply no matter how many array dimensions down, will disappear. Maybe it will be enabled by an explicit `;;`
- The `.` syntax to access fields is removed, so it has to be `$record(field:)` instead of `$record.field`

### Functions (templates and similar things)
- The `#` for sending to matchers is just a transform call and must be followed by an emit `!` to emit or could be followed by more chained transforms.
- Inline templates will no longer be written as `\(......\)`, instead just `templates ........ end`. This unifies syntax and opens up for inline composer, etc.
- Probably an underscore `_` will be introduced as a way to reference a transform without applying it, so passing templates as parameters would be prefixed by `_`
- Since `#` is a transform call, I will experimentally try to disable named recursion. All recursion will then have to be on matchers. This makes sense from a usability perspective.
- Multipliers for array contant and composers come before instead of after, so `?<=2>`, not `<=2>?`

### Matchers
- The first (or only) option must start with a `|`, e.g. `when <|=5>`, mainly because `when <=5>` makes a confusing arrow-like symbol accidentally
- In structure matchers:
  - just a key is sufficient to denote existence (no `<>` needed), so `when <|{name:}>` instead of `when <|{name: <>}>`
  - Fields can be marked optional by a question mark, so `<|{?age: <|..5>}>` is true either when there is no age field or it is less than or equal to 5.
  - Fields can be marked as explicitly disallowed (WIP). Maybe `<|{~name: }>`
  - Type bounds go one step more general: no fields -> any type, field existence or optionality -> structure type, field test -> field existence

### Miscellaneous
- Line comments will start with `--` instead of `//` because it just looks lighter and cleaner
- Key-values will have to be wrapped in a structure, so `{ foo: 1 }` instead of an independent `(foo:1)`, this just removes an unnecessary special case
- Type bounds are listed outside the angle brackets, e.g. `´|""´<|=5"s">`
- Array start indexes are given as `&0[]` instead of `0:[]`, to work better together with type assertions (below)
- Tagged values will be printed with their tags.
- It will not be possible to create ranges of tagged values, since they cannot be manipulated mathematically. Instead, do `1..5 -> tag´$`. It will still be possible to do a range comparison, `<|tag´1..tag´5>`.
- Multiplication and division of measures by raw numbers is not allowed, it needs to be a scalar.
- The mod operator on measures needs to have the same measure on both sides
- Dividing by the same measure gives a scalar.
- Recursion is only allowed on matchers (unless you pass the function as a parameter - not yet enabled)
- Append operator is `..\` and prepend is `\..` instead of `..|` and `|..` to harmonize with relative indexing
- Range bounds need to be a numeric literal, a parenthesized value with optional unit, or a reference.
- The `first` and `last` messages to arrays are `start` and `end` instead, to clarify it returns the index and not the value.

## New features
- Syntax sugar for a filter expression, `\(<.....> $! \)` can be written as `if <.....>`
- Type assertions by tagging values, e.g. `foo´{bar: 5}` checks that the structure-literal is of type `foo`
- There is now a divide operator `/` that creates rational numbers (exact math)
- Scientific numbers with a specified number of digits precision (inexact math) can also be created and used.

### Parentheses
- Parentheses now always indicate a single-value result (checked at runtime).
- Arithmetic expressions that are part of a larger construct, e.g. a range, must be put in parentheses.

### Contracts
- Preconditions specified by an optional `requires <.....>` at the top of a templates definition.
- Postconditions specified by an optional `produces <.....>` at the top of a templates definition.
  The `produces` clause can be more than one matcher (comma-separated), have multipliers prepended or
  define sequences, all as for array content matchers.
- Contract failures are generally hard failures (crashes), but precondition failures can be converted
  to no-results by putting the `try` keyword in front of the templates call (or maybe any transform?).
  A `try` should probably only be able to catch precondition failures for the immediate call.
- Sometimes it may not be entirely possible to cover all precondition checks in a matcher, so a `!REJECT`
  directive can be used to reject the input when a flaw is discovered

### Transactionality
- A failed precondition check caught by a `try` will roll back any mutations done in that transform

### Composers (WIP)
- It should be possible to use a composer as a composer matcher.
- Inline composers
- It should be possible to create custom composers as Processors. Tentative interface:
    - ::parse that emits the remaining text if successful, nothing otherwise
    - ::undo that undoes the action and emits the previous input text (or should it be backtrack that tries alternative?)
    - ::result that streams out the results

### A "nothing" code path (WIP)
It is already possible to handle a nothing code path by wrapping in a list and checking if it is empty or not.
`[$ -> maybe-nothing] -> templates when <|[](=0)> do ... nothing-path ... otherwise ... end`

I think I want to enable another type of when-clause, `when any maybe-nothing do ... not-nothing ... otherwise ... nothing-path ...`

There will probably be a `when try something do`, or should it have to be a `when any try something do`? YES.
