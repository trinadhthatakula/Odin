# Odin NIO file system

**Status:** Planned. The NIO file system is intended to release as a separate artifact in the near future — `odin-nio`. The version and public API are open.

The proposed Maven coordinate is `com.trinadhthatakula:odin-nio`. Apps using only `com.trinadhthatakula:odin` should continue to resolve just the core library and its existing dependencies.

## Proposed first use case

An Android app lists a directory and streams a selected file with the access the user has granted. Start with listing, reading metadata and opening a file for reading. Check these operations against a real consumer before committing to an API. Decide separately whether the first release needs writes, seeking or operations on symbolic links.

## Implementation plan

- [ ] **Agree on the API.** Record a short Kotlin consumer example for ordinary access and one for root access. Compare libsu’s file API with Android’s available APIs, including what works on Odin’s minimum SDK of 24. Define how callers distinguish denied access, missing files and a disconnected service. [Upstream NIO module](https://github.com/topjohnwu/libsu/tree/master/nio)
- [ ] **Prototype one read end to end.** Add an optional Gradle module and exercise it from a sample consumer. For privileged reads, evaluate using Odin’s existing RootService to open a file and return a file descriptor. Define who closes it, how caller authorization works and what happens if the client cancels or the service dies. [RootService integration guide](../../.agents/skills/odin/references/rootservice.md)
- [ ] **Validate on Android.** Use a disposable directory to check empty listings, filenames containing spaces, denied access and a multi-megabyte binary read. Compare the bytes read with the fixture and check descriptor cleanup on success and interruption. Exercise ordinary access and app-authorized root, and record the devices and API levels tested.
- [ ] **Publish the optional artifact.** Publish a candidate to Maven Local and resolve it from a consumer. Check that a core-only app still builds without `odin-nio`. Extend CI, API checks and the Central publishing workflow to cover the new artifact, including its attestation. Add installation and usage examples before the first release. [Publishing guide](../PUBLISHING.md)

Link the design decision, implementation PR and validation results here as each step lands. Add the Maven Central version when the artifact ships.
