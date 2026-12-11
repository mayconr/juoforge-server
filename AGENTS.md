# Consulting client and server implementations

Example client and server projects are located in `docs/references/`.

Use this code exclusively to consult and verify behaviors, packet formats,
rules, and conditions relevant to the task. Do not use it as inspiration for
processes, flows, steps, abstractions, or architecture in juoforge. Juoforge's
organization and processes must follow its own conventions and task requirements.

## Client and server references

When working on features that depend on client behavior or have equivalents in
the example servers, consult the relevant code before completing the analysis
or implementing changes.

This includes, when applicable:

- Reading, interpreting, and processing packets;
- Death, ghosts, and corpses;
- Containers, inventory, and items;
- Tooltips and clilocs;
- Animations, equipment, and movement;
- Gameplay rules, combat, and skills;
- Persistence.

## Using the references

1. Locate the relevant handlers, methods, and functions in the example projects.
2. Verify relevant behaviors, rules, conditions, and effects, including packet
   formats, field conditions, and differences between client versions when applicable.
3. Compare these behaviors with the juoforge implementation.
4. Cite the files, methods, and functions consulted when explaining conclusions.
5. Distinguish behavior proven by code from hypotheses and decisions specific
   to each example project.
6. Do not modify example project code unless explicitly requested.

Consider both client and server references when the task involves interaction
between them. Juoforge's implementation must follow its own architectural and
language conventions. Consulting these implementations does not authorize
copying or deriving processes or flows from them for juoforge.

## Client data and MUL files

Juoforge implements game mechanics only. It must not contain client data or
knowledge about the client's MUL files.

- Do not hardcode values that describe how the client renders or stores content,
  such as gump IDs and their areas, art or gump dimensions, hues, animation frame
  data, or tables copied from client resources.
- Do not add code that reads, interprets, or documents MUL files, their formats,
  offsets, or contents.
- Keep only the network protocol (packet formats and field semantics) and the
  mechanics built on it. When the client decides how something is displayed,
  such as the final position of an item inside a container gump, send a valid
  value and let the client handle the presentation.
- References under `docs/references/` may be consulted to verify how the client
  behaves, but their data must not be copied into juoforge.

## Java imports

- Always add an explicit `import` for each class used and use its simple name in code.
- Do not use fully qualified class names in code or wildcard (`*`) imports.
- This rule does not apply to `import static`.

## Formatting and method responsibilities

- Always deliver generated or modified code correctly indented and formatted,
  following project conventions, including multiline arguments and lambda bodies.
- Prefer short methods with few lines and one clear responsibility. Separate
  distinct responsibilities into methods named after their purpose.
- When a method or lambda grows, extract operations with their own responsibility,
  preserving readability and avoiding artificial fragmentation solely to reduce line counts.

## WorldStorage responsibilities

`WorldStorage` is the single entry point for loading and saving the world. It keeps the
lifecycle (`initialize`, `saveWorld`) and exposes each responsibility through a view:
`accounts()`, `serials()`, `mobiles()`, `items()` and `properties()`.

- New code must use the views, such as `storage.mobiles().get(serial)`. Do not call the
  deprecated flat methods, such as `storage.getMobile(serial)`.
- Whenever you modify code that calls a deprecated `WorldStorage` method, migrate those
  calls in the touched code to the corresponding view method, including its tests.
- `WorldStorageViews` currently delegates to the flat methods. When a responsibility no
  longer has callers of its flat methods, move the implementation into its view, remove
  the deprecated methods and update this section.
- Add new responsibilities as new views instead of new flat methods on `WorldStorage`.
- Keep `infrastructure.storage` organized by responsibility. The root package holds only the
  world storage itself (`WorldStorage`, `CachedWorldStorage`, `WorldStorageViews`, `WorldPersistence`,
  `InitialData`). Each responsibility has its own subpackage with its view, database
  adapter contract, cache, index and mappers: `account`, `serial`, `mobile`, `item` and
  `property`. Place new storage classes in the subpackage of their responsibility.
- `PropertyStore` and `WorldPersistence` are public only because they cross subpackages;
  they are internal to the world storage and must not be used by modules or shards.

## UOObject state changes

`UOObject` and all of its subclasses (`UOMobile`, `UOPlayer`, `UONpc`, `UOItem`, `UOContainer`
and any future ones) must change only through the world modules (`WorldMobile`, `WorldItem`,
`WorldContainer` and the other module APIs). Every change must go through a module so that the
modules can track dirty objects in the future.

- Never change a property of a `UOObject` or of any subclass directly: do not call its setters or
  mutate its fields, collections or attribute maps, such as location, layer, model, hue, amount,
  stats, flags, equipment, `persistentAttributes()` and `runtimeAttributes()`. This applies to
  flows, steps, services, handlers, commands, AI and any other code outside the module that owns
  the object.
- Direct mutation is allowed only inside the module implementation that owns the object, and in
  the creation and storage layers while they build the initial data of an object that has not
  entered the world yet.
- If no module operation covers the change you need, abort the task and report it to the user:
  which change is needed, where, and which module operation is missing. The user decides how to
  proceed. Never work around it, for example with a direct setter, reflection, copying and
  replacing the object, a hand-written packet, or a new public mutator on the object. Do not add a
  new module operation on your own unless the task explicitly asks for it.
- When you find existing code that changes an object directly, report it to the user instead of
  keeping or extending that access.

## Session and network layer must not read the world (IMPORTANT — urgent)

> **IMPORTANT:** this rule is a priority and its current violations must be treated with urgency.
> They block moving game logic off the Netty event loop and already allow inconsistent packets.

The session and network layer (`network.session`, `network.session.handler`, `network.packet`,
`SessionPacketWriter` and anything running on the channel event loop) only delivers data. It must
not query or read game state.

- Game logic decides what to send, reads the world and builds each packet with the values of that
  moment. The session only receives ready packets and writes their bytes to the channel.
- Code running on the event loop must not call `world`, modules or storage, and must not read
  `UOObject` instances or their subclasses, such as positions, equipment, items, stats or skills.
- Outgoing packets must capture their values in the constructor. `writesTo` must only write
  captured values and must never read a live `UOMobile`, `UOItem`, `Location` or collection.
  `MobileMoving` is the reference. Reading only an immutable serial is allowed.
- The declared packet length and the written body must come from the same captured values.
- Lambdas passed to `SessionPacketWriter.enqueue` or `schedule` must not query the world. Do the
  queries before enqueuing and capture the results.

Known violations to fix with urgency:

- `NettySessionManager.Event.forSession` runs every session event handler (`WorldViewHandler`,
  `CombatEventHandler`, `ItemEventHandler`, `PlayerInterfaceHandler`, `ResistanceEventHandler`)
  on the event loop, and those handlers query the world.
- Packets that read live state in `writesTo`: `DrawMobile` (also declares a length that depends on
  item hues read again later), `UpdatePlayer`, `StatusBarInfo`, `ObjectInfo`, `AddItemToContainer`,
  `AddMultipleItemsToContainer`, `DragItem`, `EquipItem`, `MoveReject`, `OpenPaperdoll`,
  `SendSkill` and `GraphicalEffectPacket`.
- `enqueue`/`schedule` lambdas that query the world, such as `getEquippedItems`,
  `getItemBySerialId`, `getMobilesInRange`, corpse contents and item locations.

When you touch any of this code, fix the violation in the touched code or report it to the user.
Never add new code that reads the world from the session or the event loop.

## UOMobile responsibilities

`UOMobile` stores mobile data and provides local data access and manipulation only.
It must not reference, accept, or call systems, modules, services, storage, sessions,
or an event bus, and must not publish events. Keep orchestration and side effects in
`WorldMobile` and its module implementation. For example, resistance updates and
`MobileResistancesChanged` publication belong to `WorldMobile`, not `UOMobile`.

## Item properties

- All changes to persistent or runtime properties of an existing item must go through
  the item module's property API, exposed by `ItemModule` / `WorldItem`.
- Use `setProperty` to set, replace or remove a property (`null` removes it), and
  `computeProperty` for atomic read-modify-write operations. Use `getProperty` to
  coordinate reads with these writes.
- These operations synchronize on the item. Do not mutate
  `item.persistentAttributes()` or `item.runtimeAttributes()` directly from flows,
  services, handlers or shards, including decay helpers and lazy property initialization.
- Keep direct property-map mutations inside the item module's property implementation.
  Constructing or hydrating initial item data belongs to the creation and storage layers.

## Item creation

`WorldItem.createItem` is deprecated. Item creation must go through `WorldItem.tryCreateItem`,
which returns an `ItemCreationResult`: `Created` with the item, or `Rejected` with the
`ItemCreationFailure` game rule that prevented it and its player-facing `displayMessage()`.
Failures that are not game-rule rejections are still raised as `ModuleOperationException`.

- New code must call `tryCreateItem` and handle `Rejected` explicitly, for example by
  stopping the flow with the rejection's display message. Do not call `createItem`.
- Whenever you modify code that calls `createItem`, migrate those calls in the touched code
  to `tryCreateItem`, including its tests. Use `orThrow()` only where a rejection is
  a programming error, such as corpses, mounts or starter items.
- Add new game-rule rejections to `ItemCreationFailure`, and make the step that detects them
  return the enum's `code()` and `displayMessage()`.
- When `createItem` no longer has callers, remove it from `WorldItem` and `ItemModuleImpl`
  and update this section.

## Documentation language

- Write and maintain this project's documentation in English, including `AGENTS.md`,
  `README.md`, and Markdown files under `docs/`.
- Preserve external reference projects under `docs/references/` unless explicitly
  instructed to modify them.
