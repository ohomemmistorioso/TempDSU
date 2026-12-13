# TempDSU roadmap

## 0.1-dev — GSI inspection
- [x] Android application skeleton
- [x] Storage Access Framework image picker
- [x] File name and size display
- [x] SHA-256 calculation
- [ ] Add automated tests for image inspection
- [ ] Add explicit supported-format detection (raw/sparse/archive)

## 0.2 — Device diagnostics
- [ ] Read public Android build properties
- [ ] Report ABI, SDK level, kernel release, and DSU feature availability
- [ ] Explain that diagnostics are informational, not a compatibility guarantee

## 0.3 — Supported DSU integration research
- [ ] Document Android's official Dynamic System Updates APIs and restrictions
- [ ] Detect whether the device exposes supported DSU functionality
- [ ] Add integration only where the platform permits it

## Non-goals
- Bypassing bootloader lock or Verified Boot
- Modifying boot, vbmeta, system, or vendor partitions
- Exploiting kernel vulnerabilities to alter pre-boot execution
