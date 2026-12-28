# NeoKit Launcher Code Improvements

## Summary

The texture atlas logs you mentioned (`Created: 2048x2048x4 minecraft:textures/atlas/blocks.png-atlas`) are **NORMAL Minecraft output**. They indicate the game is loading resources correctly. The real issues are in the launcher code itself.

## Critical Issues Fixed

### 1. GameLauncher.java - Complete Rewrite

**Problems:**
- Missing authentication parameters (--userType, --versionType)
- Broken library path parsing
- Poor process output handling
- Missing JVM arguments for Java 25+

**Solution:** Complete rewrite with:
- Proper authentication arguments
- Fixed library management
- Process output logging to files
- Modern JVM arguments

### 2. DownloadUtils.java - Added Retry Logic

**Improvements:**
- Automatic retry on failed downloads (3 attempts)
- Configurable timeout
- Better error handling
- URL existence checking

### 3. JavaDetector.java - Improved Detection

**Improvements:**
- Better Windows registry parsing
- Java version validation (minimum Java 25)
- Caching of detected paths
- Multiple Java installation detection

### 4. ConfigManager.java - Typed Configuration

**Improvements:**
- Uses AppConfig class instead of raw Map
- Type-safe configuration access
- Better validation
- Added RAM settings

### 5. FileUtils.java - Cross-Platform Support

**Improvements:**
- Better path handling
- Default Minecraft directory detection per OS
- File operations with proper error handling

### 6. VersionManager.java - Caching

**Improvements:**
- Version manifest caching (5 minutes)
- Library data caching
- Better version sorting (newest first)
- Search functionality

## Files Modified

1. `src/main/java/de/neokit/launcher/launcher_core/GameLauncher.java` - COMPLETE REWRITE
2. `src/main/java/de/neokit/launcher/launcher_core/JavaDetector.java` - IMPROVED
3. `src/main/java/de/neokit/launcher/utils/DownloadUtils.java` - IMPROVED
4. `src/main/java/de/neokit/launcher/utils/FileUtils.java` - IMPROVED
5. `src/main/java/de/neokit/launcher/utils/Logger.java` - IMPROVED
6. `src/main/java/de/neokit/launcher/config/ConfigManager.java` - IMPROVED
7. `src/main/java/de/neokit/launcher/config/AppConfig.java` - NEW FILE
8. `src/main/java/de/neokit/launcher/version_manager/VersionManager.java` - IMPROVED
9. `src/main/resources/log4j2.xml` - NEW FILE

## Key Code Changes

### Authentication Arguments (CRITICAL FIX)

**Before:**
```java
args.add("--username"); args.add(username);
args.add("--uuid"); args.add(uuid);
args.add("--accessToken"); args.add(token);
```

**After:**
```java
args.add("--username"); args.add(user != null ? user : "Player");
args.add("--uuid"); args.add(uuid != null ? uuid : AuthManager.generateOfflineUUID("Player"));
args.add("--accessToken"); args.add(token != null ? token : "0");
args.add("--userType"); args.add(mode.equals("online") ? "mojang" : "legacy");
args.add("--versionType"); args.add("release");
```

### JVM Arguments for Modern Minecraft

```java
private static final String[] JVM_ARGUMENTS = {
    "-Xmx2G", "-Xms1G", "-Djava.library.path=native",
    "--enable-native-access=ALL-UNNAMED",
    "--add-opens", "java.base/java.lang=ALL-UNNAMED",
    "--add-opens", "java.base/java.lang.invoke=ALL-UNNAMED",
    "--add-opens", "java.base/java.util=ALL-UNNAMED",
    "--add-opens", "java.base/java.nio=ALL-UNNAMED",
    "--add-opens", "java.base/sun.nio.ch=ALL-UNNAMED",
    "--add-opens", "java.base/sun.misc=ALL-UNNAMED",
    "--add-opens", "java.base/java.io=ALL-UNNAMED",
    "--add-opens", "java.base/java.net=ALL-UNNAMED",
    "--add-exports", "java.base/sun.security.util=ALL-UNNAMED"
};
```

### Library Path Parsing (CRITICAL FIX)

**Before (BROKEN):**
```java
String libraryPath = getLibraryPath(library);
Path libPath = librariesDir.resolve(libraryPath);
```

**After (FIXED):**
```java
LibraryInfo info = parseLibraryInfo(lib);
if (info != null) {
    Path libPath = librariesDir.resolve(info.path);
    if (Files.exists(libPath)) {
        classpathEntries.add(libPath);
    }
}

private static LibraryInfo parseLibraryInfo(JsonObject lib) {
    LibraryInfo info = new LibraryInfo();
    info.name = lib.get("name").getAsString();
    String[] parts = info.name.split(":");
    if (parts.length < 3) return null;
    String group = parts[0].replace('.', '/');
    String artifact = parts[1];
    String version = parts[2];
    String classifier = parts.length > 3 ? parts[3] : "";
    info.path = group + "/" + artifact + "/" + version + "/" + 
               artifact + "-" + version + (classifier.isEmpty() ? "" : "-" + classifier) + ".jar";
    info.url = lib.has("url") ? lib.get("url").getAsString() : 
              "https://libraries.minecraft.net/" + info.path;
    return info;
}
```

## Testing

To test the improvements:

1. Clean build: `mvn clean compile`
2. Run the launcher
3. Check the new log files in:
   - `logs/neokit-launcher.log` - General launcher logs
   - `logs/minecraft-output.log` - Minecraft console output
   - `.minecraft/logs/neokit-launcher-*.log` - Per-launch Minecraft logs

## Next Steps

1. Apply the provided code files
2. Test with a specific Minecraft version
3. Verify Java detection works
4. Check that libraries are downloaded correctly
5. Confirm Minecraft launches without errors

## Notes

- The texture atlas logs are NORMAL and indicate Minecraft is working
- If you see `Created: 2048x2048x4 minecraft:textures/atlas/blocks.png-atlas`, the game is loading resources correctly
- Actual errors will appear as `[ERROR]` or exception messages

