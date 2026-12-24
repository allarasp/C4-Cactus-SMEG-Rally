"""Compare undefined ELF names to a branch's maps. Emit only counts."""
import os
from pathlib import Path
import subprocess
import sys


def imports(module):
    lines = subprocess.check_output(
        ["readelf", "-Ws", module], text=True, env={**os.environ, "LC_ALL": "C"}
    ).splitlines()
    return {f[7] for line in lines if len(f := line.split()) >= 8 and f[6] == "UND"}


def audit(folder, branch):
    def names(table):
        rows = (folder / (branch + table)).read_bytes().splitlines()
        return {r.split()[2].decode("ascii") for r in rows}

    bsp = names("symbols_bsp.txt")
    base = names("abs_symbols_base.txt")
    secondary = names("abs_symbols.txt")
    modules = [branch + ".out", "UpgPlugin.out", "upgrade_lib.out",
               "upgrade_256.out" if branch.endswith("_256") else "upgrade.out"]
    if branch == "NAV":
        modules.append("db_dwnl_gl.out")
    for module in modules:
        required = imports(folder / module)
        print(branch, module, len(required), len(required & bsp), len(required & base),
              len(required & secondary), len(required - bsp - base - secondary))


if __name__ == "__main__":
    print("branch module unique bsp base secondary missing")
    for variant in ("AUDIO_BT", "AUDIO_BT_256", "NAV"):
        audit(Path(sys.argv[1]), variant)
