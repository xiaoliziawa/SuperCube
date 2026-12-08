
# SuperCube

Shader-driven projectors for Minecraft 26.3 / NeoForge 26.3.0.90, using Java 25.

## Main Menu Background

The default title background is **Turbulent Expanse (无边紊流)** from Wrath of the Gods. It ports `AvatarPhase2BackgroundShader.fx` with the original Standard palette, curved wind, moving brightness mask, high-frequency noise, hue transitions, vignette and darkening accents. The supplied PerlinNoise, WavyBlotchNoiseDetailed and WatercolorNoiseA textures are included unchanged and sampled with linear wrapping; PerlinNoise also supplies the anti-banding noise. The source's menu parameters and `0.6` animation-speed factor are preserved. A real-time clock drives the effect without requiring a loaded world.

The title screen now offers five backgrounds:

| Theme key | Display name | Background |
| --- | --- | --- |
| `AVATAR_WIND` | Turbulent Expanse / 无边紊流 | The original phase-two wind shader and Standard palette |
| `ASCENT` | Ascent / 飞升 | The stairway sky palette, moving cloud layers, floating islands and bottom mist |
| `PARADISE` | Paradise's Shining Backdrop / 乐园盛景 | The generated Kaliset star field, sky overlay, spiral galaxies and rising smoke |
| `AVATAR_RIFT` | The Insouciant, Carmine Yonder / 无意识的殷红远方 | The original phase-one crimson noise and darkening shader |
| `STAR_NEST` | Star Nest | Pablo Roman Andrioli's MIT-licensed shader, retaining its colors and default 17/20 sampling |

Click **Theme / 主题** beside **Singleplayer / 单人游戏** to cycle through these backgrounds in the listed order. The tooltip names the current theme. The button changes the background immediately, enables the custom background if it was disabled, and saves the client config at each click. Later title-screen initialization and subsequent launches read the saved `theme`; they do not reset it to the first entry. The button also supports the demo menu and avoids the development test-world button.

Ascent preserves the supplied sky colors and mist formula. Its cloud and floating-island silhouettes are procedural substitutes: the source depends on Terraria's vanilla `Cloud[0..21]` and `Background[180..183]` sprites, which are not included in the supplied mod checkout. This theme is therefore a scene adaptation, not a pixel-identical sprite port.

Paradise includes the original TurbulentNoise, NamelessDeitySky, MoltenNoise and Fog images. Its 3072x3072 Kaliset texture is generated from the source's 14-iteration, `0.584` Julia formula. Floating-point samples are packed losslessly into RGBA bytes and decoded before bilinear interpolation. The original galaxy spiral shader and smoke motion/decay are retained; the sprite layouts use cached, deterministic menu seeds rather than regenerating random data each frame. Rift uses the original WavyBlotchNoise and WatercolorNoiseA images. See [shader credits](SHADER_CREDITS.md) for the source files and adaptation details.

Paradise's star field uses 11 layers, matching Wrath of the Gods' default `VisualOverlayIntensity=0.5`, rather than the 19-layer maximum. The original `1.18` menu intensity is unchanged. The sky overlay includes its source-alpha blend weight and byte-clamped tint; smoke colors follow the source's per-frame 8-bit truncation instead of a much slower floating-point exponential fade. These preserve the source's brightness rules without applying a global dimming filter to the other themes or menu controls.

The selected theme replaces the vanilla panorama on the title screen and on out-of-world menus, including Options and its submenus, Singleplayer, Create New World and Multiplayer. The animation continues across pages. The panorama blur and the default menu, list and tab-header backdrops are skipped when drawing the theme; controls, list entries, selection highlights, separators and tooltips remain native. Opening Options from an active world keeps its vanilla background. Screens with their own scene instead of a panorama, such as portal transitions and the end poem, also keep it.

The themes use registered RenderPearl GUI pipelines and shared fullscreen geometry. Paradise adds two batched additive sprite layers with cached layouts. Normalized coordinates and the current framebuffer aspect ratio support window resizing and GUI scaling.

The main-menu soundtrack for all five themes remains the supplied `ascent.ogg` from WrathOfTheGodsPublic. It streams from the mod resources and loops continuously without the original menu music's delay. It continues through the out-of-game menu pages and stops when entering a world or switching to a different music context, such as the credits. The original Music and Master volume controls apply. Muting music stops the track; restoring volume starts it again. The music switch is independent of the background shader switch.

Settings are in `config/supercube-star-nest-client.toml`:

| Setting | Default | Meaning |
| --- | --- | --- |
| `enabled` | `true` | Use the selected theme on the title screen and its menus; `false` restores the vanilla backgrounds and blur |
| `musicEnabled` | `true` | Loop Ascent in the main menus; `false` restores the original menu soundtrack |
| `theme` | `"AVATAR_WIND"` on first use | One of the five keys listed above; the theme button saves the selected value immediately |
| `animationSpeed` | `1.0` | Multiplier for the selected background's original speed; `0` freezes it |
| `iterations` | `17` | Star Nest only: fractal iterations per volume sample, from 8 to 24 |
| `volumeSteps` | `20` | Star Nest only: volume samples per pixel, from 8 to 32; the sampled range stays constant |

## In Game

Find **Hypercube Projector** in the Functional Blocks creative tab, or use:

```mcfunction
/give @s supercube:hypercube
```

Place it to project a floating, rotating four-dimensional hypercube. Its 16 vertices and 32 edges rotate through the XW, YW, ZW and XZ planes before perspective projection into the world. The four edge directions have different colors, white cores, soft halos and traveling light pulses. The pedestal uses vanilla bitmap textures; no shader pack is required.

An animated, translucent beam connects the pedestal emitter to the projection. It widens towards the hologram, fades at its edges and tip, and follows the projection's size and position. Opaque world geometry occludes both the beam and the tesseract.

Find **Black Hole Projector** in the same creative tab, or use:

```mcfunction
/give @s supercube:black_hole
```

The black hole projects a three-dimensional accretion disk with gravitational lensing and the supplied galaxy background. Walk around, above or inside it to change the viewpoint. The scene is adapted from https://www.shadertoy.com/view/ltBGWh, retaining its five-octave noise, emission colors, star field, gravity and default 4 samples / 64 steps. The player's camera replaces the fixed Shadertoy camera; world time drives the animation and pauses with a singleplayer world. A sphere contains the background and lensing inside the projection, with depth testing against opaque world geometry and support for classic and improved transparency.

The two supplied PNG files are included unchanged as `textures/effect/black_hole_noise.png` and `textures/effect/black_hole_stars.png`. They are small previews (239x122 and 239x124); reproducing the original's full detail requires the original channel textures. See [shader credits](SHADER_CREDITS.md).

Find **Glass Cube Projector** in the same creative tab, or use:

```mcfunction
/give @s supercube:glass_cube
```

The glass cube projects a rotating, refracting glass block whose layered inner surfaces fade into each other. It is adapted from "Self" by Danil (https://www.shadertoy.com/view/NslGRN) and shows only the cube: the source's sky, floor plane and floor shadow are removed, so the projection draws nothing outside the cube silhouette and the glass reflects a plain gradient. The source scene is z-up; rays are rotated into that space and spun around the vertical axis, and the box intersection supplies the written depth. The scene also runs in the OIT alpha-only passes, which share the box intersection through `glass_cube_bounds.glsl`. See [shader credits](SHADER_CREDITS.md).

Walking inside the cube keeps the same layered, colored surfaces and glass shading seen from outside. Interior rays start at the player's position in the shared scene, with no separate lattice room or glowing core; the depth written is the far wall, so the world behind stays hidden while you are enclosed.

Centered, rotated-grid pixel samples replace the screen-seeded random offsets. Ray steps are deterministic, and each segment is clipped to the thin disk before integrating its density with up to eight midpoint samples. This reduces grain and missed disk intersections without applying a screen-space blur or changing the supplied textures. Inside the projection, the renderer caps pixel samples at two and density samples at four to bound the cost when the effect fills the screen. Rays entering or crossing the black hole core terminate with the accumulated disk emission; core and empty exterior segments skip disk sampling, and degenerate ray directions terminate safely.

Find **Mirror Polyhedron Projector** in the Functional Blocks creative tab, or use:

```mcfunction
/give @s supercube:mirror_polyhedron
```

The projection adapts the supplied CC0 shader "Let's self reflect": a rotating polyhedron with blue glass faces, orange outer edges, pink internal mirror reflections and a central sphere. The original `poly_U=1`, `poly_V=0.5`, `poly_W=1`, `poly_type=3`, `poly_zoom=2`, inner sphere radius `1`, refraction index `0.9` and rotation speed `0.25` are preserved. The player's camera provides the three-dimensional viewpoint; interpolated world time drives the animation. The original blue lighting environment is retained in reflections and refractions, while the world remains visible outside the object and its small edge halo. There are no channel textures or shader-pack dependencies. See [shader credits](SHADER_CREDITS.md).

The actual ray-marched surface supplies depth, including the far shell when viewed from inside. Classic transparency separates the depth-writing object from its non-depth-writing exterior halo. Improved transparency uses the same silhouette, depth and halo opacity in all three OIT passes; the two alpha-only passes skip internal reflections. Size, offsets, beam, saved settings and server synchronization use the shared projector implementation.

Right-click any pedestal to edit its settings:

| Setting | Range | Default |
| --- | --- | --- |
| Size | Integer multipliers from 1 to 20 | 1, preserving the original size |
| X / Y / Z offset | -20 to 20 blocks on each world axis, in 0.25-block steps | 0 |

Changing size raises the projection to keep it above the pedestal before the Y offset is applied, and also scales the tesseract's edge thickness. X and Z offsets move it horizontally; positive Y raises it. The beam stays attached to the pedestal. Apply saves the settings; Cancel or Escape discards edits; Reset restores size 1 and zero offsets in the editor. Each placed projector saves its own settings with the world and synchronizes changes to tracking players. The server checks the open menu, interaction distance and allowed ranges before accepting an update.

The animation uses interpolated world time, stops while a singleplayer world is paused, and does not require a block entity ticker or animation packets. The item model shows the pedestal; the animated projection appears when placed.

## Configuration

Hypercube client settings are in `config/supercube-client.toml`:

| Setting | Default | Meaning |
| --- | --- | --- |
| `enabled` | `true` | Show the projection |
| `scale` | `0.45` | Baseline size before the projector's 1-20 multiplier |
| `rotationSpeed` | `0.35` | Base rotation speed in radians per second; `0` freezes the effect |
| `edgeWidth` | `0.012` | Radius of the bright edge core, in blocks |
| `opacity` | `0.85` | Projection opacity |
| `beamEnabled` | `true` | Show the projection beam |
| `beamOpacity` | `0.24` | Beam opacity, multiplied by the projection opacity |
| `viewDistance` | `64` | Rendering distance from the projection and beam bounds, in blocks |

The projection height and culling bounds adjust to size and offsets, including the beam and its emitter. English and Simplified Chinese translations are included.

Black hole client settings are in `config/supercube-black-hole-client.toml`:

| Setting | Default | Meaning |
| --- | --- | --- |
| `enabled` | `true` | Show black hole projections |
| `radius` | `2.0` | Projection boundary radius in blocks, before the size multiplier |
| `animationSpeed` | `1.0` | Accretion animation speed; `0` freezes the effect |
| `opacity` | `1.0` | Projection opacity; opaque black regions conceal the world behind them |
| `diskBrightness` | `6` | Disk emission multiplier, from 1 to 16; `1` matches the original intensity. Background and opacity are unaffected |
| `samples` | `4` | Maximum samples per pixel, from 1 to 4; capped at 2 inside the projection |
| `marchSteps` | `64` | Ray steps, from 32 to 128; step length adjusts to preserve the integration range |
| `beamEnabled` | `true` | Show the projection beam |
| `beamOpacity` | `0.24` | Beam opacity, multiplied by projection opacity |
| `viewDistance` | `64` | Rendering distance from the projection and beam bounds |

The black hole's proxy uses 24 vertices. Both camera rays and volumetric integration run on the GPU; OIT depth-bounds and transmittance passes skip the volumetric integration. All OIT phases use the ray-sphere intersection depth instead of the proxy cube's depth. Size and offsets reuse the shared projector block entity, settings menu and server-validated update packet.

Glass cube client settings are in `config/supercube-glass-cube-client.toml`:

| Setting | Default | Meaning |
| --- | --- | --- |
| `enabled` | `true` | Show glass cube projections |
| `radius` | `2.0` | Projection boundary radius in blocks, before the size multiplier |
| `animationSpeed` | `1.0` | Rotation speed; `0` freezes the effect |
| `opacity` | `1.0` | Projection opacity |
| `beamEnabled` | `true` | Show the projection beam |
| `beamOpacity` | `0.24` | Beam opacity, multiplied by projection opacity |
| `viewDistance` | `64` | Rendering distance from the projection and beam bounds |

Mirror polyhedron client settings are in `config/supercube-mirror-polyhedron-client.toml`:

| Setting | Default | Meaning |
| --- | --- | --- |
| `enabled` | `true` | Show mirror polyhedron projections |
| `radius` | `2.0` | Projection boundary radius in blocks, before the size multiplier |
| `animationSpeed` | `1.0` | Multiplier for the source's rotation speed; `0` freezes the effect |
| `opacity` | `1.0` | Projection opacity |
| `maxBounces` | `6` | Internal reflections, from 1 to 8 |
| `innerMarchSteps` | `50` | Steps per reflected ray, from 16 to 96 |
| `outerMarchSteps` | `90` | Surface ray steps, from 32 to 128 |
| `samples` | `1` | Centered reflection samples per pixel, from 1 to 4; capped at 2 inside |
| `beamEnabled` | `true` | Show the projection beam |
| `beamOpacity` | `0.24` | Beam opacity, multiplied by projection opacity |
| `viewDistance` | `64` | Rendering distance from the projection and beam bounds |

Default reflection counts and marching budgets match the supplied shader. Increasing `samples` reduces aliasing in the repeated mirror images at additional GPU cost. The shape parameters are named constants in `mirror_polyhedron_bounds.glsl`; the inner sphere and refraction index are in `mirror_polyhedron_scene.glsl`.

## Projector Rendering Cost

- Five solid/volume projectors discard whole camera-facing proxy faces before rasterization, retaining the exit faces for views from inside and outside. Glass uses its rotating box plus near-plane padding instead of the much larger cube used for scale conversion. The visible surface, not the proxy, still supplies depth.
- The Rubik projection no longer marches up to 300 times per pixel. Only the current turn changes geometry: a half-turn permutes the grid and face colors. Rays traverse the stationary grid and the moving slice, visiting at most seven cells per grid. Flat faces use a slab intersection; rounded edges and corners use a piecewise quadratic. The same hit and normal drive classic and improved transparency; only color passes resolve the sticker colors.
- Mirror rays stay in shell space across reflection bounces. The rotation and camera-inside flag come from the vertex stage. Flat faces and the center sphere have direct normals away from intersections; edges and corners retain the original world-axis finite differences. The classic halo pass skips rays passing through the central part of the solid.
- Black-hole density skips remaining noise octaves only when they cannot change the clamped result. Neonwave reuses lattice corners for its terrain normal and evaluates stars only when they can contribute. The hypercube core and beam reject invisible fragments before computing their animated highlights.

These changes do not lower the configured quality, resolution, reflection count or view distance. No new gameplay or GPU timings were collected for this revision. For an A/B comparison, keep the same world, camera position, projector sizes, resolution and transparency mode; compare frame times with the same frame limiter and VSync settings. The older timings below refer to a previous black-hole-only change.

## Rendering API Research

Implementation signatures were checked against the exact local source artifacts, rather than inferred from older tutorials:

- Minecraft: `build/moddev/artifacts/minecraft-patched-26.3.0.90-sources.jar`, generated from Minecraft 26.3 and NeoForge 26.3.0.90.
- NeoForge: `net.neoforged:neoforge:26.3.0.90:sources`, under `D:/GradleHome/caches/modules-2/files-2.1`.
- Compiler: `com/mojang/renderpearl/frontend/shaders/GlslCompiler.java` in the Minecraft sources, including its shaderc target and include handling.

| 26.3 API or behavior | Implementation |
| --- | --- |
| Pipeline and vertex types are in `com.mojang.renderpearl.api` | Use `RenderPipeline`, `VertexFormat` and `GpuFormat` from RenderPearl |
| Vertex formats describe named attributes with `GpuFormat` | A 32-byte vertex carries the center, tint, encoded edge corner, phase, scale and width |
| NeoForge registers required pipelines through `RegisterRenderPipelinesEvent` | Register the classic pipeline and all three OIT pipelines for resource reloads |
| Block entity rendering separates extraction from submission | Snapshot config and time in `extractRenderState`; submit only the snapshot with `submitCustomGeometry` |
| Reversed Z uses `GREATER_THAN_OR_EQUAL` | Depth-test against the world; in classic transparency, write depth only for the bright edge cores |
| Classic transparency draws clouds after translucent custom geometry | Draw depth-writing edge cores before a separate glow pass; keep glow and beam depth writes disabled |
| Improved transparency uses `OitPipelineSet` | Supply depth-bounds, transmittance and accumulation variants; use `OIT_ADDITIVE` and the vanilla OIT functions |
| Core shader resources use GLSL 330, explicit locations and `#include` | Follow the engine's shader format; the engine compiles to SPIR-V for its backends |
| World uniforms use `DynamicTransforms`, `Projection` and `Fog` bind groups | Reuse `RenderPipelines.MATRICES_FOG_SNIPPET`; apply environmental and render-distance fog to glow opacity |
| NeoForge exposes `getRenderBoundingBox` on the renderer | Bound the shader-displaced geometry, including its halo and hover motion |
| Section visibility alone cannot represent geometry extending beyond the pedestal's section | Use `shouldRenderOffScreen` with the global block entity path, which still applies frustum and distance checks in 26.3 |

The CPU emits 32 edge quads (128 vertices / 4 KiB) and, when enabled, a 32-segment beam (128 vertices / 4.5 KiB) per visible projector per frame. Classic transparency adds a second 4 KiB edge pass to separate depth-writing cores from the soft glow, preventing background clouds from covering foreground lines. Improved transparency uses the combined OIT shader without this extra pass. All 4D rotations, projection, camera-facing edge expansion, glow, beam rays and scanning pulses run on the GPU. Beam ring trigonometry is cached. There are no temporary objects in the vertex loops, custom GPU buffers, direct OpenGL calls, reflection or Mixins.

The 4D camera distance is greater than the vertex radius, keeping the perspective denominator positive for every rotation. The shader handles collapsed and camera-aligned edges. Animation phases wrap at a common period for all rotation planes to preserve precision over long sessions.

## Verification

The five-theme menu expansion passed Gradle `compileJava`, `processResources` and `jar`. All 28 menu vertex/fragment stages compiled to SPIR-V using the Minecraft 26.3 includes and both depth conventions. These are compilation checks only: no Minecraft client, rendering test, audio playback or restart/persistence test was run for this change. Theme persistence uses NeoForge's client config save API rather than an in-memory-only setting.

The mirror polyhedron addition passed Gradle `compileJava`, `processResources` and `jar`. All 20 core, glow and OIT vertex/fragment variants compiled to SPIR-V with the Minecraft 26.3 includes and both depth conventions. Twenty offscreen cases on an RTX 4060 Laptop GPU passed animation, camera orbit, internal reflection counts, transparent exterior, non-depth-writing halo, inside-shell and inside-sphere views, portrait/wide framing, size 20, minimum/maximum quality, opacity, disabled rendering and foreground depth occlusion. Floating-point color/depth samples remained finite. Captures are in `build/codex-validation/mirror_polyhedron/`; these checks do not replace an in-game test.

Gradle `compileJava` and `processResources` passed with JDK 25 against the cached Minecraft and NeoForge dependencies. The Minecraft client started and completed resource loading without mod or shader compilation errors, generated both client configs, and shut down cleanly. All three shader programs compiled to SPIR-V for their classic and three OIT stages with both depth conventions: 52 shader compilations.

Offline checks also passed 2,500 settings/payload round trips, invalid-range and corrupted-save clamping checks, and 36 beam geometry cases covering vertical, horizontal, downward and nearly vertical directions, large radii, ring seams and normals. Disabled and degenerate beams emit no geometry. All 12 resource JSON files parsed successfully, with 31 matching English and Chinese translation keys.

GPU offscreen rendering on an RTX 4060 passed front, side, above, inside and portrait views, animation changes and full foreground depth occlusion. Actual scene shaders and the supplied textures were used. The grain reduction was compared at 1280x800 in front, overhead and close views. Images are in `build/codex-validation/black-hole/`, with the previous renderer captured in `baseline-sharpness/`.

The center slowdown was reproduced at 1920x1080 using OpenGL elapsed-time queries, two warm-up draws and the median of seven measured draws per view. At default settings, the core cost fell from about 32 ms to 0.13 ms, the in-disk view from 33 ms to 8 ms, and the outward view from 16 ms to 6 ms on the RTX 4060 Laptop GPU. These timings measure the projection draw, not total Minecraft frame time. `RenderBlackHole.java` runs these cases with `-Dsupercube.preview.center=true`; captures are in `baseline-center/` and `fixed-center/`. The core is checked for complete absorption at minimum and maximum quality settings.

In-world checks remain for settings, save/reload and multiplayer synchronization, size 1/20 and extreme offsets, beam appearance, clouds, glass with improved transparency on/off, pause/resume, resource reload and a dedicated server. Shader-pack combinations have not been tested.
