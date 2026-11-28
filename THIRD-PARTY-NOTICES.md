# Third-party notices

## Kawaii

Kawaii was founded and created by Siss. The root [BSD 2-Clause license](LICENSE) applies to Kawaii code and contributions to the extent their authors own the relevant rights. The previous [MIT notice](LICENSES/Kawaii-MIT-legacy.txt) is retained for code previously supplied under those terms.

## 117 HD and RuneLite

The included 117 HD source has its own [BSD 2-Clause license](hd-integration/LICENSE). Keep its copyright headers and notices. RuneLite and other dependencies retain their respective licenses; Kawaii's license does not replace them.

The Gradle wrapper is distributed under the [Apache License 2.0](https://github.com/gradle/gradle/blob/master/LICENSE).

## Textures and game assets

117 HD's texture directory contains several different licenses and permissions. Its [texture notices](hd-integration/src/main/resources/com/kawaii/hd/scene/textures/000_licenses.txt) remain authoritative for those assets. Some entries say only that permission was granted, and some identify Jagex-derived assets excluded from HD's BSD license. These are not a blanket permission to redistribute every texture independently.

Kawaii's generated texture records are in `art/hd/prompts.json` and `art/hd/prompts/`. Records with `pathBase` use paths relative to the repository root. Distinct earlier source images are retained in `art/hd/provenance/`. Generation records establish provenance, not ownership of Jagex designs or permission to use a modified client.

Cache-derived equipment geometry and other Jagex-derived material are not licensed to others by Kawaii's BSD notice. Jagex retains its rights. See the [Fan Content Policy](https://legal.jagex.com/docs/policies/fan-content-policy) and [client guidelines](https://secure.runescape.com/m=news/third-party-client-guidelines?oldschool=1). Private use or sharing does not establish approval.

## Sharing a checkout

Share reviewed source files rather than a copy of the whole development folder. Exclude build outputs, game caches, account files, logs, local settings and `.git` history from source archives. Keep these notices with any permitted redistribution. Review Git author names and emails before sharing repository history; the source privacy scan does not audit commit history.
