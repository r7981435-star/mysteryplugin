# MysteryPlugin

An original all-in-one survival multiplayer plugin for Paper. It is designed from general SMP gameplay conventions, not from screenshots, copied source, or external plugin references.

## Included features

- **Economy:** persistent balances, `/bal`, `/pay`, currency formatting.
- **Homes:** `/sethome [name]`, `/home [name]`, `/delhome [name]`, `/homes`; default limit 3 with permission tiers for 9, 27, and 90.
- **Travel:** `/spawn`, operator-only `/setspawn`, `/rtp [world]` with safe-location checks and world-border bounds.
- **Teleport requests:** `/tpa <player>`, `/tpaccept`, `/tpdeny`; requests expire after 60 seconds.
- **Shop:** `/shop` configurable item GUI.
- **Selling:** `/sell` sells configured plain item stacks from storage slots.
- **Auction house:** `/ah` browses persistent listings; `/ah sell <price>` lists the item in your main hand.
- **Main menu:** `/donut` or `/menu` opens the SMP hub GUI.

## Configuration and storage

- `config.yml`: prices, sell values, RTP, home limits, currency display.
- `balances.yml`: player balances.
- `auctions.yml`: auction listings.
- Homes and spawn are saved in the plugin config.

## Permissions

| Permission | Default | Purpose |
|---|---|---|
| `mystery.admin` | op | Set server spawn |
| `mystery.homes.9` | false | 9 homes |
| `mystery.homes.27` | false | 27 homes |
| `mystery.homes.90` | false | 90 homes |

## Compatibility

- Target: Paper 26.4.1
- Java: 25
- Other server versions are unverified.
- No Vault, PlaceholderAPI, or LuckPerms dependency is required.

## Build

```bash
mvn --batch-mode clean package
```

The JAR is generated in `target/`.

## Releases

A push to `main` triggers GitHub Actions. It increments the patch version based on the latest release tag, builds with Java 25, and attaches the JAR to a GitHub Release.

All plugin code and documentation are created with ChatGPT.
