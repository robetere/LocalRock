# File placement and storage boundaries
- composeApp/src/commonMain: shared Compose UI and protocol/device logic; androidMain and iosMain: platform-specific transports, credential storage and media; commonTest: synthetic regressions; tests/fixtures and tests/contracts: reviewed anonymized/synthetic fixtures only.
- docs/: camera and furniture display specifications and reviewed screenshots; docs/engineering/: scoped requirement and evidence registers; tools/: offline structural tooling.
- Runtime platform credential/session storage is distinct from Git; see camera-biometric-credentials.md and PRIVACY.md. No fixed portable cross-platform private path assumed. Exact platform storage/retention audit pending. Never export credentials, household maps, video, or personally identifying captures into public repository.
- Furniture-display contract is distinct from Saros reusable SFMS and NAS data; do not imply import compatibility or shared persistence without reviewed interface and tests. Raw map and displayed geometry remain distinct.
- Publish original reviewed docs and synthetic fixtures; candidate screenshots must state source and platform, and physical acceptance separately.
