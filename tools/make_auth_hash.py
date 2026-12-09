#!/usr/bin/env python3
"""Generates the constants for Auth.java (PBKDF2-HMAC-SHA256 login check).

Usage:  python3 tools/make_auth_hash.py
It asks for the username and password (the password is not echoed) and prints three Java
constants. Paste them over SALT_HEX, ITERATIONS and HASH_HEX in Auth.java.
Use a long password (12+ characters). Short or numeric-only passwords can still be guessed
quickly by anyone who has the APK, no matter how slow the hash is.
"""
import getpass
import hashlib
import secrets

ITERATIONS = 600_000

username = input("Username: ").strip()
password = getpass.getpass("Password: ")
if len(password) < 12:
    print("Warning: that password is short. A longer one is much safer.")

salt = secrets.token_bytes(16)
digest = hashlib.pbkdf2_hmac(
    "sha256", (username + "\n" + password).encode("utf-8"), salt, ITERATIONS, 32)

print()
print(f'private static final String SALT_HEX = "{salt.hex()}";')
print(f"private static final int ITERATIONS = {ITERATIONS};")
print(f'private static final String HASH_HEX = "{digest.hex()}";')
