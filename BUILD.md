# Build instructions

## Requirements
- JDK 25+ (tested with OpenJDK 26)
- Minecraft 26.2 merged jar (from Fabric Loom cache)
- Dependencies: DFU 10.0.21, jspecify 1.0.0, fabric-api 0.156.0+26.2, fabric-loader 0.19.3, lwjgl 3.4.1

## Compile
```bash
javac --release 25 -cp <classpath> -d build src/NeverloseMainScreen.java src/GuiTheme.java src/WMeteorWindow.java src/MeteorGuiTheme.java
```

## Update jar
```bash
cd build
jar uf meteor-client-26.2-v3.jar meteordevelopment/meteorclient/gui/screens/NeverloseMainScreen.class meteordevelopment/meteorclient/gui/GuiTheme.class meteordevelopment/meteorclient/gui/themes/meteor/widgets/WMeteorWindow.class meteordevelopment/meteorclient/gui/themes/meteor/MeteorGuiTheme.class
```
