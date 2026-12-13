# Contributing

Bug reports, ideas and pull requests are welcome. For larger changes, please open an issue first.

1. Fork the repository and create a branch.
2. Make your change. Keep SaveNow free of permissions, internet access and tracking.
3. New or changed texts need both languages: `res/values` (English) and `res/values-de` (German).
4. Run the checks that CI runs too:

   ```bash
   ./gradlew testDebugUnitTest lintDebug
   ```

5. Open a pull request and describe what changed and how you tested it.

Contributions are licensed under the [GPL-3.0](LICENSE), like the rest of the project.
