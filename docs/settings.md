# Settings

All settings are on one page: _Window > Preferences > Java > Editor > Quality of Life_.
On macOS, the menu is _Eclipse > Settings..._
The settings apply to every workspace project. There are no project-specific settings.

| Group | Setting | Default |
| ----- | ------- | ------- |
| Closing brace hints | Show the block's origin after a long block's `}` | on |
| Closing brace hints | Minimum block length in lines | 20 |
| Closing brace hints | One switch per block kind | all on |
| Tests | Show 'Run \| Debug' above JUnit tests | on |
| Tests | Show the last result on that line | on |
| Type hints | Show types in call chains over several lines | on |
| Type hints | Minimum chain length in lines | 3 |
| Type hints | Show inferred types after `var` | on |
| Type hints | Hide when the type is visible on the line | on |
| | Maximum label length | 40 |

A change applies to open editors at once.

A switched-off feature shows nothing and computes nothing.

Every hint and every Run line also needs JDT's _Enable code minings_.
It is under _Java > Editor > Code Minings_, and the preference page links to it.

Go to test has no settings. Its key can be changed under _General > Keys_.
