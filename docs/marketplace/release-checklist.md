# Free Marketplace Release Checklist

## Project

- [ ] Confirm plugin name: `Chicken You Too Beautiful`.
- [ ] Confirm plugin ID: `com.jntm.chickenyoutoobeautiful`.
- [ ] Confirm version: `0.1.0`.
- [ ] Confirm compatibility target: IntelliJ IDEA 2024.3+ (`sinceBuild = 243`).
- [ ] Confirm all bundled images are licensed for public distribution.
- [ ] Confirm no paid-plugin `product-descriptor` is present.
- [ ] Confirm no paid license checks are required.

## Build

- [ ] Install Gradle locally or add a Gradle Wrapper.
- [ ] Run `gradle clean buildPlugin`.
- [ ] Find the upload ZIP under `build/distributions/`.
- [ ] Install the ZIP locally with `Settings | Plugins | Install Plugin from Disk`.
- [ ] Test build success popup.
- [ ] Test build failure popup.
- [ ] Test run success popup.
- [ ] Test right-side basketball tool window.
- [ ] Test dark theme background.
- [ ] Test light theme background.

## Verification

- [ ] Run Plugin Verifier for IntelliJ IDEA 2024.3.
- [ ] Test on at least one newer IntelliJ IDEA version if possible.
- [ ] Check IDE log for plugin exceptions.
- [ ] Confirm no UI freezes during build/run events.

## Marketplace Upload

- [ ] Create or select a JetBrains Marketplace vendor profile.
- [ ] Upload `build/distributions/*.zip`.
- [ ] Copy the short description from `docs/marketplace/listing.md`.
- [ ] Copy the full description from `docs/marketplace/listing.md`.
- [ ] Copy the change notes from `docs/marketplace/listing.md`.
- [ ] Upload screenshots.
- [ ] Add support contact or issue tracker.
- [ ] Add privacy policy text from `docs/marketplace/privacy-policy.md`.
- [ ] Submit for review.
