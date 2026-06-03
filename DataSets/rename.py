#!/usr/bin/env python3
"""
Renames folders named by set_id → firstname_lastname (randomly assigned),
then renames all photos inside to firstname_lastname_1, firstname_lastname_2 ...
keeping the original file extension.

Usage:
    python3 rename_folders.py <csv_file> <parent_folder>

"""

import os
import sys
import csv
import random

FIRST_NAMES = [
    "Alice", "Brian", "Clara", "David", "Elena",
    "Frank", "Grace", "Henry", "Isla", "James",
    "Karen", "Liam", "Mia", "Noah", "Olivia",
    "Paul", "Quinn", "Rachel", "Samuel", "Tara"
]

LAST_NAMES = [
    "Anderson", "Brown", "Carter", "Davis", "Evans",
    "Fisher", "Garcia", "Harris", "Ingram", "Johnson",
    "Klein", "Lopez", "Martin", "Nelson", "O'Brien",
    "Parker", "Quinn", "Roberts", "Smith", "Taylor"
]

IMAGE_EXTENSIONS = {".jpg", ".jpeg", ".png", ".gif", ".bmp", ".webp", ".tiff"}

if len(sys.argv) != 3:
    print("Usage: python3 rename_folders.py <csv_file> <parent_folder>")
    sys.exit(1)

csv_path    = sys.argv[1]
parent_dir  = sys.argv[2]

if not os.path.isfile(csv_path):
    print(f"Error: CSV file not found: {csv_path}")
    sys.exit(1)

if not os.path.isdir(parent_dir):
    print(f"Error: Parent folder not found: {parent_dir}")
    sys.exit(1)

set_ids = []
with open(csv_path, newline="", encoding="utf-8") as f:
    reader = csv.DictReader(f)
    for row in reader:
        set_ids.append(str(row["set_id"]).strip())

print(f"Found {len(set_ids)} entries in CSV.\n")



random.seed(42)  # Fixed seed → reproducible assignments
used_names = set()
id_to_name = {}

for sid in set_ids:
    while True:
        first = random.choice(FIRST_NAMES)
        last  = random.choice(LAST_NAMES)
        name  = f"{first}_{last}"
        if name not in used_names:
            used_names.add(name)
            id_to_name[sid] = name
            break

print("Name mapping:")
for sid, name in id_to_name.items():
    print(f"  {sid:>4} → {name}")
print()




for sid, name in id_to_name.items():
    folder_path = os.path.join(parent_dir, sid)

    if not os.path.isdir(folder_path):
        print(f"[SKIP] Folder not found: {folder_path}")
        continue

    photos = sorted([
        f for f in os.listdir(folder_path)
        if os.path.splitext(f)[1].lower() in IMAGE_EXTENSIONS
    ])

    for idx, photo in enumerate(photos, start=1):
        ext      = os.path.splitext(photo)[1].lower()
        old_path = os.path.join(folder_path, photo)
        new_name = f"{name}_{idx}{ext}"
        new_path = os.path.join(folder_path, new_name)
        os.rename(old_path, new_path)
        print(f"  Photo: {photo} → {new_name}")

    new_folder_path = os.path.join(parent_dir, name)
    os.rename(folder_path, new_folder_path)
    print(f"[OK] Folder: {sid} → {name}  ({len(photos)} photos renamed)\n")

print("Done.")
