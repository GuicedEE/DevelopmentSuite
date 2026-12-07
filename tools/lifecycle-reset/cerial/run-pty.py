#!/usr/bin/env python3
"""Launch the packaged Cerial check against two disposable Linux pseudo-terminals."""

import os
import pty
import selectors
import subprocess
import sys
import threading
import tty
from pathlib import Path


def main(mode, stage, executable=None):
    module_path = os.pathsep.join(str(stage / entry) for entry in ("cerial-reset.jar", "modules"))
    if executable is None:
        subprocess.run(["java", "--validate-modules", "--module-path", module_path], check=True, timeout=30)
        command = ["java", "--enable-native-access=com.fazecast.jSerialComm", "--module-path", module_path, "--module",
                   "com.guicedee.acceptance.cerial/com.guicedee.acceptance.cerial.CerialResetProbe", mode]
    else:
        command = [str(executable), mode]
    endpoints = [pty.openpty(), pty.openpty()]
    traffic = {"A": bytearray(), "B": bytearray()}
    stop = threading.Event()

    def respond():
        with selectors.DefaultSelector() as selector:
            for marker, (master, slave) in zip(traffic, endpoints):
                tty.setraw(slave)
                selector.register(master, selectors.EVENT_READ, marker)
            while not stop.is_set():
                for ready, _ in selector.select(0.1):
                    marker = ready.data
                    traffic[marker].extend(os.read(ready.fd, 4096))
                    if traffic[marker] == f"tx-{marker}\n".encode():
                        os.write(ready.fd, f"rx-{marker}\n".encode())

    relay = threading.Thread(target=respond)
    relay.start()
    try:
        subprocess.run(command + [os.ttyname(slave) for _, slave in endpoints], check=True, timeout=75)
        assert all(received == f"tx-{marker}\n".encode() for marker, received in traffic.items()), traffic
        print(f"CERIAL_PTY_OK mode={mode} wireFrames=A,B")
    finally:
        stop.set()
        relay.join()
        for master, slave in endpoints:
            os.close(master)
            os.close(slave)


if __name__ == "__main__":
    executable = Path(sys.argv[3]).resolve() if len(sys.argv) > 3 else None
    main(sys.argv[1], Path(sys.argv[2]).resolve(), executable)
