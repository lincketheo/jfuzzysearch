# Release

1. `./gradlew format build` passes.
2. Set the version in the `README.md` dependency line to `X.Y.Z`.
3. Commit and push to `main`. Wait for CI to pass.
4. Create the release: `gh release create vX.Y.Z --generate-notes`
5. Check that the `Publish` workflow passes and that `X.Y.Z` shows under Packages on GitHub.
