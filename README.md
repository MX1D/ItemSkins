# ItemSkins

A Paper plugin with a menu that changes how an item looks. The item itself, its name and its enchantments stay the same.

![The skins menu](docs/menu.png)

## Features

- Three looks for the diamond sword and the diamond pickaxe: Fiery, Icy and Void. Fiery and Void are animated.
- Pick one in a menu, or use a command for the item in your hand.
- Remove a skin again at any time.
- One permission per skin, for example for ranks. The menu marks the ones a player can't use.
- Add your own items and skins in the config with your own resource pack.

![All six skins](docs/skins.png)

## Requirements

- Paper 26.3 (built against build 278)
- Java 25
- The resource pack on every client

## Install

1. Put `ItemSkins-1.0.0.jar` in the `plugins` folder and restart the server.
2. Upload `ItemSkins-pack-1.0.0.zip` somewhere players can download it and set its link as `resource-pack` in `server.properties`. For yourself, putting it in your `resourcepacks` folder is enough.

## Commands and permissions

| Command | |
| --- | --- |
| `/itemskin` | Opens the menu, also `/itemskins` |
| `/ignite` | Puts Fiery on the item in your hand |
| `/freeze` | Puts Icy on the item in your hand |

| Permission | Default |
| --- | --- |
| `itemskins.use` | everyone |
| `itemskins.skin.fiery`, `.icy`, `.void` | operators |
| `itemskins.skin.*` | operators |

## Config

Each skin in `plugins/ItemSkins/config.yml` has a `model`, a `permission`, a `display_name`, a `lore` and if you want a `command`. The menu and all messages are in there too. A skin without a valid model is skipped and the console says why. Changes need a restart.

## Good to know

- Without the resource pack a skin doesn't show.
- A skin replaces a custom model another plugin put on the item.

## Building

Needs Java 25.

```
./gradlew build   # jar and resource pack in build/libs, runs the tests
```

## License

MIT
