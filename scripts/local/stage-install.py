#  Licensed to the Apache Software Foundation (ASF) under one
#  or more contributor license agreements.  See the NOTICE file
#  distributed with this work for additional information
#  regarding copyright ownership.  The ASF licenses this file
#  to you under the Apache License, Version 2.0 (the
#  "License"); you may not use this file except in compliance
#  with the License.  You may obtain a copy of the License at
#
#    http://www.apache.org/licenses/LICENSE-2.0
#
#  Unless required by applicable law or agreed to in writing,
#  software distributed under the License is distributed on an
#  "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
#  KIND, either express or implied.  See the License for the
#  specific language governing permissions and limitations
#  under the License.

"""Copy current indexed files without exposing the checkout to Docker."""

import os
from pathlib import Path
import subprocess
import sys
import tarfile


def stage(archive, root):
    entries = subprocess.check_output(["git", "-C", root, "ls-files", "--stage", "-z"])
    checked = set()
    for entry in entries.split(b"\0"):
        if not entry:
            continue
        metadata, name = entry.split(b"\t", 1)
        mode, _, index = metadata.split()
        path = root / os.fsdecode(name)
        if index != b"0":
            sys.exit(f"Resolve the Git conflict in {path} before installing.")
        if mode == b"160000" or path.parts[0] == ".build":
            continue
        # Never follow a replacement symlink to a directory outside the worktree.
        if path.parent not in checked:
            if path.parent.resolve() != path.parent.absolute():
                sys.exit(f"Refusing to follow a directory symlink for {path}")
            checked.add(path.parent)
        if path.is_symlink() or path.is_file():
            archive.add(path, recursive=False)


with tarfile.open(fileobj=sys.stdout.buffer, mode="w|") as archive:
    stage(archive, Path("."))
    if sys.argv[1] != "none":
        stage(archive, Path("viewers/webcomponents"))
    # Prevent Maven starting on a partial stream if staging fails.
    archive.addfile(tarfile.TarInfo(".build/install-ready"))
