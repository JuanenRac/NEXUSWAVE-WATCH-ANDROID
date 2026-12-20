        // NEXUSWAVE-WATCH-ANDROID - modules and repositories. Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
        pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
        dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }
        rootProject.name = "nexuswave-watch"
        // The Wear OS app needs the Android SDK, so it is part of the build only when asked for (-PnexuswaveWear).
if (providers.gradleProperty("nexuswaveWear").isPresent) include(":wear")
