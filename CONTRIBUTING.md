## Translations

Chinese is maintained by the developer. If you find inappropriate wording or missing translations, please open an issue or submit a pull request with details.

## Reporting bugs

Before reporting a bug, please first read the [document](https://bakasu.org)

If the issue still exists, please ensure you have tried the **latest CI build**, as the bug may have already been resolved.

When you [Open an issue](https://github.com/Baka-SU/BakaSU/issues), you **must**:

- Select right issue template
- Ensure it doesn't duplicate with current issues.
- Describe the bug clearly, including the exact steps to reproduce it.

*(Note: Issues lacking necessary logs or clear reproduction steps may be closed.)*

## Suggesting features

[Open an issue](https://github.com/Baka-SU/BakaSU/issues) describing the feature you want and your reason for it.

## Code

Fork this repository, make your changes, and open a pull request.

Please note:

- Describe clearly what your changes do and the problem they solve.
- In the pull request description, specify the device(s) and Android version(s) on which the changes were tested.
- Follow the existing coding style and project conventions.
- Make sure the project builds successfully before submitting the pull request.
- If your code related manager, format your code using Android Studio and optimize imports before committing.
- Signed off your changes
- make sure your commit's title is look like `part: change`

## Requirements for revert patches:

- Add a reason for the revert
- Do not delete or modify the revert information that is generated when using
`git revert`
- If modifications have been made after creating the revert, include a list of
these in the commit message
- Example:
```
        Revert "fix: fix a bug in MainActivity.kt"

        This reverts commit a57a7913f53e34c8a8d905444b126b3316146e69.

        Reason for revert: Some Oppo Watch devices crash on startup

        Additional modifications: Resolved merge conflicts

        Signed-off-by: Joe Smith <joe.smith@foo.org>
```
