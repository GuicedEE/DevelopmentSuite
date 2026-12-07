#!/usr/bin/env python3
"""Register providers loaded through Hazelcast's own service registry."""

import json
import sys
from pathlib import Path
from zipfile import ZipFile


def main(archive, output):
    resources = []
    providers = set()
    field_lookups = set()
    with ZipFile(archive) as jar:
        entries = set(jar.namelist())
        for entry in sorted(entries):
            if entry.startswith("META-INF/services/com.hazelcast.") and not entry.endswith("/"):
                resources.append({"module": "com.hazelcast.all", "glob": entry})
                for line in jar.read(entry).decode("utf-8").splitlines():
                    provider = line.partition("#")[0].strip()
                    if provider.replace(".", "/") + ".class" in entries:
                        providers.add(provider)
            if entry.startswith("com/hazelcast/") and entry.endswith(".class"):
                bytecode = jar.read(entry)
                if any(symbol in bytecode for symbol in (b"findVarHandle", b"findStaticVarHandle", b"fieldOffset")):
                    field_lookups.add(entry.removesuffix(".class").replace("/", "."))

    reflection = {}
    for provider in sorted(providers):
        reflection[provider] = {"type": provider, "allDeclaredConstructors": True}
    for owner in sorted(field_lookups):
        reflection.setdefault(owner, {"type": owner})["allDeclaredFields"] = True
    output.write_text(json.dumps({"reflection": list(reflection.values()), "resources": resources}, indent=2) + "\n",
                      encoding="utf-8")


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]))
