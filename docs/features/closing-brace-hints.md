# Closing brace hints

The closing `}` of long blocks get a grey label that names the block.

![Closing brace hints after a for loop, a method and a class](../images/brace-hints.png)

## What gets a hint

| Block                          | Label                                                     |
| ------------------------------ | --------------------------------------------------------- |
| class, interface, enum, record | `class Foo`                                               |
| method, constructor            | `parse(String, int)`                                      |
| lambda                         | `-> in forEach(...)`, with the call that takes the lambda |
| anonymous class                | `new Runnable()`                                          |
| `if`                           | `if (x == null)`                                          |
| `if` chain ending in `else`    | `if (x == null) ... else`                                 |
| `for`, `while`, `do`           | `for (Item item : items)`                                 |
| `switch`, arrow `case` block   | `switch (kind)`, `case FOO`                               |
| `try` chain                    | `try ... catch (IOException e)`, `try ... finally`        |
| `synchronized`                 | `synchronized (lock)`                                     |
| initializer                    | `static {}`                                               |

- A method label shows the simple parameter types, never the return type.
  Generic types are shown without type arguments: `parse(List, int[], String...)`.
- An `if` chain or a `try` chain gets one hint, at its last `}`.
  The hint names the head of the chain.
- An `if` chain without a final `else` adds its last condition: `if (x == null) ... if (y > 0)`.
- When several blocks end on one line, the line's last `}` gets the hint.

## When a hint appears

- The block spans at least 20 lines, from the opening line to the closing line.
  Blank lines and comments count.
- Only `)`, `;`, `,`, whitespace or a comment follows the `}`.
  A `}` followed by code, such as `} else {` or `}).map(x -> {`, gets no hint.
  The hint for an `if` chain or a `try` chain therefore sits at its very end.

## Using a hint

- A click on a hint moves the caret to the start of the block.
- A label longer than 40 characters is cut and ends in `...`.
  Hovering over a cut label shows it in full.

## Settings

Under _Java > Editor > Quality of Life_, group _Closing brace hints_:

- The feature can be switched off as a whole.
- _Minimum block length in lines_ sets the threshold. The default is 20.
- Each block kind can be switched off on its own.
- _Maximum label length_, below the groups, sets where a label is cut. The default is 40.
