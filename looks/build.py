"""Packs this folder into mods/vanillaplus-looks.jar. Then: packwiz refresh"""
import zipfile
from pathlib import Path
here = Path(__file__).parent
with zipfile.ZipFile(here.parent / "mods/vanillaplus-looks.jar", "w", zipfile.ZIP_DEFLATED) as jar:
    for file in ["META-INF/neoforge.mods.toml", "pack.mcmeta"] + sorted(str(f.relative_to(here)) for f in here.glob("assets/**/*.*")):
        jar.writestr(zipfile.ZipInfo(file, (2026, 1, 1, 0, 0, 0)), (here / file).read_bytes(), zipfile.ZIP_DEFLATED)
