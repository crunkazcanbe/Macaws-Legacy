# Macaw's Legacy - notice

1.12.2 port of four Macaw's mods by **sketchmacaw** (Kikoz / Kaupenjoe):
Macaw's Doors, Macaw's Fences and Walls, Macaw's Paths and Pavings, Macaw's Trapdoors.

- Upstream code: github.com/sketchmacaw/MacawsDoors, /Fences, /Paths-Pavings, /Trapdoors - MIT (LICENSE in each repo).
- Upstream art (textures, models, sounds, translations) is taken from the 1.20.1 Forge jars on Modrinth, whose
  project licence is MIT for all four mods (the GitHub repos hold only Java code). Bug reports for the originals:
  github.com/sketchmacaw/MacawsModsIssues - NOT for this port.
- Textures of 1.13+ vanilla materials (cherry, mangrove, bamboo, crimson, warped, deepslate, blackstone, mud, azalea)
  are not shipped: the models point at the nearest 1.12 vanilla texture and tint it at runtime (no Mojang art copied).
- Behaviour ported from the upstream block classes (DoorBlock/JapaneseDoors/StableDoor/GarageDoor, FenceHitbox,
  WiredFence, MetalFence(Middle), DoubleGate, PathBlock/FacingPathBlock, EngravedBlock, FlattenedBlock).

Made with AI (Claude Opus 5.5), directed by Josie. Free, MIT.
