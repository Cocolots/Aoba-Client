# Macro System Enhancement Design (Issue #183)

## Current State Analysis

### Existing Implementation
- **Recording**: `MacroRecorder` captures mouse moves (absolute coords), clicks, scrolls, key events with nanosecond timestamps
- **Playback**: `MacroPlayer` runs in separate thread using `Thread.sleep()` for timing
- **Storage**: Binary format (.macro files) with flags (looping, keybind) and event sequence
- **GUI**: `MacroWindow` for record/play/save/manage

### Key Limitations (per Issue #183)
1. **Absolute mouse coordinates** - `MouseMoveMacroEvent` stores absolute x,y; playback uses `executeOnCursorPos` with absolute positions
2. **Time-based playback** - Uses `Thread.sleep()` for timing, not tick-based
3. **No scripting** - Only record/playback, no programmatic macro creation
4. **No speed/compression** - Cannot compress to run every tick

## Owner's Feedback (Cocolots)
> "The mouse input should also be based on deltas and not absolute positions."
> "The binary files that hold the macros are pretty simple- they are just a list of commands, parameters, and their timestamps relative to the start of the macro. An LLM would be able to generate this binary file for you very quickly."

## Design Proposal

### Phase 1: Delta Mouse Movements (Quick Win)
**Files to modify:**
- `MouseMoveMacroEvent.java` - Store `deltaX`, `deltaY` instead of absolute `x`, `y`
- `MacroRecorder.onMouseMove()` - Record deltas (current position - last position)
- `MacroPlayer.execute()` - Apply deltas relative to current cursor position

**Binary format change:** 
- Add version byte to macro files for backward compatibility
- New events use delta encoding; old events still load as absolute (with migration)

### Phase 2: Tick-Based Playback Mode
**Files to modify:**
- `Macro.java` - Add `playbackMode` enum: `TIME_BASED` (default) | `TICK_BASED` | `MAX_SPEED`
- `MacroPlayer.java` - New execution loop for tick-based mode using `TickListener`
- `MacroEvent` - Add `tickDelay` field (ticks to wait before next event)

**Tick-based execution:**
- Register as `TickListener` 
- On each tick, decrement `ticksUntilNextEvent`
- When 0, execute event and load next event's `tickDelay`

**Max speed mode:**
- Execute all events in single tick (or as fast as possible)
- Useful for "compress to every tick" request

### Phase 3: Scripting Support (Major Feature)

#### Option A: Lua (Recommended)
- **Library**: Luaj or Kahlua (Java Lua implementations)
- **Pros**: Mature, sandboxable, familiar syntax, widely used in Minecraft mods
- **Cons**: Additional dependency, learning curve for users

#### Option B: Custom DSL (JSON-based)
- **Format**: JSON array of actions with parameters
- **Pros**: No dependencies, easy to generate/parse, LLM-friendly
- **Cons**: Less expressive, no loops/conditionals

#### Option C: Groovy/Java Scripting
- **Pros**: Full JVM access, powerful
- **Cons**: Security risk, heavier

**Recommended: Option A (Lua) with Option B (JSON) as fallback**

**Scripting API Design:**
```lua
-- Example Lua macro
macro = {
    name = "AutoFish",
    loop = true,
    events = {
        {type = "key", key = "key.use", action = "press", delay = 20},  -- 20 ticks
        {type = "key", key = "key.use", action = "release", delay = 1},
        {type = "wait", ticks = 40},
        {type = "mouse", button = 1, action = "press", delay = 0},
        {type = "mouse", button = 1, action = "release", delay = 20},
    }
}
```

**Implementation:**
- Add `ScriptEngine` manager (Lua via Luaj)
- Add `ScriptMacroEvent` for executing script chunks
- GUI: Script editor window with syntax highlighting
- API: Expose Minecraft player, world, inventory, modules to scripts (sandboxed)

### Phase 4: LLM-Friendly Export/Import
- Add JSON export/import alongside binary format
- JSON schema documentation for LLM generation
- Example: `macro.exportJson()` / `Macro.fromJson()`

## Implementation Priority

| Priority | Feature | Effort | Impact |
|----------|---------|--------|--------|
| 1 | Delta mouse movements | Low | High (fixes core issue) |
| 2 | Tick-based playback mode | Medium | High (enables AFK macros) |
| 3 | Max speed/compression mode | Low | Medium |
| 4 | JSON import/export | Low | High (LLM generation) |
| 5 | Lua scripting engine | High | Very High (full programmability) |

## File Changes Summary

### New Files
- `src/main/java/net/aoba/managers/macros/ScriptEngine.java` (Lua)
- `src/main/java/net/aoba/managers/macros/ScriptMacroEvent.java`
- `src/main/java/net/aoba/gui/navigation/windows/ScriptEditorWindow.java`
- `src/main/resources/macro-schema.json` (JSON schema)

### Modified Files
- `MouseMoveMacroEvent.java` - Delta support + versioning
- `Macro.java` - PlaybackMode enum, tickDelay field
- `MacroPlayer.java` - TickListener-based execution
- `MacroManager.java` - Script engine integration, JSON import/export
- `MacroWindow.java` - Add scripting UI, playback mode selector
- `MacroRecorder.java` - Record deltas

## Backward Compatibility
- Macro file format version byte (0x01 = current, 0x02 = new)
- Loader detects version and handles both formats
- Old absolute mouse events converted to deltas on load

## Security Considerations
- Lua sandbox: restrict `os`, `io`, `debug`, `package` libraries
- Only expose safe Minecraft APIs (player pos, inventory, modules)
- Script execution timeout (max 50ms per tick)
- No file system/network access from scripts

## Testing Strategy
1. Record macro → verify delta playback matches original
2. Time-based → tick-based → max speed mode parity
3. Lua script: movement, inventory, module toggles
4. JSON round-trip: export → import → play
5. Looping macros in all modes

## Migration Path
1. **v1**: Delta mouse + tick-based + max speed + JSON (no Lua)
2. **v2**: Lua scripting engine + script editor GUI
3. **v3**: Advanced APIs (raycast, pathfind, auto-tool)