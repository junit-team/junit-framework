# Versioning

JUnit artifacts use `MAJOR.MINOR.PATCH` version numbers. The version number alone does not describe the compatibility guarantee of every public API: JUnit uses the API status declared with API Guardian's `@API` annotation to communicate that guarantee.

The available statuses have these implications:

| Status | Compatibility expectation |
| --- | --- |
| `INTERNAL` | For JUnit's internal use only. It may be removed without notice. |
| `EXPERIMENTAL` | Subject to change while feedback is collected. It may be promoted, changed, or removed without notice, including in a patch release. |
| `DEPRECATED` | Should no longer be used and may disappear in the next minor release. |
| `MAINTAINED` | Will not be changed incompatibly for at least the next minor release in the current major version. It is marked `DEPRECATED` before a planned removal. |
| `STABLE` | Will not be changed incompatibly during the current major version. |

An `@API` annotation on a type applies to its public members unless a member declares a different status. A member can declare a status with a lower stability guarantee than its enclosing type.

This status-based policy means JUnit's compatibility guarantees are not determined by semantic-versioning numbers alone. In particular, experimental APIs may change incompatibly even in a patch release. Check the status of an API you use and consult the [API Evolution guide](https://docs.junit.org/current/api-evolution.html) for the detailed lifecycle and current API lists.
