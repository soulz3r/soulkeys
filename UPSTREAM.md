# Upstream source

## Hacker's Keyboard

- Repository: https://github.com/klausw/hackerskeyboard
- Revision: `9202d9d8b1d379f1a20edf08ed7e7149038c8e43`
- Branch at pin time: `master`
- Upstream license: Apache License 2.0
- Upstream copyright: Klaus Weidner and upstream contributors

The upstream revision is pinned intentionally. Builds must not silently follow the moving upstream branch.

The upstream source is fetched into `third_party/hackerskeyboard` by `scripts/fetch-upstream.sh`. Do not commit that checkout and do not modify it in place. Apply project changes through reviewed patches under `patches/hackerskeyboard`.

Keep the upstream `LICENSE`, copyright headers, and any applicable notices in packaged distributions. The SoulKeys Proprietary License applies only to original SoulKeys-owned material. It does not replace, relicense, or restrict the Apache-2.0 upstream source; the upstream licence and notices remain in force.

## Layout baseline

The default layout baseline is the upstream `app/src/main/res/xml/kbd_compact.xml` and its related compact function-key layout. The SoulKeys build transformation promotes the former extension row into the permanent six-row compact arrangement; the upstream checkout itself remains unchanged.
