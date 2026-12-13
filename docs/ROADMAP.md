# TempDSU roadmap

## 0.1-dev — GSI inspection
- [x] Android application skeleton
- [x] Storage Access Framework image picker
- [x] File name and size display
- [x] SHA-256 calculation

## 0.2-dev — GSI details and device diagnostics
- [x] Detect common image/container signatures (Android sparse, possible ext filesystem, XZ, GZIP, ZIP)
- [x] Show file name, size, detected format, and SHA-256
- [x] Report manufacturer/model, Android release, SDK level, supported ABIs, and kernel release
- [x] Check whether Android advertises the Dynamic System feature
- [ ] Add automated tests for image signature detection
- [ ] Inspect Android system image metadata (build fingerprint, Android release, ABI) where safely and reliably available
- [ ] Add explicit supported-format detection and archive validation

## 0.3 — Supported DSU integration research
- [ ] Document Android's official Dynamic System Updates APIs and restrictions
- [ ] Detect whether the device exposes supported DSU functionality
- [ ] Add integration only where the platform permits it

## Non-goals
- Bypassing bootloader lock or Verified Boot
- Modifying boot, vbmeta, system, or vendor partitions
- Exploiting kernel vulnerabilities to alter pre-boot execution

## Important
The current format detector is a preliminary signature check, not a full filesystem or GSI validator. A positive result does not establish that an image is compatible or bootable.
